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

    private val safeMethods = setOf(HttpMethod.Get, HttpMethod.Head, HttpMethod.Options)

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

    fun isRequestAllowed(method: HttpMethod, url: Url): Boolean {
        if (!ENABLED) return true
        if (method in safeMethods) return true

        val host = url.host.lowercase()
        val path = url.encodedPath.trimEnd('/').ifEmpty { "/" }

        if (isAuthRequest(method, host, path)) return true
        if (isReadSyncPostRequest(method, host, path)) return true
        if (ALLOW_FOLLOW && isFollowRequest(method, host, path)) return true
        if (ALLOW_COLLECTION && isCollectionRequest(method, host, path)) return true
        if (ALLOW_BLOCK_USER && isBlockUserRequest(method, host, path)) return true
        if (ALLOW_NOTIFICATION_READ && isNotificationReadAllRequest(method, host, path)) return true

        return false
    }

    fun isRequestAllowed(method: HttpMethod, urlString: String): Boolean {
        val parsed = runCatching { Url(urlString) }.getOrNull() ?: return false
        return isRequestAllowed(method, parsed)
    }

    private fun isAuthRequest(method: HttpMethod, host: String, path: String): Boolean = when (host) {
        "www.zhihu.com" -> method == HttpMethod.Post && (
            path == "/udid" ||
                path == "/api/v3/account/api/login/qrcode"
            )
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
            notificationReadAllRegex.matches(path)
}
