package com.example.splashcontrollv001.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateVersionTest {

    @Test
    fun versionComparisonHandlesMajorMinorPatchAndLeadingV() {
        assertTrue(isNewerVersion("v1.1", "1.0"))
        assertTrue(isNewerVersion("1.10", "1.2"))
        assertTrue(isNewerVersion("1.0.1", "1.0"))
        assertTrue(isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(isNewerVersion("1.0", "1.0"))
        assertFalse(isNewerVersion("v1.0.0", "1.0"))
        assertFalse(isNewerVersion("0.9.9", "1.0"))
    }

    @Test
    fun versionComparisonHandlesPreReleaseAndBuildMetadata() {
        assertTrue(isNewerVersion("v1.2.0-rc1", "1.1.9"))
        assertFalse(isNewerVersion("1.0.0+2", "1.0.0"))
    }

    @Test
    fun githubRepoValidationAcceptsOnlyOwnerSlashRepo() {
        assertTrue(isValidGithubRepo("vicente/SplashControll"))
        assertTrue(isValidGithubRepo("org-name/app.android_v2"))
        assertFalse(isValidGithubRepo(""))
        assertFalse(isValidGithubRepo("just-one-part"))
        assertFalse(isValidGithubRepo("https://github.com/vicente/SplashControll"))
        assertFalse(isValidGithubRepo("owner/repo/extra"))
    }

    @Test
    fun apkUrlValidationOnlyAllowsGithubHttpsHosts() {
        assertTrue(isAllowedApkDownloadUrl("https://github.com/user/repo/releases/download/v1.1/app-release.apk"))
        assertTrue(isAllowedApkDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset-123/app.apk"))
        assertFalse(isAllowedApkDownloadUrl("http://github.com/user/repo/releases/download/v1.1/app-release.apk"))
        assertFalse(isAllowedApkDownloadUrl("https://evil.example.com/app-release.apk"))
    }

    @Test
    fun selectBestApkAssetPrefersReleaseApk() {
        val assets = listOf(
            GithubReleaseAsset("notes.txt", "https://github.com/u/r/releases/download/v1.1/notes.txt", 100),
            GithubReleaseAsset("app-debug.apk", "https://github.com/u/r/releases/download/v1.1/app-debug.apk", 12_000_000),
            GithubReleaseAsset("SplashControll-release.apk", "https://github.com/u/r/releases/download/v1.1/SplashControll-release.apk", 10_000_000)
        )
        val chosen = selectBestApkAsset(assets)
        assertEquals("SplashControll-release.apk", chosen?.name)
    }

    @Test
    fun selectBestApkAssetReturnsNullWhenNoValidApkExists() {
        val assets = listOf(
            GithubReleaseAsset("source.zip", "https://github.com/u/r/releases/download/v1.1/source.zip", 500),
            GithubReleaseAsset("bad.apk", "https://untrusted.example.com/bad.apk", 500)
        )
        assertNull(selectBestApkAsset(assets))
    }

    @Test
    fun formatApkSizeFormatsMegabytesAndKilobytes() {
        assertEquals("", formatApkSize(0))
        assertEquals("512 KB", formatApkSize(512 * 1024L))
        assertEquals("14.5 MB", formatApkSize((14.5 * 1024 * 1024).toLong()))
    }
}
