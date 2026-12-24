package com.hrcan.deadbar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hrcan.deadbar.model.GameState
import com.hrcan.deadbar.model.NumFmt
import com.hrcan.deadbar.model.Zones
import com.hrcan.deadbar.ui.sprites.PixelSprites
import com.hrcan.deadbar.ui.theme.DeadBarColors
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun BattleStripSection(
    state: GameState,
    onCollectCrate: (Long) -> Unit,
    onClaimAirdrop: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleCompact: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenCrateQuick: () -> Unit
) {
    val zoneInfo = Zones.all[state.currentZone.coerceIn(0, Zones.all.lastIndex)]
    val stripHeight = if (state.compactStrip) 155.dp else 275.dp
    val activeBoss = state.enemies.firstOrNull { it.isBoss }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeadBarColors.BgDeep)
            .border(1.dp, DeadBarColors.BorderMuted)
    ) {
        // Top Tactical Taskbar HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101618))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (state.endlessMode) "SONSUZ #${state.endlessWave}"
                        else "BÖLGE ${Zones.stageLabel(state.currentZone, state.currentStage)}",
                        color = DeadBarColors.Amber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (state.endlessMode) "Dalga ${state.killsInWave}/${state.killsNeededForWave}"
                        else "Dalga ${state.waveInStage}/5",
                        color = DeadBarColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
                val prestigeStr = if (state.prestigeMedals > 0) " • 🚁${state.prestigeMedals}" else ""
                Text(
                    text = "${state.squadName} • ${NumFmt.short(state.totalKills)} Zombi$prestigeStr",
                    color = DeadBarColors.TextDim,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Compact Scrap counter (K/M/B formatted)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeadBarColors.BgCard)
                        .border(1.dp, DeadBarColors.Amber.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${NumFmt.short(state.scrap)} H",
                        color = DeadBarColors.Amber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                if (state.pendingCrates > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(DeadBarColors.RustOrange.copy(alpha = 0.25f))
                            .border(1.dp, DeadBarColors.RustOrange, RoundedCornerShape(6.dp))
                            .clickable { onOpenCrateQuick() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "📦${state.pendingCrates}",
                            color = DeadBarColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }

                // Speed button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (state.gameSpeed > 1) DeadBarColors.ToxicGreen.copy(alpha = 0.2f) else DeadBarColors.BgCardElevated)
                        .border(
                            1.dp,
                            if (state.gameSpeed > 1) DeadBarColors.ToxicGreen else DeadBarColors.BorderHighlight,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { onCycleSpeed() }
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${state.gameSpeed}x",
                        color = if (state.gameSpeed > 1) DeadBarColors.ToxicGreen else DeadBarColors.TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                // Retro SFX Mute/Unmute button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeadBarColors.BgCardElevated)
                        .border(1.dp, DeadBarColors.BorderMuted, RoundedCornerShape(6.dp))
                        .clickable { onToggleSound() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (state.soundEnabled) "🔊" else "🔇",
                        fontSize = 10.sp
                    )
                }

                // Compact strip toggle
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeadBarColors.BgCardElevated)
                        .border(1.dp, DeadBarColors.BorderMuted, RoundedCornerShape(6.dp))
                        .clickable { onToggleCompact() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (state.compactStrip) "▼" else "▲",
                        color = DeadBarColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Live 16-bit Parallax Battle Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stripHeight)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(state.groundCrates, state.activeAirdrop) {
                        detectTapGestures { offset ->
                            val tapNormX = offset.x / size.width.coerceAtLeast(1)
                            val drop = state.activeAirdrop
                            if (drop != null && drop.landed && abs(drop.x - tapNormX) < 0.14f) {
                                onClaimAirdrop()
                                return@detectTapGestures
                            }
                            val hit = state.groundCrates.minByOrNull { abs(it.x - tapNormX) }
                            if (hit != null && abs(hit.x - tapNormX) < 0.14f) {
                                onCollectCrate(hit.id)
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val groundY = h * 0.78f
                val items = state.itemMap()
                val walkFrame = (state.animTick / 7) % 2
                val pulse = (0.72f + 0.28f * sin(state.animTick * 0.14f))

                // 1. Sky / Underground Bunker ceiling gradient + atmospheric fog
                drawRect(
                    brush = Brush.verticalGradient(listOf(zoneInfo.skyTop, zoneInfo.skyBottom)),
                    size = Size(w, groundY)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, zoneInfo.accentFog),
                        startY = groundY * 0.50f,
                        endY = groundY
                    ),
                    topLeft = Offset(0f, groundY * 0.50f),
                    size = Size(w, groundY * 0.50f)
                )

                // Celestial / Biome beacon
                when (state.currentZone) {
                    2 -> drawCircle(Color(0x55D93838).copy(alpha = 0.55f * pulse), h * 0.10f, Offset(w * 0.85f, h * 0.20f))
                    3 -> drawCircle(Color(0x44A8E040).copy(alpha = 0.5f * pulse), h * 0.11f, Offset(w * 0.84f, h * 0.21f))
                    4 -> {
                        // Flickering bunker emergency ceiling lamps
                        val lampStep = 140f
                        val lOff = (state.scrollOffset * 0.6f) % lampStep
                        var lx = -lOff
                        while (lx < w + lampStep) {
                            drawRect(Color(0xFF332842), Offset(lx, 0f), Size(28f, 10f))
                            drawCircle(
                                color = DeadBarColors.RarityMythic.copy(alpha = 0.24f * pulse),
                                radius = 44f,
                                center = Offset(lx + 14f, 18f)
                            )
                            lx += lampStep
                        }
                    }
                    else -> drawCircle(Color(0x36DCE6E8), h * 0.09f, Offset(w * 0.85f, h * 0.20f))
                }

                // 2. Varied DayZ Silhouette Skyline
                val farStep = 145f
                val farOffset = (state.scrollOffset * 0.22f) % (farStep * 4f)
                var bx = -farOffset - farStep
                var bIdx = 0
                while (bx < w + farStep * 2f) {
                    if (state.currentZone == 4) {
                        // Underground concrete bunker pillars & hazard stripes
                        drawRect(Color(0xFF1A1524), Offset(bx, 0f), Size(32f, groundY))
                        drawRect(Color(0x66D9A44E), Offset(bx, groundY - 22f), Size(32f, 6f))
                    } else {
                        when (bIdx % 4) {
                            0 -> {
                                val bh = h * 0.42f
                                val bw = 84f
                                drawRect(Color(0xFF141C1E), Offset(bx, groundY - bh), Size(bw, bh))
                                drawRect(Color(0xFF1B2528), Offset(bx, groundY - bh - 10f), Size(48f, 10f))
                                for (wy in 0..3) {
                                    for (wx in 0..2) {
                                        val lit = ((bIdx + wy * 3 + wx) % 7 == 0)
                                        drawRect(
                                            color = if (lit) Color(0x77D9A44E) else Color(0xFF0B1012),
                                            topLeft = Offset(bx + 10f + wx * 22f, groundY - bh + 12f + wy * 20f),
                                            size = Size(12f, 10f)
                                        )
                                    }
                                }
                            }
                            1 -> {
                                val bh = h * 0.21f
                                val bw = 96f
                                drawRect(Color(0xFF172022), Offset(bx, groundY - bh), Size(bw, bh))
                                drawRect(Color(0xFF232E30), Offset(bx - 4f, groundY - bh - 6f), Size(bw + 8f, 6f))
                                drawRect(Color(0xFF0C1112), Offset(bx + 26f, groundY - bh * 0.65f), Size(44f, bh * 0.65f))
                            }
                            2 -> {
                                val poleH = h * 0.45f
                                drawRect(Color(0xFF161F21), Offset(bx + 36f, groundY - poleH), Size(10f, poleH))
                                drawRect(Color(0xFF1D282B), Offset(bx + 18f, groundY - poleH - 16f), Size(46f, 24f))
                                if (state.currentZone >= 2) {
                                    drawCircle(
                                        color = if (state.currentZone == 3) DeadBarColors.ToxicGreen.copy(alpha = 0.85f * pulse)
                                        else DeadBarColors.BloodRed.copy(alpha = 0.85f * pulse),
                                        radius = 4.5f,
                                        center = Offset(bx + 41f, groundY - poleH - 18f)
                                    )
                                }
                            }
                            else -> {
                                val bh = h * 0.30f
                                val bw = 68f
                                drawRect(Color(0xFF131B1D), Offset(bx + 8f, groundY - bh), Size(bw, bh))
                                for (wy in 0..2) {
                                    drawRect(Color(0xFF0A0F11), Offset(bx + 20f, groundY - bh + 12f + wy * 18f), Size(14f, 9f))
                                    drawRect(Color(0xFF0A0F11), Offset(bx + 44f, groundY - bh + 12f + wy * 18f), Size(14f, 9f))
                                }
                            }
                        }
                    }
                    bx += farStep
                    bIdx++
                }

                // 3. Layered Chernarus Pine Forest + flickering campfire barrel (outdoors)
                if (state.currentZone < 4) {
                    val treeStep = 76f
                    val treeOffset = (state.scrollOffset * 0.55f) % (treeStep * 3f)
                    var tx = -treeOffset - treeStep
                    var tIdx = 0
                    while (tx < w + treeStep) {
                        val scale = if (tIdx % 2 == 0) 1.0f else 0.78f
                        val treeH = h * 0.26f * scale
                        val leafColor = when (state.currentZone) {
                            1 -> Color(0xFF1E3822)
                            3 -> Color(0xFF28331B)
                            else -> Color(0xFF1A291E)
                        }
                        val topColor = when (state.currentZone) {
                            1 -> Color(0xFF2A4D30)
                            3 -> Color(0xFF394A22)
                            else -> Color(0xFF233827)
                        }
                        drawRect(leafColor, Offset(tx + 8f, groundY - treeH * 0.55f), Size(32f * scale, treeH * 0.40f))
                        drawRect(topColor, Offset(tx + 14f, groundY - treeH * 0.85f), Size(20f * scale, treeH * 0.35f))
                        drawRect(topColor, Offset(tx + 19f, groundY - treeH), Size(10f * scale, treeH * 0.20f))
                        drawRect(Color(0xFF2E2218), Offset(tx + 21f, groundY - treeH * 0.16f), Size(6f, treeH * 0.16f))
                        // Flickering roadside burn barrel every 5th tree
                        if (tIdx % 5 == 2) {
                            val barrelX = tx + 46f
                            drawCircle(
                                color = DeadBarColors.RustOrange.copy(alpha = 0.25f * pulse),
                                radius = 26f,
                                center = Offset(barrelX + 7f, groundY - 18f)
                            )
                            drawRect(Color(0xFF382C26), Offset(barrelX, groundY - 18f), Size(14f, 18f))
                            drawRect(DeadBarColors.RustOrange, Offset(barrelX + 2f, groundY - 25f - (state.animTick % 3)), Size(10f, 8f))
                            drawRect(DeadBarColors.Amber, Offset(barrelX + 4f, groundY - 29f + (state.animTick % 2)), Size(6f, 6f))
                        }
                        tx += treeStep
                        tIdx++
                    }
                }

                // 4. Asphalt Road & Lane Markings
                drawRect(zoneInfo.groundColor, Offset(0f, groundY), Size(w, h - groundY))
                drawLine(Color(0xFF47544F), Offset(0f, groundY), Offset(w, groundY), strokeWidth = 2.5f)
                val roadOffset = (state.scrollOffset * 1.4f) % 72f
                var rx = -roadOffset
                while (rx < w + 72f) {
                    drawRect(
                        color = Color(0x66C7B575),
                        topLeft = Offset(rx, groundY + (h - groundY) * 0.46f),
                        size = Size(32f, 4.5f)
                    )
                    rx += 72f
                }

                // Atmospheric weather particles (ash / rain / radioactive spores)
                val weatherColor = when (state.currentZone) {
                    3 -> Color(0x66B4F04A)
                    2 -> Color(0x55F07A4A)
                    else -> Color(0x44DCE6E0)
                }
                for (p in 0..9) {
                    val pxPos = ((w - ((state.scrollOffset * (0.8f + p * 0.15f) + p * 137f) % (w + 40f))) + w) % w
                    val pyPos = (h * 0.16f + (p * 37f) % (groundY * 0.74f)) + sin(state.animTick * 0.08f + p) * 4f
                    drawRect(weatherColor, Offset(pxPos, pyPos), Size(3.2f, 3.2f))
                }

                val spritePx = (h * 0.030f).coerceIn(3.6f, 6.0f)
                val spriteDrawSize = spritePx * 16f

                // 5. Ground Supply Crates
                state.groundCrates.forEach { crate ->
                    val cx = crate.x * w
                    val bob = sin(crate.age * 5f) * 4f
                    val cratePx = spritePx * 0.72f
                    val crateSize = cratePx * 10f
                    drawCircle(crate.rarity.color.copy(alpha = 0.34f), crateSize * 0.72f, Offset(cx, groundY - crateSize * 0.45f + bob))
                    with(PixelSprites) {
                        drawMatrix(crateMatrix(), Offset(cx - crateSize / 2f, groundY - crateSize + bob), cratePx)
                    }
                }

                // 5b. Modded DayZ Airdrop Parachute + Red Flare Smoke!
                state.activeAirdrop?.let { drop ->
                    val ax = drop.x * w
                    val dropPx = spritePx * 0.92f
                    val crateSize = dropPx * 10f
                    val ay = if (drop.landed) (groundY - crateSize) else (drop.y * (groundY - crateSize))

                    if (!drop.landed) {
                        // Parachute canopy + cords
                        drawArc(
                            color = Color(0xFFDCE6DF),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(ax - crateSize * 0.85f, ay - crateSize * 1.35f),
                            size = Size(crateSize * 1.7f, crateSize * 1.1f)
                        )
                        drawLine(Color(0xAA9AA7A0), Offset(ax - crateSize * 0.65f, ay - crateSize * 0.8f), Offset(ax - crateSize * 0.25f, ay), 1.5f)
                        drawLine(Color(0xAA9AA7A0), Offset(ax + crateSize * 0.65f, ay - crateSize * 0.8f), Offset(ax + crateSize * 0.25f, ay), 1.5f)
                    } else {
                        // Pulsing Mythic/Red flare glow + rising red smoke pixels!
                        drawCircle(DeadBarColors.BloodRed.copy(alpha = 0.35f * pulse), crateSize * 0.95f, Offset(ax, ay + crateSize * 0.45f))
                        for (sIdx in 0..5) {
                            val smokeY = ay - ((drop.flareAge * 40f + sIdx * 18f) % 95f)
                            val smokeX = ax + sin(drop.flareAge * 3f + sIdx) * 8f
                            drawRect(
                                color = DeadBarColors.BloodRed.copy(alpha = (0.65f - sIdx * 0.08f).coerceAtLeast(0.15f)),
                                topLeft = Offset(smokeX - 4f, smokeY),
                                size = Size(8f + sIdx, 8f + sIdx)
                            )
                        }
                    }
                    with(PixelSprites) {
                        drawMatrix(crateMatrix(), Offset(ax - crateSize / 2f, ay), dropPx, tintFlash = DeadBarColors.Amber)
                    }
                }

                // 6. Survivors (supports up to 4 heroes cleanly!) with ground shadows
                val heroSpacing = if (state.squad.size >= 4) 0.072f else 0.095f
                state.squad.forEachIndexed { idx, hero ->
                    val normX = 0.03f + (state.squad.size - 1 - idx) * heroSpacing
                    val hx = normX * w
                    val hy = groundY - spriteDrawSize + 6f

                    // Ground shadow oval
                    drawOval(
                        color = Color(0x66000000),
                        topLeft = Offset(hx + spriteDrawSize * 0.16f, groundY - 4f),
                        size = Size(spriteDrawSize * 0.68f, 9f)
                    )

                    if (state.adrenalineTimer > 0f) {
                        drawCircle(DeadBarColors.ToxicGreen.copy(alpha = 0.24f), spriteDrawSize * 0.58f, Offset(hx + spriteDrawSize / 2f, hy + spriteDrawSize / 2f))
                    }
                    if (hero.shieldTimer > 0f) {
                        drawCircle(DeadBarColors.TacticalCyan.copy(alpha = 0.28f), spriteDrawSize * 0.62f, Offset(hx + spriteDrawSize / 2f, hy + spriteDrawSize / 2f))
                    }

                    with(PixelSprites) {
                        drawMatrix(
                            matrix = heroMatrix(hero.heroClass, walkFrame),
                            topLeft = Offset(hx, hy),
                            pixelSize = spritePx,
                            tintFlash = if (hero.attackFlash > 0.2f) Color.White else null,
                            alpha = if (hero.currentHp <= 0) 0.35f else 1f
                        )
                    }

                    if (hero.attackFlash > 0.4f) {
                        drawCircle(DeadBarColors.Amber, spritePx * 2.1f, Offset(hx + spriteDrawSize + 3f, hy + spriteDrawSize * 0.56f))
                    }

                    val maxHp = hero.maxHp(items, state.combatBonusPct).coerceAtLeast(1)
                    val hpFrac = (hero.currentHp.toFloat() / maxHp).coerceIn(0f, 1f)
                    val barW = spriteDrawSize * 0.85f
                    drawRect(Color(0xBB000000), Offset(hx + 5f, hy - 10f), Size(barW, 6f))
                    drawRect(
                        color = if (hpFrac > 0.35f) DeadBarColors.ToxicGreen else DeadBarColors.BloodRed,
                        topLeft = Offset(hx + 5f, hy - 10f),
                        size = Size(barW * hpFrac, 6f)
                    )
                }

                // 7. Zombies with ground shadows
                state.enemies.forEach { enemy ->
                    val scale = if (enemy.isBoss) 1.44f else 1.0f
                    val ePx = spritePx * scale
                    val eSize = ePx * 16f
                    val ex = enemy.x * w - eSize / 2f
                    val ey = groundY - eSize + 6f

                    drawOval(
                        color = Color(0x66000000),
                        topLeft = Offset(ex + eSize * 0.16f, groundY - 4f),
                        size = Size(eSize * 0.68f, 9f)
                    )

                    if (enemy.burnTimer > 0f) {
                        drawCircle(DeadBarColors.RustOrange.copy(alpha = 0.34f), eSize * 0.55f, Offset(ex + eSize / 2f, ey + eSize / 2f))
                    }

                    with(PixelSprites) {
                        drawMatrix(
                            matrix = enemyMatrix(enemy.kind, walkFrame),
                            topLeft = Offset(ex, ey),
                            pixelSize = ePx,
                            tintFlash = if (enemy.hitFlash > 0.1f) Color.White else null
                        )
                    }

                    val hpFrac = (enemy.hp.toFloat() / enemy.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val barW = eSize * 0.82f
                    drawRect(Color(0xBB000000), Offset(ex + 5f, ey - 10f), Size(barW, if (enemy.isBoss) 8f else 5.5f))
                    drawRect(
                        color = if (enemy.isBoss) DeadBarColors.RarityMythic else DeadBarColors.BloodRed,
                        topLeft = Offset(ex + 5f, ey - 10f),
                        size = Size(barW * hpFrac, if (enemy.isBoss) 8f else 5.5f)
                    )
                }

                // 8. Projectiles & AoE blasts
                state.projectiles.forEach { p ->
                    val py = groundY - spriteDrawSize * (1f - p.y)
                    if (p.isAoe) {
                        drawCircle(p.color.copy(alpha = (p.life * 2.5f).coerceIn(0f, 0.5f)), spriteDrawSize * 1.15f, Offset(p.endX * w, groundY - spriteDrawSize * 0.5f))
                    } else {
                        drawLine(p.color.copy(alpha = (p.life * 4f).coerceIn(0f, 1f)), Offset(p.startX * w, py), Offset(p.endX * w, py), strokeWidth = 3.5f)
                    }
                }

                // 9. Hit Impact Particles
                state.particles.forEach { pt ->
                    drawRect(
                        color = pt.color.copy(alpha = (pt.life * 2.2f).coerceIn(0f, 1f)),
                        topLeft = Offset(pt.x * w, pt.y * h),
                        size = Size(4.5f, 4.5f)
                    )
                }

                // 10. Floating Damage / Heal Numbers (clamped inside screen bounds)
                val textPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.MONOSPACE
                    isFakeBoldText = true
                    textSize = if (state.compactStrip) 26f else 33f
                }
                state.floatingTexts.forEach { ft ->
                    textPaint.color = ft.color.copy(alpha = ft.life.coerceIn(0f, 1f)).toArgb()
                    val clampedX = (ft.x * w).coerceIn(85f, w - 95f)
                    drawContext.canvas.nativeCanvas.drawText(ft.text, clampedX, ft.y * h, textPaint)
                }
            }

            // Dedicated Boss HP Bar
            if (activeBoss != null) {
                val bossFrac = (activeBoss.hp.toFloat() / activeBoss.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC160D12))
                        .border(1.dp, DeadBarColors.RarityMythic, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "💀 BOSS: ${activeBoss.name.uppercase()}",
                            color = DeadBarColors.RarityMythic,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${NumFmt.short(activeBoss.hp)} / ${NumFmt.short(activeBoss.maxHp)}",
                            color = DeadBarColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF2A1822))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(bossFrac)
                                .background(DeadBarColors.RarityMythic)
                        )
                    }
                }
            } else {
                state.statusBanner?.let { msg ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCC0D1214))
                            .border(1.dp, DeadBarColors.Amber.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = msg,
                            color = DeadBarColors.Amber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            // Active Modded DayZ Consumable Buffs (bottom-left of strip)
            if (state.energyDrinkTimer > 0f || state.morphineTimer > 0f || state.radPillTimer > 0f) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (state.energyDrinkTimer > 0f) {
                        BuffBadge("⚡${state.energyDrinkTimer.toInt()}s", DeadBarColors.Amber)
                    }
                    if (state.morphineTimer > 0f) {
                        BuffBadge("💉${state.morphineTimer.toInt()}s", DeadBarColors.TacticalCyan)
                    }
                    if (state.radPillTimer > 0f) {
                        BuffBadge("☢${state.radPillTimer.toInt()}s", DeadBarColors.ToxicGreen)
                    }
                }
            }
        }
    }
}

@Composable
private fun BuffBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xCC0D1214))
            .border(1.dp, color, RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(text, color = color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
    }
}
