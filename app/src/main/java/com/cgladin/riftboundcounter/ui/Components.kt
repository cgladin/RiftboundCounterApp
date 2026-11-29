package com.cgladin.riftboundcounter.ui

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cgladin.riftboundcounter.R
import com.cgladin.riftboundcounter.game.GameState
import com.cgladin.riftboundcounter.game.formatTimer
import kotlin.random.Random

internal object Palette {
    val Background = Color.Black
    val OnBackground = Color.White
    val PlayerOne = Color(0xFF3DBE8B)
    val PlayerTwo = Color(0xFFA21C60)
    val Overtime = Color(0xFFE53935)
    val OnPlayer = Color(0xFF1B1B1B)
    val ButtonOverlay = Color(0x33000000)
    val Accent = Color(0xFFF6CA37)

    private val Orange = Color(0xFFEF7D00)
    fun onPlayer(color: Color): Color =
        if (color == Orange || color.luminance() < 0.179f) Color.White else OnPlayer

    val ColorPresets = listOf(
        0xFFEF7D00L, // Orange (player one default)
        0xFF003A51L, // Blue (player two default)
        0xFF3DBE8BL, // Green
        0xFFA21C60L, // Pink
        0xFFE53935L, // Red
        0xFF009688L, // Teal
        0xFF8E24AAL, // Purple
        0xFFFFC107L, // Yellow
    )
}

/**
 * Displays the remaining time and timer controls.
 *
 * @param remainingSeconds seconds until the limit; negative during overtime.
 * @param isOvertime whether the limit has been exceeded.
 * @param isRunning whether the timer is running.
 * @param hasStarted whether the timer can be reset.
 * @param twoPlayers whether two-player mode is active.
 * @param onToggle callback to start or pause the timer.
 * @param onReset callback to reset the timer.
 * @param onOpenSettings callback to open the settings.
 * @param modifier Compose modifier applied to the row.
 */
@Composable
fun TimerBar(
    remainingSeconds: Int,
    isOvertime: Boolean,
    isRunning: Boolean,
    hasStarted: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    twoPlayers: Boolean = true,
) {
    var showResetDialog by rememberSaveable(hasStarted) { mutableStateOf(false) }

    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            formatTimer(remainingSeconds),
            color = if (isOvertime) Palette.Overtime else Palette.OnBackground,
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 16.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onToggle,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Accent, contentColor = Palette.OnPlayer),
            ) {
                Text(stringResource(if (isRunning) R.string.timer_pause else R.string.timer_start))
            }
            FilledIconButton(
                onClick = { showResetDialog = true },
                enabled = hasStarted,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color.DarkGray,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFF242424),
                    disabledContentColor = Color(0xFF939393),
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.timer_reset_title),
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                    tint = Palette.OnBackground,
                )
            }
        }
    }

    if (hasStarted && showResetDialog) {
        ResetTimerConfirmationDialog(
            twoPlayers = twoPlayers,
            onConfirm = {
                showResetDialog = false
                onReset()
            },
            onDismiss = { showResetDialog = false },
        )
    }
}

