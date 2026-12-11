package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.MatchCameraMode
import com.example.engine.MatchEngine
import com.example.engine.MatchPhase
import com.example.engine.MatchState
import com.example.engine.MatchWeather
import com.example.engine.PitchPlayer
import com.example.engine.ReplayFrame
import com.example.engine.SetPieceType
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.StadiumVoid
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.TurfPitchDark
import com.example.ui.theme.TurfPitchLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class Projected(val pos: Offset, val scale: Float)

private fun projectBroadcastPoint(
    nx: Float,
    ny: Float,
    camX: Float,
    camY: Float,
    w: Float,
    h: Float,
    cameraMode: MatchCameraMode,
): Projected {
    if (cameraMode == MatchCameraMode.TACTICAL_TOP) {
        return Projected(Offset(nx * w, ny * h), 1.0f)
    }
    val zoomY = 1.56f
    val zoomX = 1.36f
    val relY = ny - camY
    val screenY = h * 0.52f + relY * h * zoomY
    val syFrac = (screenY / h).coerceIn(-0.4f, 1.4f)
    val perspScale = (0.78f + syFrac * 0.34f).coerceIn(0.64f, 1.24f)
    val relX = nx - camX
    val screenX = w * 0.50f + relX * w * zoomX * perspScale
    return Projected(Offset(screenX, screenY), perspScale * 1.18f)
}

