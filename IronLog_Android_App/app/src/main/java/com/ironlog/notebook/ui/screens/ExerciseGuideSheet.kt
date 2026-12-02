package com.ironlog.notebook.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ironlog.notebook.data.ExerciseGuide
import com.ironlog.notebook.data.ExerciseGuideCatalog
import com.ironlog.notebook.data.ExerciseLinkEntity
import com.ironlog.notebook.data.MovementPattern
import com.ironlog.notebook.data.MuscleArea
import com.ironlog.notebook.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "No browser or app found to open link", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseGuideSheet(
    exerciseName: String,
    customLink: ExerciseLinkEntity? = null,
    onSaveCustomLink: ((url: String, label: String) -> Unit)? = null,
    onDeleteCustomLink: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val guide: ExerciseGuide = ExerciseGuideCatalog.findGuide(exerciseName)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showCustomLinkDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("EXERCISE FORM & MUSCLE GUIDE", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                    Text(guide.title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }

            // Rest Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .background(AccentSteel.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Outlined.Timer, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(16.dp))
                Text(guide.restRecommendation, style = MaterialTheme.typography.labelMedium, color = AccentSteel)
            }

            // 1. Live Movement Animation
            Surface(
                color = BgBlack,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("MOVEMENT ANIMATION", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Text("LIVE DEMO", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                    }
                    ExerciseAnimationCanvas(
                        pattern = guide.movementPattern,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                }
            }

            // 2. External Reference & Video Links
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Link, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(16.dp))
                            Text("EXERCISE LINKS & VIDEOS", style = MaterialTheme.typography.labelMedium, color = AccentSteel)
                        }
                        if (onSaveCustomLink != null) {
                            TextButton(
                                onClick = { showCustomLinkDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (customLink == null) "+ Custom Link" else "Edit Link",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentPrimary
                                )
                            }
                        }
                    }

                    if (customLink != null) {
                        Surface(
                            color = AccentPrimary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AccentPrimary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openExternalUrl(context, customLink.customUrl) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(customLink.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = AccentPrimary)
                                    Text(
                                        customLink.customUrl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (onDeleteCustomLink != null) {
                                        IconButton(onClick = onDeleteCustomLink, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove Link", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Icon(Icons.Outlined.OpenInNew, contentDescription = "Open", tint = AccentPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    guide.links.forEach { link ->
                        Surface(
                            color = BgBlack.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openExternalUrl(context, link.url) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(link.label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                                Icon(Icons.Outlined.OpenInNew, contentDescription = "Open Link", tint = AccentSteel, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // 3. Areas Affected (Muscle Map + Chips)
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("MUSCLE AREAS AFFECTED", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LegendDot(color = AccentPrimary, label = "Primary")
                            LegendDot(color = AccentOchre, label = "Secondary")
                        }
                    }

                    MuscleMapCanvas(
                        primary = guide.primaryMuscles,
                        secondary = guide.secondaryMuscles,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(185.dp)
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        guide.primaryMuscles.forEach { m ->
                            MuscleChip(label = "Primary: ${m.label}", color = AccentPrimary)
                        }
                        guide.secondaryMuscles.forEach { m ->
                            MuscleChip(label = "Secondary: ${m.label}", color = AccentOchre)
                        }
                    }
                }
            }

            // 4. How to do it
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.FitnessCenter, contentDescription = null, tint = AccentPrimary, modifier = Modifier.size(16.dp))
                        Text("HOW TO DO THIS WORKOUT", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                    }
                    guide.steps.forEachIndexed { idx, step ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(AccentPrimary.copy(alpha = 0.18f), CircleShape)
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 5. Form Tips
            Surface(
                color = AccentOchre.copy(alpha = 0.10f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AccentOchre.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("PRO FORM TIP", style = MaterialTheme.typography.labelMedium, color = AccentOchre)
                    Text(guide.formTips, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }
    }

    if (showCustomLinkDialog && onSaveCustomLink != null) {
        var labelDraft by remember(customLink) { mutableStateOf(customLink?.label ?: "My Reference Video") }
        var urlDraft by remember(customLink) { mutableStateOf(customLink?.customUrl ?: "") }
        AlertDialog(
            onDismissRequest = { showCustomLinkDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Save Link for $exerciseName", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = labelDraft,
                        onValueChange = { labelDraft = it },
                        label = { Text("Label (e.g. Coach Video)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = { Text("URL (https://...)") },
                        placeholder = { Text("https://youtu.be/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (urlDraft.isNotBlank()) {
                            onSaveCustomLink(urlDraft, labelDraft)
                            showCustomLinkDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomLinkDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun MuscleChip(label: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
fun ExerciseAnimationCanvas(
    pattern: MovementPattern,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "exerciseAnim")
    val duration = if (pattern == MovementPattern.WALK_RUN) 900 else 2200
    val rawPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
            repeatMode = if (pattern == MovementPattern.WALK_RUN) RepeatMode.Restart else RepeatMode.Reverse
        ),
        label = "phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val floorY = h * 0.85f

        drawLine(
            color = BorderSubtle,
            start = Offset(w * 0.08f, floorY),
            end = Offset(w * 0.92f, floorY),
            strokeWidth = 3f
        )

        val bodyColor = TextPrimary
        val activeColor = AccentPrimary
        val equipColor = AccentSteel

        when (pattern) {
            MovementPattern.BENCH_PRESS, MovementPattern.INCLINE_PRESS -> {
                val isIncline = pattern == MovementPattern.INCLINE_PRESS
                val cx = w * 0.5f
                val benchY = h * 0.66f
                if (isIncline) {
                    drawLine(equipColor.copy(alpha = 0.6f), Offset(cx - 85f, benchY), Offset(cx + 35f, benchY - 45f), 10f, StrokeCap.Round)
                    drawLine(equipColor.copy(alpha = 0.6f), Offset(cx - 85f, benchY), Offset(cx - 85f, floorY), 6f)
                    drawLine(equipColor.copy(alpha = 0.6f), Offset(cx + 15f, benchY - 35f), Offset(cx + 15f, floorY), 6f)
                } else {
                    drawLine(equipColor.copy(alpha = 0.6f), Offset(cx - 90f, benchY), Offset(cx + 90f, benchY), 10f, StrokeCap.Round)
                    drawLine(equipColor.copy(alpha = 0.6f), Offset(cx - 65f, benchY), Offset(cx - 65f, floorY), 6f)
                    drawLine(equipColor.copy(alpha = 0.6f), Offset(cx + 65f, benchY), Offset(cx + 65f, floorY), 6f)
                }
                val shoulder = if (isIncline) Offset(cx + 20f, benchY - 48f) else Offset(cx + 42f, benchY - 12f)
                val hip = if (isIncline) Offset(cx - 55f, benchY - 12f) else Offset(cx - 50f, benchY - 12f)
                val head = if (isIncline) Offset(cx + 42f, benchY - 68f) else Offset(cx + 70f, benchY - 16f)
                drawLine(bodyColor, hip, shoulder, 12f, StrokeCap.Round)
                drawCircle(bodyColor, 16f, head)
                drawLine(bodyColor, hip, Offset(cx - 85f, benchY + 12f), 10f, StrokeCap.Round)
                drawLine(bodyColor, Offset(cx - 85f, benchY + 12f), Offset(cx - 85f, floorY), 10f, StrokeCap.Round)

                val barY = shoulder.y - 25f - rawPhase * 68f
                val hand = Offset(shoulder.x - 4f, barY)
                val elbow = Offset(shoulder.x - 24f + rawPhase * 16f, (shoulder.y + barY) / 2f + 10f)
                drawLine(activeColor, shoulder, elbow, 9f, StrokeCap.Round)
                drawLine(activeColor, elbow, hand, 9f, StrokeCap.Round)
                drawCircle(equipColor, 18f, hand, style = Stroke(width = 6f))
                drawCircle(equipColor.copy(alpha = 0.25f), 18f, hand)
            }

            MovementPattern.CHEST_FLY, MovementPattern.REVERSE_FLY -> {
                val cx = w * 0.5f
                val cy = h * 0.45f
                drawCircle(bodyColor, 16f, Offset(cx, cy - 40f))
                drawLine(bodyColor, Offset(cx, cy - 22f), Offset(cx, cy + 45f), 14f, StrokeCap.Round)
                val spread = if (pattern == MovementPattern.CHEST_FLY) (1f - rawPhase) else rawPhase
                val armX = 22f + spread * 85f
                val armY = cy - 10f + spread * 12f
                drawLine(activeColor, Offset(cx - 12f, cy - 14f), Offset(cx - armX, armY), 9f, StrokeCap.Round)
                drawLine(activeColor, Offset(cx + 12f, cy - 14f), Offset(cx + armX, armY), 9f, StrokeCap.Round)
                drawCircle(equipColor, 9f, Offset(cx - armX, armY))
                drawCircle(equipColor, 9f, Offset(cx + armX, armY))
            }

            MovementPattern.ROW -> {
                val cx = w * 0.48f
                val hip = Offset(cx - 35f, h * 0.62f)
                val shoulder = Offset(cx + 20f, h * 0.40f)
                drawLine(bodyColor, hip, Offset(cx + 35f, h * 0.66f), 10f, StrokeCap.Round)
                drawLine(bodyColor, Offset(cx + 35f, h * 0.66f), Offset(cx + 55f, floorY), 10f, StrokeCap.Round)
                drawLine(bodyColor, hip, shoulder, 12f, StrokeCap.Round)
                drawCircle(bodyColor, 16f, Offset(shoulder.x + 12f, shoulder.y - 24f))
                val pulley = Offset(w * 0.85f, h * 0.46f)
                drawCircle(equipColor, 10f, pulley)
                val pullX = shoulder.x + 75f - rawPhase * 62f
                val hand = Offset(pullX, shoulder.y + 18f)
                val elbow = Offset(shoulder.x - rawPhase * 32f, shoulder.y + 22f)
                drawLine(equipColor.copy(alpha = 0.5f), pulley, hand, 3f)
                drawLine(activeColor, shoulder, elbow, 9f, StrokeCap.Round)
                drawLine(activeColor, elbow, hand, 9f, StrokeCap.Round)
                drawCircle(equipColor, 8f, hand)
            }

            MovementPattern.PULL_DOWN, MovementPattern.PULL_UP -> {
                val cx = w * 0.5f
                val barTop = h * 0.14f
                drawLine(equipColor, Offset(cx - 90f, barTop), Offset(cx + 90f, barTop), 8f, StrokeCap.Round)
                val pullOffset = if (pattern == MovementPattern.PULL_UP) rawPhase * 42f else 0f
                val headY = h * 0.42f - pullOffset
                val shoulderY = headY + 24f
                val hipY = shoulderY + 58f
                drawCircle(bodyColor, 15f, Offset(cx, headY))
                drawLine(bodyColor, Offset(cx, shoulderY), Offset(cx, hipY), 13f, StrokeCap.Round)
                if (pattern == MovementPattern.PULL_UP) {
                    drawLine(bodyColor, Offset(cx, hipY), Offset(cx - 12f, hipY + 45f), 9f, StrokeCap.Round)
                    drawLine(bodyColor, Offset(cx, hipY), Offset(cx + 12f, hipY + 45f), 9f, StrokeCap.Round)
                } else {
                    drawLine(bodyColor, Offset(cx, hipY), Offset(cx + 35f, hipY + 6f), 9f, StrokeCap.Round)
                    drawLine(bodyColor, Offset(cx + 35f, hipY + 6f), Offset(cx + 35f, floorY), 9f, StrokeCap.Round)
                }
                val handY = if (pattern == MovementPattern.PULL_UP) barTop else (barTop + 14f + rawPhase * 52f)
                val elbowX = 36f + rawPhase * 16f
                val elbowY = (shoulderY + handY) / 2f + rawPhase * 14f
                drawLine(activeColor, Offset(cx - 10f, shoulderY), Offset(cx - elbowX, elbowY), 9f, StrokeCap.Round)
                drawLine(activeColor, Offset(cx - elbowX, elbowY), Offset(cx - 42f, handY), 9f, StrokeCap.Round)
                drawLine(activeColor, Offset(cx + 10f, shoulderY), Offset(cx + elbowX, elbowY), 9f, StrokeCap.Round)
                drawLine(activeColor, Offset(cx + elbowX, elbowY), Offset(cx + 42f, handY), 9f, StrokeCap.Round)
                if (pattern == MovementPattern.PULL_DOWN) {
                    drawLine(equipColor, Offset(cx - 56f, handY), Offset(cx + 56f, handY), 6f, StrokeCap.Round)
                }
            }

            MovementPattern.SHOULDER_PRESS -> {
                val cx = w * 0.5f
                val shoulderY = h * 0.44f
                drawCircle(bodyColor, 16f, Offset(cx, shoulderY - 24f))
                drawLine(bodyColor, Offset(cx, shoulderY), Offset(cx, h * 0.72f), 14f, StrokeCap.Round)
                drawLine(bodyColor, Offset(cx, h * 0.72f), Offset(cx - 30f, floorY), 10f, StrokeCap.Round)
                drawLine(bodyColor, Offset(cx, h * 0.72f), Offset(cx + 30f, floorY), 10f, StrokeCap.Round)
                val handY = shoulderY - 6f - rawPhase * 62f
                val elbowY = shoulderY + 14f - rawPhase * 32f
                drawLine(activeColor, Offset(cx - 14f, shoulderY), Offset(cx - 42f, elbowY), 9f, StrokeCap.Round)
                drawLine(activeColor, Offset(cx - 42f, elbowY), Offset(cx - 34f, handY), 9f, StrokeCap.Round)
                drawLine(activeColor, Offset(cx + 14f, shoulderY), Offset(cx + 42f, elbowY), 9f, StrokeCap.Round)
                drawLine(activeColor, Offset(cx + 42f, elbowY), Offset(cx + 34f, handY), 9f, StrokeCap.Round)
                drawCircle(equipColor, 10f, Offset(cx - 34f, handY))
                drawCircle(equipColor, 10f, Offset(cx + 34f, handY))
            }

            MovementPattern.LATERAL_RAISE -> {
                val cx = w * 0.5f
                val shoulderY = h * 0.36f
                drawCircle(bodyColor, 16f, Offset(cx, shoulderY - 24f))
                drawLine(bodyColor, Offset(cx, shoulderY), Offset(cx, h * 0.62f), 14f, StrokeCap.Round)
                drawLine(bodyColor, Offset(cx, h * 0.62f), Offset(cx - 16f, floorY), 10f, StrokeCap.Round)
                drawLine(bodyColor, Offset(cx, h * 0.62f), Offset(cx + 16f, floorY), 10f, StrokeCap.Round)
                val angle = (15.0 + rawPhase * 75.0) * PI / 180.0
                val len = 68f
                val dx = (sin(angle) * len).toFloat()
                val dy = (cos(angle) * len).toFloat()
                drawLine(activeColor, Offset(cx - 12f, shoulderY), Offset(cx - 12f - dx, shoulderY + dy), 9f, StrokeCap.Round)
                drawLine(activeColor, Offset(cx + 12f, shoulderY), Offset(cx + 12f + dx, shoulderY + dy), 9f, StrokeCap.Round)
                drawCircle(equipColor, 9f, Offset(cx - 12f - dx, shoulderY + dy))
                drawCircle(equipColor, 9f, Offset(cx + 12f + dx, shoulderY + dy))
            }

            MovementPattern.BICEP_CURL -> {
                val cx = w * 0.48f
                val shoulder = Offset(cx, h * 0.36f)
                val hip = Offset(cx, h * 0.60f)
                val elbow = Offset(cx + 6f, h * 0.50f)
                drawCircle(bodyColor, 16f, Offset(cx, shoulder.y - 24f))
                drawLine(bodyColor, shoulder, hip, 13f, StrokeCap.Round)
                drawLine(bodyColor, hip, Offset(cx - 10f, floorY), 10f, StrokeCap.Round)
                drawLine(bodyColor, hip, Offset(cx + 10f, floorY), 10f, StrokeCap.Round)
                drawLine(bodyColor, shoulder, elbow, 10f, StrokeCap.Round)
                val angle = (-70.0 + rawPhase * 135.0) * PI / 180.0
                val hand = Offset(elbow.x + (cos(angle) * 48f).toFloat(), elbow.y - (sin(angle) * 48f).toFloat())
                drawLine(activeColor, elbow, hand, 10f, StrokeCap.Round)
                drawCircle(equipColor, 11f, hand)
            }

            MovementPattern.TRICEP_PUSHDOWN, MovementPattern.TRICEP_OVERHEAD -> {
                val cx = w * 0.48f
                val shoulder = Offset(cx, h * 0.36f)
                val hip = Offset(cx, h * 0.60f)
                drawCircle(bodyColor, 16f, Offset(cx, shoulder.y - 24f))
                drawLine(bodyColor, shoulder, hip, 13f, StrokeCap.Round)
                drawLine(bodyColor, hip, Offset(cx - 10f, floorY), 10f, StrokeCap.Round)
                drawLine(bodyColor, hip, Offset(cx + 10f, floorY), 10f, StrokeCap.Round)
                if (pattern == MovementPattern.TRICEP_PUSHDOWN) {
                    val elbow = Offset(cx + 10f, h * 0.49f)
                    drawLine(bodyColor, shoulder, elbow, 9f, StrokeCap.Round)
                    val angle = (20.0 - rawPhase * 100.0) * PI / 180.0
                    val hand = Offset(elbow.x + (cos(angle) * 46f).toFloat(), elbow.y - (sin(angle) * 46f).toFloat())
                    drawLine(activeColor, elbow, hand, 9f, StrokeCap.Round)
                    drawLine(equipColor.copy(alpha = 0.5f), Offset(cx + 52f, h * 0.12f), hand, 3f)
                    drawCircle(equipColor, 8f, hand)
                } else {
                    val elbow = Offset(cx + 10f, h * 0.22f)
                    drawLine(bodyColor, shoulder, elbow, 9f, StrokeCap.Round)
                    val angle = (-125.0 + rawPhase * 110.0) * PI / 180.0
                    val hand = Offset(elbow.x + (cos(angle) * 44f).toFloat(), elbow.y - (sin(angle) * 44f).toFloat())
                    drawLine(activeColor, elbow, hand, 9f, StrokeCap.Round)
                    drawCircle(equipColor, 8f, hand)
                }
            }

            MovementPattern.SQUAT -> {
                val cx = w * 0.5f
                val drop = rawPhase * 48f
                val hip = Offset(cx - rawPhase * 18f, h * 0.52f + drop)
                val knee = Offset(cx + 26f, h * 0.69f + drop * 0.25f)
                val ankle = Offset(cx + 4f, floorY)
                val shoulder = Offset(cx + 6f - rawPhase * 6f, h * 0.30f + drop)
                drawLine(activeColor, ankle, knee, 11f, StrokeCap.Round)
                drawLine(activeColor, knee, hip, 11f, StrokeCap.Round)
                drawLine(bodyColor, hip, shoulder, 13f, StrokeCap.Round)
                drawCircle(bodyColor, 15f, Offset(shoulder.x + 6f, shoulder.y - 22f))
                drawCircle(equipColor, 14f, Offset(shoulder.x - 4f, shoulder.y - 2f), style = Stroke(5f))
            }

            MovementPattern.DEADLIFT_HINGE -> {
                val cx = w * 0.5f
                val hinge = rawPhase
                val hip = Offset(cx - hinge * 28f, h * 0.54f + hinge * 8f)
                val knee = Offset(cx + 8f, h * 0.70f)
                val ankle = Offset(cx + 4f, floorY)
                val torsoAngle = (-82.0 + hinge * 65.0) * PI / 180.0
                val shoulder = Offset(
                    hip.x + (cos(torsoAngle) * 68f).toFloat(),
                    hip.y + (sin(torsoAngle) * 68f).toFloat()
                )
                drawLine(activeColor, ankle, knee, 10f, StrokeCap.Round)
                drawLine(activeColor, knee, hip, 10f, StrokeCap.Round)
                drawLine(activeColor, hip, shoulder, 13f, StrokeCap.Round)
                drawCircle(bodyColor, 15f, Offset(shoulder.x + 12f, shoulder.y - 18f))
                val barPos = Offset(shoulder.x + 8f, shoulder.y + 52f - hinge * 8f)
                drawLine(bodyColor, shoulder, barPos, 8f, StrokeCap.Round)
                drawCircle(equipColor, 16f, barPos, style = Stroke(5f))
            }

            MovementPattern.LEG_PRESS -> {
                val cx = w * 0.36f
                val hip = Offset(cx, h * 0.68f)
                val shoulder = Offset(cx - 42f, h * 0.44f)
                drawLine(bodyColor, hip, shoulder, 13f, StrokeCap.Round)
                drawCircle(bodyColor, 15f, Offset(shoulder.x - 10f, shoulder.y - 22f))
                val sledX = w * 0.72f - rawPhase * 42f
                val sledY = h * 0.36f + rawPhase * 22f
                val knee = Offset(cx + 48f - rawPhase * 16f, h * 0.52f + rawPhase * 14f)
                drawLine(activeColor, hip, knee, 11f, StrokeCap.Round)
                drawLine(activeColor, knee, Offset(sledX, sledY), 11f, StrokeCap.Round)
                drawLine(equipColor, Offset(sledX, sledY - 30f), Offset(sledX + 16f, sledY + 26f), 10f, StrokeCap.Round)
            }

            MovementPattern.LEG_CURL, MovementPattern.LEG_EXTENSION -> {
                val isExtension = pattern == MovementPattern.LEG_EXTENSION
                val cx = w * 0.44f
                val hip = Offset(cx, h * 0.60f)
                val shoulder = Offset(cx - 12f, h * 0.34f)
                val knee = Offset(cx + 46f, h * 0.60f)
                drawLine(bodyColor, shoulder, hip, 13f, StrokeCap.Round)
                drawCircle(bodyColor, 15f, Offset(shoulder.x, shoulder.y - 22f))
                drawLine(bodyColor, hip, knee, 11f, StrokeCap.Round)
                val angle = if (isExtension) {
                    (85.0 - rawPhase * 80.0) * PI / 180.0
                } else {
                    (5.0 + rawPhase * 85.0) * PI / 180.0
                }
                val ankle = Offset(knee.x + (cos(angle) * 52f).toFloat(), knee.y + (sin(angle) * 52f).toFloat())
                drawLine(activeColor, knee, ankle, 10f, StrokeCap.Round)
                drawCircle(equipColor, 9f, ankle)
            }

            MovementPattern.CALF_RAISE -> {
                val cx = w * 0.5f
                val lift = rawPhase * 18f
                drawRect(equipColor.copy(alpha = 0.4f), Offset(cx - 35f, floorY - 16f), Size(70f, 16f))
                val ankle = Offset(cx, floorY - 18f - lift)
                val hip = Offset(cx, h * 0.52f - lift)
                val shoulder = Offset(cx, h * 0.28f - lift)
                drawLine(activeColor, ankle, Offset(cx, h * 0.68f - lift), 12f, StrokeCap.Round)
                drawLine(bodyColor, Offset(cx, h * 0.68f - lift), hip, 11f, StrokeCap.Round)
                drawLine(bodyColor, hip, shoulder, 13f, StrokeCap.Round)
                drawCircle(bodyColor, 15f, Offset(cx, shoulder.y - 22f))
            }

            MovementPattern.HANGING_KNEE_RAISE -> {
                val cx = w * 0.5f
                val barY = h * 0.14f
                drawLine(equipColor, Offset(cx - 75f, barY), Offset(cx + 75f, barY), 8f, StrokeCap.Round)
                val shoulder = Offset(cx, h * 0.34f)
                val hip = Offset(cx, h * 0.56f)
                drawLine(bodyColor, Offset(cx - 16f, barY), Offset(cx - 8f, shoulder.y), 8f, StrokeCap.Round)
                drawLine(bodyColor, Offset(cx + 16f, barY), Offset(cx + 8f, shoulder.y), 8f, StrokeCap.Round)
                drawCircle(bodyColor, 14f, Offset(cx, shoulder.y - 14f))
                drawLine(bodyColor, shoulder, hip, 12f, StrokeCap.Round)
                val kneeAngle = (85.0 - rawPhase * 95.0) * PI / 180.0
                val knee = Offset(hip.x + (cos(kneeAngle) * 40f).toFloat(), hip.y + (sin(kneeAngle) * 40f).toFloat())
                val ankle = Offset(knee.x - 4f, knee.y + 34f)
                drawLine(activeColor, hip, knee, 10f, StrokeCap.Round)
                drawLine(activeColor, knee, ankle, 9f, StrokeCap.Round)
            }

            MovementPattern.CABLE_CRUNCH -> {
                val cx = w * 0.52f
                val knee = Offset(cx - 10f, floorY - 6f)
                val hip = Offset(cx - 18f, h * 0.64f)
                drawLine(bodyColor, knee, Offset(cx - 48f, floorY - 6f), 10f, StrokeCap.Round)
                drawLine(bodyColor, knee, hip, 10f, StrokeCap.Round)
                val curl = rawPhase
                val shoulder = Offset(hip.x + 12f + curl * 38f, hip.y - 56f + curl * 36f)
                drawLine(activeColor, hip, shoulder, 13f, StrokeCap.Round)
                drawCircle(bodyColor, 14f, Offset(shoulder.x + 8f, shoulder.y - 16f))
                drawLine(equipColor.copy(alpha = 0.5f), Offset(cx + 70f, h * 0.14f), Offset(shoulder.x + 14f, shoulder.y - 6f), 3f)
            }

            MovementPattern.PLANK -> {
                val cx = w * 0.5f
                val pulse = sin(rawPhase * PI).toFloat() * 3f
                val ankle = Offset(cx - 85f, floorY - 6f)
                val hip = Offset(cx - 10f, h * 0.62f + pulse)
                val shoulder = Offset(cx + 68f, h * 0.62f)
                val elbow = Offset(cx + 68f, floorY - 6f)
                drawLine(activeColor, ankle, hip, 11f, StrokeCap.Round)
                drawLine(activeColor, hip, shoulder, 12f, StrokeCap.Round)
                drawLine(bodyColor, shoulder, elbow, 9f, StrokeCap.Round)
                drawLine(bodyColor, elbow, Offset(elbow.x + 26f, floorY - 6f), 8f, StrokeCap.Round)
                drawCircle(bodyColor, 14f, Offset(shoulder.x + 18f, shoulder.y - 12f))
            }

            MovementPattern.WALK_RUN -> {
                val cx = w * 0.5f
                val stride = sin(rawPhase * 2f * PI).toFloat()
                val bounce = kotlin.math.abs(stride) * 6f
                val hip = Offset(cx, h * 0.54f - bounce)
                val shoulder = Offset(cx + 6f, h * 0.30f - bounce)
                drawCircle(bodyColor, 15f, Offset(shoulder.x + 2f, shoulder.y - 22f))
                drawLine(bodyColor, hip, shoulder, 12f, StrokeCap.Round)
                drawLine(activeColor, hip, Offset(cx + stride * 36f, floorY - 4f), 10f, StrokeCap.Round)
                drawLine(activeColor.copy(alpha = 0.6f), hip, Offset(cx - stride * 36f, floorY - 4f), 10f, StrokeCap.Round)
                drawLine(equipColor, shoulder, Offset(cx - stride * 28f, h * 0.46f), 8f, StrokeCap.Round)
                drawLine(equipColor.copy(alpha = 0.6f), shoulder, Offset(cx + stride * 28f, h * 0.46f), 8f, StrokeCap.Round)
            }

            MovementPattern.STRETCH_MOBILITY -> {
                val cx = w * 0.5f
                val sway = rawPhase * 22f
                val hip = Offset(cx, h * 0.58f)
                val shoulder = Offset(cx + sway, h * 0.34f)
                drawCircle(bodyColor, 15f, Offset(shoulder.x, shoulder.y - 22f))
                drawLine(bodyColor, hip, shoulder, 12f, StrokeCap.Round)
                drawLine(bodyColor, hip, Offset(cx - 22f, floorY), 10f, StrokeCap.Round)
                drawLine(bodyColor, hip, Offset(cx + 22f, floorY), 10f, StrokeCap.Round)
                drawLine(activeColor, shoulder, Offset(shoulder.x + 36f, shoulder.y - 28f), 8f, StrokeCap.Round)
                drawLine(activeColor, shoulder, Offset(shoulder.x - 36f, shoulder.y - 28f), 8f, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun MuscleMapCanvas(
    primary: List<MuscleArea>,
    secondary: List<MuscleArea>,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "musclePulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "alpha"
    )

    fun colorFor(area: MuscleArea): Color? = when {
        primary.contains(area) -> AccentPrimary.copy(alpha = pulseAlpha)
        secondary.contains(area) -> AccentOchre.copy(alpha = 0.75f)
        else -> null
    }

    Canvas(modifier = modifier) {
        val frontCx = size.width * 0.28f
        val backCx = size.width * 0.72f
        val topY = size.height * 0.08f
        val scale = size.height / 185f

        drawBodySilhouette(frontCx, topY, scale)
        drawBodySilhouette(backCx, topY, scale)

        colorFor(MuscleArea.CHEST)?.let {
            drawRoundRect(it, Offset(frontCx - 22f * scale, topY + 34f * scale), Size(20f * scale, 16f * scale), CornerRadius(6f))
            drawRoundRect(it, Offset(frontCx + 2f * scale, topY + 34f * scale), Size(20f * scale, 16f * scale), CornerRadius(6f))
        }
        colorFor(MuscleArea.UPPER_CHEST)?.let {
            drawRoundRect(it, Offset(frontCx - 20f * scale, topY + 30f * scale), Size(40f * scale, 10f * scale), CornerRadius(6f))
        }
        colorFor(MuscleArea.FRONT_DELTS)?.let {
            drawCircle(it, 9f * scale, Offset(frontCx - 26f * scale, topY + 36f * scale))
            drawCircle(it, 9f * scale, Offset(frontCx + 26f * scale, topY + 36f * scale))
        }
        colorFor(MuscleArea.SIDE_DELTS)?.let {
            drawCircle(it, 9f * scale, Offset(frontCx - 29f * scale, topY + 38f * scale))
            drawCircle(it, 9f * scale, Offset(frontCx + 29f * scale, topY + 38f * scale))
        }
        colorFor(MuscleArea.BICEPS)?.let {
            drawRoundRect(it, Offset(frontCx - 35f * scale, topY + 46f * scale), Size(9f * scale, 22f * scale), CornerRadius(5f))
            drawRoundRect(it, Offset(frontCx + 26f * scale, topY + 46f * scale), Size(9f * scale, 22f * scale), CornerRadius(5f))
        }
        colorFor(MuscleArea.FOREARMS)?.let {
            drawRoundRect(it, Offset(frontCx - 37f * scale, topY + 70f * scale), Size(8f * scale, 22f * scale), CornerRadius(5f))
            drawRoundRect(it, Offset(frontCx + 29f * scale, topY + 70f * scale), Size(8f * scale, 22f * scale), CornerRadius(5f))
        }
        colorFor(MuscleArea.ABS)?.let {
            drawRoundRect(it, Offset(frontCx - 12f * scale, topY + 52f * scale), Size(24f * scale, 36f * scale), CornerRadius(6f))
        }
        colorFor(MuscleArea.CARDIO)?.let {
            drawCircle(it, 11f * scale, Offset(frontCx + 4f * scale, topY + 40f * scale))
        }
        colorFor(MuscleArea.QUADS)?.let {
            drawRoundRect(it, Offset(frontCx - 20f * scale, topY + 94f * scale), Size(16f * scale, 36f * scale), CornerRadius(7f))
            drawRoundRect(it, Offset(frontCx + 4f * scale, topY + 94f * scale), Size(16f * scale, 36f * scale), CornerRadius(7f))
        }

        colorFor(MuscleArea.REAR_DELTS)?.let {
            drawCircle(it, 9f * scale, Offset(backCx - 26f * scale, topY + 36f * scale))
            drawCircle(it, 9f * scale, Offset(backCx + 26f * scale, topY + 36f * scale))
        }
        colorFor(MuscleArea.UPPER_BACK)?.let {
            drawRoundRect(it, Offset(backCx - 18f * scale, topY + 30f * scale), Size(36f * scale, 20f * scale), CornerRadius(6f))
        }
        colorFor(MuscleArea.LATS)?.let {
            drawRoundRect(it, Offset(backCx - 24f * scale, topY + 46f * scale), Size(16f * scale, 26f * scale), CornerRadius(6f))
            drawRoundRect(it, Offset(backCx + 8f * scale, topY + 46f * scale), Size(16f * scale, 26f * scale), CornerRadius(6f))
        }
        colorFor(MuscleArea.LOWER_BACK)?.let {
            drawRoundRect(it, Offset(backCx - 12f * scale, topY + 68f * scale), Size(24f * scale, 18f * scale), CornerRadius(5f))
        }
        colorFor(MuscleArea.TRICEPS)?.let {
            drawRoundRect(it, Offset(backCx - 35f * scale, topY + 46f * scale), Size(9f * scale, 22f * scale), CornerRadius(5f))
            drawRoundRect(it, Offset(backCx + 26f * scale, topY + 46f * scale), Size(9f * scale, 22f * scale), CornerRadius(5f))
        }
        colorFor(MuscleArea.GLUTES)?.let {
            drawRoundRect(it, Offset(backCx - 20f * scale, topY + 86f * scale), Size(18f * scale, 18f * scale), CornerRadius(8f))
            drawRoundRect(it, Offset(backCx + 2f * scale, topY + 86f * scale), Size(18f * scale, 18f * scale), CornerRadius(8f))
        }
        colorFor(MuscleArea.HAMSTRINGS)?.let {
            drawRoundRect(it, Offset(backCx - 19f * scale, topY + 104f * scale), Size(15f * scale, 30f * scale), CornerRadius(6f))
            drawRoundRect(it, Offset(backCx + 4f * scale, topY + 104f * scale), Size(15f * scale, 30f * scale), CornerRadius(6f))
        }
        colorFor(MuscleArea.CALVES)?.let {
            drawRoundRect(it, Offset(backCx - 17f * scale, topY + 136f * scale), Size(12f * scale, 26f * scale), CornerRadius(6f))
            drawRoundRect(it, Offset(backCx + 5f * scale, topY + 136f * scale), Size(12f * scale, 26f * scale), CornerRadius(6f))
        }
    }
}

private fun DrawScope.drawBodySilhouette(cx: Float, topY: Float, s: Float) {
    val outline = BorderSubtle.copy(alpha = 0.9f)
    val fill = SurfaceDark
    drawCircle(fill, 12f * s, Offset(cx, topY + 12f * s))
    drawCircle(outline, 12f * s, Offset(cx, topY + 12f * s), style = Stroke(2f))
    drawRoundRect(fill, Offset(cx - 24f * s, topY + 28f * s), Size(48f * s, 62f * s), CornerRadius(12f * s))
    drawRoundRect(outline, Offset(cx - 24f * s, topY + 28f * s), Size(48f * s, 62f * s), CornerRadius(12f * s), style = Stroke(2f))
    drawRoundRect(fill, Offset(cx - 37f * s, topY + 32f * s), Size(11f * s, 60f * s), CornerRadius(6f * s))
    drawRoundRect(outline, Offset(cx - 37f * s, topY + 32f * s), Size(11f * s, 60f * s), CornerRadius(6f * s), style = Stroke(2f))
    drawRoundRect(fill, Offset(cx + 26f * s, topY + 32f * s), Size(11f * s, 60f * s), CornerRadius(6f * s))
    drawRoundRect(outline, Offset(cx + 26f * s, topY + 32f * s), Size(11f * s, 60f * s), CornerRadius(6f * s), style = Stroke(2f))
    drawRoundRect(fill, Offset(cx - 21f * s, topY + 92f * s), Size(18f * s, 72f * s), CornerRadius(8f * s))
    drawRoundRect(outline, Offset(cx - 21f * s, topY + 92f * s), Size(18f * s, 72f * s), CornerRadius(8f * s), style = Stroke(2f))
    drawRoundRect(fill, Offset(cx + 3f * s, topY + 92f * s), Size(18f * s, 72f * s), CornerRadius(8f * s))
    drawRoundRect(outline, Offset(cx + 3f * s, topY + 92f * s), Size(18f * s, 72f * s), CornerRadius(8f * s), style = Stroke(2f))
}