@Composable
private fun ResetConfirmationCard(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
        ),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF1E1E1E),
        tonalElevation = 8.dp,
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.timer_reset_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Palette.OnBackground,
            )
            Text(
                text = stringResource(R.string.timer_reset_confirm),
                fontSize = 14.sp,
                color = Palette.OnBackground.copy(alpha = 0.8f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.cancel), color = Palette.OnBackground)
                }
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Palette.Overtime,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Text(stringResource(R.string.confirm), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ResetTimerConfirmationDialog(
    twoPlayers: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            if (twoPlayers) {
                if (landscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ResetConfirmationCard(
                            onConfirm = onConfirm,
                            onCancel = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                        ResetConfirmationCard(
                            onConfirm = onConfirm,
                            onCancel = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ResetConfirmationCard(
                            onConfirm = onConfirm,
                            onCancel = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .rotate(180f),
                        )
                        ResetConfirmationCard(
                            onConfirm = onConfirm,
                            onCancel = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                ResetConfirmationCard(
                    onConfirm = onConfirm,
                    onCancel = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .padding(24.dp),
                )
            }
        }
    }
}



/**
 * Displays a player's score with touch targets to remove or add a point.
 *
 * @param score player's current score.
 * @param color panel background color.
 * @param onChange callback receiving the number of points to add or remove.
 * @param onResetScores callback to reset both players' scores.
 * @param modifier Compose modifier applied to the panel.
 */
@Composable
fun PlayerPanel(
    score: Int,
    color: Color,
    onChange: (Int) -> Unit,
    onResetScores: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val decreaseDescription = stringResource(R.string.decrease_score)
    val isVictory = score >= GameState.MAX_SCORE
    val rightActionDescription = stringResource(
        if (isVictory) R.string.reset_both_scores else R.string.increase_score,
    )
    val onPlayerColor = Palette.onPlayer(color)

    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(color),
    ) {
        if (isVictory) {
            ConfettiEffect()
        }

        Row(Modifier.fillMaxSize()) {
            // Left side: decrease the score by tapping anywhere on the left half.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        enabled = score > 0,
                        onClick = { onChange(-1) },
                    )
                    .semantics { contentDescription = decreaseDescription },
                contentAlignment = Alignment.CenterStart,
            ) {
                RoundSymbol(
                    label = "−",
                    enabled = score > 0,
                    contentColor = onPlayerColor,
                    modifier = Modifier.padding(start = 24.dp),
                )
            }

            // The right half adds a point until victory, then resets both scores.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        onClick = { if (isVictory) onResetScores() else onChange(1) },
                    )
                    .semantics { contentDescription = rightActionDescription },
                contentAlignment = Alignment.CenterEnd,
            ) {
                RoundSymbol(
                    label = "+",
                    enabled = true,
                    contentColor = if (isVictory) Palette.OnPlayer else onPlayerColor,
                    backgroundColor = if (isVictory) Color.White else Palette.ButtonOverlay,
                    icon = if (isVictory) Icons.Default.Refresh else null,
                    modifier = Modifier
                        .padding(end = 24.dp)
                        .then(
                            if (isVictory) {
                                Modifier.border(2.dp, Palette.OnPlayer, CircleShape)
                            } else {
                                Modifier
                            },
                        ),
                )
            }
        }

        // Center the score and victory badge on top of the panel.
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (isVictory) {
                Text(
                    stringResource(R.string.victory).uppercase(),
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Palette.ButtonOverlay)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = onPlayerColor,
                    letterSpacing = 2.sp,
                )
            }
            Text(
                "$score",
                fontSize = if (isVictory) 100.sp else 120.sp,
                fontWeight = FontWeight.Bold,
                color = onPlayerColor,
            )
        }

        ScorePips(
            score = score,
            contentColor = onPlayerColor,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp),
        )
    }
}

@Composable
private fun ScorePips(
    score: Int,
    contentColor: Color,
    modifier: Modifier = Modifier,
    totalPips: Int = GameState.MAX_SCORE,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val filledCount = score.coerceIn(0, totalPips)
        for (i in 0 until totalPips) {
            val isFilled = i < filledCount
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .then(
                        if (isFilled) {
                            Modifier.background(contentColor, CircleShape)
                        } else {
                            Modifier.border(2.dp, contentColor, CircleShape)
                        }
                    ),
            )
        }
    }
}

private data class ConfettiParticle(
    val x: Float,
    val yOffset: Float,
    val size: Float,
    val color: Color,
    val speedY: Float,
    val speedX: Float,
    val swaySpeed: Float,
    val rotationSpeed: Float,
    val isCircle: Boolean,
)

private val ConfettiColors = listOf(
    Color(0xFFFFD700), // Gold
    Color(0xFFFF4081), // Pink
    Color(0xFF00E676), // Green
    Color(0xFF00B0FF), // Blue
    Color(0xFFFF9100), // Orange
    Color(0xFFE040FB), // Purple
    Color(0xFF00E5FF), // Cyan
    Color(0xFFFFFFFF), // White
)

private val TimerPresetMinutes = listOf(30, 45, 60)

private const val CONFETTI_DURATION_SECONDS = 3f

/**
 * Draws a confetti animation to celebrate a victory.
 *
 * @param modifier Compose modifier applied to the drawing area.
 * @param particleCount number of particles to animate.
 */
