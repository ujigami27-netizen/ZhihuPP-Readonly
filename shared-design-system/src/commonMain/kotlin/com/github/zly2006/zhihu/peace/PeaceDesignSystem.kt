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

import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 知乎Peace 统一动效物理令牌（遵循 Material 3 Standard Motion Physics 规范）。
 *
 * - Spatial（位移/缩放/展开/回弹）使用阻尼 0.9f 的克制弹簧，杜绝果冻式过度晃动；
 * - Effects（透明度/淡入淡出）使用临界阻尼 1.0f，零过冲、平滑收尾；
 * - 统一替代分散的 tween(150/240/260/420) 与 DampingRatioMediumBouncy(0.5f)。
 */
object PeaceMotionTokens {
    val SpatialStandard: SpringSpec<Float> = spring(
        dampingRatio = 0.9f,
        stiffness = 450f,
    )

    val SpatialFast: SpringSpec<Float> = spring(
        dampingRatio = 0.9f,
        stiffness = 800f,
    )

    val SpatialIntOffset: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.9f,
        stiffness = 450f,
    )

    val SpatialIntSize: SpringSpec<IntSize> = spring(
        dampingRatio = 0.9f,
        stiffness = 450f,
    )

    val EffectsStandard: SpringSpec<Float> = spring(
        dampingRatio = 1.0f,
        stiffness = 800f,
    )

    val NavBackRelease: FloatSpringSpec = FloatSpringSpec(
        dampingRatio = 0.92f,
        stiffness = 380f,
    )
}

/**
 * 面向中文长文阅读优化的统一 Material 排版阶梯（遵循 M3 Typography 1.5x 正文行高与等宽数字规范）。
 */
fun peaceMaterialTypography(): Typography {
    val base = Typography()
    return base.copy(
        headlineMedium = base.headlineMedium.copy(
            fontSize = 24.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        titleLarge = base.titleLarge.copy(
            fontSize = 19.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        titleMedium = base.titleMedium.copy(
            fontSize = 16.5.sp,
            lineHeight = 23.5.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        titleSmall = base.titleSmall.copy(
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        bodyLarge = base.bodyLarge.copy(
            fontSize = 16.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.Normal,
        ),
        bodyMedium = base.bodyMedium.copy(
            fontSize = 14.5.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal,
        ),
        bodySmall = base.bodySmall.copy(
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        ),
        labelLarge = base.labelLarge.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        ),
        labelMedium = base.labelMedium.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        ),
        labelSmall = base.labelSmall.copy(
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        ),
    )
}

/**
 * 官方 Material Design 3 形状阶梯（ExtraSmall 4dp / Small 8dp / Medium 12dp / Large 16dp / ExtraLarge 28dp）。
 */
fun peaceMaterialShapes(): Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