@Composable
fun Pitch3DRenderer(
    state: MatchState,
    cameraMode: MatchCameraMode,
    crowdQuality: String,
    shadowsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp)),
    ) {
        val w = size.width
        val h = size.height
        val camX = state.cameraX
        val camY = state.cameraY

        fun proj(nx: Float, ny: Float): Projected =
            projectBroadcastPoint(nx, ny, camX, camY, w, h, cameraMode)

        // 1. Stadium Background & Atmosphere
        val skyColors = when (state.weather) {
            MatchWeather.DAYLIGHT -> listOf(Color(0xFF1A4363), Color(0xFF102A1C))
            MatchWeather.RAIN -> listOf(Color(0xFF0A1420), Color(0xFF0B2117))
            MatchWeather.NIGHT_FLOODLIGHT -> listOf(Color(0xFF060C16), Color(0xFF0A2417))
        }
        drawRect(brush = Brush.verticalGradient(skyColors), size = size)

        // Stadium Perimeter Apron & Stands in Broadcast Mode
        val (apTL) = proj(MatchEngine.PITCH_LEFT - 0.07f, MatchEngine.PITCH_TOP - 0.06f)
        val (apTR) = proj(MatchEngine.PITCH_RIGHT + 0.07f, MatchEngine.PITCH_TOP - 0.06f)
        val (apBR) = proj(MatchEngine.PITCH_RIGHT + 0.07f, MatchEngine.PITCH_BOTTOM + 0.06f)
        val (apBL) = proj(MatchEngine.PITCH_LEFT - 0.07f, MatchEngine.PITCH_BOTTOM + 0.06f)
        val apronPath = Path().apply {
            moveTo(apTL.x, apTL.y); lineTo(apTR.x, apTR.y); lineTo(apBR.x, apBR.y); lineTo(apBL.x, apBL.y); close()
        }
        drawPath(apronPath, color = Color(0xFF0C261A))

        if (cameraMode == MatchCameraMode.BROADCAST_3D) {
            // Top Stadium Tier + Animated Crowd if top stand is visible
            if (apTL.y > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF0E1726), Color(0xFF17243A))),
                    topLeft = Offset(0f, 0f),
                    size = Size(w, apTL.y.coerceAtLeast(1f)),
                )
                val cols = when (crowdQuality) {
                    "HIGH" -> 38
                    "LOW" -> 16
                    else -> 26
                }
                val pulse = sin(state.halfElapsedSec * 3.8f) * 1.8f
                val rows = (apTL.y / 14f).toInt().coerceIn(1, 5)
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val cx = (c + 0.5f) * (w / cols)
                        val cy = 8f + r * 12f + if ((c + r) % 2 == 0) pulse else -pulse
                        if (cy < apTL.y - 8f) {
                            val dotCol = when ((c * 7 + r * 5) % 5) {
                                0 -> Color(state.userKitPrimaryHex).copy(alpha = 0.8f)
                                1 -> ChampionGold.copy(alpha = 0.72f)
                                2 -> Color(state.opponentColorHex).copy(alpha = 0.75f)
                                else -> CrispWhite.copy(alpha = 0.50f)
                            }
                            drawCircle(color = dotCol, radius = 2.8f, center = Offset(cx, cy))
                        }
                    }
                }
            }

            // Perimeter Advertising LED Boards
            val adColors = listOf(TurfEmerald, ChampionGold, BroadcastCyan, DangerRed, Color(0xFF6366F1), TurfEmerald)
            val segments = 6
            for (i in 0 until segments) {
                val x0 = MatchEngine.PITCH_LEFT + (MatchEngine.PITCH_RIGHT - MatchEngine.PITCH_LEFT) * (i.toFloat() / segments)
                val x1 = MatchEngine.PITCH_LEFT + (MatchEngine.PITCH_RIGHT - MatchEngine.PITCH_LEFT) * ((i + 1f) / segments)
                val (bL) = proj(x0, MatchEngine.PITCH_TOP - 0.025f)
                val (bR) = proj(x1, MatchEngine.PITCH_TOP - 0.025f)
                val boardH = 12f
                val bPath = Path().apply {
                    moveTo(bL.x + 2f, bL.y - boardH)
                    lineTo(bR.x - 2f, bR.y - boardH)
                    lineTo(bR.x - 2f, bR.y)
                    lineTo(bL.x + 2f, bL.y)
                    close()
                }
                drawPath(bPath, color = adColors[i % adColors.size].copy(alpha = 0.85f))
                drawPath(bPath, color = StadiumVoid.copy(alpha = 0.55f), style = Stroke(1.5f))
            }

            if (state.weather != MatchWeather.DAYLIGHT) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(CrispWhite.copy(alpha = 0.14f), Color.Transparent), center = Offset(w * 0.12f, 0f), radius = w * 0.45f),
                    radius = w * 0.45f,
                    center = Offset(w * 0.12f, 0f),
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(CrispWhite.copy(alpha = 0.14f), Color.Transparent), center = Offset(w * 0.88f, 0f), radius = w * 0.45f),
                    radius = w * 0.45f,
                    center = Offset(w * 0.88f, 0f),
                )
            }
        }

        // 2. Mowed Pitch Turf Stripes (14 precision bands)
        val stripes = 14
        for (i in 0 until stripes) {
            val y0 = MatchEngine.PITCH_TOP + (MatchEngine.PITCH_BOTTOM - MatchEngine.PITCH_TOP) * (i.toFloat() / stripes)
            val y1 = MatchEngine.PITCH_TOP + (MatchEngine.PITCH_BOTTOM - MatchEngine.PITCH_TOP) * ((i + 1f) / stripes)
            val (tl) = proj(MatchEngine.PITCH_LEFT - 0.022f, y0)
            val (tr) = proj(MatchEngine.PITCH_RIGHT + 0.022f, y0)
            val (br) = proj(MatchEngine.PITCH_RIGHT + 0.022f, y1)
            val (bl) = proj(MatchEngine.PITCH_LEFT - 0.022f, y1)
            val path = Path().apply {
                moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
            }
            drawPath(path, color = if (i % 2 == 0) TurfPitchLight else TurfPitchDark)
        }

        // 3. Projected Pitch Markings (Touchlines, Boxes, D-Arcs, Penalty Spots, Corner Arcs & Flags)
        val lineCol = Color.White.copy(alpha = 0.88f)
        fun drawLineProj(x1: Float, y1: Float, x2: Float, y2: Float, stroke: Float = 3f) {
            val (p1) = proj(x1, y1)
            val (p2) = proj(x2, y2)
            drawLine(lineCol, p1, p2, strokeWidth = stroke)
        }
        fun drawRectProj(left: Float, top: Float, right: Float, bottom: Float, stroke: Float = 3f) {
            drawLineProj(left, top, right, top, stroke)
            drawLineProj(right, top, right, bottom, stroke)
            drawLineProj(right, bottom, left, bottom, stroke)
            drawLineProj(left, bottom, left, top, stroke)
        }
        fun drawArcProj(cx: Float, cy: Float, rx: Float, ry: Float, startDeg: Float, sweepDeg: Float, steps: Int = 18) {
            val arcPath = Path()
            for (s in 0..steps) {
                val rad = Math.toRadians((startDeg + sweepDeg * (s.toFloat() / steps)).toDouble())
                val px = cx + cos(rad).toFloat() * rx
                val py = cy + sin(rad).toFloat() * ry
                val (pt) = proj(px, py)
                if (s == 0) arcPath.moveTo(pt.x, pt.y) else arcPath.lineTo(pt.x, pt.y)
            }
            drawPath(arcPath, color = lineCol, style = Stroke(width = 2.8f))
        }

        // Outer Pitch & Halfway Line
        drawRectProj(MatchEngine.PITCH_LEFT, MatchEngine.PITCH_TOP, MatchEngine.PITCH_RIGHT, MatchEngine.PITCH_BOTTOM, 3.6f)
        drawLineProj(MatchEngine.PITCH_LEFT, 0.50f, MatchEngine.PITCH_RIGHT, 0.50f, 3f)

        // Center Circle & Spot (perspective-correct via points!)
        drawArcProj(0.50f, 0.50f, 0.125f, 0.088f, 0f, 360f, steps = 32)
        val (centerPt, centerSc) = proj(0.50f, 0.50f)
        drawCircle(lineCol, radius = 4.5f * centerSc, center = centerPt)

        // 18-Yard & 6-Yard Penalty Boxes
        drawRectProj(0.28f, MatchEngine.PITCH_TOP, 0.72f, MatchEngine.PITCH_TOP + 0.135f, 3f)
        drawRectProj(0.28f, MatchEngine.PITCH_BOTTOM - 0.135f, 0.72f, MatchEngine.PITCH_BOTTOM, 3f)
        drawRectProj(0.38f, MatchEngine.PITCH_TOP, 0.62f, MatchEngine.PITCH_TOP + 0.05f, 2.5f)
        drawRectProj(0.38f, MatchEngine.PITCH_BOTTOM - 0.05f, 0.62f, MatchEngine.PITCH_BOTTOM, 2.5f)

        // Penalty Spots & Penalty Box D-Arcs
        val (topSpot, topSpotSc) = proj(0.50f, MatchEngine.PITCH_TOP + 0.115f)
        val (botSpot, botSpotSc) = proj(0.50f, MatchEngine.PITCH_BOTTOM - 0.115f)
        drawCircle(lineCol, radius = 3.8f * topSpotSc, center = topSpot)
        drawCircle(lineCol, radius = 3.8f * botSpotSc, center = botSpot)
        drawArcProj(0.50f, MatchEngine.PITCH_TOP + 0.115f, 0.08f, 0.055f, 22f, 136f)
        drawArcProj(0.50f, MatchEngine.PITCH_BOTTOM - 0.115f, 0.08f, 0.055f, 202f, 136f)

        // 4 Corner Arcs & Animated Corner Flags
        drawArcProj(MatchEngine.PITCH_LEFT, MatchEngine.PITCH_TOP, 0.028f, 0.022f, 0f, 90f, 10)
        drawArcProj(MatchEngine.PITCH_RIGHT, MatchEngine.PITCH_TOP, 0.028f, 0.022f, 90f, 90f, 10)
        drawArcProj(MatchEngine.PITCH_RIGHT, MatchEngine.PITCH_BOTTOM, 0.028f, 0.022f, 180f, 90f, 10)
        drawArcProj(MatchEngine.PITCH_LEFT, MatchEngine.PITCH_BOTTOM, 0.028f, 0.022f, 270f, 90f, 10)

        val flagWave = sin(state.halfElapsedSec * 7f) * 3f
        listOf(
            MatchEngine.PITCH_LEFT to MatchEngine.PITCH_TOP,
            MatchEngine.PITCH_RIGHT to MatchEngine.PITCH_TOP,
            MatchEngine.PITCH_LEFT to MatchEngine.PITCH_BOTTOM,
            MatchEngine.PITCH_RIGHT to MatchEngine.PITCH_BOTTOM,
        ).forEach { (fx, fy) ->
            val (fp, fsc) = proj(fx, fy)
            drawLine(CrispWhite, fp, Offset(fp.x, fp.y - 16f * fsc), strokeWidth = 2.2f)
            val flag = Path().apply {
                moveTo(fp.x, fp.y - 16f * fsc)
                lineTo(fp.x + (10f + flagWave) * fsc, fp.y - 12f * fsc)
                lineTo(fp.x, fp.y - 8f * fsc)
                close()
            }
            drawPath(flag, color = ChampionGold)
        }

        // 4. 3D Goal Frame, Crossbar, Back Stanchions & Lattice Net
        draw3DGoal(
            isTopGoal = true,
            netRipple = if (state.netRippleTimer > 0f && state.netRippleTopGoal) sin(state.netRippleTimer * 28f) * 7f else 0f,
            proj = ::proj,
        )

        // 5. Trajectory Aim Arrow (Shot charge / Free Kick / Penalty Target)
        drawAimAndSetPieceGuides(state = state, proj = ::proj)

        // 6. Ball Speed Trail
        state.ball.trail.forEachIndexed { idx, (tx, ty) ->
            val (pt, sc) = proj(tx, ty)
            val alpha = ((idx + 1).toFloat() / (state.ball.trail.size + 1)) * 0.44f
            drawCircle(
                color = CrispWhite.copy(alpha = alpha),
                radius = (4f + idx * 0.85f) * sc,
                center = pt,
            )
        }

        // 7. Articulated Players + Ball sorted by Y depth (proper 3D occlusion!)
        val userKitCol = Color(state.userKitPrimaryHex)
        val userTrimCol = Color(state.userKitSecondaryHex)
        val oppKitCol = Color(state.opponentColorHex)

        state.players
            .filter { !it.isSentOff }
            .sortedBy { it.y }
            .forEach { p ->
                val (pt, sc) = proj(p.x, p.y)
                if (pt.x < -80f || pt.x > w + 80f || pt.y < -80f || pt.y > h + 80f) return@forEach

                val isActive = p.id == state.controlledPlayerId && p.isUserTeam
                val isCarrier = p.id == state.ball.carrierId
                val kitFill = when {
                    p.isUserTeam && p.position == "GK" -> ChampionGold
                    p.isUserTeam -> userKitCol
                    p.position == "GK" -> BroadcastCyan
                    else -> oppKitCol
                }
                val trimCol = when {
                    p.isUserTeam && p.position == "GK" -> StadiumVoid
                    p.isUserTeam -> userTrimCol
                    p.position == "GK" -> StadiumVoid
                    else -> CrispWhite
                }

                drawArticulatedPlayer(
                    p = p,
                    pt = pt,
                    sc = sc,
                    kitFill = kitFill,
                    trimCol = trimCol,
                    isActive = isActive,
                    isCarrier = isCarrier,
                    shadowsEnabled = shadowsEnabled,
                    canvasW = w,
                    canvasH = h,
                    textMeasurer = textMeasurer,
                )
            }

        // 8. 3D Football with Height, Spin Panel & Turf Shadow
        val (ballPt, bScale) = proj(state.ball.x, state.ball.y)
        val bz = state.ball.z
        val br = (w * 0.013f).coerceIn(6.5f, 11.5f) * bScale * (1f + bz * 2.2f)
        val ballCenter = Offset(ballPt.x, ballPt.y - bz * 68f * bScale)

        if (shadowsEnabled) {
            drawOval(
                color = Color.Black.copy(alpha = (0.45f - bz * 0.4f).coerceAtLeast(0.15f)),
                topLeft = Offset(ballPt.x - br * 0.85f + bz * 22f, ballPt.y + bz * 18f - br * 0.25f),
                size = Size(br * 1.7f, br * 0.85f),
            )
        }
        drawCircle(color = CrispWhite, radius = br, center = ballCenter)
        // Rotating pentagon seam dot to show ball roll!
        val rollX = cos(state.ball.rollPhase) * br * 0.36f
        val rollY = sin(state.ball.rollPhase) * br * 0.36f
        drawCircle(color = StadiumVoid, radius = br * 0.32f, center = Offset(ballCenter.x + rollX, ballCenter.y + rollY))
        drawCircle(color = StadiumVoid, radius = br, center = ballCenter, style = Stroke(1.8f))

        // Bottom goal crossbar drawn after players near bottom box for proper depth
        draw3DGoal(
            isTopGoal = false,
            netRipple = if (state.netRippleTimer > 0f && !state.netRippleTopGoal) sin(state.netRippleTimer * 28f) * 7f else 0f,
            proj = ::proj,
        )

        // 9. Shot Power Bar above carrier
        if (state.isChargingShot) {
            val carrier = state.players.firstOrNull { it.id == state.ball.carrierId }
                ?: state.players.firstOrNull { it.id == state.controlledPlayerId }
            if (carrier != null) {
                val (cpt, sc) = proj(carrier.x, carrier.y)
                val barW = 58f
                val barH = 9f
                val bx = (cpt.x - barW / 2f).coerceIn(8f, w - barW - 8f)
                val by = (cpt.y - 38f * sc).coerceAtLeast(10f)
                drawRoundRect(
                    color = StadiumVoid.copy(alpha = 0.88f),
                    topLeft = Offset(bx - 2f, by - 2f),
                    size = Size(barW + 4f, barH + 4f),
                    cornerRadius = CornerRadius(5f, 5f),
                )
                val chargeCol = when {
                    state.shotCharge > 0.84f -> DangerRed
                    state.shotCharge > 0.55f -> ChampionGold
                    else -> TurfEmerald
                }
                drawRoundRect(
                    color = chargeCol,
                    topLeft = Offset(bx, by),
                    size = Size(barW * state.shotCharge.coerceIn(0.05f, 1f), barH),
                    cornerRadius = CornerRadius(4f, 4f),
                )
            }
        }

        // 10. Rain Streaks
        if (state.weather == MatchWeather.RAIN) {
            val dropOffset = (state.halfElapsedSec * 920f) % h
            for (d in 0 until 32) {
                val rx = ((d * 67) % w.toInt().coerceAtLeast(1)).toFloat()
                val ry = ((d * 131 + dropOffset) % h)
                drawLine(
                    color = CrispWhite.copy(alpha = 0.22f),
                    start = Offset(rx, ry),
                    end = Offset(rx - 6f, ry + 18f),
                    strokeWidth = 1.5f,
                )
            }
        }

        // 11. Live Broadcast Tactical Radar Minimap (in Broadcast 3D mode)
        if (cameraMode == MatchCameraMode.BROADCAST_3D && state.phase != MatchPhase.PENALTY_SHOOTOUT) {
            drawTacticalRadarMinimap(state = state, w = w, h = h, userKitCol = userKitCol, oppKitCol = oppKitCol)
        }
    }
}

