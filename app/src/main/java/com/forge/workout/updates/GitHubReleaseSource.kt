package com.forge.workout.updates

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.math.BigInteger
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

internal data class AvailableUpdate(
    val version: String,
    val tag: String,
    val title: String,
    val changelog: String,
    val publishedOn: LocalDate,
    val apkUrl: String,
    val apkSize: Long? = null,
    val apkSha256: String? = null
)

internal sealed interface UpdateCheckResult {
    data class Available(val release: AvailableUpdate) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object NoValidRelease : UpdateCheckResult
    data object Unavailable : UpdateCheckResult
}

internal enum class ReleaseAvailability { AVAILABLE, WITHDRAWN, ARTIFACT_CHANGED, UNAVAILABLE }

internal fun interface ReleaseAvailabilityVerifier {
    suspend fun verify(release: AvailableUpdate): ReleaseAvailability
}

internal class GitHubReleaseSource(
    private val openConnection: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection }
) {
    suspend fun check(installedVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        val installed = StableVersion.parse(installedVersion) ?: return@withContext UpdateCheckResult.NoValidRelease
        try {
            request("$API_ROOT/releases/latest") { connection ->
                when (connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> connection.readRelease(installed)
                    HttpURLConnection.HTTP_NOT_FOUND -> UpdateCheckResult.NoValidRelease
                    else -> UpdateCheckResult.Unavailable
                }
            }
        } catch (_: IOException) {
            UpdateCheckResult.Unavailable
        } catch (_: JSONException) {
            UpdateCheckResult.NoValidRelease
        }
    }

    suspend fun availability(offer: AvailableUpdate): ReleaseAvailability = withContext(Dispatchers.IO) {
        try {
            GitHubAssetPolicy.validate(offer)
            val endpoint = URI("https", "api.github.com", "/repos/$REPOSITORY/releases/tags/${offer.tag}", null)
            when (val found = request(endpoint.toASCIIString()) { connection ->
                when (connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> connection.readObject()?.let { metadataAvailability(offer, it) }
                        ?: ReleaseAvailability.UNAVAILABLE
                    HttpURLConnection.HTTP_NOT_FOUND -> null
                    else -> ReleaseAvailability.UNAVAILABLE
                }
            }) {
                null -> {
                    // A lone 404 does not establish that the public release API is healthy.
                    val otherPublicRelease = request("$API_ROOT/releases/latest") { connection ->
                        if (connection.responseCode == HttpURLConnection.HTTP_OK) connection.readObject() else null
                    }
                    val visibleTag = otherPublicRelease?.opt("tag_name") as? String
                    if (otherPublicRelease != null && visibleTag != null && visibleTag != offer.tag && StableVersion.parse(visibleTag) != null &&
                        otherPublicRelease.opt("draft") == false && otherPublicRelease.opt("prerelease") == false &&
                        otherPublicRelease.publishedDate() != null
                    ) ReleaseAvailability.WITHDRAWN else ReleaseAvailability.UNAVAILABLE
                }
                else -> found
            }
        } catch (_: IOException) {
            ReleaseAvailability.UNAVAILABLE
        } catch (_: JSONException) {
            ReleaseAvailability.UNAVAILABLE
        }
    }

    private fun metadataAvailability(offer: AvailableUpdate, release: JSONObject): ReleaseAvailability {
        if (release.opt("tag_name") != offer.tag) return ReleaseAvailability.UNAVAILABLE
        if (release.opt("draft") == true || release.opt("prerelease") == true) return ReleaseAvailability.WITHDRAWN
        if (release.opt("draft") != false || release.opt("prerelease") != false || release.publishedDate() == null) {
            return ReleaseAvailability.UNAVAILABLE
        }
        val assets = release.optJSONArray("assets") ?: return ReleaseAvailability.UNAVAILABLE
        // A complete published response can show that the previously selected asset was removed.
        val urls = (0 until assets.length()).map { assets.optJSONObject(it)?.opt("browser_download_url") as? String }
        if (urls.all { !it.isNullOrBlank() } && offer.apkUrl !in urls) return ReleaseAvailability.ARTIFACT_CHANGED
        val apk = release.apkAsset(offer.tag, offer.version) ?: return ReleaseAvailability.UNAVAILABLE
        val digest = apk.digest ?: return ReleaseAvailability.UNAVAILABLE
        return if (apk.url == offer.apkUrl && apk.size == offer.apkSize && digest == offer.apkSha256) {
            ReleaseAvailability.AVAILABLE
        } else ReleaseAvailability.ARTIFACT_CHANGED
    }

    private fun <T> request(address: String, read: (HttpURLConnection) -> T): T {
        val connection = openConnection(URI.create(address).toURL())
        try {
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "Forge-Android")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.setRequestProperty("Cache-Control", "no-cache")
            return read(connection)
        } finally {
            connection.disconnect()
        }
    }

    private fun HttpURLConnection.readObject(): JSONObject? {
        if (contentLengthLong > MAX_RESPONSE_BYTES) return null
        val deadline = System.nanoTime() + 10_000_000_000L
        val body = inputStream.use { input ->
            val buffer = ByteArray(8192)
            val output = ByteArrayOutputStream()
            while (true) {
                val count = input.read(buffer)
                if (System.nanoTime() - deadline >= 0) throw IOException("Release metadata timed out.")
                if (count == -1) break
                if (output.size() + count > MAX_RESPONSE_BYTES) return null
                output.write(buffer, 0, count)
            }
            output.toString(Charsets.UTF_8.name())
        }
        val json = JSONTokener(body)
        val value = json.nextValue() as? JSONObject ?: return null
        return value.takeIf { json.nextClean() == '\u0000' }
    }

    private fun HttpURLConnection.readRelease(installed: StableVersion): UpdateCheckResult {
        val release = readObject() ?: return UpdateCheckResult.NoValidRelease
        if (release.opt("draft") != false || release.opt("prerelease") != false) {
            return UpdateCheckResult.NoValidRelease
        }
        val tag = release.opt("tag_name") as? String ?: return UpdateCheckResult.NoValidRelease
        val version = StableVersion.parse(tag) ?: return UpdateCheckResult.NoValidRelease
        val published = release.publishedDate() ?: return UpdateCheckResult.NoValidRelease
        val apk = release.apkAsset(tag, version.toString()) ?: return UpdateCheckResult.NoValidRelease
        if (version <= installed) return UpdateCheckResult.UpToDate
        return UpdateCheckResult.Available(AvailableUpdate(
            version = version.toString(),
            tag = tag,
            title = (release.opt("name") as? String).orEmpty().trim().take(160),
            changelog = (release.opt("body") as? String).orEmpty().trim(),
            publishedOn = published,
            apkUrl = apk.url,
            apkSize = apk.size,
            apkSha256 = apk.digest
        ))
    }

    private fun JSONObject.publishedDate(): LocalDate? =
        (opt("published_at") as? String)?.let {
            try { OffsetDateTime.parse(it).toLocalDate() }
            catch (_: DateTimeParseException) { null }
        }

    private data class ApkAsset(val name: String, val url: String, val size: Long, val digest: String?)

    private fun JSONObject.apkAsset(tag: String, version: String): ApkAsset? {
        val assets = optJSONArray("assets") ?: return null
        val candidates = (0 until assets.length()).mapNotNull { index ->
            val asset = assets.optJSONObject(index) ?: return@mapNotNull null
            val name = asset.opt("name") as? String ?: return@mapNotNull null
            val url = asset.opt("browser_download_url") as? String ?: return@mapNotNull null
            val size = (asset.opt("size") as? Number)?.toString()?.toLongOrNull() ?: return@mapNotNull null
            if (asset.opt("state") != "uploaded" || size <= 0 ||
                !APK_NAME.matches(name) || !isOfficialAsset(url, tag, name)) return@mapNotNull null
            ApkAsset(name, url, size,
                GitHubAssetPolicy.parseDigest(asset.opt("digest") as? String))
        }.distinct()
        return candidates.singleOrNull { it.name == "Forge-$version.apk" } ?: candidates.singleOrNull()
    }

    private fun isOfficialAsset(url: String, tag: String, name: String): Boolean {
        return GitHubAssetPolicy.isOfficialAsset(url, tag, name)
    }

    companion object {
        private const val REPOSITORY = "ritikverma098/Forge-Fitness-Tracker"
        const val REPOSITORY_URL = "https://github.com/$REPOSITORY"
        const val SIGNING_GUIDE_URL = "$REPOSITORY_URL/blob/main/docs/signing.md"
        const val LATEST_RELEASE_URL = "$REPOSITORY_URL/releases/latest"
        private const val API_ROOT = "https://api.github.com/repos/$REPOSITORY"
        private const val MAX_RESPONSE_BYTES = 512 * 1024
        private val APK_NAME = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,195}\\.apk", RegexOption.IGNORE_CASE)
    }
}

internal data class StableVersion(
    val major: BigInteger,
    val minor: BigInteger,
    val patch: BigInteger
) : Comparable<StableVersion> {
    override fun compareTo(other: StableVersion): Int =
        compareValuesBy(this, other, StableVersion::major, StableVersion::minor, StableVersion::patch)

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val pattern = Regex(
            "[vV]?(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)(?:\\+[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*)?"
        )

        fun parse(value: String): StableVersion? {
            if (value.length > 128) return null
            val (major, minor, patch) = pattern.matchEntire(value)?.destructured ?: return null
            return StableVersion(major.toBigInteger(), minor.toBigInteger(), patch.toBigInteger())
        }
    }
}
