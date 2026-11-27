package com.naveenapps.expensemanager.core.designsystem.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset

/**
 * Motion tokens — the single source of truth for how this app moves.
 *
 * Direction chosen for the product: **expressive**, but not everywhere. The rule that matters
 * (see §4.2 of `docs/analyse-fluidite-et-animations.md`) is that the bounce lives on *components*
 * the finger touches, while *screen changes* stay directional and short. A spring on a screen
 * transition reads as seasickness; a spring on a card press reads as responsiveness.
 *
 * Consequence: exactly three animation shapes are allowed here — a slide, a fade, and a spring.
 * Anything that needs a different curve should add a token to this file rather than call
 * `tween(...)` with ad-hoc numbers, otherwise the app ends up with thirty durations and no rhythm.
 */
object MotionDuration {
    /** Colour/alpha ticks that should be felt, not seen. */
    const val INSTANT = 100

    /** Dismissals and micro-feedback. */
    const val SHORT = 150

    /** Default for anything entering or leaving the foreground. */
    const val MEDIUM = 250

    /** Screen slides. Never longer: past ~300 ms navigation starts to feel slow. */
    const val LONG = 300
}

object MotionEasing {
    /** Emphasised decelerate: quick start, long soft landing. Entering content, screen pushes. */
    val emphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    /** Emphasised accelerate: slow start, fast exit. Content leaving, dismissals. */
    val emphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    /** Symmetric, neutral default for anything that is not explicitly expressive. */
    val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}

object MotionScale {
    /**
     * How far a card shrinks under the finger. Small on purpose: a pressed state is feedback,
     * not an effect. Anything below ~0.95 on a full-width card starts to look like the layout
     * itself is moving.
     */
    const val PRESSED = 0.97f
}

object MotionSpecs {
    /** Screen slides (horizontal offsets). Deliberately a tween, never a spring. */
    val slide: FiniteAnimationSpec<IntOffset> =
        tween(MotionDuration.LONG, easing = MotionEasing.emphasizedDecelerate)

    /** Standard fade for content appearing or disappearing. */
    val fade: FiniteAnimationSpec<Float> =
        tween(MotionDuration.MEDIUM, easing = MotionEasing.standard)

    /** Faster fade, used when something leaves to make room for something else. */
    val fadeQuick: FiniteAnimationSpec<Float> =
        tween(MotionDuration.SHORT, easing = MotionEasing.standard)

    /**
     * Press feedback (scale on cards, tiles, buttons). Short and bouncy on purpose: the whole
     * "expressive" direction is felt here, on the object the finger is touching.
     */
    val press: FiniteAnimationSpec<Float> =
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh)

    /**
     * List item placement (insertions, removals, reorders). Visible bounce, but not clownish:
     * below a damping ratio of ~0.7 a whole list starts to shimmer.
     */
    val placement: FiniteAnimationSpec<IntOffset> =
        spring(dampingRatio = 0.8f, stiffness = 380f)
}

/**
 * Ready-to-use screen transitions, so `NavHost` does not have to spell out animation curves.
 *
 * The shape: the incoming screen slides in from a fifth of the width while fading in, the outgoing
 * screen simply fades out (it does not slide away — two things sliding at once is what makes
 * hand-rolled navigation feel busy). Pop mirrors the push, so going back reads as "undoing" the
 * forward movement instead of being a different animation.
 */
object MotionTransitions {
    val screenEnter: EnterTransition =
        slideInHorizontally(initialOffsetX = { it / 5 }, animationSpec = MotionSpecs.slide) +
            fadeIn(MotionSpecs.fade)

    val screenExit: ExitTransition = fadeOut(MotionSpecs.fadeQuick)

    val screenPopEnter: EnterTransition = fadeIn(MotionSpecs.fade)

    val screenPopExit: ExitTransition =
        slideOutHorizontally(targetOffsetX = { it / 5 }, animationSpec = MotionSpecs.slide) +
            fadeOut(MotionSpecs.fadeQuick)
}
