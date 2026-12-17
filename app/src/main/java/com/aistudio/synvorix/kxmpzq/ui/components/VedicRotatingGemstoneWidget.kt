package com.aistudio.synvorix.kxmpzq.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.model.VedicCalendarRegistry
import com.aistudio.synvorix.kxmpzq.model.VedicGrahaInfo
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 3D Diagonal-Spinning & High-Radiance Vedic Gemstone Header Strip:
 * - Places the large glowing gemstone right inside the open space beside the info box,
 *   dynamically sized to fill that available empty space.
 * - Spins continuously 360° round-and-round along a diagonal 3D axis at crisp speed.
 * - Enhanced planetary brilliance with rotating light rays, prism ring & dazzling glints.
 */
@Composable
fun VedicRotatingGemstoneWidget(
    activeTheme: SynvorixThemeId,
    onSelectVedicTheme: (SynvorixThemeId?) -> Unit,
    modifier: Modifier = Modifier,
    istDayKey: String = ApexDateTimeUtils.currentIstDateKey()
) {
    val palette = LocalSynvorixPalette.current
    var showDialog by remember { mutableStateOf(false) }

    val currentGraha = remember(activeTheme, istDayKey) {
        VedicCalendarRegistry.getGrahaForTheme(activeTheme) ?: VedicCalendarRegistry.getTodayGraha()
    }
    val todayGraha = remember(istDayKey) { VedicCalendarRegistry.getTodayGraha() }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Large 3D Gemstone positioned directly in the open space beside the box
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(76.dp)
                .clickable(role = Role.Button) { showDialog = true }
                .semantics {
                    contentDescription = "${currentGraha.dayNameHi} ${currentGraha.gemstoneNameHi}"
                }
                .testTag("vedic_gemstone_hero_orb"),
            contentAlignment = Alignment.Center
        ) {
            val dynamicGemDp = minOf(maxWidth, maxHeight).coerceIn(58.dp, 76.dp)
            FacetedGemstoneCanvas(
                graha = currentGraha,
                sizeDp = dynamicGemDp.value.toInt(),
                isInteractive = true
            )
        }

        // Compact Vedic Graha Info Box beside the large spinning gemstone
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.cardSurface.copy(alpha = 0.90f),
            border = BorderStroke(
                width = 1.3.dp,
                brush = Brush.linearGradient(
                    listOf(
                        palette.glowPrimary,
                        palette.earningGold,
                        palette.glowSecondary
                    )
                )
            ),
            modifier = Modifier
                .clickable { showDialog = true }
                .testTag("vedic_gemstone_capsule")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.End
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = currentGraha.dayNameHi,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "• ${currentGraha.gemstoneNameHi.split(" ").first()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.glowPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = palette.earningGold,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "रत्न तेज सक्रिय",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.earningGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }

    if (showDialog) {
        VedicGemstoneDetailDialog(
            currentGraha = currentGraha,
            todayGraha = todayGraha,
            onDismiss = { showDialog = false },
            onSelectTheme = { theme ->
                onSelectVedicTheme(theme)
            }
        )
    }
}

/**
 * High-Brilliance 3D Gemstone Crystal Canvas:
 * - Tilted diagonally in 3D space (rotationX + rotationZ slant) while spinning continuously 360° round-and-round.
 * - Fast energetic revolution (2300ms) with multi-layer planetary rays, prism shimmer, and bright sparkle stars.
 */
