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
import io.ktor.http.Url

/**
 * 网络底层与 WebView 只读兜底守卫（白名单机制，对齐 PiliPeace 只读准则）。
 *
 * - 无论是否临时解锁，永久拦截上游 redenmc.com 遥测/公告域名；
 * - 在只读保护开启时：
 *   - 放行所有 GET / HEAD / OPTIONS 只读请求；
 *   - 对 POST / PUT / PATCH / DELETE 仅放行个人阅读消费所必需的安全接口（登录续期、收藏夹、关注/置顶/拉黑、阅读历史、通知已读与会话管理、AI 总结、本人评论止损删除）；
 *   - 其余一切社交、评论、投票、赞同、发帖、草稿、媒体上传、举报、私信发送、AIGC 投票及未知新写接口全部在发起前直接拦截并写入内存拦截记录；
 *   - 对应用内 WebView 额外拦截知乎举报页、创作/提问/编辑页、私信发送页与公开资料修改页，防止借网页绕过只读保护。
 */
object PeaceNetworkGuard {
    fun checkRequestAllowed(url: String, method: HttpMethod) {
        if (isBlockedUpstreamHost(url)) {
            PeaceReadOnlyPolicy.recordBlocked(
                method = method.value,
                target = sanitizedTarget(url),
                reason = "拦截上游遥测/公告域名",
            )
            throw DisplayFailure("已永久拦截上游遥测/公告请求: ${method.value} $url") {
                PeaceReadOnlyPolicy.BLOCKED_ACTION_MESSAGE
            }
        }
        if (!PeaceReadOnlyPolicy.isLocked) return
        if (isMutationAllowedWhenLocked(url, method)) return
        PeaceReadOnlyPolicy.recordBlocked(
            method = method.value,
            target = sanitizedTarget(url),
            reason = "只读保护拦截写请求",
        )
        throw DisplayFailure("只读保护拦截写请求: ${method.value} $url") {
            PeaceReadOnlyPolicy.BLOCKED_ACTION_MESSAGE
        }
    }

    /**
     * 检查应用内 WebView 主框架跳转是否允许。
     * 参考 PiliPeace WebView 举报/创作路径拦截准则：锁定状态下拦截知乎举报、创作、提问、私信与资料编辑页。
     */
    fun checkWebViewNavigationAllowed(url: String): Boolean {
        if (isBlockedUpstreamHost(url)) {
            PeaceReadOnlyPolicy.recordBlocked(
                method = "WEBVIEW",
                target = sanitizedTarget(url),
                reason = "WebView 拦截上游遥测/公告域名",
            )
            return false
        }
        if (!PeaceReadOnlyPolicy.isLocked) return true
        if (!isWebViewUrlBlockedWhenLocked(url)) return true
        PeaceReadOnlyPolicy.recordBlocked(
            method = "WEBVIEW",
            target = sanitizedTarget(url),
            reason = "只读保护拦截 WebView 举报/创作/社交写页面",
        )
        return false
    }

    internal fun isWebViewUrlBlockedWhenLocked(url: String): Boolean {
        if (isBlockedUpstreamHost(url)) return true
        val parsed = runCatching { Url(url) }.getOrNull() ?: return false
        val host = parsed.host.lowercase()
        val isZhihuHost = host == "zhihu.com" || host.endsWith(".zhihu.com")
        if (!isZhihuHost) return false

        val path = parsed.encodedPath.lowercase()
        return path == "/report" ||
            path.startsWith("/report/") ||
            path.contains("/report") ||
            path == "/write" ||
            path.startsWith("/write/") ||
            path == "/question/ask" ||
            path.startsWith("/question/ask/") ||
            path.startsWith("/p/editor") ||
            path == "/creator" ||
            path.startsWith("/creator/") ||
            path.startsWith("/pin/create") ||
            path == "/messages" ||
            path.startsWith("/messages/") ||
            path == "/inbox" ||
            path.startsWith("/inbox/") ||
            path.startsWith("/settings/profile") ||
            path.startsWith("/settings/account") ||
            (path.startsWith("/questions/") && path.endsWith("/write")) ||
            (path.startsWith("/answer/") && path.endsWith("/edit"))
    }

    private fun sanitizedTarget(url: String): String {
        val parsed = runCatching { Url(url) }.getOrNull() ?: return url.take(80)
        return "${parsed.host}${parsed.encodedPath}".take(100)
    }

    internal fun isBlockedUpstreamHost(url: String): Boolean {
        val host = runCatching { Url(url).host.lowercase() }.getOrNull() ?: return false
        return host == "redenmc.com" || host.endsWith(".redenmc.com")
    }

    internal fun isMutationAllowedWhenLocked(url: String, method: HttpMethod): Boolean {
        if (isBlockedUpstreamHost(url)) return false
        if (method == HttpMethod.Get || method == HttpMethod.Head || method == HttpMethod.Options) {
            return true
        }
        val parsed = runCatching { Url(url) }.getOrNull() ?: return false
        val host = parsed.host.lowercase()
        val path = parsed.encodedPath.lowercase()

        // 1. 账号登录、匿名初始化、身份切换与人机验证
        if (
            path == "/udid" ||
            path.startsWith("/api/account/prod/sign_in") ||
            path.startsWith("/account/switch") ||
            path.startsWith("/api/v3/oauth") ||
            path.startsWith("/signin") ||
            path.startsWith("/captcha") ||
            path.startsWith("/unhuman")
        ) {
            return true
        }

        // 2. 收藏夹增删改（个人收藏消费，含「在电脑打开」私密收藏夹；显式排除评论/投票/举报/分享子路径）
        if (
            path == "/api/v4/collections" ||
            path.startsWith("/collections/contents/") ||
            (
                path.startsWith("/api/v4/collections/") &&
                    !path.contains("/comment") &&
                    !path.contains("/vote") &&
                    !path.contains("/report") &&
                    !path.contains("/share")
            )
        ) {
            return true
        }

        // 3. 关注 / 取消关注 / 关注流置顶 / 拉黑 / 关注流已读
        if (
            path.endsWith("/followers") ||
            path.contains("/special-follow") ||
            path.contains("/special_follow") ||
            path.startsWith("/moments/recent/read") ||
            (path.startsWith("/moments/recent/people/") && path.endsWith("/top")) ||
            path.contains("/blocked_users") ||
            path.endsWith("/block")
        ) {
            return true
        }

        // 4. 阅读历史与上次阅读游标
        if (
            path.startsWith("/lastread/touch") ||
            path.startsWith("/read_history/")
        ) {
            return true
        }

        // 5. 通知标记已读、会话置顶/免打扰/删除（明确排除私信发送 /messages 与评论/回复子路径）
        if (path.startsWith("/notifications/") && !path.contains("/comment") && !path.contains("/reply")) {
            return true
        }

        // 6. 知乎直答 AI 总结
        if (host == "zhida.zhihu.com" || path.contains("/zhida")) {
            return true
        }

        // 7. 止损原则（参考 PiliPeace 只读准则）：允许删除本人历史评论以止损，严禁新增/修改/点赞/举报
        if (method == HttpMethod.Delete && path.startsWith("/api/v4/comment_v5/comment/")) {
            return true
        }

        return false
    }
}
