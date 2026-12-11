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

import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.plugins.api.SendingRequest
import io.ktor.client.plugins.api.createClientPlugin

val ReadOnlyGuardPlugin = createClientPlugin("ReadOnlyGuard") {
    // 挂载在 HttpSendPipeline.Before（SendingRequest），覆盖初始请求以及 HttpRedirect 跟随跳转后的每一次实际发出请求。
    on(SendingRequest) { request, _ ->
        val url = request.url.build()
        if (!ReadOnlyPolicy.isRequestAllowed(request.method, url)) {
            throw ReadOnlyBlockedException(request.method.value, url.toString())
        }
    }
}

fun <T : HttpClientEngineConfig> HttpClientConfig<T>.installReadOnlyGuard() {
    if (ReadOnlyPolicy.ENABLED) {
        install(ReadOnlyGuardPlugin)
    }
}
