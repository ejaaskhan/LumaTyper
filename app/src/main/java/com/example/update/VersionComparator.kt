package com.example.update

import kotlin.math.max

data class GitHubReleaseInfo(
    val tagName: String,
    val normalizedVersion: String,
    val releaseName: String,
    val publishedAt: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val isPrerelease: Boolean
)

/**
 * Pure-Kotlin semantic version comparator & GitHub Releases JSON parser.
 * Zero Android framework dependencies so every edge case is unit-tested directly on JVM.
 */
object VersionComparator {

    const val REPO_OWNER = "ejaaskhan"
    const val REPO_NAME = "LumaTyper"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases"

    private data class ParsedVersion(
        val coreParts: List<Int>,
        val prereleaseParts: List<String>
    )

    /**
     * Strips leading 'v'/'V' and whitespace, returning a clean display version string.
     */
    fun normalizeVersion(raw: String): String {
        val trimmed = raw.trim()
        val withoutPrefix = if (trimmed.startsWith("v", ignoreCase = true)) {
            trimmed.drop(1)
        } else {
            trimmed
        }
        return withoutPrefix.substringBefore('+').trim()
    }

    /**
     * Compares two semantic version strings (e.g. "1.0" vs "1.0.1" vs "v1.10" vs "1.2.0-beta.1").
     * Returns:
     *  - negative if [versionA] < [versionB]
     *  - 0 if equal
     *  - positive if [versionA] > [versionB]
     */
    fun compareVersions(versionA: String, versionB: String): Int {
        val a = parseVersion(versionA)
        val b = parseVersion(versionB)

        val maxCore = max(a.coreParts.size, b.coreParts.size)
        for (i in 0 until maxCore) {
            val partA = a.coreParts.getOrElse(i) { 0 }
            val partB = b.coreParts.getOrElse(i) { 0 }
            if (partA != partB) return partA.compareTo(partB)
        }

        // Core segments equal -> compare pre-release identifiers per SemVer 2.0
        // Stable release (empty prerelease) > any prerelease (e.g. 1.2.0 > 1.2.0-beta.1)
        val aPre = a.prereleaseParts
        val bPre = b.prereleaseParts
        if (aPre.isEmpty() && bPre.isEmpty()) return 0
        if (aPre.isEmpty()) return 1
        if (bPre.isEmpty()) return -1

        val maxPre = max(aPre.size, bPre.size)
        for (i in 0 until maxPre) {
            if (i >= aPre.size) return -1
            if (i >= bPre.size) return 1
            val idA = aPre[i]
            val idB = bPre[i]
            val numA = idA.toIntOrNull()
            val numB = idB.toIntOrNull()
            val cmp = when {
                numA != null && numB != null -> numA.compareTo(numB)
                numA != null -> -1 // numeric identifiers have lower precedence than non-numeric
                numB != null -> 1
                else -> idA.compareTo(idB, ignoreCase = true)
            }
            if (cmp != 0) return cmp
        }
        return 0
    }

    fun isUpdateAvailable(currentVersion: String, latestVersion: String): Boolean {
        return compareVersions(latestVersion, currentVersion) > 0
    }

    /**
     * Validates that a download URL belongs to GitHub's official release hosts for this repository.
     */
    fun isTrustedGithubApkUrl(url: String): Boolean {
        if (!url.startsWith("https://")) return false
        val lower = url.lowercase()
        val expectedRepoPrefix = "https://github.com/${REPO_OWNER.lowercase()}/${REPO_NAME.lowercase()}/releases/download/"
        return lower.startsWith(expectedRepoPrefix) ||
            lower.startsWith("https://objects.githubusercontent.com/") ||
            lower.startsWith("https://release-assets.githubusercontent.com/") ||
            lower.startsWith("https://github-releases.githubusercontent.com/")
    }