@Composable
fun ConfettiEffect(
    modifier: Modifier = Modifier,
    particleCount: Int = 45,
) {
    val particles = remember(particleCount) {
        List(particleCount) {
            ConfettiParticle(
                x = Random.nextFloat(),
                yOffset = Random.nextFloat() * 1.5f,
                size = Random.nextFloat() * 12f + 8f,
                color = ConfettiColors.random(),
                speedY = Random.nextFloat() * 0.35f + 0.2f,
                speedX = Random.nextFloat() * 0.12f + 0.04f,
                swaySpeed = Random.nextFloat() * 3.5f + 1.2f,
                rotationSpeed = Random.nextFloat() * 360f + 180f,
                isCircle = Random.nextBoolean(),
            )
        }
    }

    var timeSeconds by remember { mutableFloatStateOf(0f) }
    var isAnimating by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        var lastTime = withFrameNanos { it }
        var elapsedSeconds = 0f
        while (elapsedSeconds < CONFETTI_DURATION_SECONDS) {
            withFrameNanos { frameTime ->
                val dt = (frameTime - lastTime) / 1_000_000_000f
                lastTime = frameTime
                elapsedSeconds += dt
                timeSeconds = elapsedSeconds
            }
        }
        isAnimating = false
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (isAnimating) {
            val w = size.width
            val h = size.height

            particles.forEach { p ->
                val currentY = ((p.yOffset + timeSeconds * p.speedY) % 1.3f) - 0.15f
                val pxY = currentY * h

                val currentX = p.x + kotlin.math.sin(timeSeconds * p.swaySpeed) * p.speedX
                val pxX = ((currentX % 1f + 1f) % 1f) * w

                val rotation = timeSeconds * p.rotationSpeed

                withTransform({
                    translate(left = pxX, top = pxY)
                    rotate(degrees = rotation)
                }) {
                    if (p.isCircle) {
                        drawCircle(
                            color = p.color,
                            radius = p.size / 2,
                        )
                    } else {
                        drawRect(
                            color = p.color,
                            topLeft = Offset(-p.size / 2, -p.size / 4),
                            size = Size(p.size, p.size / 2),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundSymbol(
    label: String,
    enabled: Boolean,
    contentColor: Color,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Palette.ButtonOverlay,
    icon: ImageVector? = null,
) {
    val symbolColor = contentColor.copy(alpha = if (enabled) 1f else 0.3f)
    Box(
        modifier
            .sizeIn(minWidth = 72.dp, minHeight = 68.dp)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = symbolColor,
            )
        } else {
            Text(
                label,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = symbolColor,
            )
        }
    }
}

/**
 * Displays timer duration and player color settings.
 *
 * @param timerLimitMinutes current timer duration in minutes.
 * @param playerOneColorHex player one's current color in ARGB format.
 * @param playerTwoColorHex player two's current color in ARGB format.
 * @param onTimerLimitChange callback to change the duration.
 * @param onPlayerOneColorChange callback to change player one's color.
 * @param onPlayerTwoColorChange callback to change player two's color.
 * @param onDismiss callback to close the dialog.
 */
@Composable
fun SettingsDialog(
    timerLimitMinutes: Int,
    playerOneColorHex: Long,
    playerTwoColorHex: Long,
    onTimerLimitChange: (Int) -> Unit,
    onPlayerOneColorChange: (Long) -> Unit,
    onPlayerTwoColorChange: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var timerInputText by remember(timerLimitMinutes) {
        mutableStateOf(timerLimitMinutes.toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.settings_title),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Section 1: Timer duration
                Text(
                    stringResource(R.string.timer_duration),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = { onTimerLimitChange((timerLimitMinutes - 5).coerceAtLeast(1)) },
                        enabled = timerLimitMinutes > 5,
                    ) {
                        Text("−", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = timerInputText,
                        onValueChange = { input ->
                            timerInputText = input
                            val minutes = input.filter { it.isDigit() }.toIntOrNull()
                            if (minutes != null && minutes in 1..999) {
                                onTimerLimitChange(minutes)
                            }
                        },
                        suffix = { Text("min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { onTimerLimitChange(timerLimitMinutes + 5) },
                    ) {
                        Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TimerPresetMinutes.forEach { minutes ->
                        val isSelected = timerLimitMinutes == minutes
                        Button(
                            onClick = { onTimerLimitChange(minutes) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) Color(playerOneColorHex) else Color.DarkGray,
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("${minutes}m", fontSize = 12.sp)
                        }
                    }
                }

                HorizontalDivider()

                // Section 2: Player one color
                Text(
                    stringResource(R.string.player_one_color),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                )
                ColorPickerRow(
                    selectedColorHex = playerOneColorHex,
                    onColorSelect = onPlayerOneColorChange,
                )

                HorizontalDivider()

                // Section 3: Player two color
                Text(
                    stringResource(R.string.player_two_color),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                )
                ColorPickerRow(
                    selectedColorHex = playerTwoColorHex,
                    onColorSelect = onPlayerTwoColorChange,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@Composable
private fun ColorPickerRow(
    selectedColorHex: Long,
    onColorSelect: (Long) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
    ) {
        Palette.ColorPresets.forEach { colorHex ->
            val isSelected = colorHex == selectedColorHex
            val color = Color(colorHex)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(
                        if (isSelected) {
                            Modifier.border(3.dp, Color.White, CircleShape)
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onColorSelect(colorHex) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Text("✓", color = Palette.OnPlayer, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
