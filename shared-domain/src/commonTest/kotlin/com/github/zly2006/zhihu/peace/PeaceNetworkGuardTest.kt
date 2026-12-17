/*
 * ZhihuPeace - Independent read-only Zhihu client fork based on Zhihu++.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me> and ZhihuPeace contributors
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

package com.github.zly2006.zhihu.peace

import com.github.zly2006.zhihu.util.DisplayFailure
import io.ktor.http.HttpMethod
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PeaceNetworkGuardTest {
    @AfterTest
    fun tearDown() {
        PeaceReadOnlyPolicy.relock()
    }

    @Test
    fun allowsReadAndPersonalConsumptionEndpointsWhenLocked() {
        PeaceReadOnlyPolicy.relock()
        assertTrue(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://api.zhihu.com/answers/123", HttpMethod.Get))
        assertTrue(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/api/v4/collections", HttpMethod.Post))
        assertTrue(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/api/v4/collections/123/contents", HttpMethod.Post))
        assertTrue(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/api/v4/members/foo/followers", HttpMethod.Post))
        assertTrue(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://api.zhihu.com/moments/recent/read", HttpMethod.Post))
        assertTrue(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://api.zhihu.com/lastread/touch", HttpMethod.Post))
        assertTrue(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/notifications/v3/timeline/read", HttpMethod.Put))
        assertTrue(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://zhida.zhihu.com/api/summary", HttpMethod.Post))
    }

    @Test
    fun blocksSocialCreationVotingCommentingAndMessagesWhenLocked() {
        PeaceReadOnlyPolicy.relock()
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://api.zhihu.com/answers/123/voters", HttpMethod.Post))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/api/v4/answers/123/comments", HttpMethod.Post))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://api.zhihu.com/comment_v5/comment/123/like", HttpMethod.Post))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/api/v4/questions/123/answers", HttpMethod.Post))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://api.zhihu.com/pins", HttpMethod.Post))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://api.zhihu.com/messages", HttpMethod.Post))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://api.zhihu.com/polls/123/vote", HttpMethod.Post))
        assertFailsWith<DisplayFailure> {
            PeaceNetworkGuard.checkRequestAllowed("https://api.zhihu.com/answers/123/voters", HttpMethod.Post)
        }
    }

    @Test
    fun permanentlyBlocksUpstreamTelemetryDomainEvenWhenUnlocked() {
        PeaceReadOnlyPolicy.unlockTemporarily()
        assertFailsWith<DisplayFailure> {
            PeaceNetworkGuard.checkRequestAllowed("https://redenmc.com/api/zhihu/telemetry", HttpMethod.Post)
        }
        assertFailsWith<DisplayFailure> {
            PeaceNetworkGuard.checkRequestAllowed("https://api.redenmc.com/api/zhihu/notifications", HttpMethod.Get)
        }
    }

    @Test
    fun allowsStopLossOwnCommentDeleteAndBlocksProfileAndAigcWrites() {
        PeaceReadOnlyPolicy.relock()
        // 止损原则：允许删除本人历史评论，但仍禁止发新评论、修改个人公开资料或向第三方 AIGC 服务上报
        assertTrue(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/api/v4/comment_v5/comment/987654", HttpMethod.Delete))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/api/v4/comment_v5/comment/987654", HttpMethod.Post))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/api/v4/me", HttpMethod.Put))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://aigc-vote.ai.fintechedu.cn/v1/read-events:batch", HttpMethod.Post))
        // 收藏夹和通知子路径下的社交写操作也必须拦截
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/api/v4/collections/123/comments", HttpMethod.Post))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/api/v4/collections/123/voters", HttpMethod.Post))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://www.zhihu.com/api/v4/collections/123/report", HttpMethod.Post))
        assertFalse(PeaceNetworkGuard.isMutationAllowedWhenLocked("https://api.zhihu.com/notifications/v3/reply", HttpMethod.Post))
    }

    @Test
    fun guardsWebViewReportAndWritePagesWhileAllowingReadingAndLogin() {
        PeaceReadOnlyPolicy.relock()
        // 拦截举报、创作、提问、私信与公开资料页（对齐 PiliPeace WebView 只读守卫）
        assertFalse(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://www.zhihu.com/report?id=123&type=answer"))
        assertFalse(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://zhuanlan.zhihu.com/write"))
        assertFalse(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://www.zhihu.com/question/ask"))
        assertFalse(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://www.zhihu.com/creator/manage"))
        assertFalse(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://www.zhihu.com/messages"))
        assertFalse(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://www.zhihu.com/settings/profile"))
        assertFalse(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://redenmc.com/announcements"))

        // 放行正常阅读、登录验证与第三方网页
        assertTrue(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://www.zhihu.com/question/123456"))
        assertTrue(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://zhuanlan.zhihu.com/p/654321"))
        assertTrue(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://www.zhihu.com/signin"))
        assertTrue(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://www.zhihu.com/account/unhuman"))
        assertTrue(PeaceNetworkGuard.checkWebViewNavigationAllowed("https://example.com/article"))
    }
}
