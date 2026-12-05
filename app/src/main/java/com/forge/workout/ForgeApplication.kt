package com.forge.workout

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.forge.workout.data.database.ForgeDatabase
import com.forge.workout.preferences.PreferencesRepository
import com.forge.workout.repository.RoomWorkoutRepository
import com.forge.workout.repository.WorkoutRepository
import com.forge.workout.backup.BackupRepository
import com.forge.workout.backup.RoomBackupRepository
import com.forge.workout.backup.RestoreStartupGate
import com.forge.workout.nutrition.repository.NutritionRepository
import com.forge.workout.nutrition.repository.RoomNutritionRepository
import com.forge.workout.nutrition.catalog.AndroidFoodCatalogService
import com.forge.workout.nutrition.catalog.FoodCatalogService
import com.forge.workout.nutrition.energy.WorkoutEnergyCoordinator
import kotlinx.coroutines.flow.first
import android.app.KeyguardManager
import android.os.PowerManager
import com.forge.workout.utils.DiagnosticEvent
import com.forge.workout.utils.ForgeDiagnostics
import com.forge.workout.rest.AndroidRestAlerts
import com.forge.workout.rest.RestTimerCoordinator
import com.forge.workout.updates.GitHubReleaseSource
import com.forge.workout.updates.ApkDownloader
import com.forge.workout.updates.ApkUpdateCoordinator
import com.forge.workout.updates.AndroidApkInspector
import com.forge.workout.updates.AndroidUpdateInstaller
import com.forge.workout.updates.SecureApkDownloader
import com.forge.workout.updates.UpdateFiles
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

open class ForgeApplication : Application() {
    protected open val database: ForgeDatabase by lazy { ForgeDatabase.create(this) }
    open val repository: WorkoutRepository by lazy { RoomWorkoutRepository(database) }
    open val nutritionRepository: NutritionRepository by lazy { RoomNutritionRepository(database) }
    open val catalogs: FoodCatalogService by lazy { AndroidFoodCatalogService(this, database) }
    open val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }
    private val githubReleases by lazy { GitHubReleaseSource() }
    private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    protected open val updateFilesDirectory: File get() = File(noBackupFilesDir, "updates")
    internal open fun createApkDownloader(): ApkDownloader = SecureApkDownloader()
    internal open val apkUpdates: ApkUpdateCoordinator by lazy {
        ApkUpdateCoordinator(UpdateFiles(updateFilesDirectory), createApkDownloader(), AndroidApkInspector(this),
            AndroidUpdateInstaller(this), updateScope, githubReleases::availability)
    }
    internal open suspend fun checkLatestRelease() = githubReleases.check(BuildConfig.VERSION_NAME)
    internal open fun canCheckLatestRelease(): Boolean {
        val manager = getSystemService(ConnectivityManager::class.java)
        val network = manager.activeNetwork ?: return false
        return manager.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }
    open val backups: BackupRepository by lazy {
        RoomBackupRepository(database, preferencesRestorer = preferences::replace) { preferences.preferences.first() }
    }
    private val restScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nutritionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var restorePaused = false
    @Volatile internal var workoutDraftGeneration: String? = null
        private set
    private val startup by lazy {
        RestoreStartupGate(nutritionScope, {
            backups.recoverInterruptedRestore()
            workoutDraftGeneration = backups.workoutDraftGeneration()
            if (restorePaused) {
                try { restTimers.resumeAfterRestore() }
                finally { workoutEnergy.resumeAfterRestore() }
                restorePaused = false
            }
            // Cold-start alarm delivery must claim a due timer before resume reconciliation.
            restTimers.start()
        }, { ForgeDiagnostics.record(DiagnosticEvent.RESTORE_RECOVERY, it) })
    }
    val startupState get() = startup.also { it.start() }.state
    suspend fun awaitStartup() { startup.awaitReady() }
    fun retryStartup() { startup.retry() }

    suspend fun pauseForRestore() {
        workoutEnergy.pauseForRestore()
        restorePaused = true
        restTimers.pauseForRestore()
    }

    suspend fun resumeAfterRestoreAttempt() { startup.verifyRecovery() }
    val workoutEnergy: WorkoutEnergyCoordinator by lazy {
        WorkoutEnergyCoordinator(nutritionRepository, nutritionScope,
            onError = { ForgeDiagnostics.record(DiagnosticEvent.WORKOUT_ENERGY, it) })
    }
    val restTimers: RestTimerCoordinator by lazy {
        RestTimerCoordinator(repository, AndroidRestAlerts(this), restScope,
            screenUsable = {
                getSystemService(PowerManager::class.java).isInteractive &&
                    !getSystemService(KeyguardManager::class.java).isKeyguardLocked
            }, onError = { ForgeDiagnostics.record(DiagnosticEvent.REST_TIMER, it) })
    }

    override fun onCreate() {
        super.onCreate()
        AndroidRestAlerts(this).createChannel()
        startup.start()
        apkUpdates.start()
    }
}
