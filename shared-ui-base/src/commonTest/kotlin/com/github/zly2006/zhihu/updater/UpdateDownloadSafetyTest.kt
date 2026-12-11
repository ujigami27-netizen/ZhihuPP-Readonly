/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.updater

import com.github.zly2006.zhihu.readonly.ReadOnlyPolicy
import com.github.zly2006.zhihu.ui.ReaderDisplayFailure
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.fail

class UpdateDownloadSafetyTest {
    private val repoOwner = if (ReadOnlyPolicy.ENABLED) ReadOnlyPolicy.FORK_OWNER else "zly2006"
    private val repoName = if (ReadOnlyPolicy.ENABLED) ReadOnlyPolicy.FORK_REPO else "zhihu-plus-plus"
    private val liteApkName = if (ReadOnlyPolicy.ENABLED) ReadOnlyPolicy.FORK_LITE_APK_NAME else "zhihu++-lite.apk"

    private val officialAsset = GithubAsset(
        name = liteApkName,
        contentType = "application/vnd.android.package-archive",
        browserDownloadUrl = "https://github.com/$repoOwner/$repoName/releases/download/v2.0.0/$liteApkName",
        size = 8,
        url = "https://api.github.com/repos/$repoOwner/$repoName/releases/assets/12345",
    )

    @Test
    fun assetFromAnotherRepositoryNeverStartsDownloading() = runTest {
        val untrusted = officialAsset.copy(
            browserDownloadUrl = "https://github.com/unrelated-owner/unrelated-repo/releases/download/v2.0.0/$liteApkName",
        )
        assertFailsWith<ReaderDisplayFailure> { GithubRelease(assets = listOf(untrusted)).extractAndroidDownloadInfo(isLiteVariant = true) }

        val client = HttpClient(MockEngine) {
            engine { addHandler { fail("Untrusted asset made an HTTP request") } }
        }
        try {
            assertFailsWith<IllegalArgumentException> {
                downloadReleaseAsset(client, untrusted) { _, _ -> fail("Untrusted asset wrote bytes") }
            }
        } finally {
            client.close()
        }
    }

    @Test
    fun truncatedAssetCannotCompleteDownload() = runTest {
        val partial = "partial"
        val client = HttpClient(MockEngine) {
            engine {
                addHandler { respond(partial, headers = headersOf(HttpHeaders.ContentType, "application/octet-stream")) }
            }
        }
        try {
            var staged = 0
            assertFailsWith<IllegalStateException> {
                downloadReleaseAsset(client, officialAsset) { _, count -> staged += count }
            }
            assertEquals(partial.length, staged)
        } finally {
            client.close()
        }
    }

    @Test
    fun privateForkTokenDownloadsViaApiRedirectWithoutLeakingAuthorizationHeader() = runTest {
        val payload = "12345678"
        val signedCdnUrl = "https://objects.githubusercontent.com/github-production-release-asset/12345?sig=ok"
        var apiCalls = 0
        var cdnCalls = 0
        val client = HttpClient(MockEngine) {
            engine {
                addHandler { request ->
                    when (request.url.toString()) {
                        officialAsset.url -> {
                            apiCalls++
                            assertEquals("Bearer ghp_secret_token", request.headers[HttpHeaders.Authorization])
                            assertEquals("application/octet-stream", request.headers[HttpHeaders.Accept])
                            respond(
                                content = "",
                                status = HttpStatusCode.Found,
                                headers = headersOf(HttpHeaders.Location, signedCdnUrl),
                            )
                        }
                        signedCdnUrl -> {
                            cdnCalls++
                            assertNull(request.headers[HttpHeaders.Authorization], "CDN 重定向请求不得携带 GitHub Token")
                            respond(
                                content = payload,
                                status = HttpStatusCode.OK,
                                headers = headersOf(
                                    HttpHeaders.ContentType to listOf("application/octet-stream"),
                                    HttpHeaders.ContentLength to listOf(payload.length.toString()),
                                ),
                            )
                        }
                        else -> fail("Unexpected request: ${request.url}")
                    }
                }
            }
        }
        try {
            val collected = StringBuilder()
            downloadReleaseAsset(client, officialAsset, githubToken = "ghp_secret_token") { bytes, count ->
                collected.append(bytes.decodeToString(0, count))
            }
            assertEquals(1, apiCalls)
            assertEquals(1, cdnCalls)
            assertEquals(payload, collected.toString())
        } finally {
            client.close()
        }
    }
}
