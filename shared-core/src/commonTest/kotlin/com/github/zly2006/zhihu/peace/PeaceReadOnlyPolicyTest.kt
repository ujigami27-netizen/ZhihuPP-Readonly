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

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PeaceReadOnlyPolicyTest {
    @AfterTest
    fun tearDown() {
        PeaceReadOnlyPolicy.relock()
    }

    @Test
    fun lockedByDefaultAndRelocksAfterExpiry() {
        PeaceReadOnlyPolicy.relock()
        assertTrue(PeaceReadOnlyPolicy.isLockedAt(1_000L))
        assertEquals(0L, PeaceReadOnlyPolicy.remainingUnlockSeconds(1_000L))

        val start = 1_000_000L
        PeaceReadOnlyPolicy.unlockTemporarily(nowEpochMs = start)
        assertFalse(PeaceReadOnlyPolicy.isLockedAt(start))
        assertFalse(PeaceReadOnlyPolicy.isLockedAt(start + PeaceReadOnlyPolicy.UNLOCK_DURATION_MILLIS - 1L))
        assertEquals(900L, PeaceReadOnlyPolicy.remainingUnlockSeconds(start))

        assertTrue(PeaceReadOnlyPolicy.isLockedAt(start + PeaceReadOnlyPolicy.UNLOCK_DURATION_MILLIS))
        assertEquals(0L, PeaceReadOnlyPolicy.remainingUnlockSeconds(start + PeaceReadOnlyPolicy.UNLOCK_DURATION_MILLIS))
    }

    @Test
    fun manualRelockImmediatelyLocks() {
        val start = 2_000_000L
        PeaceReadOnlyPolicy.unlockTemporarily(nowEpochMs = start)
        assertFalse(PeaceReadOnlyPolicy.isLockedAt(start))

        PeaceReadOnlyPolicy.relock()
        assertTrue(PeaceReadOnlyPolicy.isLockedAt(start))
    }
}
