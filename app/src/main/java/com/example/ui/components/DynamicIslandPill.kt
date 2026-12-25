package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.BluetoothAlertInfo
import com.example.core.model.CallAlertInfo
import com.example.core.model.ChargingInfo
import com.example.core.model.IslandConfig
import com.example.core.model.IslandExpansionMode
import com.example.core.model.IslandNotificationInfo
import com.example.core.model.IslandOverlayContent
import com.example.core.model.MediaTrackInfo
import com.example.core.model.NotificationQuickAction
import com.example.core.model.RingerState
import com.example.core.model.TimerState
import com.example.core.model.VolumeAlertInfo
import com.example.ui.theme.AmberTimer
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.GlacialCyan
import com.example.ui.theme.IslandPureBlack
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RoseAlert

/**
 * Shared iOS 26 Liquid Glass Dynamic Island capsule.
 * Supports Split Dual-Bubble mode, WhatsApp inline RemoteInput Quick Reply,
 * Incoming/Ongoing Calls, Bluetooth Earbuds HUD, Volume HUD, Media, Charging, Timer, and Ringer.
 */
@Composable
fun DynamicIslandPill(
    config: IslandConfig,
    content: IslandOverlayContent,
    expansionMode: IslandExpansionMode,
    onTap: () -> Unit,
    secondaryContent: IslandOverlayContent? = null,
    onSecondaryTap: () -> Unit = {},
    onLongPress: () -> Unit = {},
    onSwipeUpDismiss: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onSkipNext: () -> Unit = {},
    onSkipPrevious: () -> Unit = {},
    onSeekTo: (Long) -> Unit = {},
    onOpenNotification: (IslandNotificationInfo) -> Unit = {},
    onDismissNotification: () -> Unit = {},
    onExecuteAction: (NotificationQuickAction) -> Unit = {},
    onSendReply: (NotificationQuickAction, String) -> Unit = { _, _ -> },
    onReplyModeChanged: (Boolean) -> Unit = {},
    onAnswerCall: (CallAlertInfo) -> Unit = {},
    onDeclineCall: (CallAlertInfo) -> Unit = {},
    onOpenCall: (CallAlertInfo) -> Unit = {},
    onTimerToggle: () -> Unit = {},
    onTimerStop: () -> Unit = {},
    maxExpandedWidthDp: Float = 368f,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    var replyBoxOpen by remember(content) { mutableStateOf(false) }
    var replyText by remember(content) { mutableStateOf("") }

    LaunchedEffect(expansionMode) {
        if (expansionMode == IslandExpansionMode.COMPACT && replyBoxOpen) {
            replyBoxOpen = false
            replyText = ""
            onReplyModeChanged(false)
        }
    }

    val scale = config.scale
    val isExpanded = expansionMode == IslandExpansionMode.EXPANDED && content !is IslandOverlayContent.Idle
    val showSplitBubble = !isExpanded && config.splitIslandEnabled && secondaryContent != null

    val targetWidthDp: Dp = remember(config, content, isExpanded, showSplitBubble, maxExpandedWidthDp) {
        if (isExpanded) {
            val base = when (content) {
                is IslandOverlayContent.Media -> 352f
                is IslandOverlayContent.Notification -> 352f
                is IslandOverlayContent.Call -> 352f
                is IslandOverlayContent.Bluetooth -> 300f
                is IslandOverlayContent.Charging -> 296f
                is IslandOverlayContent.Timer -> 318f
                is IslandOverlayContent.Volume -> 290f
                is IslandOverlayContent.Ringer -> 240f
                IslandOverlayContent.Idle -> config.compactWidthDp
            }
            (base * config.expandedWidthScale).coerceIn(220f, maxExpandedWidthDp).dp
        } else {
            val base = when (content) {
                is IslandOverlayContent.Idle -> config.compactWidthDp
                is IslandOverlayContent.Media -> if (showSplitBubble) config.compactWidthDp + 22f else maxOf(config.compactWidthDp + 58f, 184f)
                is IslandOverlayContent.Notification -> if (showSplitBubble) config.compactWidthDp + 28f else maxOf(config.compactWidthDp + 64f, 190f)
                is IslandOverlayContent.Call -> maxOf(config.compactWidthDp + 68f, 194f)
                is IslandOverlayContent.Bluetooth -> maxOf(config.compactWidthDp + 56f, 182f)
                is IslandOverlayContent.Volume -> maxOf(config.compactWidthDp + 64f, 190f)
                is IslandOverlayContent.Charging -> maxOf(config.compactWidthDp + 48f, 174f)
                is IslandOverlayContent.Timer -> if (showSplitBubble) config.compactWidthDp + 28f else maxOf(config.compactWidthDp + 56f, 182f)
                is IslandOverlayContent.Ringer -> maxOf(config.compactWidthDp + 44f, 170f)
            }
            (base * scale).coerceIn(72f, maxExpandedWidthDp - if (showSplitBubble) 46f else 0f).dp
        }
    }

    val targetHeightDp: Dp = remember(config, content, isExpanded, replyBoxOpen) {
        if (isExpanded) {
            when (content) {
                is IslandOverlayContent.Media -> 160f
                is IslandOverlayContent.Notification -> {
                    val hasActions = content.item.actions.isNotEmpty()
                    when {
                        replyBoxOpen -> 166f
                        hasActions -> 144f
                        else -> 108f
                    }
                }
                is IslandOverlayContent.Call -> 94f
                is IslandOverlayContent.Bluetooth -> 78f
                is IslandOverlayContent.Charging -> 78f
                is IslandOverlayContent.Volume -> 68f
                is IslandOverlayContent.Timer -> 90f
                is IslandOverlayContent.Ringer -> 62f
                IslandOverlayContent.Idle -> config.compactHeightDp
            }.dp
        } else {
            (config.compactHeightDp * scale).coerceIn(24f, 58f).dp
        }
    }

    val targetRadiusDp: Dp = remember(config, isExpanded, content) {
        if (isExpanded) {
            when (content) {
                is IslandOverlayContent.Media -> 38f
                is IslandOverlayContent.Notification -> 32f
                is IslandOverlayContent.Call -> 36f
                is IslandOverlayContent.Charging -> 34f
                is IslandOverlayContent.Timer -> 36f
                else -> 30f
            }.dp
        } else {
            (config.cornerRadiusDp * scale).coerceIn(10f, 34f).dp
        }
    }

    // Authentic iOS fluid spring physics (interruptible, slight liquid overshoot)
    val animatedWidth by animateDpAsState(
        targetValue = targetWidthDp,
        animationSpec = spring(dampingRatio = 0.67f, stiffness = 365f),
        label = "island_width"
    )
    val animatedHeight by animateDpAsState(
        targetValue = targetHeightDp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 400f),
        label = "island_height"
    )
    val animatedRadius by animateDpAsState(
        targetValue = targetRadiusDp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "island_radius"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 580f),
        label = "island_press_scale"
    )

    val rawAccent = when (content) {
        is IslandOverlayContent.Media -> content.track.accentColor
        is IslandOverlayContent.Notification -> content.item.accentColor
        is IslandOverlayContent.Call -> if (content.info.isOngoing) EmeraldCharge else Color(0xFF34D399)
        is IslandOverlayContent.Bluetooth -> if (content.info.connected) GlacialCyan else Color(0xFF94A3B8)
        is IslandOverlayContent.Volume -> if (content.info.isMuted) RoseAlert else Color(0xFFE2E8F0)
        is IslandOverlayContent.Charging -> EmeraldCharge
        is IslandOverlayContent.Timer -> AmberTimer
        is IslandOverlayContent.Ringer -> when (content.state) {
            RingerState.SILENT -> RoseAlert
            RingerState.VIBRATE -> AmberTimer
            RingerState.NORMAL -> GlacialCyan
        }
        IslandOverlayContent.Idle -> GlacialCyan
    }

    val activeAccent by animateColorAsState(
        targetValue = if (config.dynamicAccentGlow) rawAccent else Color.White,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "island_accent"
    )

    val shape = RoundedCornerShape(animatedRadius)
    val glassAlpha = (0.35f + 0.65f * config.glassIntensity).coerceIn(0.25f, 1f)
    val isAlertLit = content !is IslandOverlayContent.Idle

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .testTag("dynamic_island_pill")
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    if (dragAccumulator < 0f) {
                        translationY = dragAccumulator.coerceAtLeast(-24f)
                    }
                }
                .drawBehind {
                    if (isAlertLit && config.dynamicAccentGlow) {
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    activeAccent.copy(alpha = (if (isExpanded) 0.28f else 0.22f) * glassAlpha),
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.maxDimension * 0.68f
                            ),
                            topLeft = Offset(-10.dp.toPx(), -6.dp.toPx()),
                            size = Size(size.width + 20.dp.toPx(), size.height + 14.dp.toPx()),
                            cornerRadius = CornerRadius(animatedRadius.toPx() + 10.dp.toPx())
                        )
                    }
                }
                .size(width = animatedWidth, height = animatedHeight)
                .clip(shape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0D14).copy(alpha = 0.96f),
                            IslandPureBlack,
                            IslandPureBlack
                        )
                    ),
                    shape = shape
                )
                .border(
                    width = if (isExpanded) 1.15.dp else 0.95.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (if (isAlertLit) 0.44f else 0.24f) * glassAlpha),
                            activeAccent.copy(alpha = (if (isAlertLit) 0.56f else 0.14f) * glassAlpha),
                            Color.White.copy(alpha = 0.08f * glassAlpha),
                            activeAccent.copy(alpha = (if (isAlertLit) 0.28f else 0.06f) * glassAlpha)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(600f, 300f)
                    ),
                    shape = shape
                )
                .specularOrbitBorder(
                    active = isAlertLit && config.dynamicAccentGlow,
                    cornerRadius = animatedRadius,
                    accentColor = activeAccent,
                    strokeWidth = 1.dp
                )
                .pointerInput(config.swipeToDismiss, content, isExpanded, replyBoxOpen) {
                    detectTapGestures(
                        onPress = {
                            if (!replyBoxOpen) isPressed = true
                            tryAwaitRelease()
                            isPressed = false
                        },
                        onTap = {
                            if (replyBoxOpen) return@detectTapGestures
                            when {
                                isExpanded && content is IslandOverlayContent.Notification -> onOpenNotification(content.item)
                                isExpanded && content is IslandOverlayContent.Call -> onOpenCall(content.info)
                                else -> onTap()
                            }
                        },
                        onLongPress = {
                            if (!replyBoxOpen) onLongPress()
                        }
                    )
                }
                .pointerInput(config.swipeToDismiss, content, replyBoxOpen) {
                    if (config.swipeToDismiss && !replyBoxOpen) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragAccumulator < -28f) {
                                    onSwipeUpDismiss()
                                }
                                dragAccumulator = 0f
                            },
                            onDragCancel = { dragAccumulator = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragAccumulator = (dragAccumulator + dragAmount).coerceAtMost(0f)
                            }
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Subtle top glass meniscus specular highlight inside the capsule
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.28f * glassAlpha),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.16f, 1.dp.toPx()),
                            end = Offset(size.width * 0.84f, 1.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
            )

            AnimatedContent(
                targetState = Triple(content, isExpanded, replyBoxOpen),
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220, delayMillis = 50)) +
                        scaleIn(
                            initialScale = 0.90f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
                        )).togetherWith(
                        fadeOut(animationSpec = tween(140)) +
                            scaleOut(targetScale = 0.92f, animationSpec = tween(140))
                    )
                },
                label = "island_inner_content"
            ) { (state, expanded, isReplying) ->
                when (state) {
                    is IslandOverlayContent.Idle -> IdlePillContent(config = config)
                    is IslandOverlayContent.Media -> {
                        if (expanded) {
                            MediaExpandedContent(
                                track = state.track,
                                config = config,
                                accent = activeAccent,
                                onPlayPause = onPlayPause,
                                onSkipNext = onSkipNext,
                                onSkipPrevious = onSkipPrevious,
                                onSeekTo = onSeekTo
                            )
                        } else {
                            MediaCompactContent(
                                track = state.track,
                                config = config,
                                accent = activeAccent,
                                compactSplit = showSplitBubble
                            )
                        }
                    }
                    is IslandOverlayContent.Notification -> {
                        if (expanded) {
                            NotificationExpandedContent(
                                item = state.item,
                                accent = activeAccent,
                                replyBoxOpen = isReplying,
                                replyText = replyText,
                                onReplyTextChange = { replyText = it },
                                onOpenReply = {
                                    replyBoxOpen = true
                                    onReplyModeChanged(true)
                                },
                                onCancelReply = {
                                    replyBoxOpen = false
                                    replyText = ""
                                    onReplyModeChanged(false)
                                },
                                onSendReply = { action ->
                                    val msg = replyText.trim()
                                    if (msg.isNotEmpty()) {
                                        onSendReply(action, msg)
                                        replyBoxOpen = false
                                        replyText = ""
                                        onReplyModeChanged(false)
                                    }
                                },
                                onExecuteAction = onExecuteAction,
                                onDismiss = onDismissNotification
                            )
                        } else {
                            NotificationCompactContent(item = state.item, accent = activeAccent)
                        }
                    }
                    is IslandOverlayContent.Call -> {
                        if (expanded) {
                            CallExpandedContent(
                                info = state.info,
                                onAnswer = { onAnswerCall(state.info) },
                                onDecline = { onDeclineCall(state.info) }
                            )
                        } else {
                            CallCompactContent(info = state.info)
                        }
                    }
                    is IslandOverlayContent.Bluetooth -> {
                        BluetoothContent(info = state.info, expanded = expanded, accent = activeAccent)
                    }
                    is IslandOverlayContent.Volume -> {
                        VolumeContent(info = state.info, expanded = expanded, accent = activeAccent)
                    }
                    is IslandOverlayContent.Charging -> {
                        if (expanded) ChargingExpandedContent(info = state.info)
                        else ChargingCompactContent(info = state.info)
                    }
                    is IslandOverlayContent.Timer -> {
                        if (expanded) {
                            TimerExpandedContent(timer = state.timer, onToggle = onTimerToggle, onStop = onTimerStop)
                        } else {
                            TimerCompactContent(timer = state.timer)
                        }
                    }
                    is IslandOverlayContent.Ringer -> {
                        RingerContent(state = state.state, expanded = expanded, accent = activeAccent)
                    }
                }
            }
        }

        // Authentic iOS Split Dual-Bubble Satellite Pill
        AnimatedVisibility(
            visible = showSplitBubble && secondaryContent != null,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.35f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f)
            ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.35f, animationSpec = tween(150))
        ) {
            val bubbleSize = (config.compactHeightDp * scale).coerceIn(28f, 52f).dp
            val secAccent = when (secondaryContent) {
                is IslandOverlayContent.Timer -> AmberTimer
                is IslandOverlayContent.Media -> secondaryContent.track.accentColor
                is IslandOverlayContent.Charging -> EmeraldCharge
                else -> GlacialCyan
            }
            Box(
                modifier = Modifier
                    .size(bubbleSize)
                    .clip(CircleShape)
                    .background(IslandPureBlack)
                    .border(
                        width = 0.95.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.38f * glassAlpha),
                                secAccent.copy(alpha = 0.52f * glassAlpha)
                            )
                        ),
                        shape = CircleShape
                    )
                    .testTag("dynamic_island_split_bubble")
                    .clickable(onClick = onSecondaryTap),
                contentAlignment = Alignment.Center
            ) {
                when (secondaryContent) {
                    is IslandOverlayContent.Timer -> {
                        val prog = if (secondaryContent.timer.totalSeconds > 0) {
                            (secondaryContent.timer.remainingSeconds.toFloat() / secondaryContent.timer.totalSeconds).coerceIn(0f, 1f)
                        } else 0f
                        Canvas(modifier = Modifier.size(bubbleSize * 0.56f)) {
                            drawArc(
                                color = AmberTimer.copy(alpha = 0.25f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = AmberTimer,
                                startAngle = -90f,
                                sweepAngle = 360f * prog,
                                useCenter = false,
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                    is IslandOverlayContent.Media -> {
                        AlbumArtThumb(
                            track = secondaryContent.track,
                            size = bubbleSize * 0.68f,
                            cornerRadius = bubbleSize,
                            accent = secAccent
                        )
                    }
                    is IslandOverlayContent.Charging -> {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Mengisi daya",
                            tint = EmeraldCharge,
                            modifier = Modifier.size(bubbleSize * 0.5f)
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun IdlePillContent(config: IslandConfig) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1D3557).copy(alpha = 0.72f * config.glassIntensity + 0.15f),
                            Color(0xFF0A0F1A)
                        )
                    )
                )
                .border(0.6.dp, Color.White.copy(alpha = 0.14f), CircleShape)
        )
    }
}

