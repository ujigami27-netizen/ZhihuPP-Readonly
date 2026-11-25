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

import io.ktor.http.HttpMethod
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReadOnlyPolicyTest {
    @Test
    fun allowsReadAndSyncEndpoints() {
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Get, "https://www.zhihu.com/api/v4/me"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Head, "https://www.zhihu.com/api/v4/me"))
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
    }

    @Test
    fun allowsFollowCollectionAndBlockEndpoints() {
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/members/demo/followers"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/members/demo/followers"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/topics/19550517/followers"))
        assertTrue(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/questions/123456/followers"))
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
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/comment_v5/answers/123/comments"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/comment_v5/comments/123/actions/like"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Delete, "https://www.zhihu.com/api/v4/comment_v5/comments/123"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/questions/123/draft"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://www.zhihu.com/api/v4/content/publish"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/content/drafts"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/images"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Put, "https://zhihu-pics-upload.zhimg.com/v2-abc"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/messages"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://api.zhihu.com/account/sub/register"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://redenmc.com/api/zhihu/usage?client_hash=abc&usage=1"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://example.com/v1/read-events:batch"))
        assertFalse(ReadOnlyPolicy.isRequestAllowed(HttpMethod.Post, "https://example.com/v1/crash-reports"))
    }
}
