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

package com.github.zly2006.zhihu.ui.subscreens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.github.zly2006.zhihu.data.AIGC_MARKING_ENABLED_PREFERENCE_KEY
import com.github.zly2006.zhihu.i18n.SettingsStrings
import com.github.zly2006.zhihu.markdown.RenderMarkdownText
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.peace.PeaceBrandConfig
import com.github.zly2006.zhihu.peace.PeaceReadOnlyPolicy
import com.github.zly2006.zhihu.peace.rememberPeaceBlockedRecords
import com.github.zly2006.zhihu.peace.rememberPeaceReadOnlyLocked
import com.github.zly2006.zhihu.peace.rememberPeaceRemainingUnlockSeconds
import com.github.zly2006.zhihu.platform.MACOS_QUIT_ON_WINDOW_CLOSE_PREFERENCE_KEY
import com.github.zly2006.zhihu.platform.isJvm
import com.github.zly2006.zhihu.platform.isLiteVariant
import com.github.zly2006.zhihu.platform.isNative
import com.github.zly2006.zhihu.platform.platformName
import com.github.zly2006.zhihu.runtime.account.rememberZhihuAccountStore
import com.github.zly2006.zhihu.runtime.platform.rememberAppVersionInfo
import com.github.zly2006.zhihu.runtime.platform.rememberSettingsStore
import com.github.zly2006.zhihu.runtime.platform.rememberUserMessageSink
import com.github.zly2006.zhihu.ui.components.AppAlertDialog
import com.github.zly2006.zhihu.ui.components.AppButton
import com.github.zly2006.zhihu.ui.components.AppDimens
import com.github.zly2006.zhihu.ui.components.AppIcon
import com.github.zly2006.zhihu.ui.components.AppIconButton
import com.github.zly2006.zhihu.ui.components.AppLinearProgress
import com.github.zly2006.zhihu.ui.components.AppLinearProgressIndeterminate
import com.github.zly2006.zhihu.ui.components.AppOutlinedButton
import com.github.zly2006.zhihu.ui.components.AppSecureTextField
import com.github.zly2006.zhihu.ui.components.AppSettingsPage
import com.github.zly2006.zhihu.ui.components.AppTextButton
import com.github.zly2006.zhihu.ui.components.SettingItem
import com.github.zly2006.zhihu.ui.components.SettingItemGroup
import com.github.zly2006.zhihu.ui.components.SettingItemSelect
import com.github.zly2006.zhihu.ui.components.SettingItemWithSwitch
import com.github.zly2006.zhihu.ui.platform.rememberWebViewUrlOpener
import com.github.zly2006.zhihu.ui.rememberSetting
import com.github.zly2006.zhihu.updater.AUTO_CHECK_UPDATES_PREFERENCE_KEY
import com.github.zly2006.zhihu.updater.RELEASES_PAGE_URL
import com.github.zly2006.zhihu.updater.SystemUpdateState
import com.github.zly2006.zhihu.updater.UpdateStep
import com.github.zly2006.zhihu.updater.WebAppCacheAction
import com.github.zly2006.zhihu.updater.describeUpdateFailure
import com.github.zly2006.zhihu.updater.isApkUpdateInstallSupported
import com.github.zly2006.zhihu.updater.pendingUpdate
import com.github.zly2006.zhihu.updater.rememberDownloadedSystemUpdateInstaller
import com.github.zly2006.zhihu.updater.rememberSystemUpdateCanceller
import com.github.zly2006.zhihu.updater.rememberSystemUpdateChecker
import com.github.zly2006.zhihu.updater.rememberSystemUpdateDownloader
import com.github.zly2006.zhihu.updater.rememberSystemUpdateState
import com.github.zly2006.zhihu.updater.rememberSystemUpdateVersionSkipper
import com.github.zly2006.zhihu.updater.rememberWebAppCacheAction
import com.github.zly2006.zhihu.updater.setSystemUpdateError
import com.github.zly2006.zhihu.util.ContinuousUsageReminderPolicy
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import zhihu.uicomponents.generated.resources.Res
import zhihu.uicomponents.generated.resources.ic_github_24dp

const val SYSTEM_AND_UPDATE_SETTINGS_BACK_BUTTON_TAG = "system_and_update_settings_back_button"

