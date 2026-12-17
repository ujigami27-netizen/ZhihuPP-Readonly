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

package com.github.zly2006.zhihu.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowCircleUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.github.zly2006.zhihu.account.createDirectHttpClient
import com.github.zly2006.zhihu.data.ZhihuJson
import com.github.zly2006.zhihu.i18n.FeedStrings
import com.github.zly2006.zhihu.navigation.Account
import com.github.zly2006.zhihu.navigation.Navigator
import com.github.zly2006.zhihu.navigation.WebPage
import com.github.zly2006.zhihu.notification.HOME_NOTIFICATION_REFRESH_INTERVAL_MILLIS
import com.github.zly2006.zhihu.notification.HomeNotificationAction
import com.github.zly2006.zhihu.notification.OnlineHomeNotificationRepository
import com.github.zly2006.zhihu.platform.SettingsStore
import com.github.zly2006.zhihu.updater.SystemUpdateState
import com.github.zly2006.zhihu.util.AppLog
import com.github.zly2006.zhihu.viewmodel.PaginationEnvironment
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** 前台加载事项（知乎Peace 独立分支不拉取上游作者想法投票横幅，仅保留本仓库更新与已脱敏通知通道）。 */
@Composable
internal fun HomeAnnouncementLoadEffects(
    homeState: HomeScreenState,
    lifecycleOwner: LifecycleOwner,
    scrollToTopTrigger: Int,
    paginationEnvironment: PaginationEnvironment,
    settings: SettingsStore,
    versionName: String?,
    onlineNotificationRepository: OnlineHomeNotificationRepository,
) {
    var onlineNotifications by homeState.onlineNotifications
    LaunchedEffect(lifecycleOwner, onlineNotificationRepository, versionName) {
        if (versionName != null) {
            val httpClient = createDirectHttpClient {
                install(ContentNegotiation) { json(ZhihuJson.json) }
            }
            try {
                lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    while (true) {
                        try {
                            onlineNotifications = onlineNotificationRepository
                                .load(
                                    versionName = versionName,
                                    httpClient = httpClient,
                                ).associateBy { it.uuid }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            AppLog.e("HomeScreen", "Failed to load online notifications", e)
                        }
                        delay(HOME_NOTIFICATION_REFRESH_INTERVAL_MILLIS)
                    }
                }
            } finally {
                httpClient.close()
            }
        }
    }
}

/** 事项（知乎Peace 锁定纯正 MD3，不再展示已废弃的 Miuix 换皮提示与上游作者投票横幅）。 */
internal fun buildHomeTransactions(
    homeState: HomeScreenState,
    showNewUiNotice: Boolean,
    dismissNewUiNotice: () -> Unit,
    updateAnnouncement: SystemUpdateState.UpdateAvailable?,
    onlineNotificationRepository: OnlineHomeNotificationRepository,
    settings: SettingsStore,
    navigator: Navigator,
): List<HomeTransaction> {
    var onlineNotifications by homeState.onlineNotifications
    var dismissedUpdateVersion by homeState.dismissedUpdateVersion
    return buildList {
        updateAnnouncement?.takeIf { dismissedUpdateVersion != it.version }?.let { update ->
            add(
                HomeTransaction(
                    key = "update:${update.version}",
                    title = FeedStrings.updateAvailable(update.version, if (update.isNightly) " (Nightly)" else ""),
                    content = FeedStrings.updateDescription,
                    icon = Icons.Default.ArrowCircleUp,
                    acceptText = FeedStrings.viewUpdate,
                    onAccept = { navigator.onNavigate(Account.SystemAndUpdateSettings()) },
                    dismissText = FeedStrings.later,
                    onDismiss = { dismissedUpdateVersion = update.version },
                ),
            )
        }
        onlineNotifications.values.forEach { notification ->
            val markRead = {
                onlineNotificationRepository.markRead(notification)
                onlineNotifications = onlineNotifications - notification.uuid
            }
            add(
                HomeTransaction(
                    key = homeOnlineNotificationTag(notification.uuid),
                    title = notification.title,
                    content = notification.content,
                    icon = Icons.Default.Notifications,
                    acceptText = notification.accept?.let { accept ->
                        if ((accept.action as? HomeNotificationAction.Navigate)?.destination is WebPage) FeedStrings.openWebPage else accept.text
                    },
                    onAccept = notification.accept?.let { accept ->
                        {
                            val action = accept.action
                            if (action != null) {
                                when (action) {
                                    is HomeNotificationAction.Navigate -> navigator.onNavigate(action.destination)
                                    is HomeNotificationAction.SetBoolean -> settings.putBoolean(action.name, action.value)
                                    is HomeNotificationAction.SetString -> settings.putString(action.name, action.value)
                                    is HomeNotificationAction.SetInt -> settings.putInt(action.name, action.value)
                                }
                                markRead()
                            }
                        }
                    },
                    dismissText = notification.dismiss,
                    onDismiss = markRead,
                ),
            )
        }
    }
}
