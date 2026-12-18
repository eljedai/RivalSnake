package com.eljedai.rivalsnake.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {
    @Test
    fun versionNormalizationAndComparison() {
        assertEquals("1.2", normalizedVersion("v1.2.0"))
        assertEquals("1.2.3", normalizedVersion("1.2.3-debug"))
        assertEquals("2.0.1", normalizedVersion("V2.0.1+45"))
        assertNull(normalizedVersion("latest"))
        assertTrue(isNewerVersion("1.1.1", "1.1.0"))
        assertTrue(isNewerVersion("1.2", "1.1.9"))
        assertTrue(isNewerVersion("v2.0", "1.99.99"))
        assertFalse(isNewerVersion("1.1.0", "1.1.0"))
        assertFalse(isNewerVersion("1.0.9", "1.1.0"))
        assertEquals(0, compareVersions("1.1", "1.1.0"))
        assertTrue(compareVersions("1.4.0", "1.1.0") > 0)
        assertEquals(-1, compareVersions("1.0.9", "1.1.0"))
    }

    private fun releaseJson(
        tag: String = "v1.2.0",
        prerelease: Boolean = false,
        draft: Boolean = false,
        htmlUrl: String = "https://github.com/eljedai/RivalSnake/releases/tag/v1.2.0",
        assets: String = """[{"name":"RivalSnake-1.2.0.apk","browser_download_url":"https://github.com/eljedai/RivalSnake/releases/download/v1.2.0/RivalSnake-1.2.0.apk","size":15200000}]""",
    ): String = """
        {
          "tag_name": "$tag",
          "draft": $draft,
          "prerelease": $prerelease,
          "html_url": "$htmlUrl",
          "body": "Mejoras",
          "assets": $assets
        }
    """.trimIndent()

    @Test
    fun parsesNewerReleaseWithApkAsset() {
        val release = parseLatestRelease(releaseJson(), "1.1.1")
        assertNotNull(release)
        release!!
        assertEquals("1.2", release.version)
        assertEquals("v1.2.0", release.tag)
        assertEquals("RivalSnake-1.2.0.apk", release.apkName)
        assertEquals("https://github.com/eljedai/RivalSnake/releases/tag/v1.2.0", release.releasePageUrl)
    }

    @Test
    fun ignoresSameOrOlderVersion() {
        assertNull(parseLatestRelease(releaseJson(tag = "v1.1.1"), "1.1.1"))
        assertNull(parseLatestRelease(releaseJson(tag = "v1.1.0"), "1.1.1"))
        assertNull(parseLatestRelease(releaseJson(tag = "v1.1.1-debug"), "1.1.1-debug"))
    }

    @Test
    fun ignoresDraftAndPrerelease() {
        assertNull(parseLatestRelease(releaseJson(tag = "v1.2.0", draft = true), "1.1.1"))
        assertNull(parseLatestRelease(releaseJson(tag = "v1.2.0", prerelease = true), "1.1.1"))
    }

    @Test
    fun picksFirstApkAssetAndIgnoresOtherFiles() {
        val json = releaseJson(
            assets = """[
                {"name":"checksums.txt","browser_download_url":"https://github.com/eljedai/RivalSnake/releases/download/v1.2.0/checksums.txt","size":80},
                {"name":"RivalSnake-1.2.0.apk","browser_download_url":"https://github.com/eljedai/RivalSnake/releases/download/v1.2.0/RivalSnake-1.2.0.apk","size":123456},
                {"name":"other.apk","browser_download_url":"https://github.com/eljedai/RivalSnake/releases/download/v1.2.0/other.apk","size":10}
            ]"""
        )
        val release = parseLatestRelease(json, "1.1.1")
        assertNotNull(release)
        assertEquals("RivalSnake-1.2.0.apk", release!!.apkName)
    }

    @Test
    fun fallsBackToRepositoryReleasePageWhenHtmlUrlIsInvalid() {
        val release = parseLatestRelease(releaseJson(htmlUrl = "javascript:alert(1)"), "1.1.1")
        assertNotNull(release)
        assertEquals("https://github.com/eljedai/RivalSnake/releases/latest", release!!.releasePageUrl)
    }

    @Test
    fun returnsNullWithoutApkOrWithInvalidJson() {
        assertNull(parseLatestRelease(releaseJson(assets = "[]"), "1.1.1"))
        assertNull(parseLatestRelease("not json", "1.1.1"))
        assertNull(parseLatestRelease("""{"tag_name":"v2.0.0"}""", "1.1.1"))
    }
}
