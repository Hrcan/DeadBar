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
import com.hrcan.deadbar.model.Zones
import com.hrcan.deadbar.ui.sprites.PixelSprites
import com.hrcan.deadbar.ui.theme.DeadBarColors
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun BattleStripSection(
    state: GameState,
    onCollectCrate: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleCompact: () -> Unit,
    onOpenCrateQuick: () -> Unit
) {
    val zoneInfo = Zones.all[state.currentZone.coerceIn(0, 2)]
    // Bigger, bolder battle strip (275dp normal / 155dp compact)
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
                Text(
                    text = "${state.squadName} • ${state.totalKills} Zombi",
                    color = DeadBarColors.TextDim,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Scrap counter
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeadBarColors.BgCard)
                        .border(1.dp, DeadBarColors.Amber.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${state.scrap} Hurda",
                        color = DeadBarColors.Amber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                // Pending crates quick badge
                if (state.pendingCrates > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(DeadBarColors.RustOrange.copy(alpha = 0.25f))
                            .border(1.dp, DeadBarColors.RustOrange, RoundedCornerShape(6.dp))
                            .clickable { onOpenCrateQuick() }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "📦${state.pendingCrates}",
                            color = DeadBarColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                // Speed button (highlighted when >1x or upgradeable)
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
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${state.gameSpeed}x",
                        color = if (state.gameSpeed > 1) DeadBarColors.ToxicGreen else DeadBarColors.TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                // Compact strip toggle
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeadBarColors.BgCardElevated)
                        .border(1.dp, DeadBarColors.BorderMuted, RoundedCornerShape(6.dp))
                        .clickable { onToggleCompact() }
                        .padding(horizontal = 7.dp, vertical = 4.dp)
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
                    .pointerInput(state.groundCrates) {
                        detectTapGestures { offset ->
                            val tapNormX = offset.x / size.width.coerceAtLeast(1)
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

                // 1. Sky gradient + distant mist band
                drawRect(
                    brush = Brush.verticalGradient(listOf(zoneInfo.skyTop, zoneInfo.skyBottom)),
                    size = Size(w, groundY)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0x28DCE6E0)),
                        startY = groundY * 0.55f,
                        endY = groundY
                    ),
                    topLeft = Offset(0f, groundY * 0.55f),
                    size = Size(w, groundY * 0.45f)
                )

                // Moon / Red Military Beacon (pulses in Zone 3)
                val pulse = (0.75f + 0.25f * sin(state.animTick * 0.12f))
                drawCircle(
                    color = if (state.currentZone == 2) Color(0x55D93838).copy(alpha = 0.45f * pulse) else Color(0x33DCE6E8),
                    radius = h * 0.095f,
                    center = Offset(w * 0.85f, h * 0.20f)
                )

                // 2. Varied DayZ Silhouette Skyline (ruined Soviet apartments, water tower, radar dish)
                val farStep = 145f
                val farOffset = (state.scrollOffset * 0.22f) % (farStep * 4f)
                var bx = -farOffset - farStep
                var bIdx = 0
                while (bx < w + farStep * 2f) {
                    when (bIdx % 4) {
                        0 -> {
                            // Tall ruined Khrushchyovka apartment block
                            val bh = h * 0.40f
                            val bw = 82f
                            drawRect(Color(0xFF141C1E), Offset(bx, groundY - bh), Size(bw, bh))
                            // Broken corner roof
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
                            // Low warehouse / military bunker
                            val bh = h * 0.20f
                            val bw = 96f
                            drawRect(Color(0xFF172022), Offset(bx, groundY - bh), Size(bw, bh))
                            drawRect(Color(0xFF232E30), Offset(bx - 4f, groundY - bh - 6f), Size(bw + 8f, 6f))
                            drawRect(Color(0xFF0C1112), Offset(bx + 26f, groundY - bh * 0.65f), Size(44f, bh * 0.65f))
                        }
                        2 -> {
                            // Water tower or NWAF radar mast
                            val poleH = h * 0.44f
                            drawRect(Color(0xFF161F21), Offset(bx + 36f, groundY - poleH), Size(10f, poleH))
                            drawRect(Color(0xFF1D282B), Offset(bx + 18f, groundY - poleH - 16f), Size(46f, 24f))
                            if (state.currentZone == 2) {
                                drawCircle(
                                    color = DeadBarColors.BloodRed.copy(alpha = 0.85f * pulse),
                                    radius = 4f,
                                    center = Offset(bx + 41f, groundY - poleH - 18f)
                                )
                            }
                        }
                        else -> {
                            // Medium ruined block
                            val bh = h * 0.29f
                            val bw = 68f
                            drawRect(Color(0xFF131B1D), Offset(bx + 8f, groundY - bh), Size(bw, bh))
                            for (wy in 0..2) {
                                drawRect(Color(0xFF0A0F11), Offset(bx + 20f, groundY - bh + 12f + wy * 18f), Size(14f, 9f))
                                drawRect(Color(0xFF0A0F11), Offset(bx + 44f, groundY - bh + 12f + wy * 18f), Size(14f, 9f))
                            }
                        }
                    }
                    bx += farStep
                    bIdx++
                }

                // 3. Layered Chernarus Pine Forest (mid parallax)
                val treeStep = 76f
                val treeOffset = (state.scrollOffset * 0.55f) % (treeStep * 3f)
                var tx = -treeOffset - treeStep
                var tIdx = 0
                while (tx < w + treeStep) {
                    val scale = if (tIdx % 2 == 0) 1.0f else 0.78f
                    val treeH = h * 0.26f * scale
                    val leafColor = if (state.currentZone == 1) Color(0xFF1E3622) else Color(0xFF1A291E)
                    val topColor = if (state.currentZone == 1) Color(0xFF28472D) else Color(0xFF233827)
                    // Tiered pixel pine
                    drawRect(leafColor, Offset(tx + 8f, groundY - treeH * 0.55f), Size(32f * scale, treeH * 0.40f))
                    drawRect(topColor, Offset(tx + 14f, groundY - treeH * 0.85f), Size(20f * scale, treeH * 0.35f))
                    drawRect(topColor, Offset(tx + 19f, groundY - treeH), Size(10f * scale, treeH * 0.20f))
                    drawRect(Color(0xFF2E2218), Offset(tx + 21f, groundY - treeH * 0.16f), Size(6f, treeH * 0.16f))
                    tx += treeStep
                    tIdx++
                }

                // 4. Cracked Asphalt Road & Barricade details
                drawRect(
                    color = zoneInfo.groundColor,
                    topLeft = Offset(0f, groundY),
                    size = Size(w, h - groundY)
                )
                drawLine(
                    color = Color(0xFF47544F),
                    start = Offset(0f, groundY),
                    end = Offset(w, groundY),
                    strokeWidth = 2.5f
                )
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

                // Subtle drifting ash / mist particles
                for (p in 0..7) {
                    val pxPos = ((w - ((state.scrollOffset * (0.8f + p * 0.15f) + p * 137f) % (w + 40f))) + w) % w
                    val pyPos = (h * 0.18f + (p * 37f) % (groundY * 0.72f)) + sin(state.animTick * 0.08f + p) * 4f
                    drawRect(
                        color = Color(0x44DCE6E0),
                        topLeft = Offset(pxPos, pyPos),
                        size = Size(3f, 3f)
                    )
                }

                // Much bigger, bolder 16-bit sprites!
                val spritePx = (h * 0.030f).coerceIn(3.6f, 6.0f)
                val spriteDrawSize = spritePx * 16f

                // 5. Draw Ground Supply Crates
                state.groundCrates.forEach { crate ->
                    val cx = crate.x * w
                    val bob = sin(crate.age * 5f) * 4f
                    val cratePx = spritePx * 0.72f
                    val crateSize = cratePx * 10f
                    drawCircle(
                        color = crate.rarity.color.copy(alpha = 0.32f),
                        radius = crateSize * 0.72f,
                        center = Offset(cx, groundY - crateSize * 0.45f + bob)
                    )
                    with(PixelSprites) {
                        drawMatrix(
                            matrix = crateMatrix(),
                            topLeft = Offset(cx - crateSize / 2f, groundY - crateSize + bob),
                            pixelSize = cratePx
                        )
                    }
                }

                // 6. Draw Survivors (left side, front-most is index 0)
                state.squad.forEachIndexed { idx, hero ->
                    val normX = 0.05f + (state.squad.size - 1 - idx) * 0.095f
                    val hx = normX * w
                    val hy = groundY - spriteDrawSize + 6f

                    if (state.adrenalineTimer > 0f) {
                        drawCircle(
                            color = DeadBarColors.ToxicGreen.copy(alpha = 0.24f),
                            radius = spriteDrawSize * 0.58f,
                            center = Offset(hx + spriteDrawSize / 2f, hy + spriteDrawSize / 2f)
                        )
                    }
                    if (hero.shieldTimer > 0f) {
                        drawCircle(
                            color = DeadBarColors.TacticalCyan.copy(alpha = 0.28f),
                            radius = spriteDrawSize * 0.62f,
                            center = Offset(hx + spriteDrawSize / 2f, hy + spriteDrawSize / 2f)
                        )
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
                        drawCircle(
                            color = DeadBarColors.Amber,
                            radius = spritePx * 2.1f,
                            center = Offset(hx + spriteDrawSize + 3f, hy + spriteDrawSize * 0.56f)
                        )
                    }

                    // Hero HP bar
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

                // 7. Draw Zombies (right side moving left)
                state.enemies.forEach { enemy ->
                    val scale = if (enemy.isBoss) 1.42f else 1.0f
                    val ePx = spritePx * scale
                    val eSize = ePx * 16f
                    val ex = enemy.x * w - eSize / 2f
                    val ey = groundY - eSize + 6f

                    if (enemy.burnTimer > 0f) {
                        drawCircle(
                            color = DeadBarColors.RustOrange.copy(alpha = 0.34f),
                            radius = eSize * 0.55f,
                            center = Offset(ex + eSize / 2f, ey + eSize / 2f)
                        )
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
                        drawCircle(
                            color = p.color.copy(alpha = (p.life * 2.5f).coerceIn(0f, 0.5f)),
                            radius = spriteDrawSize * 1.15f,
                            center = Offset(p.endX * w, groundY - spriteDrawSize * 0.5f)
                        )
                    } else {
                        drawLine(
                            color = p.color.copy(alpha = (p.life * 4f).coerceIn(0f, 1f)),
                            start = Offset(p.startX * w, py),
                            end = Offset(p.endX * w, py),
                            strokeWidth = 3.5f
                        )
                    }
                }

                // 9. Floating Damage / Heal Numbers (clamped inside screen bounds so never clipped!)
                val textPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.MONOSPACE
                    isFakeBoldText = true
                    textSize = if (state.compactStrip) 26f else 34f
                }
                state.floatingTexts.forEach { ft ->
                    textPaint.color = ft.color.copy(alpha = ft.life.coerceIn(0f, 1f)).toArgb()
                    val clampedX = (ft.x * w).coerceIn(85f, w - 95f)
                    drawContext.canvas.nativeCanvas.drawText(
                        ft.text,
                        clampedX,
                        ft.y * h,
                        textPaint
                    )
                }
            }

            // Dedicated Boss HP Bar at top of battle strip when Boss is active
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "💀 BOSS: ${activeBoss.name.uppercase()}",
                            color = DeadBarColors.RarityMythic,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${activeBoss.hp} / ${activeBoss.maxHp}",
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
                // Optional floating status banner inside strip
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
        }
    }
}