@Composable
private fun MediaCompactContent(
    track: MediaTrackInfo,
    config: IslandConfig,
    accent: Color,
    compactSplit: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        AlbumArtThumb(
            track = track,
            size = 24.dp,
            cornerRadius = 7.dp,
            accent = accent
        )
        if (!compactSplit) {
            Spacer(Modifier.width(6.dp))
        }
        AudioWaveformVisualizer(
            isPlaying = track.isPlaying,
            accentColor = accent,
            style = config.waveformStyle
        )
    }
}

@Composable
private fun MediaExpandedContent(
    track: MediaTrackInfo,
    config: IslandConfig,
    accent: Color,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit
) {
    val progress = remember(track.positionMs, track.durationMs) {
        if (track.durationMs > 0L) (track.positionMs.toFloat() / track.durationMs).coerceIn(0f, 1f)
        else 0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArtThumb(track = track, size = 50.dp, cornerRadius = 14.dp, accent = accent)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = track.artist,
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.5.sp,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            AudioWaveformVisualizer(
                isPlaying = track.isPlaying,
                accentColor = accent,
                style = config.waveformStyle
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .pointerInput(track.durationMs) {
                        if (track.durationMs > 0L) {
                            detectTapGestures { offset ->
                                val ratio = (offset.x / size.width).coerceIn(0f, 1f)
                                onSeekTo((track.durationMs * ratio).toLong())
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accent.copy(alpha = 0.85f), Color.White.copy(alpha = 0.95f))
                                )
                            )
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatMillis(track.positionMs),
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.56f)
                )
                Text(
                    text = if (track.durationMs > 0L) "-${formatMillis((track.durationMs - track.positionMs).coerceAtLeast(0L))}" else track.appName,
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.56f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onSkipPrevious, modifier = Modifier.testTag("island_prev_btn")) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.cd_prev_track),
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .testTag("island_play_pause_btn")
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (track.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            IconButton(onClick = onSkipNext, modifier = Modifier.testTag("island_next_btn")) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.cd_next_track),
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun AlbumArtThumb(
    track: MediaTrackInfo,
    size: Dp,
    cornerRadius: Dp,
    accent: Color
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (track.albumArt != null && !track.albumArt.isRecycled) {
        Image(
            bitmap = track.albumArt.asImageBitmap(),
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(shape)
                .border(0.6.dp, Color.White.copy(alpha = 0.22f), shape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.35f))))
                .border(0.6.dp, Color.White.copy(alpha = 0.28f), shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = track.appName,
                tint = Color.White,
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}

