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

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Clock

/**
 * 单条只读拦截记录（纯内存，应用退出自动清空，不落盘）。
 */
data class PeaceBlockedRecord(
    val timestampEpochMs: Long,
    val method: String,
    val target: String,
    val reason: String,
)

/**
 * 知乎Peace 双层只读保护核心策略（纯 Kotlin 内存态，永不持久化解锁状态）。
 *
 * 参考 PiliPeace 无损运行时门控思想，并结合知乎社区产品特性收敛：
 * - 冷启动默认开启只读保护，阻断所有社交输出与公共信号写操作（发帖、回答、评论、赞同/反对、点赞、投票、举报、私信发送与外部分享）；
 * - 保留个人阅读消费所必需的安全能力（浏览、收藏夹、关注/拉黑、阅读历史、通知已读与会话管理、AI 总结、保存图片、导出文章、复制链接）；
 * - 用户可在「系统与更新 → 阅读保护」经历 15 秒冷静期后临时解锁 15 分钟；到期或重启应用自动恢复只读保护。
 */
object PeaceReadOnlyPolicy {
    const val UNLOCK_DURATION_MILLIS: Long = 15L * 60L * 1000L
    const val CALM_DOWN_SECONDS: Int = 15
    private const val MAX_BLOCKED_RECORDS: Int = 50

    const val BLOCKED_ACTION_MESSAGE: String = "只读保护已开启，暂不支持此互动操作"
    const val BLOCKED_SHARE_MESSAGE: String = "只读保护已开启，已改为复制链接"
    const val BLOCKED_IMAGE_SHARE_MESSAGE: String = "只读保护已开启，请使用保存图片"
    const val BLOCKED_EXTERNAL_SCHEME_MESSAGE: String = "只读保护已开启，已拦截外部跳转"

    private val _unlockedUntilEpochMs = MutableStateFlow(0L)
    val unlockedUntilEpochMs: StateFlow<Long> = _unlockedUntilEpochMs.asStateFlow()

    private val _blockedRecords = MutableStateFlow<List<PeaceBlockedRecord>>(emptyList())
    val blockedRecords: StateFlow<List<PeaceBlockedRecord>> = _blockedRecords.asStateFlow()

    val isLocked: Boolean
        get() = isLockedAt(Clock.System.now().toEpochMilliseconds())

    fun isLockedAt(nowEpochMs: Long): Boolean {
        val until = _unlockedUntilEpochMs.value
        if (until <= 0L) return true
        if (nowEpochMs >= until) {
            _unlockedUntilEpochMs.compareAndSet(until, 0L)
            return true
        }
        return false
    }

    fun remainingUnlockSeconds(nowEpochMs: Long = Clock.System.now().toEpochMilliseconds()): Long {
        val until = _unlockedUntilEpochMs.value
        if (until <= nowEpochMs) {
            if (until > 0L) _unlockedUntilEpochMs.compareAndSet(until, 0L)
            return 0L
        }
        return (until - nowEpochMs + 999L) / 1000L
    }

    fun unlockTemporarily(
        nowEpochMs: Long = Clock.System.now().toEpochMilliseconds(),
        durationMillis: Long = UNLOCK_DURATION_MILLIS,
    ) {
        _unlockedUntilEpochMs.value = nowEpochMs + durationMillis
    }

    fun relock() {
        _unlockedUntilEpochMs.value = 0L
    }

    fun recordBlocked(
        method: String,
        target: String,
        reason: String,
        nowEpochMs: Long = Clock.System.now().toEpochMilliseconds(),
    ) {
        val entry = PeaceBlockedRecord(
            timestampEpochMs = nowEpochMs,
            method = method,
            target = target,
            reason = reason,
        )
        _blockedRecords.update { current ->
            (listOf(entry) + current).take(MAX_BLOCKED_RECORDS)
        }
    }

    fun clearBlockedRecords() {
        _blockedRecords.value = emptyList()
    }
}
