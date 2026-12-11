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

import io.ktor.http.DEFAULT_PORT
import io.ktor.http.HttpMethod
import io.ktor.http.URLProtocol
import io.ktor.http.Url

class ReadOnlyBlockedException(
    val method: String,
    val url: String,
) : IllegalStateException("只读模式已拦截写请求: $method $url")

object ReadOnlyPolicy {
    const val ENABLED = true
    const val ALLOW_FOLLOW = true
    const val ALLOW_COLLECTION = true
    const val ALLOW_BLOCK_USER = true
    const val ALLOW_AI_SUMMARY = true
    const val ALLOW_NOTIFICATION_READ = true

    const val FORK_OWNER = "ujigami27-netizen"
    const val FORK_REPO = "ZhihuPP-Readonly"
    const val FORK_REPO_URL = "https://github.com/$FORK_OWNER/$FORK_REPO"
    const val FORK_RELEASES_URL = "$FORK_REPO_URL/releases"
    const val FORK_ISSUES_URL = "$FORK_REPO_URL/issues"
    const val FORK_LICENSE_URL = "$FORK_REPO_URL/blob/master/LICENSE"
    const val FORK_GITHUB_LATEST_RELEASE_URL = "https://api.github.com/repos/$FORK_OWNER/$FORK_REPO/releases/latest"
    const val FORK_GITHUB_NIGHTLY_RELEASE_URL = "https://api.github.com/repos/$FORK_OWNER/$FORK_REPO/releases/tags/nightly"
    const val FORK_LITE_APK_NAME = "ZhihuPP-Lite-ReadOnly-release.apk"

    private val safeMethods = setOf(HttpMethod.Get, HttpMethod.Head, HttpMethod.Options)
    private val allowedSchemes = setOf("http", "https")

    private val followPathRegex =
        Regex("^/api/v4/(members|topics|questions|columns)/[^/]+/followers$")
    private val collectionDeletePathRegex =
        Regex("^/api/v4/collections/[^/]+$")
    private val collectionContentPathRegex =
        Regex("^/collections/contents/(answer|article)/[^/]+$")
    private val blockUserPathRegex =
        Regex("^/api/v4/members/[^/]+/actions/block$")
    private val notificationReadAllRegex =
        Regex("^/notifications/v3/timeline/entry/[^/]+/actions/readall$")
    private val recentMomentsReadPath = "/moments/recent/read"

    fun isAllowedWebViewWritePage(pageUrl: String?): Boolean {
        val parsed = pageUrl?.trim()?.let { runCatching { Url(it) }.getOrNull() } ?: return false
        if (parsed.protocol != URLProtocol.HTTPS) return false
        val host = parsed.host.lowercase()
        val path = parsed.encodedPath
        return (host == "www.zhihu.com" || host == "zhihu.com") &&
            (path.startsWith("/account/scan/login/") || path.startsWith("/signin") || path.startsWith("/account/risk_control"))
    }

    fun isRequestAllowed(method: HttpMethod, url: Url): Boolean {
        if (!ENABLED) return true
        val scheme = url.protocol.name.lowercase()
        val host = url.host.lowercase()
        if (scheme !in allowedSchemes || host.isBlank()) return false
        if (method in safeMethods) return true

        // 所有非安全写请求仅允许通过默认 HTTPS 端口访问知乎白名单接口，并禁止路径穿越或编码斜杠绕过。
        if (url.protocol != URLProtocol.HTTPS) return false
        if (url.specifiedPort != DEFAULT_PORT && url.port != URLProtocol.HTTPS.defaultPort) return false

        val rawPath = url.encodedPath
        if (hasUnsafePathSegment(rawPath)) return false
        val path = rawPath.trimEnd('/').ifEmpty { "/" }

        if (isAuthRequest(method, host, path)) return true
        if (isReadSyncPostRequest(method, host, path)) return true
        if (ALLOW_FOLLOW && isFollowRequest(method, host, path)) return true
        if (ALLOW_COLLECTION && isCollectionRequest(method, host, path)) return true
        if (ALLOW_BLOCK_USER && isBlockUserRequest(method, host, path)) return true
        if (ALLOW_NOTIFICATION_READ && isNotificationReadAllRequest(method, host, path)) return true

        return false
    }

    fun isRequestAllowed(method: HttpMethod, urlString: String): Boolean {
        val trimmed = urlString.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return false
        val scheme = trimmed.substringBefore("://", missingDelimiterValue = "").lowercase()
        if (scheme !in allowedSchemes) return false
        val authorityAndRest = trimmed.substringAfter("://")
        val authority = authorityAndRest.substringBefore('/').substringBefore('?').substringBefore('#')
        if (authority.isEmpty()) return false

        val parsed = runCatching { Url(trimmed) }.getOrNull() ?: return false
        return isRequestAllowed(method, parsed)
    }

    private fun hasUnsafePathSegment(encodedPath: String): Boolean {
        val lowered = encodedPath.lowercase()
        if (lowered.contains("%2f") || lowered.contains("%5c")) return true
        return encodedPath
            .split('/')
            .any { segment ->
                val lowerSeg = segment.lowercase()
                segment == "." || segment == ".." || lowerSeg.contains("%2e")
            }
    }

    private fun isAuthRequest(method: HttpMethod, host: String, path: String): Boolean = when (host) {
        "www.zhihu.com" -> method == HttpMethod.Post && (path == "/udid" || path == "/api/v3/account/api/login/qrcode")
        "api.zhihu.com" -> when (path) {
            "/api/account/prod/init/udid_guest",
            "/api/account/prod/auth/digits",
            "/api/account/prod/sign_in",
            "/account/switch",
            -> method == HttpMethod.Post
            "/captcha" -> method == HttpMethod.Post || method == HttpMethod.Put
            else -> false
        }
        else -> false
    }

    private fun isReadSyncPostRequest(method: HttpMethod, host: String, path: String): Boolean {
        if (method != HttpMethod.Post || host != "www.zhihu.com") return false
        return path == "/api/v4/video/play_info" ||
            path == "/lastread/touch" ||
            (ALLOW_AI_SUMMARY && path == "/ai_ingress/stream/completion")
    }

    private fun isFollowRequest(method: HttpMethod, host: String, path: String): Boolean =
        host == "www.zhihu.com" &&
            (method == HttpMethod.Post || method == HttpMethod.Delete) &&
            followPathRegex.matches(path)

    private fun isCollectionRequest(method: HttpMethod, host: String, path: String): Boolean = when (host) {
        "www.zhihu.com" ->
            (method == HttpMethod.Post && path == "/api/v4/collections") ||
                (method == HttpMethod.Delete && collectionDeletePathRegex.matches(path))
        "api.zhihu.com" ->
            method == HttpMethod.Put && collectionContentPathRegex.matches(path)
        else -> false
    }

    private fun isBlockUserRequest(method: HttpMethod, host: String, path: String): Boolean =
        host == "www.zhihu.com" &&
            (method == HttpMethod.Post || method == HttpMethod.Delete) &&
            blockUserPathRegex.matches(path)

    private fun isNotificationReadAllRequest(method: HttpMethod, host: String, path: String): Boolean =
        host == "api.zhihu.com" &&
            method == HttpMethod.Post &&
            (notificationReadAllRegex.matches(path) || path == recentMomentsReadPath)
}
