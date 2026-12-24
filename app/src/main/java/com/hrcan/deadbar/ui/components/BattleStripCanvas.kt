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
    val stripHeight = if (state.compactStrip) 128.dp else 210.dp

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

                // Speed button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeadBarColors.BgCardElevated)
                        .border(1.dp, DeadBarColors.BorderHighlight, RoundedCornerShape(6.dp))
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
                            if (hit != null && abs(hit.x - tapNormX) < 0.12f) {
                                onCollectCrate(hit.id)
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val groundY = h * 0.76f
                val items = state.itemMap()
                val walkFrame = (state.animTick / 7) % 2

                // 1. Sky gradient
                drawRect(
                    brush = Brush.verticalGradient(listOf(zoneInfo.skyTop, zoneInfo.skyBottom)),
                    size = Size(w, groundY)
                )

                // Subtle moon / red emergency beacon
                drawCircle(
                    color = if (state.currentZone == 2) Color(0x44D94444) else Color(0x33DCE6E8),
                    radius = h * 0.11f,
                    center = Offset(w * 0.84f, h * 0.22f)
                )

                // 2. Parallax far ruins & Soviet blocks (slow scroll)
                val farOffset = (state.scrollOffset * 0.22f) % 220f
                var bx = -farOffset
                var bIdx = 0
                while (bx < w + 220f) {
                    val bh = if (bIdx % 2 == 0) h * 0.34f else h * 0.24f
                    val bw = 54f
                    drawRect(
                        color = Color(0xFF141C1E),
                        topLeft = Offset(bx, groundY - bh),
                        size = Size(bw, bh)
                    )
                    // Broken pixel windows
                    for (wy in 1..3) {
                        val lit = ((bIdx + wy) % 5 == 0)
                        drawRect(
                            color = if (lit) Color(0x66D9A44E) else Color(0xFF0C1112),
                            topLeft = Offset(bx + 10f, groundY - bh + wy * 16f),
                            size = Size(10f, 8f)
                        )
                        drawRect(
                            color = Color(0xFF0C1112),
                            topLeft = Offset(bx + 32f, groundY - bh + wy * 16f),
                            size = Size(10f, 8f)
                        )
                    }
                    bx += 110f
                    bIdx++
                }

                // 3. Parallax mid pine trees (Chernarus vibe)
                val treeOffset = (state.scrollOffset * 0.55f) % 90f
                var tx = -treeOffset
                while (tx < w + 90f) {
                    val treeBaseY = groundY
                    drawRect(
                        color = Color(0xFF1B2B1F),
                        topLeft = Offset(tx + 12f, treeBaseY - h * 0.22f),
                        size = Size(22f, h * 0.17f)
                    )
                    drawRect(
                        color = Color(0xFF233827),
                        topLeft = Offset(tx + 17f, treeBaseY - h * 0.28f),
                        size = Size(12f, h * 0.08f)
                    )
                    drawRect(
                        color = Color(0xFF2E2218),
                        topLeft = Offset(tx + 21f, treeBaseY - h * 0.05f),
                        size = Size(5f, h * 0.05f)
                    )
                    tx += 90f
                }

                // 4. Road & Ground
                drawRect(
                    color = zoneInfo.groundColor,
                    topLeft = Offset(0f, groundY),
                    size = Size(w, h - groundY)
                )
                drawLine(
                    color = Color(0xFF3E4A45),
                    start = Offset(0f, groundY),
                    end = Offset(w, groundY),
                    strokeWidth = 2f
                )
                // Scrolling road dashes
                val roadOffset = (state.scrollOffset * 1.4f) % 64f
                var rx = -roadOffset
                while (rx < w + 64f) {
                    drawRect(
                        color = Color(0x55B5A66B),
                        topLeft = Offset(rx, groundY + (h - groundY) * 0.45f),
                        size = Size(28f, 4f)
                    )
                    rx += 64f
                }

                val spritePx = (h * 0.022f).coerceIn(2.6f, 4.6f)
                val spriteDrawSize = spritePx * 16f

                // 5. Draw Ground Supply Crates
                state.groundCrates.forEach { crate ->
                    val cx = crate.x * w
                    val bob = sin(crate.age * 5f) * 3f
                    val cratePx = spritePx * 0.78f
                    val crateSize = cratePx * 10f
                    // Glow ring
                    drawCircle(
                        color = crate.rarity.color.copy(alpha = 0.28f),
                        radius = crateSize * 0.7f,
                        center = Offset(cx, groundY - crateSize * 0.4f + bob)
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
                    val normX = 0.07f + (state.squad.size - 1 - idx) * 0.09f
                    val hx = normX * w
                    val hy = groundY - spriteDrawSize + 4f

                    // Adrenaline or Shield aura
                    if (state.adrenalineTimer > 0f) {
                        drawCircle(
                            color = DeadBarColors.ToxicGreen.copy(alpha = 0.22f),
                            radius = spriteDrawSize * 0.62f,
                            center = Offset(hx + spriteDrawSize / 2f, hy + spriteDrawSize / 2f)
                        )
                    }
                    if (hero.shieldTimer > 0f) {
                        drawCircle(
                            color = DeadBarColors.TacticalCyan.copy(alpha = 0.28f),
                            radius = spriteDrawSize * 0.66f,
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

                    // Muzzle flash
                    if (hero.attackFlash > 0.4f) {
                        drawCircle(
                            color = DeadBarColors.Amber,
                            radius = spritePx * 2.2f,
                            center = Offset(hx + spriteDrawSize + 4f, hy + spriteDrawSize * 0.56f)
                        )
                    }

                    // Hero HP bar
                    val maxHp = hero.maxHp(items, state.combatBonusPct).coerceAtLeast(1)
                    val hpFrac = (hero.currentHp.toFloat() / maxHp).coerceIn(0f, 1f)
                    val barW = spriteDrawSize * 0.85f
                    drawRect(
                        color = Color(0xAA000000),
                        topLeft = Offset(hx + 4f, hy - 8f),
                        size = Size(barW, 5f)
                    )
                    drawRect(
                        color = if (hpFrac > 0.35f) DeadBarColors.ToxicGreen else DeadBarColors.BloodRed,
                        topLeft = Offset(hx + 4f, hy - 8f),
                        size = Size(barW * hpFrac, 5f)
                    )
                }

                // 7. Draw Zombies (right side moving left)
                state.enemies.forEach { enemy ->
                    val scale = if (enemy.isBoss) 1.38f else 1.0f
                    val ePx = spritePx * scale
                    val eSize = ePx * 16f
                    val ex = enemy.x * w - eSize / 2f
                    val ey = groundY - eSize + 4f

                    if (enemy.burnTimer > 0f) {
                        drawCircle(
                            color = DeadBarColors.RustOrange.copy(alpha = 0.32f),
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

                    // Zombie HP bar
                    val hpFrac = (enemy.hp.toFloat() / enemy.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val barW = eSize * 0.82f
                    drawRect(
                        color = Color(0xAA000000),
                        topLeft = Offset(ex + 4f, ey - 8f),
                        size = Size(barW, if (enemy.isBoss) 7f else 4.5f)
                    )
                    drawRect(
                        color = if (enemy.isBoss) DeadBarColors.RarityMythic else DeadBarColors.BloodRed,
                        topLeft = Offset(ex + 4f, ey - 8f),
                        size = Size(barW * hpFrac, if (enemy.isBoss) 7f else 4.5f)
                    )
                }

                // 8. Projectiles & AoE arcs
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
                            strokeWidth = 3f
                        )
                    }
                }

                // 9. Floating Damage / Heal Numbers
                val textPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.MONOSPACE
                    isFakeBoldText = true
                    textSize = if (state.compactStrip) 24f else 30f
                }
                state.floatingTexts.forEach { ft ->
                    textPaint.color = ft.color.copy(alpha = ft.life.coerceIn(0f, 1f)).toArgb()
                    drawContext.canvas.nativeCanvas.drawText(
                        ft.text,
                        ft.x * w,
                        ft.y * h,
                        textPaint
                    )
                }
            }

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