internal const val CONTINUOUS_USAGE_REMINDER_INTERVAL_MINUTES_KEY = "continuousUsageReminderIntervalMinutes"
const val SYSTEM_SETTINGS_AIGC_MARKING_TAG = "system_settings_aigc_marking"

internal fun autoCheckUpdatesDescription(browserPlatform: Boolean): String =
    if (browserPlatform) SettingsStrings.webAutoCheckUpdatesDescription else SettingsStrings.autoCheckUpdatesDescription

@Composable
fun SystemAndUpdateSettingsScreen(
    setting: String? = null,
) {
    val settings = rememberSettingsStore()
    val userMessages = rememberUserMessageSink()
    val browserPlatform = rememberZhihuAccountStore().isBrowserPlatform
    val openWebUrl = rememberWebViewUrlOpener()
    val updateState by rememberSystemUpdateState().collectAsState()
    val checkForUpdate = rememberSystemUpdateChecker()
    val skipUpdateVersion = rememberSystemUpdateVersionSkipper()
    val downloadUpdate = rememberSystemUpdateDownloader(openWebUrl::invoke)
    val installDownloadedUpdate = rememberDownloadedSystemUpdateInstaller()
    val cancelUpdateDownload = rememberSystemUpdateCanceller()
    val webCacheAction = rememberWebAppCacheAction()
    val coroutineScope = rememberCoroutineScope()
    val githubToken = remember(settings) { TextFieldState(settings.getString("githubToken", "")) }
    var showGithubToken by remember(settings) { mutableStateOf(false) }

    /** 只提交本次编辑；点击或离页早于观察器时补写，不把未编辑的旧凭据写回。 */
    val saveEditedToken = remember(githubToken) {
        var lastWrite = githubToken.text

        fun save() {
            val text = githubToken.text
            if (!text.contentEquals(lastWrite)) {
                settings.putString("githubToken", text.toString())
                lastWrite = text
            }
        }
        ::save
    }
    LaunchedEffect(githubToken) {
        snapshotFlow { githubToken.text }.collect { saveEditedToken() }
    }
    DisposableEffect(githubToken) { onDispose(saveEditedToken) }

    val versionType = when {
        browserPlatform -> SettingsStrings.webEdition
        isJvm -> SettingsStrings.desktopEdition
        isNative -> SettingsStrings.platformEdition(platformName)
        isLiteVariant -> SettingsStrings.liteEdition
        else -> SettingsStrings.fullEdition
    }

    AppSettingsPage(
        title = SettingsStrings.systemUpdates,
        onBack = LocalNavigator.current.onNavigateBack,
        backTag = SYSTEM_AND_UPDATE_SETTINGS_BACK_BUTTON_TAG,
        highlightedKey = setting.orEmpty(),
    ) {
        SystemUpdateStatusCard(
            state = updateState,
            currentVersion = "${rememberAppVersionInfo()} · $versionType",
            installSupported = isApkUpdateInstallSupported,
            onCheck = {
                saveEditedToken()
                coroutineScope.launch { checkForUpdate() }
            },
            onDownload = {
                saveEditedToken()
                coroutineScope.launch { downloadUpdate() }
            },
            onInstall = {
                saveEditedToken()
                coroutineScope.launch { installDownloadedUpdate() }
            },
            onCancel = cancelUpdateDownload,
            onWebCacheAction = { action -> coroutineScope.launch { webCacheAction(action) } },
            onSkip = skipUpdateVersion,
            onOpenCnDownload = { url ->
                try {
                    openWebUrl(url)
                } catch (error: Exception) {
                    setSystemUpdateError(SettingsStrings.openMirrorFailed(describeUpdateFailure(error)), UpdateStep.Download)
                }
            },
            onOpenUrl = { openWebUrl(it) },
        )

        val isReadOnlyLocked = rememberPeaceReadOnlyLocked()
        val remainingUnlockSeconds = rememberPeaceRemainingUnlockSeconds()
        val blockedRecords = rememberPeaceBlockedRecords()
        var showUnlockDialog by remember { mutableStateOf(false) }
        var showBlockedLogDialog by remember { mutableStateOf(false) }

        SettingItemGroup(title = "阅读保护") {
            SettingItem(
                title = { Text("只读保护模式") },
                description = {
                    Text(
                        if (isReadOnlyLocked) {
                            "已开启 · 已拦截发帖、评论、点赞、举报与外部分享；点按可申请临时解锁"
                        } else {
                            val mins = remainingUnlockSeconds / 60L
                            val secs = remainingUnlockSeconds % 60L
                            "已临时解锁 · 剩余 $mins 分 $secs 秒后自动恢复（点按可立即重新锁定）"
                        },
                    )
                },
                icon = {
                    AppIcon(
                        imageVector = if (isReadOnlyLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = null,
                    )
                },
                onClick = {
                    if (isReadOnlyLocked) {
                        showUnlockDialog = true
                    } else {
                        PeaceReadOnlyPolicy.relock()
                        userMessages.showShortMessage("已立即恢复只读保护")
                    }
                },
                settingKey = "peaceReadOnlyProtection",
            )
            SettingItem(
                title = { Text("本次运行拦截记录") },
                description = {
                    Text(
                        if (blockedRecords.isEmpty()) {
                            "暂无拦截记录（仅保存在内存中，退出应用自动清空）"
                        } else {
                            "已拦截 ${blockedRecords.size} 次写入或遥测请求，点按查看详情"
                        },
                    )
                },
                onClick = { showBlockedLogDialog = true },
            )
        }

        if (showBlockedLogDialog) {
            AppAlertDialog(
                onDismissRequest = { showBlockedLogDialog = false },
                title = { Text("本次运行拦截记录") },
                text = {
                    SelectionContainer {
                        Text(
                            if (blockedRecords.isEmpty()) {
                                "本次运行尚未拦截到任何写入或遥测请求。"
                            } else {
                                blockedRecords.take(15).joinToString("\n") { rec ->
                                    "[${rec.method}] ${rec.target} (${rec.reason})"
                                }
                            },
                        )
                    }
                },
                confirmButton = {
                    AppTextButton(
                        text = SettingsStrings.close,
                        onClick = { showBlockedLogDialog = false },
                    )
                },
                dismissButton = if (blockedRecords.isNotEmpty()) {
                    {
                        AppTextButton(
                            text = "清空记录",
                            onClick = {
                                PeaceReadOnlyPolicy.clearBlockedRecords()
                                showBlockedLogDialog = false
                            },
                        )
                    }
                } else {
                    null
                },
            )
        }

        if (showUnlockDialog) {
            var countdown by remember { mutableStateOf(PeaceReadOnlyPolicy.CALM_DOWN_SECONDS) }
            LaunchedEffect(Unit) {
                while (countdown > 0) {
                    kotlinx.coroutines.delay(1_000L)
                    countdown -= 1
                }
            }
            AppAlertDialog(
                onDismissRequest = { showUnlockDialog = false },
                title = { Text("临时解除只读保护") },
                text = {
                    Text(
                        if (countdown > 0) {
                            "为避免冲动互动，请等待 $countdown 秒后再确认。解锁后仅本次运行有效，15 分钟后或重启应用将自动恢复只读保护。"
                        } else {
                            "冷静期已结束。临时解锁仅本次运行有效，15 分钟后或重启应用将自动恢复只读保护。"
                        },
                    )
                },
                confirmButton = {
                    AppTextButton(
                        text = "继续保持只读",
                        onClick = { showUnlockDialog = false },
                    )
                },
                dismissButton = {
                    AppTextButton(
                        text = if (countdown > 0) "临时解锁 15 分钟 (${countdown}s)" else "临时解锁 15 分钟",
                        enabled = countdown == 0,
                        onClick = {
                            PeaceReadOnlyPolicy.unlockTemporarily()
                            showUnlockDialog = false
                            userMessages.showShortMessage("已临时解锁 15 分钟，到期或重启后自动恢复只读")
                        },
                    )
                },
            )
        }

        var autoCheckUpdates by rememberSetting(settings, AUTO_CHECK_UPDATES_PREFERENCE_KEY, false)
        SettingItemGroup(title = SettingsStrings.updateChannel) {
            SettingItemWithSwitch(
                title = { Text(SettingsStrings.autoCheckUpdates) },
                description = { Text(autoCheckUpdatesDescription(browserPlatform)) },
                checked = !browserPlatform && autoCheckUpdates,
                enabled = !browserPlatform,
                onCheckedChange = { autoCheckUpdates = it },
                settingKey = AUTO_CHECK_UPDATES_PREFERENCE_KEY,
            )
            SettingItem(
                title = { Text("GitHub Token") },
                description = { Text(if (browserPlatform) SettingsStrings.browserNoGithubToken else SettingsStrings.githubTokenDescription) },
                enabled = !browserPlatform,
                settingKey = "githubToken",
                bottomAction = {
                    if (!browserPlatform) {
                        AppSecureTextField(
                            state = githubToken,
                            labelText = "GitHub Token",
                            textObfuscationMode = if (showGithubToken) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                            trailingIcon = {
                                AppIconButton(onClick = { showGithubToken = !showGithubToken }) {
                                    AppIcon(
                                        imageVector = if (showGithubToken) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (showGithubToken) SettingsStrings.hideGithubToken else SettingsStrings.showGithubToken,
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().padding(top = AppDimens.Space16),
                        )
                    }
                },
            )
        }

        var aigcMarkingEnabled by rememberSetting(settings, AIGC_MARKING_ENABLED_PREFERENCE_KEY, false)
        SettingItemGroup(title = SettingsStrings.privacy) {
            SettingItemWithSwitch(
                modifier = Modifier.testTag(SYSTEM_SETTINGS_AIGC_MARKING_TAG),
                title = { Text(SettingsStrings.aigcMarking) },
                description = {
                    Text(SettingsStrings.aigcMarkingDescription)
                },
                checked = aigcMarkingEnabled,
                onCheckedChange = { aigcMarkingEnabled = it },
                settingKey = AIGC_MARKING_ENABLED_PREFERENCE_KEY,
            )
        }

        var reminderIntervalMinutes by rememberSetting(settings, CONTINUOUS_USAGE_REMINDER_INTERVAL_MINUTES_KEY, 0)
        val reminderOptions = listOf(
            0 to SettingsStrings.off,
            15 to SettingsStrings.reminderQuarterHour,
            30 to SettingsStrings.reminderHalfHour,
            60 to SettingsStrings.reminderHourly,
        )
        val normalizedReminderMinutes = ContinuousUsageReminderPolicy.normalizeIntervalMinutes(reminderIntervalMinutes)
        SettingItemGroup(title = SettingsStrings.digitalWellbeing) {
            SettingItemSelect(
                title = { Text(SettingsStrings.usageReminder) },
                description = { Text(SettingsStrings.usageReminderDescription) },
                options = reminderOptions.map { it.second },
                selectedIndex = reminderOptions.indexOfFirst { it.first == normalizedReminderMinutes },
                onSelect = { index -> reminderIntervalMinutes = reminderOptions[index].first },
                settingKey = CONTINUOUS_USAGE_REMINDER_INTERVAL_MINUTES_KEY,
            )
        }

        if (platformName == "macOS") {
            var quitOnWindowClose by rememberSetting(settings, MACOS_QUIT_ON_WINDOW_CLOSE_PREFERENCE_KEY, false)
            SettingItemGroup(title = SettingsStrings.system) {
                SettingItemWithSwitch(
                    title = { Text(SettingsStrings.quitOnWindowClose) },
                    description = { Text(SettingsStrings.quitOnWindowCloseDescription) },
                    checked = quitOnWindowClose,
                    onCheckedChange = { quitOnWindowClose = it },
                    settingKey = MACOS_QUIT_ON_WINDOW_CLOSE_PREFERENCE_KEY,
                )
            }
        }

        SettingItemGroup(
            title = SettingsStrings.community,
            footer = { Text(SettingsStrings.communityFooter) },
        ) {
            CommunityLinkRow("GitHub issue", SettingsStrings.githubFeedbackDescription, Res.drawable.ic_github_24dp) {
                openWebUrl("${PeaceBrandConfig.GITHUB_REPO_URL}/issues")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SystemUpdateStatusCard(
    state: SystemUpdateState,
    currentVersion: String,
    installSupported: Boolean,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onSkip: (version: String) -> Unit,
    onOpenCnDownload: (url: String) -> Unit,
    onOpenUrl: (url: String) -> Unit,
    onCancel: () -> Unit,
    onWebCacheAction: (WebAppCacheAction) -> Unit,
) {
    var showReloadConfirmation by remember { mutableStateOf(false) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    var deleteConfirmationStep by remember { mutableStateOf(0) }
    val web = (state as? SystemUpdateState.Web)?.snapshot
    val transferringResources = web != null && web.totalBytes > 0 && web.phase in setOf("downloading", "verifying")
    val candidate = web?.candidate
    val webError = web?.error?.code?.let(::webCacheErrorText)
    val cacheMetadataInvalid = web?.error?.code == "cache-metadata-invalid"
    val canClear = web?.let {
        it.mode == "production" &&
            !it.busy &&
            (cacheMetadataInvalid || (it.available && (it.cachedBytes > 0 || it.cached != null || candidate?.downloaded == true)))
    } == true
    val webCanApply = web?.let { !it.busy && (it.mode == "debug" || candidate?.downloaded == true) } == true
    val pending = state.pendingUpdate
    val pendingName = pending?.let { if (it.isNightly) SettingsStrings.nightlyVersion(it.version) else SettingsStrings.stableVersion(it.version) }
    val downloadLabel = if (pending?.opensExternally == true) SettingsStrings.openDownloadPage else SettingsStrings.downloadUpdate
    val (title, status) = when (state) {
        SystemUpdateState.NoUpdate -> {
            SettingsStrings.appName to null
        }

        SystemUpdateState.Checking -> {
            SettingsStrings.checkingUpdates to null
        }

        SystemUpdateState.Latest -> {
            SettingsStrings.alreadyLatest to null
        }

        is SystemUpdateState.Web -> {
            when {
                transferringResources -> SettingsStrings.webPreparingResources to null
                web!!.phase == "starting" || web.phase == "checking" -> SettingsStrings.checkingUpdates to null
                web.phase == "verifying" -> SettingsStrings.webVerifying to null
                web.phase == "downloading" -> SettingsStrings.downloading to null
                web.phase == "clearing" -> SettingsStrings.webCacheClearing to null
                web.mode == "debug" -> SettingsStrings.webUnpublished to SettingsStrings.webDebugCacheDescription
                web.error?.code == "worker-update-pending" -> SettingsStrings.webCacheWorkerPending to webError
                web.error?.code == "cancelled" -> SettingsStrings.appName to webError
                webError != null -> SettingsStrings.webCacheOperationFailed to webError
                !web.available -> SettingsStrings.webCacheUnavailable to SettingsStrings.webCacheUnavailableDescription
                candidate?.downloaded == true -> SettingsStrings.webCandidateReady to SettingsStrings.webUpdateReady(candidate.versionName)
                candidate != null -> SettingsStrings.updateAvailable to SettingsStrings.webCandidateAvailable(candidate.versionName, cacheSize(candidate.coreBytes))
                else -> SettingsStrings.appName to web.running?.let { SettingsStrings.webVersionActive(it.versionName) }
            }
        }

        is SystemUpdateState.UpdateAvailable -> {
            SettingsStrings.updateAvailable to pendingName
        }

        is SystemUpdateState.Downloading -> {
            SettingsStrings.downloading to pendingName
        }

        is SystemUpdateState.Downloaded -> {
            SettingsStrings.downloaded to when {
                installSupported -> {
                    SettingsStrings.updateReady(pendingName)
                }

                state.delivered -> {
                    SettingsStrings.updateFileDelivered
                }

                else -> {
                    SettingsStrings.updateFileReady(
                        if (isJvm) {
                            state.filePath ?: state.update.asset
                                ?.name
                                .orEmpty()
                        } else {
                            state.update.asset
                                ?.name
                                .orEmpty()
                        },
                    )
                }
            }
        }

        is SystemUpdateState.Error -> {
            val failedStep = when (state.step) {
                UpdateStep.Check -> SettingsStrings.updateCheckFailed
                UpdateStep.Download if pending?.opensExternally == true -> SettingsStrings.openDownloadFailed
                UpdateStep.Download -> SettingsStrings.downloadFailed
                UpdateStep.Install -> if (installSupported) SettingsStrings.installFailed else SettingsStrings.updateDeliveryFailed
            }
            failedStep to state.message
        }
    }
    val primaryAction: Pair<String, (() -> Unit)?> = when (state) {
        SystemUpdateState.NoUpdate, SystemUpdateState.Latest -> {
            SettingsStrings.checkUpdates to onCheck
        }

        SystemUpdateState.Checking -> {
            SettingsStrings.checking to null
        }

        is SystemUpdateState.Web -> {
            when {
                web!!.busy -> title to null
                web.mode == "debug" -> SettingsStrings.webDebugRefresh to { showReloadConfirmation = true }
                web.error?.code == "worker-update-pending" -> SettingsStrings.webCacheWorkerPending to null
                !web.available -> SettingsStrings.checkUpdates to onCheck
                webCanApply -> SettingsStrings.webReloadUpdate to { showReloadConfirmation = true }
                candidate != null -> SettingsStrings.downloadUpdate to onDownload
                else -> SettingsStrings.checkUpdates to onCheck
            }
        }

        is SystemUpdateState.UpdateAvailable -> {
            downloadLabel to onDownload
        }

        is SystemUpdateState.Downloading -> {
            SettingsStrings.downloadInProgress to null
        }

        is SystemUpdateState.Downloaded if installSupported -> {
            SettingsStrings.installUpdate to onInstall
        }

        is SystemUpdateState.Downloaded -> {
            (if (isJvm) SettingsStrings.openUpdateFile else SettingsStrings.saveUpdateFile) to onInstall
        }

        is SystemUpdateState.Error -> {
            val retry = when {
                state.update == null -> onCheck
                state.retryStep == UpdateStep.Install -> onInstall
                else -> onDownload
            }
            SettingsStrings.retry to retry
        }
    }
    val (actionLabel, action) = primaryAction
    if (showReloadConfirmation && webCanApply) {
        AppAlertDialog(
            onDismissRequest = { showReloadConfirmation = false },
            title = { Text(SettingsStrings.webReloadConfirmation) },
            text = { Text(SettingsStrings.webReloadWarning) },
            confirmButton = {
                AppButton(
                    text = if (web.mode == "debug") SettingsStrings.webDebugRefresh else SettingsStrings.webReloadUpdate,
                    onClick = {
                        showReloadConfirmation = false
                        onInstall()
                    },
                )
            },
            dismissButton = {
                AppTextButton(onClick = { showReloadConfirmation = false }) { Text(SettingsStrings.cancel) }
            },
        )
    }
    if (showClearConfirmation && web != null) {
        AppAlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text(SettingsStrings.webCacheClearConfirmation) },
            text = { Text(SettingsStrings.webCacheClearWarning) },
            confirmButton = {
                AppButton(
                    text = SettingsStrings.webCacheClear,
                    enabled = canClear,
                    onClick = {
                        showClearConfirmation = false
                        onWebCacheAction(WebAppCacheAction.Clear)
                    },
                )
            },
            dismissButton = { AppTextButton(onClick = { showClearConfirmation = false }) { Text(SettingsStrings.cancel) } },
        )
    }
    if (deleteConfirmationStep > 0 && web != null) {
        val finalConfirmation = deleteConfirmationStep == 2
        AppAlertDialog(
            modifier = Modifier.testTag("web_app_delete_confirmation"),
            onDismissRequest = { deleteConfirmationStep = 0 },
            title = { Text(if (finalConfirmation) SettingsStrings.webDeleteFinalTitle else SettingsStrings.webDeleteTitle) },
            text = { Text(if (finalConfirmation) SettingsStrings.webDeleteFinalWarning else SettingsStrings.webDeleteWarning) },
            confirmButton = {
                AppButton(
                    text = if (finalConfirmation) SettingsStrings.webDeleteConfirm else SettingsStrings.webDeleteContinue,
                    enabled = web.deletionAvailable,
                    onClick = {
                        if (finalConfirmation) {
                            deleteConfirmationStep = 0
                            onWebCacheAction(WebAppCacheAction.Delete)
                        } else {
                            deleteConfirmationStep = 2
                        }
                    },
                    modifier = Modifier.testTag("web_app_delete_confirm"),
                )
            },
            dismissButton = {
                AppTextButton(onClick = { deleteConfirmationStep = 0 }) { Text(SettingsStrings.cancel) }
            },
        )
    }
    val skippableVersion = (state as? SystemUpdateState.UpdateAvailable)?.version
    val cnDownloadUrl = pending?.cnDownloadUrl?.takeIf { it.isNotBlank() && (state is SystemUpdateState.UpdateAvailable || state is SystemUpdateState.Error) }

    SettingItemGroup {
        SettingItem(
            settingKey = "systemUpdate",
            title = { Text(title) },
            description = {
                Column {
                    status?.let {
                        Text(it, color = if (state is SystemUpdateState.Error || (webError != null && web.error?.code !in listOf("cancelled", "worker-update-pending"))) MaterialTheme.colorScheme.error else Color.Unspecified)
                    }
                    Text(SettingsStrings.currentVersion(currentVersion))
                    web?.running?.let { Text(SettingsStrings.webRunningBuild(it.versionName, it.versionCode.toString(), it.buildId.take(12))) }
                    if (pending?.unsignedIos == true) Text(SettingsStrings.iosUpdateChannelDescription)
                    if (pending?.opensExternally == true && !installSupported) Text(SettingsStrings.updateMatchingPackageMissing)
                    if (state is SystemUpdateState.Downloaded && !installSupported && pending?.unsignedIos != true) {
                        Text(SettingsStrings.desktopUpdateManualInstall)
                    }
                }
            },
            icon = { AppIcon(Icons.Default.SystemUpdate, null) },
            bottomAction = {
                Column(modifier = Modifier.fillMaxWidth().padding(top = AppDimens.Space12)) {
                    if (transferringResources) {
                        AppLinearProgress(
                            progress = (web.downloadedBytes.toDouble() / web.totalBytes).toFloat().coerceIn(0f, 1f),
                            modifier = Modifier.fillMaxWidth().padding(bottom = AppDimens.Space8).testTag("web_update_progress"),
                        )
                        Text(
                            SettingsStrings.webDownloadProgress(cacheSize(web.downloadedBytes), cacheSize(web.totalBytes)),
                            modifier = Modifier.testTag("web_update_progress_bytes"),
                        )
                    } else if (state is SystemUpdateState.Checking || state is SystemUpdateState.Downloading || web?.busy == true) {
                        AppLinearProgressIndeterminate(modifier = Modifier.fillMaxWidth().padding(bottom = AppDimens.Space12))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space12),
                        verticalArrangement = Arrangement.spacedBy(AppDimens.Space8),
                    ) {
                        AppButton(text = actionLabel, onClick = { action?.invoke() }, enabled = action != null)
                        if (state is SystemUpdateState.Error && pending != null) {
                            AppOutlinedButton(text = SettingsStrings.checkUpdates, onClick = onCheck)
                        }
                        if (state is SystemUpdateState.Downloading || web?.phase in listOf("checking", "downloading", "verifying")) {
                            AppOutlinedButton(text = SettingsStrings.cancel, onClick = onCancel)
                        }
                        if (pending != null && !pending.opensExternally) {
                            AppTextButton(text = SettingsStrings.openReleasePage, onClick = { onOpenUrl(pending.releasePageUrl) })
                        }
                        if (skippableVersion != null) {
                            AppOutlinedButton(text = SettingsStrings.skipVersion, onClick = { onSkip(skippableVersion) })
                        }
                        if (cnDownloadUrl != null) {
                            AppOutlinedButton(text = SettingsStrings.chinaDownloadMirror, onClick = { onOpenCnDownload(cnDownloadUrl) })
                        }
                    }
                }
            },
        )
        val notes = pending?.releaseNotes
        AnimatedVisibility(visible = notes != null) {
            var expanded by remember(pending?.version) { mutableStateOf(false) }
            SettingItem(
                title = { Text(SettingsStrings.releaseNotes) },
                endAction = {
                    AppTextButton(
                        text = if (expanded) SettingsStrings.collapse else SettingsStrings.expand,
                        onClick = { expanded = !expanded },
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                bottomAction = {
                    AnimatedVisibility(visible = expanded) {
                        Column(modifier = Modifier.fillMaxWidth().padding(top = AppDimens.Space8)) {
                            RenderMarkdownText(markdown = notes.orEmpty(), selectable = true, enableScroll = false)
                            AppTextButton(onClick = { onOpenUrl(RELEASES_PAGE_URL) }, modifier = Modifier.align(Alignment.End)) {
                                Text(SettingsStrings.fullChangelog)
                                AppIcon(Icons.Default.ArrowOutward, null, Modifier.size(AppDimens.Space20))
                            }
                        }
                    }
                },
            )
        }
    }
    if (web != null) {
        SettingItemGroup(title = SettingsStrings.webAppCache) {
            SettingItem(
                settingKey = "webAppCache",
                title = {
                    Text(
                        when {
                            cacheMetadataInvalid -> SettingsStrings.webCacheDiskSizeUnknown
                            web.available || web.mode == "debug" -> SettingsStrings.webCacheDiskSize(cacheSize(web.cachedBytes))
                            else -> SettingsStrings.webAppCache
                        },
                    )
                },
                description = {
                    Column {
                        Text(SettingsStrings.webCacheScope)
                        Text(SettingsStrings.webCacheMemoryNote)
                        if (cacheMetadataInvalid) {
                            Text(SettingsStrings.webCacheMetadataInvalid)
                        } else {
                            web.cached?.let { Text(SettingsStrings.webCachedVersion(it.versionName, it.buildId.take(12))) }
                            if (web.suppressed) Text(SettingsStrings.webCacheCleared)
                        }
                        if (web.mode == "debug") Text(SettingsStrings.webDebugCacheDescription)
                    }
                },
                bottomAction = {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = AppDimens.Space12),
                        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space12),
                        verticalArrangement = Arrangement.spacedBy(AppDimens.Space8),
                    ) {
                        AppOutlinedButton(
                            text = SettingsStrings.webCacheClear,
                            enabled = canClear,
                            onClick = { showClearConfirmation = true },
                        )
                        AppOutlinedButton(
                            text = SettingsStrings.webCacheRestore,
                            enabled = web.available && !web.busy && (web.suppressed || web.cached == null),
                            onClick = { onWebCacheAction(WebAppCacheAction.Restore) },
                        )
                    }
                },
            )
        }
        SettingItemGroup(title = SettingsStrings.webDangerZone) {
            SettingItem(
                settingKey = "webDeleteApp",
                title = { Text(SettingsStrings.webDeleteTitle, color = MaterialTheme.colorScheme.error) },
                description = {
                    Text(if (web.deletionAvailable) SettingsStrings.webDeleteDescription else SettingsStrings.webDeleteUnavailable)
                },
                bottomAction = {
                    AppOutlinedButton(
                        text = SettingsStrings.webDeleteTitle,
                        enabled = web.deletionAvailable,
                        onClick = { deleteConfirmationStep = 1 },
                        modifier = Modifier.testTag("web_app_delete"),
                    )
                },
            )
        }
    }
}

private fun cacheSize(bytes: Long): String {
    val tenths = bytes.coerceAtLeast(0) * 10 / (1024 * 1024)
    return "${tenths / 10}.${tenths % 10} MiB"
}

private fun webCacheErrorText(code: String): String = when (code) {
    "cache-metadata-invalid" -> SettingsStrings.webCacheMetadataInvalid
    "worker-update-pending" -> SettingsStrings.webCacheWorkerPendingDescription
    "network" -> SettingsStrings.webUpdateCheckFailed
    "manifest", "integrity", "immutable-version" -> SettingsStrings.webCacheIntegrityFailed
    "quota" -> SettingsStrings.webCacheQuotaFailed
    "cache-missing" -> SettingsStrings.webCacheMissing
    "cancelled" -> SettingsStrings.webCacheCancelled
    else -> SettingsStrings.webCacheUnavailableDescription
}

@Composable
private fun CommunityLinkRow(
    title: String,
    description: String,
    icon: DrawableResource,
    onClick: () -> Unit,
) {
    SettingItem(
        title = { Text(title) },
        description = { Text(description) },
        icon = { Icon(painterResource(icon), null) },
        endAction = { AppIcon(Icons.Default.ArrowOutward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        onClick = onClick,
    )
}
