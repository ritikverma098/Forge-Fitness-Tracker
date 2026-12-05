package com.forge.workout.updates

import android.content.Intent
import android.content.pm.PackageInstaller
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.MessageDigest

internal enum class UpdatePhase { IDLE, PREPARING, DOWNLOADING, VERIFYING, READY, PERMISSION_REQUIRED, STAGING, HANDED_TO_INSTALLER, APPROVAL_READY, INSTALLED, CANCELLED, FAILED }
internal data class ApkUpdateState(
    val phase: UpdatePhase = UpdatePhase.PREPARING,
    val version: String? = null,
    val bytes: Long = 0,
    val total: Long? = null,
    val verified: Boolean = false,
    val failure: UpdateFailure? = null,
    val retainedBytes: Long = 0,
    val attempt: Long = 0,
)

/** One application-owned transfer/session. All durable file/session work is serialized on IO. */
internal class ApkUpdateCoordinator(
    private val files: UpdateFiles,
    private val downloader: ApkDownloader,
    private val inspector: ApkInspector,
    private val installer: UpdateInstaller,
    private val scope: CoroutineScope,
    private val availability: ReleaseAvailabilityVerifier,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()
    private val operationLock = Any()
    private var operation: Job? = null
    private var started = false
    private var pending: PendingApk? = null
    @Volatile private var lastOffer: AvailableUpdate? = null
    private val _state = MutableStateFlow(ApkUpdateState())
    val state = _state.asStateFlow()
    private val _confirmation = MutableStateFlow<Intent?>(null)
    val confirmation = _confirmation.asStateFlow()

    fun start() {
        synchronized(operationLock) {
            if (!started) {
                started = true
                launchOperation { recover() }
            }
        }
    }

    fun download(release: AvailableUpdate): Boolean = launchOperation {
        pending?.let { saved ->
            if (_state.value.verified) return@launchOperation
            invalidate(saved)
        }
        lastOffer = release
        val attempt = _state.value.attempt + 1
        _state.value = ApkUpdateState(UpdatePhase.PREPARING, release.version, total = release.apkSize, attempt = attempt)
        try {
            GitHubAssetPolicy.validate(release)
            if (!authorize(release)) return@launchOperation
            files.prepare()
            files.cleanup()
            downloader.download(release, files.partial) { bytes, total ->
                _state.value = ApkUpdateState(UpdatePhase.DOWNLOADING, release.version, bytes, total, attempt = attempt)
            }
            _state.value = _state.value.copy(phase = UpdatePhase.VERIFYING)
            val code = inspector.verify(files.partial, release)
            currentCoroutineContext().ensureActive()
            if (!authorize(release, beforeRejection = { files.cleanup() })) return@launchOperation
            files.acceptPartial()
            val ready = PendingApk(release, code, clock())
            files.write(ready)
            pending = ready
            readyState(ready)
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) {
                pending = null
                files.cleanup()
                _state.value = ApkUpdateState(UpdatePhase.CANCELLED, release.version, attempt = attempt)
            }
            throw cancelled
        } catch (failure: Exception) {
            pending = null
            files.cleanup()
            fail(failure, release.version)
        }
    }

    fun retryDownload(): Boolean = lastOffer?.let(::download) ?: false

    fun cancelDownload() = synchronized(operationLock) {
        if (_state.value.phase in setOf(UpdatePhase.PREPARING, UpdatePhase.DOWNLOADING, UpdatePhase.VERIFYING)) {
            operation?.cancel()
        }
    }

    fun install(): Boolean = launchOperation {
        val ready = pending ?: return@launchOperation
        if (ready.rejection != null) return@launchOperation
        if (expired(ready)) {
            reject(ready.release, ready, UpdateFailure.EXPIRED)
            return@launchOperation
        }
        try {
            verifyRetained(ready)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            _state.value = _state.value.copy(verified = false)
            invalidate(ready)
            fail(failure, ready.release.version)
            return@launchOperation
        }
        if (!authorize(ready.release, ready)) return@launchOperation
        try {
            if (!installer.canRequestInstalls()) {
                _state.value = _state.value.copy(phase = UpdatePhase.PERMISSION_REQUIRED, failure = null)
                return@launchOperation
            }
            ready.sessionId?.let(installer::abandon)
            _confirmation.value = null
            _state.value = _state.value.copy(phase = UpdatePhase.STAGING, failure = null)
            val id = installer.stage(files.apk) { session ->
                val staged = ready.copy(sessionId = session)
                files.write(staged)
                pending = staged
            }
            currentCoroutineContext().ensureActive()
            if (expired(ready)) {
                reject(ready.release, pending, UpdateFailure.EXPIRED)
                return@launchOperation
            }
            _state.value = _state.value.copy(phase = UpdatePhase.HANDED_TO_INSTALLER)
            installer.commit(id)
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) {
                _confirmation.value = null
                val saved = pending ?: ready
                pending = releaseSession(saved, cancelled)
                try { files.write(checkNotNull(pending)) } catch (failure: Exception) { cancelled.addSuppressed(failure) }
                _state.value = ApkUpdateState(UpdatePhase.CANCELLED, ready.release.version,
                    verified = true, retainedBytes = files.retainedBytes(), attempt = _state.value.attempt)
            }
            throw cancelled
        } catch (failure: Exception) {
            _confirmation.value = null
            val saved = pending ?: ready
            pending = releaseSession(saved, failure)
            files.write(checkNotNull(pending))
            fail(failure, ready.release.version, verified = true)
        }
    }

    fun refresh(): Boolean = launchOperation { recover() }

    fun installationLaunchFailed(): Boolean = launchOperation {
        val saved = pending ?: return@launchOperation
        _confirmation.value = null
        val failure = UpdateException(UpdateFailure.INSTALLATION)
        pending = releaseSession(saved, failure)
        files.write(checkNotNull(pending))
        fail(failure, saved.release.version, verified = true)
    }

    fun discard(): Boolean = launchOperation {
        _confirmation.value = null
        pending?.sessionId?.let(installer::abandon)
        files.cleanup()
        pending = null
        _state.value = ApkUpdateState(UpdatePhase.CANCELLED, attempt = _state.value.attempt)
    }

    /** Only a persisted, owned session may affect this update. No callback alone claims success. */
    fun onInstallerResult(sessionId: Int, status: Int, intent: Intent?): Job = scope.launch(Dispatchers.IO) {
        mutex.withLock {
            try {
                val saved = pending ?: files.read()?.also { pending = it } ?: return@withLock
                if (saved.sessionId != sessionId || saved.rejection != null) return@withLock
                if (inspector.isInstalled(saved.release.version, saved.versionCode)) {
                    installed(saved)
                } else if (status == PackageInstaller.STATUS_FAILURE_BLOCKED) {
                    reject(saved.release, saved, UpdateFailure.PLATFORM_BLOCKED)
                } else if (status == PackageInstaller.STATUS_PENDING_USER_ACTION && intent != null) {
                    _state.value = _state.value.copy(phase = UpdatePhase.APPROVAL_READY)
                    _confirmation.value = intent
                } else if (status != PackageInstaller.STATUS_PENDING_USER_ACTION) {
                    _confirmation.value = null
                    installer.abandon(sessionId)
                    pending = saved.copy(sessionId = null)
                    files.write(checkNotNull(pending))
                    _confirmation.value = null
                    _state.value = _state.value.copy(
                        phase = if (status == PackageInstaller.STATUS_FAILURE_ABORTED) UpdatePhase.CANCELLED else UpdatePhase.FAILED,
                        verified = true, failure = UpdateFailure.INSTALLATION)
                }
            } catch (failure: Exception) { fail(failure, _state.value.version, _state.value.verified) }
        }
    }

    suspend fun takeConfirmation(canLaunch: () -> Boolean = { true }): Intent? {
        val (intent, saved) = withContext(Dispatchers.IO) {
            mutex.withLock {
                val intent = _confirmation.value ?: return@withLock null
                val saved = pending ?: return@withLock null
                if (saved.rejection != null) return@withLock null
                try {
                    if (authorize(saved.release, saved)) intent to saved else null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    _confirmation.value = null
                    fail(failure, saved.release.version)
                    null
                }
            }
        } ?: return null
        if (!canLaunch()) return null
        if (expired(saved)) {
            refresh()
            return null
        }
        if (!_confirmation.compareAndSet(expect = intent, update = null)) return null
        _state.value = _state.value.copy(phase = UpdatePhase.HANDED_TO_INSTALLER)
        return intent
    }

    private fun launchOperation(block: suspend () -> Unit): Boolean = synchronized(operationLock) {
        if (operation?.isActive == true) return false
        operation = scope.launch(Dispatchers.IO, start = CoroutineStart.LAZY) {
            mutex.withLock {
                try { block() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (failure: Exception) { fail(failure, _state.value.version, _state.value.verified) }
            }
        }
        operation?.start()
        true
    }

    private suspend fun recover() {
        files.prepare()
        val saved = try { files.read() } catch (failure: Exception) {
            _state.value = _state.value.copy(verified = false)
            invalidate(pending)
            throw failure
        }
        val previous = pending
        pending = saved
        if (saved == null) {
            invalidate(previous)
            if (_state.value.phase !in setOf(UpdatePhase.CANCELLED, UpdatePhase.FAILED, UpdatePhase.INSTALLED)) {
                _state.value = ApkUpdateState(UpdatePhase.IDLE, attempt = _state.value.attempt)
            } else {
                _state.value = _state.value.copy(verified = false, retainedBytes = files.retainedBytes())
            }
            return
        }
        lastOffer = saved.release
        if (inspector.isInstalled(saved.release.version, saved.versionCode)) {
            installed(saved)
            return
        }
        val rejection = saved.rejection ?: UpdateFailure.EXPIRED.takeIf { expired(saved) }
        if (rejection != null) {
            reject(saved.release, saved, rejection)
            return
        }
        try { verifyRetained(saved) } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            _state.value = _state.value.copy(verified = false)
            invalidate(saved)
            throw failure
        }
        files.cleanup(keepVerified = true)
        if (saved.sessionId?.let(installer::hasSession) == true) {
            _state.value = ApkUpdateState(UpdatePhase.HANDED_TO_INSTALLER, saved.release.version,
                saved.release.apkSize ?: 0, saved.release.apkSize, verified = true, retainedBytes = files.retainedBytes(),
                attempt = _state.value.attempt)
        } else {
            _confirmation.value = null
            val ready = saved.copy(sessionId = null)
            if (ready != saved) files.write(ready)
            pending = ready
            if (_state.value.failure != UpdateFailure.RELEASE_UNAVAILABLE) readyState(ready)
        }
    }

    private fun expired(saved: PendingApk): Boolean {
        val now = clock()
        return now < saved.createdAt || now - saved.createdAt >= RETENTION
    }

    private suspend fun authorize(
        release: AvailableUpdate,
        saved: PendingApk? = null,
        beforeRejection: () -> Unit = {},
    ): Boolean {
        val result = if (saved == null || !expired(saved)) availability.verify(release) else null
        currentCoroutineContext().ensureActive()
        if (result == ReleaseAvailability.AVAILABLE && (saved == null || !expired(saved))) return true
        beforeRejection()
        when {
            saved != null && expired(saved) -> reject(release, saved, UpdateFailure.EXPIRED)
            result == ReleaseAvailability.WITHDRAWN -> reject(release, saved, UpdateFailure.RELEASE_WITHDRAWN)
            result == ReleaseAvailability.ARTIFACT_CHANGED -> reject(release, saved, UpdateFailure.ARTIFACT_CHANGED)
            else -> {
                _confirmation.value = null
                val failure = UpdateException(UpdateFailure.RELEASE_UNAVAILABLE)
                if (saved?.sessionId != null) {
                    pending = releaseSession(saved, failure)
                    files.write(checkNotNull(pending))
                }
                fail(failure, release.version, verified = saved != null)
            }
        }
        return false
    }

    private fun reject(release: AvailableUpdate, saved: PendingApk?, reason: UpdateFailure) {
        lastOffer = null
        _confirmation.value = null
        _state.value = _state.value.copy(verified = false)
        // Persist the decision before abandoning a session so recovery cannot offer it again.
        if (saved != null) {
            val rejected = saved.copy(rejection = reason)
            pending = rejected
            try {
                files.write(rejected)
            } catch (failure: Exception) {
                // An old journal must not be enough to recover a blocked APK after process death.
                runCatching { files.removeApks() }.exceptionOrNull()?.let(failure::addSuppressed)
                runCatching { saved.sessionId?.let(installer::abandon) }.exceptionOrNull()?.let(failure::addSuppressed)
                throw failure
            }
            invalidate(rejected)
        }
        fail(UpdateException(reason), release.version)
    }

    private suspend fun verifyRetained(saved: PendingApk) {
        GitHubAssetPolicy.validate(saved.release)
        if (files.apk.length() != saved.release.apkSize || !files.apk.isFile) throw UpdateException(UpdateFailure.INTEGRITY)
        val digest = MessageDigest.getInstance("SHA-256")
        files.apk.inputStream().use { input ->
            val buffer = ByteArray(32 * 1024)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
        if (actual != saved.release.apkSha256 || inspector.verify(files.apk, saved.release) != saved.versionCode) {
            throw UpdateException(UpdateFailure.INTEGRITY)
        }
    }

    private fun installed(saved: PendingApk) {
        _confirmation.value = null
        files.cleanup()
        pending = null
        _state.value = ApkUpdateState(UpdatePhase.INSTALLED, saved.release.version,
            retainedBytes = files.retainedBytes(), attempt = _state.value.attempt)
    }

    private fun invalidate(saved: PendingApk?) {
        _confirmation.value = null
        pending = saved
        if (saved?.sessionId != null) {
            // Keep ownership durable until Android confirms abandonment, including after a failed retry.
            files.write(saved)
            installer.abandon(saved.sessionId)
        }
        files.cleanup()
        pending = null
    }

    private fun releaseSession(saved: PendingApk, failure: Exception): PendingApk {
        val id = saved.sessionId ?: return saved
        return try {
            installer.abandon(id)
            saved.copy(sessionId = null)
        } catch (cleanupFailure: Exception) {
            failure.addSuppressed(cleanupFailure)
            saved
        }
    }

    private fun readyState(saved: PendingApk) {
        _state.value = ApkUpdateState(
            if (installer.canRequestInstalls()) UpdatePhase.READY else UpdatePhase.PERMISSION_REQUIRED,
            saved.release.version, saved.release.apkSize ?: 0, saved.release.apkSize,
            verified = true, retainedBytes = files.retainedBytes(), attempt = _state.value.attempt)
    }

    private fun fail(failure: Exception, version: String?, verified: Boolean = false) {
        val rejection = pending?.rejection
        val issue = (failure as? UpdateException)?.issue ?: if (failure is IOException) UpdateFailure.STORAGE else UpdateFailure.INSTALLATION
        _state.value = ApkUpdateState(UpdatePhase.FAILED, version, verified = verified && rejection == null,
            failure = rejection ?: issue,
            attempt = _state.value.attempt)
    }

    private companion object { const val RETENTION = 24 * 60 * 60 * 1000L }
}