@Composable
fun FacetedGemstoneCanvas(
    graha: VedicGrahaInfo,
    sizeDp: Int = 80,
    isInteractive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "gem_3d_rot")

    // Fast continuous 360° circular rotation (2.3s per full revolution)
    val spinAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gem_spin_360"
    )

    // Secondary rhythmic 3D shimmer & planetary pulse cycle
    val pulsePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gem_pulse"
    )

    val gemColor = Color(graha.primaryColorHex)
    val secondaryGemColor = when (graha.themeId) {
        SynvorixThemeId.VEDIC_SUN_RUBY -> Color(0xFFFFD54F)
        SynvorixThemeId.VEDIC_MOON_PEARL -> Color(0xFFFFFFFF)
        SynvorixThemeId.VEDIC_MARS_CORAL -> Color(0xFFFFAB40)
        SynvorixThemeId.VEDIC_MERCURY_EMERALD -> Color(0xFF69F0AE)
        SynvorixThemeId.VEDIC_JUPITER_SAPPHIRE -> Color(0xFFFFF176)
        SynvorixThemeId.VEDIC_VENUS_DIAMOND -> Color(0xFFF48FB1)
        SynvorixThemeId.VEDIC_SATURN_BLUE_SAPPHIRE -> Color(0xFF40C4FF)
        else -> Color.White
    }

    val bounceY = sin(pulsePhase) * (if (isInteractive) 2.5f else 1.2f)
    val tiltYawWobble = sin(pulsePhase) * 22f

    // Outer container tilted diagonally in 3D ("तिरछा") so the spinning crystal turns on a sleek angled plane
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .graphicsLayer {
                translationY = bounceY
                rotationX = 32f
                rotationY = -20f + tiltYawWobble
                cameraDistance = 12f * density
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.minDimension <= 1f) return@Canvas
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val radius = (size.minDimension * 0.37f).coerceAtLeast(1f)
            val pulseBoost = 0.85f + 0.15f * kotlin.math.abs(sin(pulsePhase))

            // 1. Intense Multi-Layer Planetary Aura (अधिक ग्रह-रत्न चमक)
            val outerAuraRadius = (size.minDimension * 0.52f * (0.94f + 0.10f * kotlin.math.abs(sin(pulsePhase)))).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.52f * pulseBoost),
                        secondaryGemColor.copy(alpha = 0.65f * pulseBoost),
                        gemColor.copy(alpha = 0.42f * pulseBoost),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerAuraRadius
                ),
                radius = outerAuraRadius,
                center = center
            )

            // 2. Rotating Sunburst Planetary Light Rays behind the Gemstone
            rotate(degrees = -spinAngle * 0.65f, pivot = center) {
                val rayCount = 12
                for (r in 0 until rayCount) {
                    val angle = (r * 2.0 * PI / rayCount)
                    val rayLen = if (r % 2 == 0) radius * 1.48f else radius * 1.22f
                    val startPt = Offset(
                        center.x + (radius * 0.55f * cos(angle)).toFloat(),
                        center.y + (radius * 0.55f * sin(angle)).toFloat()
                    )
                    val endPt = Offset(
                        center.x + (rayLen * cos(angle)).toFloat(),
                        center.y + (rayLen * sin(angle)).toFloat()
                    )
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.72f * pulseBoost),
                                secondaryGemColor.copy(alpha = 0.45f),
                                Color.Transparent
                            ),
                            start = startPt,
                            end = endPt
                        ),
                        start = startPt,
                        end = endPt,
                        strokeWidth = if (r % 2 == 0) 2.4f else 1.4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 3. Rotating Prism Halo Ring
            rotate(degrees = spinAngle, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.White.copy(alpha = 0.85f),
                            gemColor.copy(alpha = 0.55f),
                            secondaryGemColor.copy(alpha = 0.90f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.85f)
                        ),
                        center = center
                    ),
                    radius = radius * 1.14f,
                    center = center,
                    style = Stroke(width = 2.0f)
                )

                // 4. Full 360° Spinning Gemstone Body
                when (graha.themeId) {
                    SynvorixThemeId.VEDIC_MOON_PEARL -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White,
                                    Color(0xFFE0F7FA),
                                    Color(0xFF80D8FF),
                                    Color(0xFF1565C0)
                                ),
                                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                                radius = (radius * 1.35f).coerceAtLeast(1f)
                            ),
                            radius = radius,
                            center = center
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.90f),
                            radius = radius * 0.28f,
                            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.30f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.70f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 1.8f)
                        )
                    }

                    SynvorixThemeId.VEDIC_MARS_CORAL -> {
                        val coralPath = Path().apply {
                            addOval(
                                androidx.compose.ui.geometry.Rect(
                                    center.x - radius,
                                    center.y - radius * 0.84f,
                                    center.x + radius,
                                    center.y + radius * 0.84f
                                )
                            )
                        }
                        drawPath(
                            path = coralPath,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFD180),
                                    Color(0xFFFF5252),
                                    Color(0xFFFF1744),
                                    Color(0xFF7F0000)
                                ),
                                center = Offset(center.x - radius * 0.26f, center.y - radius * 0.26f),
                                radius = (radius * 1.35f).coerceAtLeast(1f)
                            )
                        )
                        drawPath(
                            path = coralPath,
                            color = Color.White.copy(alpha = 0.72f),
                            style = Stroke(width = 2.0f)
                        )
                    }

                    else -> {
                        val points = 8
                        val outerPath = Path()
                        val innerPath = Path()
                        val outerR = radius
                        val innerR = radius * 0.56f

                        for (i in 0 until points) {
                            val angle = (i * 2.0 * PI / points) + (PI / 8.0)
                            val ox = center.x + outerR * cos(angle).toFloat()
                            val oy = center.y + outerR * sin(angle).toFloat()
                            val ix = center.x + innerR * cos(angle).toFloat()
                            val iy = center.y + innerR * sin(angle).toFloat()

                            if (i == 0) {
                                outerPath.moveTo(ox, oy)
                                innerPath.moveTo(ix, iy)
                            } else {
                                outerPath.lineTo(ox, oy)
                                innerPath.lineTo(ix, iy)
                            }
                        }
                        outerPath.close()
                        innerPath.close()

                        // Brilliant Luminous Gem Body
                        drawPath(
                            path = outerPath,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.92f),
                                    secondaryGemColor,
                                    gemColor,
                                    gemColor.copy(alpha = 0.90f)
                                ),
                                center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
                                radius = (radius * 1.32f).coerceAtLeast(1f)
                            )
                        )

                        // Facet Ribs catching crisp bright light
                        for (i in 0 until points) {
                            val angle = (i * 2.0 * PI / points) + (PI / 8.0)
                            val ox = center.x + outerR * cos(angle).toFloat()
                            val oy = center.y + outerR * sin(angle).toFloat()
                            val ix = center.x + innerR * cos(angle).toFloat()
                            val iy = center.y + innerR * sin(angle).toFloat()

                            drawLine(
                                color = Color.White.copy(alpha = 0.78f),
                                start = Offset(ix, iy),
                                end = Offset(ox, oy),
                                strokeWidth = 1.6f
                            )
                        }

                        // Crown Table Facet with Intense Specular Sheen
                        drawPath(
                            path = innerPath,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.90f),
                                    secondaryGemColor.copy(alpha = 0.75f),
                                    gemColor.copy(alpha = 0.55f)
                                )
                            )
                        )

                        drawPath(
                            path = outerPath,
                            color = Color.White.copy(alpha = 0.88f),
                            style = Stroke(width = 1.9f)
                        )
                        drawPath(
                            path = innerPath,
                            color = Color.White.copy(alpha = 0.78f),
                            style = Stroke(width = 1.4f)
                        )
                    }
                }
            }

            // 5. Dual Brilliant 8-Point Sparkle Glints (चमचमाते हीरे की चमक)
            val gleamAngle = Math.toRadians(spinAngle.toDouble() * 1.35)
            val gleamSpots = listOf(
                Offset(
                    center.x + (cos(gleamAngle) * radius * 0.48).toFloat(),
                    center.y + (sin(gleamAngle) * radius * 0.48).toFloat()
                ) to (radius * 0.56f),
                Offset(
                    center.x - (cos(gleamAngle + 1.1) * radius * 0.42).toFloat(),
                    center.y - (sin(gleamAngle + 1.1) * radius * 0.42).toFloat()
                ) to (radius * 0.38f)
            )

            gleamSpots.forEachIndexed { idx, (pt, sSize) ->
                val sAlpha = if (idx == 0) (0.72f + 0.28f * pulseBoost) else (0.55f + 0.40f * kotlin.math.abs(cos(pulsePhase)))
                val diag = sSize * 0.62f

                // Cross glint
                drawLine(
                    color = Color.White.copy(alpha = sAlpha),
                    start = Offset(pt.x - sSize, pt.y),
                    end = Offset(pt.x + sSize, pt.y),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = sAlpha),
                    start = Offset(pt.x, pt.y - sSize),
                    end = Offset(pt.x, pt.y + sSize),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round
                )
                // Diagonal glint
                drawLine(
                    color = secondaryGemColor.copy(alpha = sAlpha * 0.9f),
                    start = Offset(pt.x - diag, pt.y - diag),
                    end = Offset(pt.x + diag, pt.y + diag),
                    strokeWidth = 1.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = secondaryGemColor.copy(alpha = sAlpha * 0.9f),
                    start = Offset(pt.x - diag, pt.y + diag),
                    end = Offset(pt.x + diag, pt.y - diag),
                    strokeWidth = 1.5f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = Color.White.copy(alpha = sAlpha),
                    radius = (sSize * 0.24f).coerceAtLeast(2.5f),
                    center = pt
                )
            }
        }
    }
}