@Composable
private fun NotificationCompactContent(
    item: IslandNotificationInfo,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        NotificationAvatarBadge(item = item, accent = accent, size = 22.dp)
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accent)
        )
    }
}

@Composable
private fun NotificationExpandedContent(
    item: IslandNotificationInfo,
    accent: Color,
    replyBoxOpen: Boolean,
    replyText: String,
    onReplyTextChange: (String) -> Unit,
    onOpenReply: () -> Unit,
    onCancelReply: () -> Unit,
    onSendReply: (NotificationQuickAction) -> Unit,
    onExecuteAction: (NotificationQuickAction) -> Unit,
    onDismiss: () -> Unit
) {
    val replyAction = item.replyAction
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(replyBoxOpen) {
        if (replyBoxOpen) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotificationAvatarBadge(item = item, accent = accent, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.appName.uppercase(),
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                        color = accent,
                        maxLines = 1
                    )
                    Text(
                        text = "• Baru saja",
                        fontFamily = PlusJakartaSans,
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.48f)
                    )
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = item.title,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.text.isNotEmpty()) {
                    Text(
                        text = if (item.isSensitive) "Konten sensitif disembunyikan" else item.text,
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.5.sp,
                        color = Color.White.copy(alpha = 0.74f),
                        maxLines = if (item.actions.isNotEmpty() || replyBoxOpen) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = if (replyBoxOpen) onCancelReply else onDismiss,
                modifier = Modifier.testTag("island_notif_dismiss_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_dismiss),
                    tint = Color.White.copy(alpha = 0.68f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        if (replyBoxOpen && replyAction != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(0.8.dp, accent.copy(alpha = 0.55f), CircleShape)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (replyText.isEmpty()) {
                        Text(
                            text = "Balas ${item.senderName ?: item.title}...",
                            fontFamily = PlusJakartaSans,
                            fontSize = 12.5.sp,
                            color = Color.White.copy(alpha = 0.42f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = replyText,
                        onValueChange = onReplyTextChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSans,
                            fontSize = 13.sp,
                            color = Color.White
                        ),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onSendReply(replyAction) }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("island_reply_input")
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .testTag("island_reply_send_btn")
                        .clickable { onSendReply(replyAction) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Kirim balasan",
                        tint = Color.Black,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        } else if (item.actions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item.actions.take(2).forEach { action ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (action.isReply) accent.copy(alpha = 0.24f)
                                else Color.White.copy(alpha = 0.12f)
                            )
                            .border(
                                0.7.dp,
                                if (action.isReply) accent.copy(alpha = 0.55f)
                                else Color.White.copy(alpha = 0.18f),
                                CircleShape
                            )
                            .clickable {
                                if (action.isReply) onOpenReply()
                                else onExecuteAction(action)
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (action.isReply) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = action.label,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = action.label,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = if (action.isReply) accent else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationAvatarBadge(
    item: IslandNotificationInfo,
    accent: Color,
    size: Dp
) {
    val bmp = item.displayAvatar
    if (bmp != null && !bmp.isRecycled) {
        Box(modifier = Modifier.size(size)) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            )
            // Tiny app corner badge when showing a real contact avatar
            if (item.senderAvatar != null && item.appIcon != null && !item.appIcon.isRecycled && size >= 36.dp) {
                Image(
                    bitmap = item.appIcon.asImageBitmap(),
                    contentDescription = item.appName,
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .border(1.2.dp, IslandPureBlack, CircleShape)
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.25f))
                .border(0.8.dp, accent.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Notifications,
                contentDescription = item.appName,
                tint = accent,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
private fun CallCompactContent(info: CallAlertInfo) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = "Panggilan",
                tint = EmeraldCharge,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = info.callerName.take(8),
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                color = EmeraldCharge,
                maxLines = 1
            )
        }
        AudioWaveformVisualizer(isPlaying = true, accentColor = EmeraldCharge)
    }
}

@Composable
private fun CallExpandedContent(
    info: CallAlertInfo,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            if (info.avatar != null && !info.avatar.isRecycled) {
                Image(
                    bitmap = info.avatar.asImageBitmap(),
                    contentDescription = info.callerName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .border(1.dp, EmeraldCharge.copy(alpha = 0.55f), CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(EmeraldCharge.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, tint = EmeraldCharge)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = info.statusText,
                    fontFamily = PlusJakartaSans,
                    fontSize = 11.sp,
                    color = EmeraldCharge
                )
                Text(
                    text = info.callerName,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(RoseAlert)
                    .testTag("island_call_decline_btn")
                    .clickable(onClick = onDecline),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CallEnd, contentDescription = "Tolak panggilan", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            if (!info.isOngoing && info.answerIntent != null) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(EmeraldCharge)
                        .testTag("island_call_answer_btn")
                        .clickable(onClick = onAnswer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = "Terima panggilan", tint = Color.Black, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun BluetoothContent(
    info: BluetoothAlertInfo,
    expanded: Boolean,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (expanded) 18.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(if (expanded) 40.dp else 22.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (info.connected) Icons.Rounded.Headphones else Icons.Rounded.BluetoothDisabled,
                    contentDescription = "Bluetooth",
                    tint = accent,
                    modifier = Modifier.size(if (expanded) 20.dp else 14.dp)
                )
            }
            if (expanded) {
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = info.deviceName,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (info.connected) "Terhubung via Bluetooth" else "Terputus",
                        fontFamily = PlusJakartaSans,
                        fontSize = 11.5.sp,
                        color = accent
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.Rounded.Bluetooth,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun VolumeContent(
    info: VolumeAlertInfo,
    expanded: Boolean,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (expanded) 18.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (info.isMuted) Icons.AutoMirrored.Rounded.VolumeMute else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = "Volume",
            tint = accent,
            modifier = Modifier.size(if (expanded) 20.dp else 15.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(if (expanded) 7.dp else 5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f))
        ) {
            val animRatio by animateFloatAsState(
                targetValue = info.ratio,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                label = "volume_ratio"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(animRatio)
                    .height(if (expanded) 7.dp else 5.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        Text(
            text = "${(info.ratio * 100).toInt()}%",
            fontFamily = JetBrainsMono,
            fontSize = if (expanded) 12.sp else 10.sp,
            color = accent
        )
    }
}

@Composable
private fun ChargingCompactContent(info: ChargingInfo) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(
            imageVector = if (info.isFastCharging) Icons.Rounded.Bolt else Icons.Rounded.BatteryChargingFull,
            contentDescription = "Mengisi daya",
            tint = EmeraldCharge,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "${info.percent}%",
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = EmeraldCharge
        )
    }
}

@Composable
private fun ChargingExpandedContent(info: ChargingInfo) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(EmeraldCharge.copy(alpha = 0.20f))
                    .border(0.8.dp, EmeraldCharge.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = "Daya", tint = EmeraldCharge, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = if (info.isFastCharging) "Pengisian Cepat" else "Mengisi Daya",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color.White
                )
                Text(
                    text = if (info.isPluggedAc) "Adaptor Daya AC" else "Daya USB",
                    fontFamily = PlusJakartaSans,
                    fontSize = 11.5.sp,
                    color = Color.White.copy(alpha = 0.58f)
                )
            }
        }
        OdometerText(
            text = "${info.percent}%",
            style = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
            color = EmeraldCharge
        )
    }
}

@Composable
private fun TimerCompactContent(timer: TimerState) {
    val progress = remember(timer.remainingSeconds, timer.totalSeconds) {
        if (timer.totalSeconds > 0) (timer.remainingSeconds.toFloat() / timer.totalSeconds).coerceIn(0f, 1f)
        else 0f
    }
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Canvas(modifier = Modifier.size(16.dp)) {
            drawArc(
                color = AmberTimer.copy(alpha = 0.25f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = AmberTimer,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Text(
            text = formatSeconds(timer.remainingSeconds),
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            color = AmberTimer
        )
    }
}

@Composable
private fun TimerExpandedContent(
    timer: TimerState,
    onToggle: () -> Unit,
    onStop: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AmberTimer.copy(alpha = 0.22f))
                    .border(0.8.dp, AmberTimer.copy(alpha = 0.55f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggle
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (timer.isRunning) "Jeda timer" else "Lanjutkan timer",
                    tint = AmberTimer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onStop
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Stop, contentDescription = "Hentikan timer", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = timer.label,
                fontFamily = PlusJakartaSans,
                fontSize = 11.5.sp,
                color = AmberTimer.copy(alpha = 0.85f)
            )
            OdometerText(
                text = formatSeconds(timer.remainingSeconds),
                style = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold, fontSize = 26.sp),
                color = AmberTimer
            )
        }
    }
}

@Composable
private fun RingerContent(
    state: RingerState,
    expanded: Boolean,
    accent: Color
) {
    val icon = when (state) {
        RingerState.SILENT -> Icons.Rounded.NotificationsOff
        RingerState.VIBRATE -> Icons.Rounded.Vibration
        RingerState.NORMAL -> Icons.Rounded.NotificationsActive
    }
    val label = when (state) {
        RingerState.SILENT -> "Senyap"
        RingerState.VIBRATE -> "Getar"
        RingerState.NORMAL -> "Dering"
    }
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (expanded) 18.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(if (expanded) 34.dp else 22.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(if (expanded) 18.dp else 14.dp))
        }
        Text(
            text = label,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (expanded) 14.sp else 11.5.sp,
            color = accent
        )
    }
}

fun formatMillis(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}

fun formatSeconds(totalSec: Int): String {
    val clamped = totalSec.coerceAtLeast(0)
    val min = clamped / 60
    val sec = clamped % 60
    return "%02d:%02d".format(min, sec)
}
