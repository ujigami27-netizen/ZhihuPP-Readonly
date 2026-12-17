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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.time.Clock

/**
 * 在 Compose 树中订阅当前只读保护状态。
 * 处于锁定态时不启动任何定时轮询；处于临时解锁窗口内时按秒刷新并在到期瞬间自动恢复锁定。
 */
@Composable
fun rememberPeaceReadOnlyLocked(): Boolean {
    val unlockedUntil by PeaceReadOnlyPolicy.unlockedUntilEpochMs.collectAsState()
    if (unlockedUntil <= 0L) return true
    var nowMs by remember(unlockedUntil) { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
    LaunchedEffect(unlockedUntil) {
        while (true) {
            val current = Clock.System.now().toEpochMilliseconds()
            nowMs = current
            if (current >= unlockedUntil) {
                PeaceReadOnlyPolicy.isLockedAt(current)
                break
            }
            delay(1_000L)
        }
    }
    return nowMs >= unlockedUntil
}

@Composable
fun rememberPeaceRemainingUnlockSeconds(): Long {
    val unlockedUntil by PeaceReadOnlyPolicy.unlockedUntilEpochMs.collectAsState()
    if (unlockedUntil <= 0L) return 0L
    var remaining by remember(unlockedUntil) { mutableLongStateOf(PeaceReadOnlyPolicy.remainingUnlockSeconds()) }
    LaunchedEffect(unlockedUntil) {
        while (true) {
            val current = Clock.System.now().toEpochMilliseconds()
            val left = PeaceReadOnlyPolicy.remainingUnlockSeconds(current)
            remaining = left
            if (left <= 0L) break
            delay(1_000L)
        }
    }
    return remaining
}

@Composable
fun rememberPeaceBlockedRecords(): List<PeaceBlockedRecord> {
    val records by PeaceReadOnlyPolicy.blockedRecords.collectAsState()
    return records
}