    fun formatByteSize(bytes: Long): String {
        if (bytes <= 0L) return "Unknown size"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(java.util.Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(java.util.Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun formatReleaseDate(isoTimestamp: String): String {
        if (isoTimestamp.isBlank()) return ""
        return isoTimestamp.substringBefore('T')
    }

    /**
     * Parses a GitHub `/releases/latest` JSON payload and selects the best official APK asset.
     */
    fun parseLatestReleaseJson(json: String): GitHubReleaseInfo? {
        val root = MinimalJsonParser(json).parseValue() as? Map<*, *> ?: return null
        val tagName = (root["tag_name"] as? String)?.trim().orEmpty()
        if (tagName.isEmpty()) return null

        val releaseName = ((root["name"] as? String)?.trim()).orEmpty().ifEmpty { tagName }
        val publishedAt = (root["published_at"] as? String)?.trim().orEmpty()
        val body = (root["body"] as? String)?.trim().orEmpty()
        val htmlUrl = (root["html_url"] as? String)?.trim().orEmpty().ifEmpty { RELEASES_PAGE_URL }
        val isPrerelease = (root["prerelease"] as? Boolean) ?: false

        val assets = (root["assets"] as? List<*>)?.mapNotNull { it as? Map<*, *> }.orEmpty()
        val apkAssets = assets.filter { asset ->
            val name = (asset["name"] as? String)?.lowercase().orEmpty()
            val url = (asset["browser_download_url"] as? String).orEmpty()
            name.endsWith(".apk") && isTrustedGithubApkUrl(url)
        }

        // Prefer release-signed APK over debug APK when multiple APKs exist
        val chosenAsset = apkAssets.firstOrNull { asset ->
            val name = (asset["name"] as? String)?.lowercase().orEmpty()
            !name.contains("debug") && !name.contains("unsigned")
        } ?: apkAssets.firstOrNull { asset ->
            val name = (asset["name"] as? String)?.lowercase().orEmpty()
            !name.contains("unsigned")
        } ?: apkAssets.firstOrNull() ?: return null

        val assetName = (chosenAsset["name"] as? String).orEmpty()
        val downloadUrl = (chosenAsset["browser_download_url"] as? String).orEmpty()
        val sizeBytes = (chosenAsset["size"] as? Number)?.toLong() ?: 0L

        return GitHubReleaseInfo(
            tagName = tagName,
            normalizedVersion = normalizeVersion(tagName),
            releaseName = releaseName,
            publishedAt = publishedAt,
            releaseNotes = sanitizeReleaseNotes(body),
            htmlUrl = htmlUrl,
            apkAssetName = assetName,
            apkDownloadUrl = downloadUrl,
            apkSizeBytes = sizeBytes,
            isPrerelease = isPrerelease
        )
    }

    private fun sanitizeReleaseNotes(rawBody: String): String {
        if (rawBody.isBlank()) return ""
        return rawBody
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(6)
            .joinToString("\n")
            .take(360)
    }

    private fun parseVersion(raw: String): ParsedVersion {
        val cleaned = normalizeVersion(raw)
        val dashIdx = cleaned.indexOf('-')
        val coreStr = if (dashIdx >= 0) cleaned.substring(0, dashIdx) else cleaned
        val preStr = if (dashIdx >= 0) cleaned.substring(dashIdx + 1) else ""

        // Extract numeric segments cleanly even if a tag has text like "release-1.2.3"
        val coreNumbers = Regex("\\d+")
            .findAll(coreStr)
            .mapNotNull { it.value.toIntOrNull() }
            .toList()
            .ifEmpty { listOf(0) }

        val preParts = if (preStr.isBlank()) {
            emptyList()
        } else {
            preStr.split('.', '-').filter { it.isNotBlank() }
        }
        return ParsedVersion(coreNumbers, preParts)
    }
}

/**
 * Compact, strict, zero-dependency JSON parser for GitHub API responses
 * (works identically on Android runtime and pure JVM unit tests).
 */
private class MinimalJsonParser(private val text: String) {
    private var idx = 0

    fun parseValue(): Any? {
        skipWhitespace()
        if (idx >= text.length) return null
        return when (text[idx]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> parseNull()
            '-', in '0'..'9' -> parseNumber()
            else -> null
        }
    }

    private fun parseObject(): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>()
        idx++ // skip '{'
        skipWhitespace()
        if (idx < text.length && text[idx] == '}') {
            idx++
            return map
        }
        while (idx < text.length) {
            skipWhitespace()
            if (idx >= text.length || text[idx] != '"') break
            val key = parseString()
            skipWhitespace()
            if (idx >= text.length || text[idx] != ':') break
            idx++ // skip ':'
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (idx < text.length && text[idx] == ',') {
                idx++
                continue
            }
            if (idx < text.length && text[idx] == '}') {
                idx++
            }
            break
        }
        return map
    }

    private fun parseArray(): List<Any?> {
        val list = ArrayList<Any?>()
        idx++ // skip '['
        skipWhitespace()
        if (idx < text.length && text[idx] == ']') {
            idx++
            return list
        }
        while (idx < text.length) {
            val value = parseValue()
            list.add(value)
            skipWhitespace()
            if (idx < text.length && text[idx] == ',') {
                idx++
                continue
            }
            if (idx < text.length && text[idx] == ']') {
                idx++
            }
            break
        }
        return list
    }

    private fun parseString(): String {
        idx++ // skip opening '"'
        val sb = StringBuilder()
        while (idx < text.length) {
            val ch = text[idx++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (idx >= text.length) break
                    when (val esc = text[idx++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (idx + 4 <= text.length) {
                                val hex = text.substring(idx, idx + 4)
                                hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                idx += 4
                            }
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun parseBoolean(): Boolean {
        return if (text.startsWith("true", idx)) {
            idx += 4
            true
        } else {
            idx += 5
            false
        }
    }

    private fun parseNull(): Any? {
        if (text.startsWith("null", idx)) idx += 4
        return null
    }

    private fun parseNumber(): Number {
        val start = idx
        if (idx < text.length && text[idx] == '-') idx++
        while (idx < text.length && text[idx] in "0123456789.eE+-") idx++
        val token = text.substring(start, idx)
        return token.toLongOrNull() ?: token.toDoubleOrNull() ?: 0L
    }

    private fun skipWhitespace() {
        while (idx < text.length && text[idx].isWhitespace()) idx++
    }
}
