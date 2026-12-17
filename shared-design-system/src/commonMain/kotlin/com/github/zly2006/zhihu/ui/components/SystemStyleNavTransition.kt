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

package com.github.zly2006.zhihu.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.peace.PeaceMotionTokens
import top.yukonga.miuix.kmp.nav.runtime.NavChange
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavRole
import top.yukonga.miuix.kmp.nav.transition.NavSettle
import top.yukonga.miuix.kmp.nav.transition.NavSettlePhase
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavSwipeEdge
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

// 遵循官方 Material Design 3 Forward & Backward (Shared-Axis-X) 转场规范：
// - 时长取 md.sys.motion.duration.medium2 (300ms)，消除 450ms 长尾拖沓与双页长时间合成过绘；
// - 位移取官方 Shared-Axis-X 标准 30.dp，搭配 Standard 缓动 (0.2, 0, 0, 1)，避免 PathEasing 逐帧查表；
// - 退场页前 30% 快速淡出，入场页 15%..55% 顺滑淡入，符合 MD3 顺序淡入淡出规范且无点击空窗。
// 预测返回沿用 Android WM Shell DefaultCrossActivityBackAnimation（AOSP Apache-2.0）。
private const val WINDOW_TRANSITION_MILLIS = 300
private const val OUTGOING_FADE_END = 0.30f
private const val INCOMING_FADE_START = 0.15f
private const val INCOMING_FADE_SPAN = 0.40f
private const val CLOSING_SCALE = 0.85f
private const val ENTERING_START_SCALE = 0.95f
private val WindowSlide = 30.dp
private val BackSlideOffset = 48.dp
private val BackPageCornerRadius = 24.dp
private val BackPageShape = RoundedCornerShape(BackPageCornerRadius)
private val BackGestureEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
private val BackReleaseSpring = PeaceMotionTokens.NavBackRelease
private val WindowTravelEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private fun GraphicsLayerScope.applyActivityTransition(scope: NavTransitionScope) {
    val depth = scope.relativeDepth
    if (depth == 0f || depth > 1f) return
    val opening = scope.change != NavChange.Pop
    val behind = depth > 0f
    val outgoing = (opening && behind) || (!opening && !behind)
    val progress = when {
        opening && behind -> depth
        opening -> 1f + depth
        behind -> 1f - depth
        else -> -depth
    }.coerceIn(0f, 1f)
    val travel = WindowTravelEasing.transform(progress)
    val distance = with(scope.density) { WindowSlide.toPx() }
    val direction = if (scope.layoutDirection == LayoutDirection.Rtl) -1f else 1f
    translationX = direction * distance * when {
        opening && behind -> -travel
        opening -> 1f - travel
        behind -> travel - 1f
        else -> travel
    }
    alpha = if (outgoing) {
        (1f - progress / OUTGOING_FADE_END).coerceIn(0f, 1f)
    } else {
        ((progress - INCOMING_FADE_START) / INCOMING_FADE_SPAN).coerceIn(0f, 1f)
    }
}

private fun NavSettle.backCommitFraction(): Float {
    // WM 的 ValueAnimator 默认先加减速，再分别驱动位移、淡出和遮罩。
    val time = (elapsedMillis / WINDOW_TRANSITION_MILLIS).coerceIn(0f, 1f)
    return ((1.0 - cos(PI * time)) * 0.5).toFloat()
}

/** 将 AOSP 普通与预测返回转场投影到当前导航栏位，不接管系统窗口。 */
internal val SystemStyleNavTransition: NavTransition = navGraphicsTransition(
    motion = NavMotion(
        programmatic = NavSettleSpec.Tween(WINDOW_TRANSITION_MILLIS, LinearEasing),
        commit = NavSettleSpec.Tween(WINDOW_TRANSITION_MILLIS, LinearEasing),
        cancel = NavSettleSpec.Spring(stiffness = 1500f, dampingRatio = 1f),
    ),
    scrim = { scope ->
        val settle = scope.settle
        when {
            scope.gesture == null -> 0f
            settle?.phase == NavSettlePhase.Commit -> 1f - settle.backCommitFraction()
            else -> 1f
        }
    },
) { scope ->
    val gesture = scope.gesture
    if (gesture == null) {
        applyActivityTransition(scope)
        return@navGraphicsTransition
    }
    val depth = scope.relativeDepth
    val commit = scope.settle?.takeIf { it.phase == NavSettlePhase.Commit }
    val outgoing = scope.role == NavRole.Outgoing
    if (depth > 1f || (outgoing && commit == null)) {
        alpha = 0f
        return@navGraphicsTransition
    }

    val closing = depth < 0f || outgoing || (commit == null && depth == 0f)
    val progress = commit?.let { gesture.progress } ?: if (closing) -depth else 1f - depth
    val follow = BackGestureEasing.transform(progress.coerceIn(0f, 1f))
    val closingScale = 1f - (1f - CLOSING_SCALE) * follow
    val width = scope.layoutSize.width.toFloat()
    val height = scope.layoutSize.height.toFloat()
    val margin = with(scope.density) { 8.dp.toPx() }
    val minOffset = with(scope.density) { BackSlideOffset.toPx() }
    val corner = with(scope.density) { BackPageCornerRadius.toPx() }
    val enteringScale = minOf(ENTERING_START_SCALE, 1f - 2f * corner / height.coerceAtLeast(2f * corner))
    val startScale = if (closing) closingScale else enteringScale * closingScale
    val x = when {
        !closing -> -maxOf(width * enteringScale * (1f - CLOSING_SCALE), minOffset)
        gesture.swipeEdge == NavSwipeEdge.Right -> 0f
        else -> (width * (1f - CLOSING_SCALE) * 0.5f - margin) * follow
    }
    val deltaY = gesture.touchY - gesture.initialTouchY
    val halfHeight = height * 0.5f
    val remainingY = if (halfHeight > 0f) 1f - (abs(deltaY) / halfHeight).coerceAtMost(1f) else 1f
    val y = (halfHeight * (1f - closingScale) - margin).coerceAtLeast(0f) *
        (1f - remainingY * remainingY) * if (deltaY < 0f) -1f else 1f

    val fraction = commit?.backCommitFraction() ?: 0f
    val travel = if (commit == null) 0f else WindowTravelEasing.transform(fraction)
    val bounce = if (commit != null && fraction < 1f) {
        // 导航只提供归一化松手速度，不是系统的逐帧速度样本。
        val edgeFactor = if (gesture.swipeEdge == NavSwipeEdge.Left || gesture.swipeEdge == NavSwipeEdge.Right) 2f else 1f
        val kick = commit.releaseVelocity * (1f - CLOSING_SCALE) * edgeFactor
        val velocity = -kick.coerceIn(if (follow < 0.1f) 1.2f else 0f, 10f)
        BackReleaseSpring.getValueFromNanos((commit.elapsedMillis * 1_000_000).toLong(), 1f, 1f, velocity).coerceAtMost(1f)
    } else {
        1f
    }
    scaleX = (startScale + (1f - startScale) * travel) * bounce
    scaleY = scaleX
    translationX = if (closing) x + (minOffset + width * (1f - closingScale) * 0.5f) * travel else x * (1f - travel)
    translationY = y * (1f - travel)
    alpha = if (closing) (1f - 5f * fraction).coerceAtLeast(0f) else 1f
    shape = BackPageShape
    clip = fraction < 1f && (commit != null || !closing || follow > 0f)
}
