//package com.swiftcommute.jclerning1.ui.components
//
//import androidx.compose.animation.core.Animatable
//import androidx.compose.animation.core.AnimationSpec
//import androidx.compose.animation.core.Spring
//import androidx.compose.animation.core.spring
//import androidx.compose.foundation.gestures.detectVerticalDragGestures
//import androidx.compose.foundation.layout.Box
//import androidx.compose.foundation.layout.BoxScope
//import androidx.compose.foundation.layout.fillMaxSize
//import androidx.compose.foundation.layout.fillMaxWidth
//import androidx.compose.foundation.layout.height
//import androidx.compose.foundation.layout.offset
//import androidx.compose.runtime.Composable
//import androidx.compose.runtime.Stable
//import androidx.compose.runtime.getValue
//import androidx.compose.runtime.mutableFloatStateOf
//import androidx.compose.runtime.remember
//import androidx.compose.runtime.rememberCoroutineScope
//import androidx.compose.runtime.setValue
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.geometry.Offset
//import androidx.compose.ui.graphics.graphicsLayer
//import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
//import androidx.compose.ui.input.nestedscroll.NestedScrollSource
//import androidx.compose.ui.input.nestedscroll.nestedScroll
//import androidx.compose.ui.input.pointer.pointerInput
//import androidx.compose.ui.input.pointer.util.VelocityTracker
//import androidx.compose.ui.platform.LocalDensity
//import androidx.compose.ui.unit.Dp
//import androidx.compose.ui.unit.IntOffset
//import androidx.compose.ui.unit.Velocity
//import androidx.compose.ui.unit.dp
//import kotlinx.coroutines.Job
//import kotlinx.coroutines.coroutineScope
//import kotlinx.coroutines.launch
//import kotlin.math.roundToInt
//
///**
// * Represents the two distinct states of the SlideToReveal panel.
// */
//enum class RevealValue {
//    /**
//     * The panel is fully expanded, showing the complete Reveal Content.
//     */
//    Expanded,
//
//    /**
//     * The panel is fully collapsed, hidden or pushed upward to show the Toolbar behind.
//     */
//    Collapsed
//}
//
///**
// * State holder that manages the drag offset, snaps, animations, and progress
// * for the SlideToReveal component.
// */
//@Stable
//class SlideToRevealState(
//    val maxRevealHeightPx: Float,
//    val minRevealHeightPx: Float,
//    initialValue: RevealValue = RevealValue.Expanded,
//    private val animationSpec: AnimationSpec<Float> = spring(
//        dampingRatio = Spring.DampingRatioNoBouncy,
//        stiffness = Spring.StiffnessLow
//    )
//) {
//    /**
//     * Total draggable distance of the panel.
//     */
//    val totalDistancePx = maxRevealHeightPx - minRevealHeightPx
//
//    /**
//     * Current vertical offset of the Reveal Content.
//     * Starts at 0f (Expanded) and goes down to -totalDistancePx (Collapsed).
//     */
//    var offset by mutableFloatStateOf(
//        if (initialValue == RevealValue.Expanded) 0f else -totalDistancePx
//    )
//        private set
//
//    /**
//     * A normalized progress value:
//     * - 0f = Fully Expanded
//     * - 1f = Fully Collapsed
//     */
//    val progress: Float
//        get() = if (totalDistancePx > 0f) {
//            (-offset / totalDistancePx).coerceIn(0f, 1f)
//        } else {
//            0f
//        }
//
//    /**
//     * Returns the target value based on the current progress.
//     */
//    val currentValue: RevealValue
//        get() = if (progress >= 0.5f) RevealValue.Collapsed else RevealValue.Expanded
//
//    val isExpanded: Boolean
//        get() = progress == 0f
//
//    val isCollapsed: Boolean
//        get() = progress == 1f
//
//    private var animationJob: Job? = null
//
//    /**
//     * Applies a delta drag displacement to the current offset, keeping it strictly in bounds.
//     * Stops any active snapping/collapse animations immediately.
//     */
//    fun dragBy(delta: Float) {
//        cancelActiveAnimation()
//        offset = (offset + delta).coerceIn(-totalDistancePx, 0f)
//    }
//
//    /**
//     * Snaps the panel to the closest state based on a 50% threshold.
//     */
//    suspend fun snapOnRelease() {
//        if (progress < 0.5f) {
//            animateTo(RevealValue.Expanded)
//        } else {
//            animateTo(RevealValue.Collapsed)
//        }
//    }
//
//    /**
//     * Snaps or animates depending on velocity direction.
//     * If fling velocity is high enough, we follow the velocity direction.
//     * Otherwise, we snap based on distance.
//     */
//    suspend fun snapWithVelocity(velocityY: Float) {
//        val velocityThreshold = 500f // pixels per second
//        if (velocityY < -velocityThreshold) {
//            // Flinging up -> Collapse
//            animateTo(RevealValue.Collapsed)
//        } else if (velocityY > velocityThreshold) {
//            // Flinging down -> Expand
//            animateTo(RevealValue.Expanded)
//        } else {
//            snapOnRelease()
//        }
//    }
//
//    /**
//     * Animates the offset to either Expanded or Collapsed state using the configured animation spec.
//     */
//    suspend fun animateTo(target: RevealValue) {
//        coroutineScope {
//            // Track and cancel previous animation context if a new animation is requested
//            val job = coroutineContext[Job]
//            cancelActiveAnimation()
//            animationJob = job
//
//            val targetOffset = when (target) {
//                RevealValue.Expanded -> 0f
//                RevealValue.Collapsed -> -totalDistancePx
//            }
//
//            val anim = Animatable(offset)
//            anim.animateTo(targetOffset, animationSpec) {
//                offset = this.value
//            }
//        }
//    }
//
//    private fun cancelActiveAnimation() {
//        animationJob?.cancel()
//        animationJob = null
//    }
//}
//
///**
// * Creates and remembers a [SlideToRevealState] across compositions.
// *
// * @param maxRevealHeight The height of the Reveal Content when fully expanded.
// * @param minRevealHeight The height of the Reveal Content when collapsed (usually matching the toolbar height).
// * @param initialValue The initial state of the panel (Expanded or Collapsed).
// * @param animationSpec Custom animation configuration for snap animations.
// */
//@Composable
//fun rememberSlideToRevealState(
//    maxRevealHeight: Dp,
//    minRevealHeight: Dp = 0.dp,
//    initialValue: RevealValue = RevealValue.Expanded,
//    animationSpec: AnimationSpec<Float> = spring(
//        dampingRatio = Spring.DampingRatioNoBouncy,
//        stiffness = Spring.StiffnessLow
//    )
//): SlideToRevealState {
//    val density = LocalDensity.current
//    val maxRevealHeightPx = with(density) { maxRevealHeight.toPx() }
//    val minRevealHeightPx = with(density) { minRevealHeight.toPx() }
//
//    return remember(maxRevealHeightPx, minRevealHeightPx, initialValue, animationSpec) {
//        SlideToRevealState(
//            maxRevealHeightPx = maxRevealHeightPx,
//            minRevealHeightPx = minRevealHeightPx,
//            initialValue = initialValue,
//            animationSpec = animationSpec
//        )
//    }
//}
//
///**
// * A beautiful, reusable Slide-to-Reveal layout container.
// *
// * @param state The state holder managing offsets and animations.
// * @param modifier The modifier for this container.
// * @param toolbar Content for the toolbar fixed at the top, which fades in.
// * @param revealContent Content for the draggable panel that offsets vertically.
// * @param contentBelow Content for the lower section that moves upwards under the panel.
// */
//@Composable
//fun SlideToRevealLayout(
//    state: SlideToRevealState,
//    modifier: Modifier = Modifier,
//    toolbar: @Composable BoxScope.() -> Unit,
//    revealContent: @Composable BoxScope.() -> Unit,
//    contentBelow: @Composable BoxScope.() -> Unit
//) {
//    val coroutineScope = rememberCoroutineScope()
//    val velocityTracker = remember { VelocityTracker() }
//
//    // Intercept scroll events on scrollable child lists and feed them to the SlideToRevealState.
//    val nestedScrollConnection = remember(state) {
//        object : NestedScrollConnection {
//            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
//                val delta = available.y
//                // If scrolling up (negative delta) and the toolbar is not yet fully collapsed, consume scroll
//                return if (delta < 0f && state.offset > -state.totalDistancePx) {
//                    val oldOffset = state.offset
//                    state.dragBy(delta)
//                    val consumed = state.offset - oldOffset
//                    Offset(0f, consumed)
//                } else {
//                    Offset.Zero
//                }
//            }
//
//            override fun onPostScroll(
//                consumed: Offset,
//                available: Offset,
//                source: NestedScrollSource
//            ): Offset {
//                val delta = available.y
//                // If scrolling down (positive delta), and the child didn't consume it, and we are not expanded, consume scroll
//                return if (delta > 0f && state.offset < 0f) {
//                    val oldOffset = state.offset
//                    state.dragBy(delta)
//                    val consumed = state.offset - oldOffset
//                    Offset(0f, consumed)
//                } else {
//                    Offset.Zero
//                }
//            }
//
//            override suspend fun onPreFling(available: Velocity): Velocity {
//                // Intercept flings to snap the toolbar state properly
//                state.snapWithVelocity(available.y)
//                return Velocity.Zero
//            }
//
//            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
//                state.snapWithVelocity(available.y)
//                return Velocity.Zero
//            }
//        }
//    }
//
//    Box(
//        modifier = modifier
//            .fillMaxSize()
//            .nestedScroll(nestedScrollConnection)
//    ) {
//        // 1. Content Below: slides up right underneath the Reveal Content.
//        // It starts at maxRevealHeight and translates up to minRevealHeight.
//        val density = LocalDensity.current
//        val maxRevealHeightDp = with(density) { state.maxRevealHeightPx.toDp() }
//        val minRevealHeightDp = with(density) { state.minRevealHeightPx.toDp() }
//
//        Box(
//            modifier = Modifier
//                .fillMaxSize()
//                .offset {
//                    IntOffset(
//                        x = 0,
//                        y = (state.maxRevealHeightPx + state.offset).roundToInt()
//                    )
//                }
//        ) {
//            contentBelow()
//        }
//
//        // 2. Fixed Toolbar: stays fixed at the top, fades in continuously starting from 50% progress.
//        // Formula: alpha increases from 0f to 1f linearly when progress goes from 0.5f to 1f.
//        val toolbarAlpha = ((state.progress - 0.5f) * 2f).coerceIn(0f, 1f)
//
//        Box(
//            modifier = Modifier
//                .fillMaxWidth()
//                .height(minRevealHeightDp)
//                .graphicsLayer {
//                    alpha = toolbarAlpha
//                }
//        ) {
//            toolbar()
//        }
//
//        // 3. Draggable Reveal Content: placed at the top, moves vertically based on the offset.
//        Box(
//            modifier = Modifier
//                .fillMaxWidth()
//                .height(maxRevealHeightDp)
//                .offset {
//                    IntOffset(x = 0, y = state.offset.roundToInt())
//                }
//                .pointerInput(state.totalDistancePx) {
//                    detectVerticalDragGestures(
//                        onDragStart = {
//                            velocityTracker.resetTracking()
//                        },
//                        onDragEnd = {
//                            val velocity = velocityTracker.calculateVelocity().y
//                            coroutineScope.launch {
//                                state.snapWithVelocity(velocity)
//                            }
//                            velocityTracker.resetTracking()
//                        },
//                        onDragCancel = {
//                            coroutineScope.launch {
//                                state.snapOnRelease()
//                            }
//                            velocityTracker.resetTracking()
//                        },
//                        onVerticalDrag = { change, dragAmount ->
//                            change.consume()
//                            velocityTracker.addPosition(change.uptimeMillis, change.position)
//                            state.dragBy(dragAmount)
//                        }
//                    )
//                }
//        ) {
//            revealContent()
//        }
//    }
//}
