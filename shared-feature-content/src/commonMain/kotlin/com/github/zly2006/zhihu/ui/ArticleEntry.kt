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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.platform.RetainedUserMessageSink
import com.github.zly2006.zhihu.runtime.account.rememberZhihuAccountStore
import com.github.zly2006.zhihu.runtime.platform.rememberRetainedUserMessageSinkFactory
import com.github.zly2006.zhihu.runtime.platform.rememberUserMessageSink
import com.github.zly2006.zhihu.ui.article.AnswerSwitchTransition
import com.github.zly2006.zhihu.ui.components.LocalNavHostLifecycleOwner
import com.github.zly2006.zhihu.ui.components.ReadingPageTurnKeyboardScope
import com.github.zly2006.zhihu.ui.state.rememberVisitViewModelStoreOwner
import com.github.zly2006.zhihu.viewmodel.ArticleViewModel
import com.github.zly2006.zhihu.viewmodel.ArticleVisitState
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

private const val ARTICLE_MESSAGE_SINK_KEY = "article_message_sink"
private const val ANSWER_SWITCH_SLIDE_MILLIS = 320
private const val ANSWER_SWITCH_FADE_IN_MILLIS = 220
private const val ANSWER_SWITCH_FADE_OUT_MILLIS = 160
private val AnswerSwitchEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private val ArticleRouteSaver: Saver<Article, String> = Saver(
    save = { Json.encodeToString(Article.serializer(), it) },
    restore = { Json.decodeFromString(Article.serializer(), it) },
)

private fun answerSwitchContentTransform(transition: AnswerSwitchTransition): ContentTransform {
    val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(
        durationMillis = ANSWER_SWITCH_SLIDE_MILLIS,
        easing = AnswerSwitchEasing,
    )
    val enterFade = fadeIn(
        animationSpec = tween(
            durationMillis = ANSWER_SWITCH_FADE_IN_MILLIS,
            delayMillis = 40,
            easing = LinearOutSlowInEasing,
        ),
    )
    val exitFade = fadeOut(
        animationSpec = tween(
            durationMillis = ANSWER_SWITCH_FADE_OUT_MILLIS,
            easing = AnswerSwitchEasing,
        ),
    )
    val (enter, exit, zIndex) = when (transition) {
        AnswerSwitchTransition.NextVertical -> {
            Triple(
                slideInVertically(slideSpec) { (it * 0.28f).roundToInt() } + enterFade,
                slideOutVertically(slideSpec) { -(it * 0.22f).roundToInt() } + exitFade,
                1f,
            )
        }

        AnswerSwitchTransition.PreviousVertical -> {
            Triple(
                slideInVertically(slideSpec) { -(it * 0.28f).roundToInt() } + enterFade,
                slideOutVertically(slideSpec) { (it * 0.22f).roundToInt() } + exitFade,
                0f,
            )
        }

        AnswerSwitchTransition.NextHorizontal -> {
            Triple(
                slideInHorizontally(slideSpec) { (it * 0.28f).roundToInt() } + enterFade,
                slideOutHorizontally(slideSpec) { -(it * 0.22f).roundToInt() } + exitFade,
                1f,
            )
        }

        AnswerSwitchTransition.PreviousHorizontal -> {
            Triple(
                slideInHorizontally(slideSpec) { -(it * 0.28f).roundToInt() } + enterFade,
                slideOutHorizontally(slideSpec) { (it * 0.22f).roundToInt() } + exitFade,
                0f,
            )
        }

        AnswerSwitchTransition.None -> {
            Triple(enterFade, exitFade, 1f)
        }
    }
    return ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        targetContentZIndex = zIndex,
        sizeTransform = SizeTransform(clip = true),
    )
}

/** 所有平台共享同一阅读入口：访问状态与评论草稿留在导航 entry，业务模型归当前账号。 */
@Composable
internal fun ArticleEntry(article: Article) {
    var activeArticle by rememberSaveable(
        article.type,
        article.id,
        article.readingQueueSourceId,
        stateSaver = ArticleRouteSaver,
    ) {
        mutableStateOf(article)
    }
    var switchTransition by remember(article.type, article.id, article.readingQueueSourceId) {
        mutableStateOf(AnswerSwitchTransition.None)
    }
    val onSwitchAnswer = remember {
        { nextArticle: Article, transition: AnswerSwitchTransition ->
            switchTransition = transition
            activeArticle = nextArticle
        }
    }

    // miuix-nav 在同栈深 Replace（lastIndex 不变）时直接跳过 animateTopTo；
    // 回答切换改由阅读入口内 AnimatedContent 驱动官方 MD3 Shared-Axis-Y/X 连续转场，保留底层单条返回栈。
    AnimatedContent(
        targetState = activeArticle,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
        transitionSpec = { answerSwitchContentTransform(switchTransition) },
        contentKey = { "${it.type.name}_${it.id}" },
        label = "article_answer_switch",
    ) { targetArticle ->
        val stateKey = "${targetArticle.type.name}_${targetArticle.id}"
        val visit = viewModel(
            key = "visit_$stateKey",
            viewModelStoreOwner = rememberVisitViewModelStoreOwner(),
        ) { ArticleVisitState() }
        val scrollState = rememberScrollState(visit.scrollY)
        val client = rememberZhihuAccountStore().client
        val messages = rememberUserMessageSink()
        val createMessages = rememberRetainedUserMessageSinkFactory()
        val entryLifecycle = LocalLifecycleOwner.current
        val hostLifecycle = LocalNavHostLifecycleOwner.current ?: entryLifecycle
        // 页面被覆盖或窗口暂停时保留恢复位置；WebView 必须等正文就绪后再恢复同步。
        LifecycleEventEffect(Lifecycle.Event.ON_PAUSE, lifecycleOwner = entryLifecycle) {
            visit.scrollSynchronized = false
        }
        val model = viewModel(key = "model_$stateKey") {
            visit.scrollY = maxOf(visit.scrollY, scrollState.value)
            visit.scrollSynchronized = false
            val retainedMessages = createMessages()
            ArticleViewModel(targetArticle, client.httpClient(), visit, retainedMessages).apply {
                addCloseable(ARTICLE_MESSAGE_SINK_KEY, retainedMessages)
            }
        }
        LifecycleStartEffect(model, messages, lifecycleOwner = hostLifecycle) {
            val sink = checkNotNull(model.getCloseable<RetainedUserMessageSink>(ARTICLE_MESSAGE_SINK_KEY))
            val binding = sink.bind(messages)
            onStopOrDispose { binding.close() }
        }
        ReadingPageTurnKeyboardScope(model.hasBody) {
            ArticleScreen(targetArticle, model, scrollState, onSwitchAnswer = onSwitchAnswer)
        }
    }
}