private fun DrawScope.draw3DGoal(
    isTopGoal: Boolean,
    netRipple: Float,
    proj: (Float, Float) -> Projected,
) {
    val lineY = if (isTopGoal) MatchEngine.PITCH_TOP else MatchEngine.PITCH_BOTTOM
    val backY = if (isTopGoal) MatchEngine.PITCH_TOP - 0.036f else MatchEngine.PITCH_BOTTOM + 0.036f

    val (fL, fLSc) = proj(MatchEngine.GOAL_LEFT, lineY)
    val (fR, fRSc) = proj(MatchEngine.GOAL_RIGHT, lineY)
    val (bL, bLSc) = proj(MatchEngine.GOAL_LEFT, backY)
    val (bR, bRSc) = proj(MatchEngine.GOAL_RIGHT, backY)

    val postHFront = 22f * ((fLSc + fRSc) * 0.5f)
    val postHBack = 18f * ((bLSc + bRSc) * 0.5f)
    val topFLeft = Offset(fL.x, fL.y - postHFront)
    val topFRight = Offset(fR.x, fR.y - postHFront)
    val topBLeft = Offset(bL.x, bL.y - postHBack + netRipple)
    val topBRight = Offset(bR.x, bR.y - postHBack + netRipple)

    // Semi-transparent net roof & back wall
    val roofPath = Path().apply {
        moveTo(topFLeft.x, topFLeft.y)
        lineTo(topFRight.x, topFRight.y)
        lineTo(topBRight.x, topBRight.y)
        lineTo(topBLeft.x, topBLeft.y)
        close()
    }
    drawPath(roofPath, color = CrispWhite.copy(alpha = 0.14f))

    val backPath = Path().apply {
        moveTo(topBLeft.x, topBLeft.y)
        lineTo(topBRight.x, topBRight.y)
        lineTo(bR.x, bR.y + netRipple)
        lineTo(bL.x, bL.y + netRipple)
        close()
    }
    drawPath(backPath, color = CrispWhite.copy(alpha = 0.16f))

    // Net lattice grid lines
    val netCol = CrispWhite.copy(alpha = 0.36f)
    val cols = 9
    for (c in 1 until cols) {
        val t = c.toFloat() / cols
        val tf = Offset(topFLeft.x + (topFRight.x - topFLeft.x) * t, topFLeft.y)
        val tb = Offset(topBLeft.x + (topBRight.x - topBLeft.x) * t, topBLeft.y)
        val bb = Offset(bL.x + (bR.x - bL.x) * t, bL.y + netRipple)
        drawLine(netCol, tf, tb, strokeWidth = 1f)
        drawLine(netCol, tb, bb, strokeWidth = 1f)
    }
    for (r in 1..3) {
        val t = r / 4f
        val lPt = Offset(topBLeft.x, topBLeft.y + (bL.y + netRipple - topBLeft.y) * t)
        val rPt = Offset(topBRight.x, topBRight.y + (bR.y + netRipple - topBRight.y) * t)
        drawLine(netCol, lPt, rPt, strokeWidth = 1f)
    }

    // Steel stanchions + crisp white Goalposts & Crossbar
    drawLine(Color.LightGray.copy(alpha = 0.7f), topFLeft, topBLeft, strokeWidth = 2.2f)
    drawLine(Color.LightGray.copy(alpha = 0.7f), topFRight, topBRight, strokeWidth = 2.2f)
    drawLine(Color.LightGray.copy(alpha = 0.7f), fL, bL, strokeWidth = 2f)
    drawLine(Color.LightGray.copy(alpha = 0.7f), fR, bR, strokeWidth = 2f)

    drawLine(CrispWhite, fL, topFLeft, strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(CrispWhite, fR, topFRight, strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(CrispWhite, topFLeft, topFRight, strokeWidth = 4.5f, cap = StrokeCap.Round)
}

private fun DrawScope.drawAimAndSetPieceGuides(
    state: MatchState,
    proj: (Float, Float) -> Projected,
) {
    // 1. Live Penalty Target Crosshair inside the goal mouth!
    if (state.phase == MatchPhase.PENALTY_SHOOTOUT && state.penaltyKickingForUser && !state.penaltyBallInFlight) {
        val targetNx = 0.50f + state.penaltyAimX * 0.092f
        val (basePt, sc) = proj(targetNx, MatchEngine.PITCH_TOP)
        val reticleCenter = Offset(basePt.x, basePt.y - state.penaltyAimY * 21f * sc)
        val (ballPt) = proj(state.ball.x, state.ball.y)
        drawLine(
            color = ChampionGold.copy(alpha = 0.6f),
            start = ballPt,
            end = reticleCenter,
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
        )
        drawCircle(color = ChampionGold.copy(alpha = 0.30f), radius = 14f * sc, center = reticleCenter)
        drawCircle(color = ChampionGold, radius = 14f * sc, center = reticleCenter, style = Stroke(2.4f))
        drawCircle(color = DangerRed, radius = 4f * sc, center = reticleCenter)
        return
    }

    // 2. Free Kick / Shot Charge Direction Arrow on Turf
    if ((state.activeSetPiece == SetPieceType.FREE_KICK && state.setPieceForUser) || state.isChargingShot) {
        val carrier = state.players.firstOrNull { it.id == state.controlledPlayerId } ?: return
        val (startPt, sc) = proj(state.ball.x, state.ball.y)
        val aimLen = 0.14f + state.shotCharge * 0.12f
        val endNx = (state.ball.x + carrier.dirX * aimLen).coerceIn(0.05f, 0.95f)
        val endNy = (state.ball.y + carrier.dirY * aimLen).coerceIn(0.03f, 0.96f)
        val (endPt) = proj(endNx, endNy)
        drawLine(
            color = BroadcastCyan.copy(alpha = 0.78f),
            start = startPt,
            end = endPt,
            strokeWidth = 3f * sc,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
        )
        drawCircle(color = BroadcastCyan, radius = 5f * sc, center = endPt)
    }
}

private fun DrawScope.drawArticulatedPlayer(
    p: PitchPlayer,
    pt: Offset,
    sc: Float,
    kitFill: Color,
    trimCol: Color,
    isActive: Boolean,
    isCarrier: Boolean,
    shadowsEnabled: Boolean,
    canvasW: Float,
    canvasH: Float,
    textMeasurer: TextMeasurer,
) {
    val pr = (canvasW * 0.022f).coerceIn(9.5f, 15.5f) * sc
    val dLen = hypot(p.dirX, p.dirY).coerceAtLeast(0.001f)
    val fx = p.dirX / dLen
    val fy = p.dirY / dLen
    val rx = -fy // lateral right perpendicular
    val ry = fx

    // 1. eFootball-style Active Player Ring + Directional Triangle
    if (isActive) {
        drawOval(
            color = TurfEmerald.copy(alpha = 0.25f),
            topLeft = Offset(pt.x - pr * 1.45f, pt.y - pr * 0.72f + pr * 0.35f),
            size = Size(pr * 2.9f, pr * 1.44f),
        )
        drawOval(
            color = ChampionGold,
            topLeft = Offset(pt.x - pr * 1.35f, pt.y - pr * 0.66f + pr * 0.35f),
            size = Size(pr * 2.7f, pr * 1.32f),
            style = Stroke(2.4f),
        )
        drawArc(
            color = if (p.currentStamina > 25f) TurfEmerald else DangerRed,
            startAngle = -90f,
            sweepAngle = (p.currentStamina / 100f) * 360f,
            useCenter = false,
            topLeft = Offset(pt.x - pr * 1.6f, pt.y - pr * 0.85f + pr * 0.35f),
            size = Size(pr * 3.2f, pr * 1.7f),
            style = Stroke(2.4f, cap = StrokeCap.Round),
        )
        // Forward direction chevron on turf
        val arrowTip = Offset(pt.x + fx * pr * 2.15f, pt.y + pr * 0.35f + fy * pr * 1.45f)
        drawCircle(color = ChampionGold, radius = 3.5f * sc, center = arrowTip)
    }

    if (p.skillTimer > 0f) {
        drawOval(
            color = BroadcastCyan.copy(alpha = 0.65f),
            topLeft = Offset(pt.x - pr * 1.6f, pt.y - pr * 0.8f + pr * 0.35f),
            size = Size(pr * 3.2f, pr * 1.6f),
            style = Stroke(2.4f),
        )
    }

    // 2. Floodlight Ground Shadow
    if (shadowsEnabled) {
        drawOval(
            color = Color.Black.copy(alpha = 0.36f),
            topLeft = Offset(pt.x - pr * 0.88f, pt.y + pr * 0.22f),
            size = Size(pr * 1.76f, pr * 0.78f),
        )
    }

    val skinTone = when (p.skinToneIndex) {
        0 -> Color(0xFFF3C8A0)
        1 -> Color(0xFFD9A173)
        2 -> Color(0xFF9C6644)
        else -> Color(0xFF5D3A24)
    }
    val hairTone = when (p.hairToneIndex) {
        0 -> Color(0xFF1C1917)
        1 -> Color(0xFF451A03)
        2 -> Color(0xFF78350F)
        else -> Color(0xFFD4A338)
    }

    // 3A. Goalkeeper Horizontal Diving Animation!
    if (p.diveTimer > 0f && p.position == "GK") {
        val dir = if (p.diveDirX >= 0f) 1f else -1f
        val diveY = pt.y - pr * 0.35f
        val torsoStart = Offset(pt.x - dir * pr * 0.9f, diveY)
        val torsoEnd = Offset(pt.x + dir * pr * 0.9f, diveY - pr * 0.18f)
        // Extended legs
        drawLine(Color(0xFF1E293B), torsoStart, Offset(torsoStart.x - dir * pr * 0.9f, diveY + pr * 0.2f), strokeWidth = pr * 0.36f, cap = StrokeCap.Round)
        // Diving torso
        drawLine(kitFill, torsoStart, torsoEnd, strokeWidth = pr * 0.88f, cap = StrokeCap.Round)
        // Outstretched arms + gloves
        val gloveTip = Offset(torsoEnd.x + dir * pr * 0.85f, torsoEnd.y - pr * 0.25f)
        drawLine(kitFill, torsoEnd, gloveTip, strokeWidth = pr * 0.32f, cap = StrokeCap.Round)
        drawCircle(color = CrispWhite, radius = pr * 0.24f, center = gloveTip)
        // Head
        drawCircle(color = skinTone, radius = pr * 0.36f, center = Offset(torsoEnd.x + dir * pr * 0.12f, torsoEnd.y - pr * 0.25f))
        return
    }

    // 3B. Slide Tackle Lunge Animation!
    if (p.slideTimer > 0f) {
        val hip = Offset(pt.x, pt.y + pr * 0.1f)
        val leadFoot = Offset(hip.x + fx * pr * 1.45f, hip.y + fy * pr * 1.05f)
        val backShoulder = Offset(hip.x - fx * pr * 0.7f, hip.y - fy * pr * 0.45f - pr * 0.25f)
        drawLine(kitFill, backShoulder, hip, strokeWidth = pr * 0.85f, cap = StrokeCap.Round)
        drawLine(trimCol, hip, leadFoot, strokeWidth = pr * 0.36f, cap = StrokeCap.Round)
        drawCircle(color = Color(0xFF111827), radius = pr * 0.20f, center = leadFoot)
        drawCircle(color = skinTone, radius = pr * 0.36f, center = Offset(backShoulder.x, backShoulder.y - pr * 0.3f))
        return
    }

    // 3C. Standing / Running / Kicking Articulated Footballer
    val speed = hypot(p.vx, p.vy)
    val strideAmp = if (speed > 0.015f) sin(p.stridePhase) * pr * 0.55f else 0f
    val kickExtend = if (p.kickTimer > 0f) (p.kickTimer / 0.28f) * pr * 0.85f else 0f

    val hipY = pt.y - pr * 0.05f
    val shoulderY = pt.y - pr * 0.72f
    val headCenter = Offset(pt.x + fx * pr * 0.08f, pt.y - pr * 1.22f)

    // Left & Right Feet / Legs
    val lHip = Offset(pt.x - rx * pr * 0.26f, hipY)
    val rHip = Offset(pt.x + rx * pr * 0.26f, hipY)
    val lFoot = Offset(
        lHip.x + fx * strideAmp * 0.85f,
        pt.y + pr * 0.42f + fy * strideAmp * 0.45f,
    )
    val rFoot = Offset(
        rHip.x + fx * (-strideAmp * 0.85f + kickExtend),
        pt.y + pr * 0.42f + fy * (-strideAmp * 0.45f + kickExtend * 0.65f),
    )
    // Legs (skin/socks) & Football Boots
    drawLine(skinTone, lHip, lFoot, strokeWidth = pr * 0.26f, cap = StrokeCap.Round)
    drawLine(skinTone, rHip, rFoot, strokeWidth = pr * 0.26f, cap = StrokeCap.Round)
    drawCircle(color = Color(0xFF0F172A), radius = pr * 0.17f, center = lFoot)
    drawCircle(color = Color(0xFF0F172A), radius = pr * 0.17f, center = rFoot)

    // Shorts
    drawRoundRect(
        color = trimCol,
        topLeft = Offset(pt.x - pr * 0.48f, hipY - pr * 0.22f),
        size = Size(pr * 0.96f, pr * 0.36f),
        cornerRadius = CornerRadius(3f, 3f),
    )

    // Arms (swinging opposite legs; GK wears bright gloves)
    val lShoulder = Offset(pt.x - rx * pr * 0.54f, shoulderY + pr * 0.06f)
    val rShoulder = Offset(pt.x + rx * pr * 0.54f, shoulderY + pr * 0.06f)
    val lHand = Offset(lShoulder.x - rx * pr * 0.18f - fx * strideAmp * 0.5f, lShoulder.y + pr * 0.46f)
    val rHand = Offset(rShoulder.x + rx * pr * 0.18f + fx * strideAmp * 0.5f, rShoulder.y + pr * 0.46f)
    drawLine(skinTone, lShoulder, lHand, strokeWidth = pr * 0.21f, cap = StrokeCap.Round)
    drawLine(skinTone, rShoulder, rHand, strokeWidth = pr * 0.21f, cap = StrokeCap.Round)
    if (p.position == "GK") {
        drawCircle(color = CrispWhite, radius = pr * 0.19f, center = lHand)
        drawCircle(color = CrispWhite, radius = pr * 0.19f, center = rHand)
    }

    // Jersey Torso + Kit Center Stripe
    val jerseyPath = Path().apply {
        moveTo(pt.x - pr * 0.58f, shoulderY)
        lineTo(pt.x + pr * 0.58f, shoulderY)
        lineTo(pt.x + pr * 0.46f, hipY - pr * 0.12f)
        lineTo(pt.x - pr * 0.46f, hipY - pr * 0.12f)
        close()
    }
    drawPath(jerseyPath, color = kitFill)
    drawPath(jerseyPath, color = if (isCarrier) ChampionGold else CrispWhite.copy(alpha = 0.85f), style = Stroke(if (isCarrier) 2.2f else 1.2f))

    // Kit accent sash/stripe
    drawLine(
        color = trimCol.copy(alpha = 0.85f),
        start = Offset(pt.x, shoulderY + pr * 0.05f),
        end = Offset(pt.x, hipY - pr * 0.14f),
        strokeWidth = pr * 0.24f,
    )

    // Jersey Number on Shirt (when close enough to read cleanly)
    if (sc > 0.82f) {
        val numMeasured = textMeasurer.measure(
            text = "${p.jerseyNumber}",
            style = TextStyle(color = CrispWhite, fontSize = (7.5f * sc).coerceIn(6.5f, 10f).sp, fontWeight = FontWeight.ExtraBold),
        )
        drawText(
            numMeasured,
            topLeft = Offset(pt.x - numMeasured.size.width / 2f, shoulderY + pr * 0.08f),
        )
    }

    // Head + Hair Cap
    drawCircle(color = skinTone, radius = pr * 0.35f, center = headCenter)
    drawArc(
        color = hairTone,
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = true,
        topLeft = Offset(headCenter.x - pr * 0.35f, headCenter.y - pr * 0.37f),
        size = Size(pr * 0.70f, pr * 0.62f),
    )

    // Yellow Card badge
    if (p.yellowCards > 0) {
        drawRect(
            color = ChampionGold,
            topLeft = Offset(pt.x + pr * 0.62f, headCenter.y - pr * 0.2f),
            size = Size(5.5f * sc, 8f * sc),
        )
    }

    // Nameplate for Active Player or Ball Carrier
    if (isActive || isCarrier) {
        val label = "#${p.jerseyNumber} ${p.name.substringAfter(' ').take(9)}"
        val measured = textMeasurer.measure(
            text = label,
            style = TextStyle(color = CrispWhite, fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
        )
        val lw = measured.size.width.toFloat()
        val lh = measured.size.height.toFloat()
        val lx = (pt.x - lw / 2f).coerceIn(4f, canvasW - lw - 4f)
        val ly = (pt.y + pr * 0.65f + 4f).coerceAtMost(canvasH - lh - 4f)
        drawRoundRect(
            color = StadiumVoid.copy(alpha = 0.82f),
            topLeft = Offset(lx - 5f, ly - 1.5f),
            size = Size(lw + 10f, lh + 3f),
            cornerRadius = CornerRadius(5f, 5f),
        )
        drawText(measured, topLeft = Offset(lx, ly))
    }
}

private fun DrawScope.drawTacticalRadarMinimap(
    state: MatchState,
    w: Float,
    h: Float,
    userKitCol: Color,
    oppKitCol: Color,
) {
    val mapW = (w * 0.26f).coerceIn(88f, 132f)
    val mapH = mapW * 1.38f
    val left = w - mapW - 10f
    val top = h - mapH - 10f

    drawRoundRect(
        color = StadiumVoid.copy(alpha = 0.76f),
        topLeft = Offset(left, top),
        size = Size(mapW, mapH),
        cornerRadius = CornerRadius(8f, 8f),
    )
    drawRoundRect(
        color = TurfEmerald.copy(alpha = 0.55f),
        topLeft = Offset(left, top),
        size = Size(mapW, mapH),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(1.5f),
    )
    // Halfway & box lines on minimap
    drawLine(
        color = CrispWhite.copy(alpha = 0.35f),
        start = Offset(left + 3f, top + mapH * 0.5f),
        end = Offset(left + mapW - 3f, top + mapH * 0.5f),
        strokeWidth = 1f,
    )
    drawCircle(
        color = CrispWhite.copy(alpha = 0.35f),
        radius = mapW * 0.14f,
        center = Offset(left + mapW * 0.5f, top + mapH * 0.5f),
        style = Stroke(1f),
    )

    state.players.filter { !it.isSentOff }.forEach { p ->
        val mx = left + p.x * mapW
        val my = top + p.y * mapH
        val col = if (p.isUserTeam) userKitCol else oppKitCol
        if (p.id == state.controlledPlayerId && p.isUserTeam) {
            drawCircle(color = ChampionGold, radius = 4.2f, center = Offset(mx, my), style = Stroke(1.5f))
        }
        drawCircle(color = col, radius = 2.6f, center = Offset(mx, my))
    }

    val bx = left + state.ball.x * mapW
    val by = top + state.ball.y * mapH
    drawCircle(color = CrispWhite, radius = 2.6f, center = Offset(bx, by))
}

@Composable
fun ReplayPitchCanvas(
    frame: ReplayFrame,
    userKitHex: Long,
    opponentKitHex: Long,
    cameraMode: MatchCameraMode,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp)),
    ) {
        val w = size.width
        val h = size.height
        val camX = (0.50f + (frame.ballX - 0.50f) * 0.44f).coerceIn(0.32f, 0.68f)
        val camY = frame.ballY.coerceIn(0.22f, 0.78f)
        fun proj(nx: Float, ny: Float) = projectBroadcastPoint(nx, ny, camX, camY, w, h, cameraMode)

        drawRect(color = Color(0xFF0A2418), size = size)

        val stripes = 12
        for (i in 0 until stripes) {
            val y0 = MatchEngine.PITCH_TOP + (MatchEngine.PITCH_BOTTOM - MatchEngine.PITCH_TOP) * (i.toFloat() / stripes)
            val y1 = MatchEngine.PITCH_TOP + (MatchEngine.PITCH_BOTTOM - MatchEngine.PITCH_TOP) * ((i + 1f) / stripes)
            val (tl) = proj(MatchEngine.PITCH_LEFT, y0)
            val (tr) = proj(MatchEngine.PITCH_RIGHT, y0)
            val (br) = proj(MatchEngine.PITCH_RIGHT, y1)
            val (bl) = proj(MatchEngine.PITCH_LEFT, y1)
            val path = Path().apply {
                moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
            }
            drawPath(path, color = if (i % 2 == 0) TurfPitchLight else TurfPitchDark)
        }

        draw3DGoal(isTopGoal = true, netRipple = 0f, proj = ::proj)

        frame.players.sortedBy { it.y }.forEach { snap ->
            val (pt, sc) = proj(snap.x, snap.y)
            val col = when {
                snap.isUserTeam && snap.isGk -> ChampionGold
                snap.isUserTeam -> Color(userKitHex)
                snap.isGk -> BroadcastCyan
                else -> Color(opponentKitHex)
            }
            val synthetic = PitchPlayer(
                id = snap.id,
                name = "#${snap.jerseyNumber}",
                position = if (snap.isGk) "GK" else "MID",
                jerseyNumber = snap.jerseyNumber,
                ovr = 75,
                pace = 75,
                shooting = 75,
                passing = 75,
                defending = 75,
                staminaMax = 80,
                currentStamina = 100f,
                isUserTeam = snap.isUserTeam,
                slotIndex = 0,
                homeX = snap.x,
                homeY = snap.y,
                x = snap.x,
                y = snap.y,
                dirX = snap.dirX,
                dirY = snap.dirY,
                stridePhase = snap.stridePhase,
                diveTimer = snap.diveTimer,
                diveDirX = snap.diveDirX,
            )
            drawArticulatedPlayer(
                p = synthetic,
                pt = pt,
                sc = sc,
                kitFill = col,
                trimCol = CrispWhite,
                isActive = false,
                isCarrier = false,
                shadowsEnabled = true,
                canvasW = w,
                canvasH = h,
                textMeasurer = textMeasurer,
            )
        }

        val (bpt, bsc) = proj(frame.ballX, frame.ballY)
        val br = 7.5f * bsc * (1f + frame.ballZ * 1.8f)
        drawCircle(color = CrispWhite, radius = br, center = Offset(bpt.x, bpt.y - frame.ballZ * 56f * bsc))
        drawCircle(color = StadiumVoid, radius = br, center = Offset(bpt.x, bpt.y - frame.ballZ * 56f * bsc), style = Stroke(2f))
    }
}
