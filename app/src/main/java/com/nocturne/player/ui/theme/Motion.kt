package com.nocturne.player.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

private val DefaultEmphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

object Motion {
    val SCREEN_ENTER_MS: Int get() = if (isPixelSkin) 170 else 340
    val SCREEN_EXIT_MS: Int get() = if (isPixelSkin) 130 else 280
    val FADE_IN_MS: Int get() = if (isPixelSkin) 100 else 240
    val FADE_OUT_MS: Int get() = if (isPixelSkin) 90 else 200
    val SHEET_ENTER_MS: Int get() = if (isPixelSkin) 180 else 320
    val SHEET_EXIT_MS: Int get() = if (isPixelSkin) 130 else 260

    val Emphasized: Easing
        get() = if (isPixelSkin) LinearEasing else DefaultEmphasized

    internal val slideDivisor: Int
        get() = if (isPixelSkin) 2 else 4
}

fun pushForwardTransform(): ContentTransform =
    (slideInHorizontally(
        animationSpec = tween(Motion.SCREEN_ENTER_MS, easing = Motion.Emphasized),
        initialOffsetX = { it / Motion.slideDivisor }
    ) + fadeIn(tween(Motion.FADE_IN_MS))) togetherWith
        (slideOutHorizontally(
            animationSpec = tween(Motion.SCREEN_EXIT_MS, easing = Motion.Emphasized),
            targetOffsetX = { -it / 10 }
        ) + fadeOut(tween(Motion.FADE_OUT_MS)))

fun pushBackTransform(): ContentTransform =
    (slideInHorizontally(
        animationSpec = tween(Motion.SCREEN_ENTER_MS, easing = Motion.Emphasized),
        initialOffsetX = { -it / 10 }
    ) + fadeIn(tween(Motion.FADE_IN_MS))) togetherWith
        (slideOutHorizontally(
            animationSpec = tween(Motion.SCREEN_EXIT_MS, easing = Motion.Emphasized),
            targetOffsetX = { it / Motion.slideDivisor }
        ) + fadeOut(tween(Motion.FADE_OUT_MS)))

fun lateralTransform(forward: Boolean): ContentTransform {
    val direction = if (forward) 1 else -1

    return (slideInHorizontally(
        animationSpec = tween(Motion.SCREEN_ENTER_MS, easing = Motion.Emphasized),
        initialOffsetX = { direction * it / 6 }
    ) + fadeIn(tween(Motion.FADE_IN_MS))) togetherWith
        (slideOutHorizontally(
            animationSpec = tween(Motion.SCREEN_EXIT_MS, easing = Motion.Emphasized),
            targetOffsetX = { -direction * it / 10 }
        ) + fadeOut(tween(Motion.FADE_OUT_MS)))
}

fun fadeThroughTransform(): ContentTransform =
    fadeIn(tween(Motion.FADE_IN_MS)) togetherWith
        fadeOut(tween(Motion.FADE_OUT_MS))

// Tab changes use the circular reveal drawn by CircularRevealContent.
fun tabRevealTransform(): ContentTransform =
    EnterTransition.None togetherWith ExitTransition.None
