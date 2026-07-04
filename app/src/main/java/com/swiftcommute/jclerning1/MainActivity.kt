package com.swiftcommute.jclerning1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.swiftcommute.jclerning1.ui.theme.JCLerning1Theme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JCLerning1Theme {
                ScrollRevealScreen()
            }
        }
    }
}

@Composable
fun ScrollRevealScreen() {
    val density = LocalDensity.current
    val lazyListState = rememberLazyListState()

    // Total height of the reveal area including paddings/margins and status bar top padding.
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val revealItemHeight = 132.dp + statusBarPadding
    val revealItemHeightPx = with(density) { revealItemHeight.toPx() }

    // Start collapsed so the user sees it as full screen initially
    var headerOffsetPx by remember(revealItemHeightPx) { mutableStateOf(-revealItemHeightPx) }

    val coroutineScope = rememberCoroutineScope()
    var snapJob by remember { mutableStateOf<Job?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    // Track whether a drag started when the header was already fully open
    var isDragging by remember { mutableStateOf(false) }
    var gestureStartedWithHeaderOpen by remember { mutableStateOf(false) }

    // Limits for dragging
    val stretchLimit = 100.dp
    val stretchLimitPx = with(density) { stretchLimit.toPx() }
    val triggerThresholdPx = stretchLimitPx * 0.7f

    val nestedScrollConnection = remember(revealItemHeightPx, isLoading, gestureStartedWithHeaderOpen) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isLoading) return Offset.Zero

                // Cancel any ongoing snap animation when a new scroll drag starts
                snapJob?.cancel()

                if (source == NestedScrollSource.Drag && !isDragging) {
                    isDragging = true
                    gestureStartedWithHeaderOpen = (headerOffsetPx >= -1f)
                }

                val maxLimitPx = if (gestureStartedWithHeaderOpen) stretchLimitPx else 0f
                val delta = available.y

                // Scrolling up (delta < 0) -> collapse the header
                return if (delta < 0f) {
                    val oldOffset = headerOffsetPx
                    headerOffsetPx = (headerOffsetPx + delta).coerceIn(-revealItemHeightPx, maxLimitPx)
                    val consumed = headerOffsetPx - oldOffset
                    Offset(0f, consumed)
                } else {
                    Offset.Zero
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (isLoading) return Offset.Zero

                if (source == NestedScrollSource.Drag && !isDragging) {
                    isDragging = true
                    gestureStartedWithHeaderOpen = (headerOffsetPx >= -1f)
                }

                val maxLimitPx = if (gestureStartedWithHeaderOpen) stretchLimitPx else 0f
                val delta = available.y

                // Scrolling down (delta > 0) -> expand the header
                // Only expand when the user is explicitly dragging (stretching) the UI, not from flings
                return if (delta > 0f && source == NestedScrollSource.Drag) {
                    val oldOffset = headerOffsetPx
                    headerOffsetPx = (headerOffsetPx + delta).coerceIn(-revealItemHeightPx, maxLimitPx)
                    val consumedOffset = headerOffsetPx - oldOffset
                    Offset(0f, consumedOffset)
                } else {
                    Offset.Zero
                }
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                isDragging = false
                if (isLoading) return super.onPostFling(consumed, available)

                if (gestureStartedWithHeaderOpen) {
                    // Stretched starting from expanded -> trigger loading if past threshold
                    val isStretchedPastThreshold = headerOffsetPx >= triggerThresholdPx

                    if (isStretchedPastThreshold) {
                        isLoading = true
                        snapJob = coroutineScope.launch {
                            // First animate the stretch down back to fully open (0f) to hold during loading
                            animate(
                                initialValue = headerOffsetPx,
                                targetValue = 0f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            ) { value, _ ->
                                headerOffsetPx = value
                            }
                            delay(2000)
                            isLoading = false
                            // Then collapse back to hidden
                            animate(
                                initialValue = headerOffsetPx,
                                targetValue = -revealItemHeightPx,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            ) { value, _ ->
                                headerOffsetPx = value
                            }
                        }
                    } else {
                        // Snap back to fully expanded (open)
                        snapJob = coroutineScope.launch {
                            animate(
                                initialValue = headerOffsetPx,
                                targetValue = 0f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            ) { value, _ ->
                                headerOffsetPx = value
                            }
                        }
                    }
                } else {
                    // Dragged starting from collapsed -> snap to fully expanded (0f) if dragged past threshold, else collapsed
                    val targetOffset = if (headerOffsetPx < -revealItemHeightPx / 2f) {
                        -revealItemHeightPx
                    } else {
                        0f
                    }

                    snapJob = coroutineScope.launch {
                        animate(
                            initialValue = headerOffsetPx,
                            targetValue = targetOffset,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ) { value, _ ->
                            headerOffsetPx = value
                        }
                    }
                }

                return super.onPostFling(consumed, available)
            }
        }
    }

    // progress goes from 0f (fully expanded) to 1f (fully collapsed)
    val progress = (headerOffsetPx / -revealItemHeightPx).coerceIn(0f, 1f)

    val currentPadding = (12 * (1f - progress)).dp
    val currentRoundness = (50 * (1f - progress)).dp
    val currentHeaderOffsetDp = with(density) { headerOffsetPx.toDp() }

    // revealPercent goes from 0f (fully collapsed) to 1f (fully expanded)
    val revealPercent = 1f - progress
    // Fading phase: reveal from 0% to 50% (alpha goes from 1f down to 0f)
    val toolbarAlpha = (1f - (revealPercent / 0.5f)).coerceIn(0f, 1f)
    // Size decreasing phase: reveal from 50% to 80% (height factor goes from 1f down to 0f)
    val toolbarHeightFactor = (1f - (revealPercent - 0.5f) / 0.3f).coerceIn(0f, 1f)

    // Translate the Reveal Item offset (negative only)
    val currentTranslationY = headerOffsetPx.coerceAtMost(0f)

    // Sizing of the Reveal Item Box (shrinks when collapsing, stable when stretching)
    val revealItemBoxHeight = if (headerOffsetPx > 0f) {
        revealItemHeight
    } else {
        revealItemHeight + currentHeaderOffsetDp
    }

    // Loading indicator height (instant during stretch, animated on loading/dismiss)
    val loadingHeight = if (isLoading) {
        val animHeight by animateDpAsState(
            targetValue = 80.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        )
        animHeight
    } else if (headerOffsetPx > 0f) {
        with(density) { headerOffsetPx.toDp() }
    } else {
        val animHeight by animateDpAsState(
            targetValue = 0.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        )
        animHeight
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = Color.LightGray)
            .nestedScroll(nestedScrollConnection)
    ) {

        // LOADING
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(loadingHeight)
                .background(color = Color.LightGray)
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        // REVEAL ITEM
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(revealItemBoxHeight)
                .background(color = Color.LightGray)
                .clipToBounds()
        ) {
            // Translate the content wrapper at 1:1 speed
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = currentTranslationY
                    },
                contentAlignment = Alignment.Center
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    items(3) {
                        Box(
                            modifier = Modifier
                                .width(150.dp)
                                .height(100.dp)
                                .background(
                                    color = Color.White,
                                    shape = RoundedCornerShape(12.dp)
                                )
                        )
                    }
                }
            }
        }

        // MAIN CONTENT
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = currentPadding, end = currentPadding)
                .background(
                    color = Color.White,
                    shape = RoundedCornerShape(
                        topStart = currentRoundness,
                        topEnd = currentRoundness
                    )
                )
        ) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {

                item {
                    val baseHeight = 56.dp
                    val animatedHeight = baseHeight * toolbarHeightFactor
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(animatedHeight)
                            .graphicsLayer {
                                alpha = toolbarAlpha
                            }
                            .clipToBounds()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .height(baseHeight),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            // Leading Icon
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.Black // Change as needed
                            )

                            Spacer(modifier = Modifier.weight(1f))

                            // Trailing Icon 1
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = Color.Black
                            )

                            // Trailing Icon 2
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More",
                                tint = Color.Black
                            )
                        }
                    }
                }

                items(20) { index ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {}
                }
            }
        }
    }
}

