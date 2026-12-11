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

package com.github.zly2006.zhihu.readonly

import com.github.zly2006.zhihu.data.installZhihuCommonClientConfig
import com.github.zly2006.zhihu.data.installZhihuMobileClientProfile
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRedirect
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReadOnlyPolicyTest {
    @Test
    fun allowsReadAndSyncEndpoints() {
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Get, "https://www.zhihu.com/api/v4/me"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Head, "https://www.zhihu.com/api/v4/me"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Options, "https://www.zhihu.com/api/v4/me"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/udid"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v3/account/api/login/qrcode"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/api/account/prod/init/udid_guest"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Put, "https://api.zhihu.com/captcha"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/captcha"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/api/account/prod/auth/digits"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/api/account/prod/sign_in"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/account/switch"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/video/play_info?r=12345"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/lastread/touch"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/ai_ingress/stream/completion"))
        assertTrue(
            ReadOnlyPolicy.isRequestAllowed(
                HttpMethod.Post,
                "https://api.zhihu.com/notifications/v3/timeline/entry/system/actions/readall",
            ),
        )
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/moments/recent/read?brief=abc"))
    }

    @Test
    fun allowsFollowCollectionAndBlockEndpoints() {
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/members/demo/followers"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/members/demo/followers"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/topics/19550517/followers"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/questions/123456/followers"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/columns/c_12345/followers"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/columns/c_12345/followers"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/collections"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/collections/987654"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Put, "https://api.zhihu.com/collections/contents/answer/123456"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Put, "https://api.zhihu.com/collections/contents/article/654321"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/members/demo/actions/block"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/members/demo/actions/block"))
    }

    @Test
    fun blocksPublicInteractionCreationAndTelemetryEndpoints() {
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/answers/123/voters"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/articles/123/voters"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/pins/123/voters/up"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/pins/123/voters/up"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/polls/123"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/reaction/answers/123/segment_reaction"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/reaction/answers/123/segment_reaction"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/comment_v5/answers/123/comments"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/comments/123/like"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/comments/123/like"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/comment_v5/comment/123"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/questions/123/draft"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/content/publish"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/content/drafts"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/content/publish/topics/recommend"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/images"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Put, "https://zhihu-pics-upload.zhimg.com/v2-abc"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/messages"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/messages/actions/cancel"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/messages/batch_delete"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://api.zhihu.com/messages/123"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/questions"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/emoji/collect"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/emoji/upload"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Put, "https://api.zhihu.com/notifications/v3/object/123/top"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/notifications/v3/message/mute/123"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://api.zhihu.com/notifications/v3/object/123"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/account/sub/register"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/read_history/add"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/read_history/batch_del"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/read_history/set_switch"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://redenmc.com/api/zhihu/usage?client_hash=abc&usage=1"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://example.com/v1/read-events:batch"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://example.com/v1/crash-reports"))
    }

    @Test
    fun webViewWritePageWhitelistOnlyAllowsAuthAndRiskPages() {
        assertTrue(ReadOnlyPolicy.isAllowedWebViewWritePage("https://www.zhihu.com/signin?next=%2F"))
        assertTrue(ReadOnlyPolicy.isAllowedWebViewWritePage("https://www.zhihu.com/account/scan/login/abc"))
        assertTrue(ReadOnlyPolicy.isAllowedWebViewWritePage("https://zhihu.com/account/risk_control?ticket=1"))
        assertFalse(ReadOnlyPolicy.isAllowedWebViewWritePage("https://www.zhihu.com/question/123456"))
        assertFalse(ReadOnlyPolicy.isAllowedWebViewWritePage("https://www.zhihu.com/report?id=1"))
        assertFalse(ReadOnlyPolicy.isAllowedWebViewWritePage("http://www.zhihu.com/signin"))
        assertFalse(ReadOnlyPolicy.isAllowedWebViewWritePage("https://evil.zhihu.com/signin"))
        assertFalse(ReadOnlyPolicy.isAllowedWebViewWritePage(null))
    }

    @Test
    fun handlesBoundaryUrlsAndRejectsMalformedOrUnsafeRequests() {
        // 带 query、尾部斜杠、大小写 Host 正常放行
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/members/demo/followers?from=profile&x=1"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Put, "https://api.zhihu.com/collections/contents/answer/123456/?source=app"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/udid/"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/collections/"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Put, "https://api.zhihu.com/captcha/"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "HTTPS://WWW.ZHIHU.COM/udid"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://API.Zhihu.Com/account/switch"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://WWW.ZHIHU.COM/api/v4/members/demo/followers/"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Get, "http://www.zhihu.com/api/v4/me"))

        // 拒绝非法 URL（含空串、空白、缺协议、非法协议、缺 Host）
        listOf(
            "",
            "   ",
            "not-a-url",
            "https://www.zhihu.com/api/v4/me with space",
            "file:///etc/passwd",
            "javascript:alert(1)",
            "https:///api/v4/me",
            "://www.zhihu.com/udid",
        ).forEach { invalidUrl ->
            assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Get, invalidUrl), "GET 应拒绝非法 URL: $invalidUrl")
            assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, invalidUrl), "POST 应拒绝非法 URL: $invalidUrl")
        }

        // 拒绝明文 HTTP 与非默认端口的写请求
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "http://www.zhihu.com/udid"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "http://api.zhihu.com/account/switch"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "http://www.zhihu.com/api/v4/collections"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com:8443/udid"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com:8443/account/switch"))

        // 拒绝路径穿越、编码斜杠与非白名单路径/方法/Host
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/members/../answers/123/voters"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/members/a%2Fb/followers"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/collections/%2e%2e"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/collections/123/items"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Put, "https://www.zhihu.com/api/v4/collections"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/collections"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/collections/contents/answer/123"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Put, "https://api.zhihu.com/collections/contents/pin/123"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Patch, "https://www.zhihu.com/api/v4/members/demo/followers"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://zhuanlan.zhihu.com/api/v4/collections"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com.evil.com/udid"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://evil.zhihu.com/udid"))
    }

    @Test
    fun ktorGuardPluginInterceptsDisallowedWritesAndAllowsWhitelistedRequests() = runTest {
        val reachedRequests = mutableListOf<Pair<HttpMethod, String>>()
        val engine = MockEngine { request ->
            reachedRequests += request.method to request.url.toString()
            respond(content = """{"ok":true}""", status = HttpStatusCode.OK)
        }

        val webClient = HttpClient(engine) {
            installZhihuCommonClientConfig(mutableMapOf(), "ZhihuReadOnlyTest/1.0")
        }
        val mobileClient = webClient.config {
            installZhihuMobileClientProfile()
        }
        val standaloneGuardedClient = HttpClient(engine) {
            installReadOnlyGuard()
        }

        try {
            // 白名单与安全请求应真正到达底层 MockEngine
            assertEquals(HttpStatusCode.OK, webClient.get("https://www.zhihu.com/api/v4/me").status)
            assertEquals(HttpStatusCode.OK, webClient.post("https://www.zhihu.com/lastread/touch").status)
            assertEquals(HttpStatusCode.OK, webClient.put("https://api.zhihu.com/collections/contents/answer/12345").status)
            assertEquals(HttpStatusCode.OK, webClient.delete("https://www.zhihu.com/api/v4/topics/19550517/followers").status)
            assertEquals(
                HttpStatusCode.OK,
                mobileClient.post("https://api.zhihu.com/notifications/v3/timeline/entry/comment/actions/readall").status,
            )
            assertEquals(5, reachedRequests.size)

            // 非白名单写请求必须在发往引擎前被 ReadOnlyGuardPlugin 拦截并抛出 ReadOnlyBlockedException
            val blockedVote = assertFailsWith<ReadOnlyBlockedException> {
                webClient.post("https://www.zhihu.com/api/v4/answers/123/voters")
            }
            assertEquals("POST", blockedVote.method)
            assertTrue(blockedVote.url.contains("/api/v4/answers/123/voters"))

            assertFailsWith<ReadOnlyBlockedException> {
                webClient.post("https://www.zhihu.com/api/v4/comment_v5/answers/123/comments")
            }
            assertFailsWith<ReadOnlyBlockedException> {
                webClient.delete("https://www.zhihu.com/api/v4/comment_v5/comment/123")
            }
            assertFailsWith<ReadOnlyBlockedException> {
                webClient.post("https://redenmc.com/api/zhihu/usage?client_hash=abc&usage=start")
            }

            // 派生的 mobileClient 同样继承 ReadOnlyGuardPlugin 拦截能力
            assertFailsWith<ReadOnlyBlockedException> {
                mobileClient.post("https://api.zhihu.com/messages")
            }
            assertFailsWith<ReadOnlyBlockedException> {
                mobileClient.post("https://api.zhihu.com/account/sub/register")
            }

            // 独立客户端挂载 installReadOnlyGuard() 同样拦截 AIGC 与崩溃上报
            assertFailsWith<ReadOnlyBlockedException> {
                standaloneGuardedClient.post("https://aigc-vote.ai.fintechedu.cn/v1/read-events:batch")
            }
            assertFailsWith<ReadOnlyBlockedException> {
                standaloneGuardedClient.post("https://aigc-vote.ai.fintechedu.cn/v1/crash-reports")
            }

            // 所有被拦截请求均未真正触达底层 MockEngine
            assertEquals(5, reachedRequests.size)
        } finally {
            standaloneGuardedClient.close()
            mobileClient.close()
            webClient.close()
        }
    }

    @Test
    fun ktorGuardPluginBlocksRedirectToDisallowedWriteEndpoint() = runTest {
        val reachedUrls = mutableListOf<String>()
        val engine = MockEngine { request ->
            val currentUrl = request.url.toString()
            reachedUrls += currentUrl
            if (currentUrl == "https://www.zhihu.com/udid") {
                respond(
                    content = "",
                    status = HttpStatusCode.TemporaryRedirect,
                    headers = headersOf(HttpHeaders.Location, "https://www.zhihu.com/api/v4/answers/123/voters"),
                )
            } else {
                respond(content = """{"ok":true}""", status = HttpStatusCode.OK)
            }
        }

        val client = HttpClient(engine) {
            install(HttpRedirect) {
                checkHttpMethod = false
            }
            installZhihuCommonClientConfig(mutableMapOf(), "ZhihuReadOnlyTest/1.0")
        }

        try {
            val blocked = assertFailsWith<ReadOnlyBlockedException> {
                client.post("https://www.zhihu.com/udid")
            }
            assertEquals("POST", blocked.method)
            assertTrue(blocked.url.contains("/api/v4/answers/123/voters"))
            assertEquals(listOf("https://www.zhihu.com/udid"), reachedUrls)
        } finally {
            client.close()
        }
    }

    @Test
    fun webDavOptOutBypassesReadOnlyGuardWithoutAffectingDefaultClients() = runTest {
        val reached = mutableListOf<String>()
        val engine = MockEngine { request ->
            reached += "${request.method.value} ${request.url}"
            respond(content = "", status = HttpStatusCode.OK)
        }
        val webDavClient = HttpClient(engine) {
            installZhihuCommonClientConfig(
                mutableMapOf(),
                "ZhihuReadOnlyTest/1.0",
                enableCookies = false,
                enableReadOnlyGuard = false,
            )
        }
        try {
            assertEquals(HttpStatusCode.OK, webDavClient.put("https://dav.example.com/zhihupp/backup.json").status)
            assertEquals(listOf("PUT https://dav.example.com/zhihupp/backup.json"), reached)
        } finally {
            webDavClient.close()
        }
    }
}