/**
 * Full-Screen / Modal Portal: "वैदिक ग्रह व उपरत्न मंडल"
 */
@Composable
private fun VedicGemstoneDetailDialog(
    currentGraha: VedicGrahaInfo,
    todayGraha: VedicGrahaInfo,
    onDismiss: () -> Unit,
    onSelectTheme: (SynvorixThemeId?) -> Unit
) {
    val palette = LocalSynvorixPalette.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.bgBottom.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, palette.glowPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Close & Title Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Diamond,
                            contentDescription = null,
                            tint = palette.earningGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "वैदिक ग्रह व उपरत्न मंडल 🪐✨",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }

                // Center Showcase 3D Gemstone
                Box(
                    modifier = Modifier
                        .size(146.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.25f),
                                    palette.glowPrimary.copy(alpha = 0.48f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    FacetedGemstoneCanvas(
                        graha = currentGraha,
                        sizeDp = 122,
                        isInteractive = true
                    )
                }

                // Graha & Gemstone Info Box
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${currentGraha.dayNameHi}: ${currentGraha.grahaNameHi}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.glowPrimary
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x33000000),
                        border = BorderStroke(1.dp, palette.glowSecondary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "प्रधान रत्न: ${currentGraha.gemstoneNameHi} • उपरत्न: ${currentGraha.upratnaNameHi}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.earningGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "वैदिक महामंत्र: ${currentGraha.mantraHi}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Text(
                        text = "ग्रह कृपा व फल: ${currentGraha.blessingHi}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onCardMuted,
                        textAlign = TextAlign.Center
                    )
                }

                // 7-Day Quick Selector Strip
                Text(
                    text = "किसी भी दिन के रत्न रंग का प्रीव्यू देखें:",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VedicCalendarRegistry.allGrahas.forEach { g ->
                        val isSel = g.themeId == currentGraha.themeId
                        val isToday = g.dayOfWeek == todayGraha.dayOfWeek
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) Color(g.primaryColorHex).copy(alpha = 0.35f) else Color(0x33000000),
                            border = BorderStroke(
                                1.dp,
                                if (isSel) Color(g.primaryColorHex) else Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.clickable {
                                onSelectTheme(g.themeId)
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isToday) "${g.dayNameHi} (आज)" else g.dayNameHi,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) Color.White else Color.White.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = g.gemstoneNameHi.split(" ").first(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = Color(g.primaryColorHex)
                                )
                            }
                        }
                    }
                }

                // Reset to Today Auto Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onSelectTheme(null)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.earningGold,
                            contentColor = Color(0xFF0F0800)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "☀️ आज के ग्रह पर रीसेट",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.cardSurface,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("सम्पन्न ✓")
                    }
                }
            }
        }
    }
}
