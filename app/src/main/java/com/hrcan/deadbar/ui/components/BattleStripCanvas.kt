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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hrcan.deadbar.model.GameState
import com.hrcan.deadbar.model.NumFmt
import com.hrcan.deadbar.model.Zones
import com.hrcan.deadbar.ui.sprites.PixelSprites
import com.hrcan.deadbar.ui.sprites.rememberHdSpriteAtlas
import com.hrcan.deadbar.ui.theme.DeadBarColors
import kotlin.math.abs
import kotlin.math.roundToInt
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
    val stripHeight = if (state.compactStrip) 165.dp else 285.dp
    val activeBoss = state.enemies.firstOrNull { it.isBoss }
    val atlas = rememberHdSpriteAtlas()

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

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeadBarColors.BgCardElevated)
                        .border(1.dp, DeadBarColors.BorderMuted, RoundedCornerShape(6.dp))
                        .clickable { onToggleSound() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(text = if (state.soundEnabled) "🔊" else "🔇", fontSize = 10.sp)
                }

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

        // Live 64-Bit HD Pixel Art Battle Canvas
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
                            if (drop != null && abs(drop.x - tapNormX) < 0.20f) {
                                onClaimAirdrop()
                                return@detectTapGestures
                            }
                            val hit = state.groundCrates.minByOrNull { abs(it.x - tapNormX) }
                            if (hit != null && abs(hit.x - tapNormX) < 0.16f) {
                                onCollectCrate(hit.id)
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val groundY = h * 0.87f
                val items = state.itemMap()
                val pulse = (0.72f + 0.28f * sin(state.animTick * 0.14f))

                // 1. Seamless Scrolling 64-Bit HD Pixel Art Zone Background
                val bgImg = atlas.backgrounds[state.currentZone.coerceIn(0, atlas.backgrounds.lastIndex)]
                val bgW = (h * (bgImg.width.toFloat() / bgImg.height.coerceAtLeast(1))).coerceAtLeast(w)
                val scrollX = (state.scrollOffset * 0.65f) % bgW
                val bgWInt = bgW.roundToInt()
                val hInt = h.roundToInt()
                val x1 = (-scrollX).roundToInt()
                drawImage(
                    image = bgImg,
                    dstOffset = IntOffset(x1, 0),
                    dstSize = IntSize(bgWInt, hInt),
                    filterQuality = FilterQuality.Low
                )
                if (x1 + bgWInt < w) {
                    drawImage(
                        image = bgImg,
                        dstOffset = IntOffset(x1 + bgWInt - 1, 0),
                        dstSize = IntSize(bgWInt, hInt),
                        filterQuality = FilterQuality.Low
                    )
                }

                // Subtle atmospheric vignette so sprites pop sharply against detailed art
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0x33000000), Color.Transparent, Color(0x55000000))
                    ),
                    size = Size(w, h)
                )

                // Atmospheric weather particles (rain / embers / radioactive spores)
                val weatherColor = when (state.currentZone) {
                    3 -> Color(0x88B4F04A)
                    2 -> Color(0x77F07A4A)
                    4 -> Color(0x66C77DFF)
                    else -> Color(0x55DCE6F0)
                }
                for (p in 0..13) {
                    val pxPos = ((w - ((state.scrollOffset * (0.9f + p * 0.14f) + p * 127f) % (w + 40f))) + w) % w
                    val pyPos = (h * 0.10f + (p * 37f) % (groundY * 0.82f)) + sin(state.animTick * 0.09f + p) * 4f
                    if (state.currentZone == 0) {
                        drawLine(weatherColor, Offset(pxPos, pyPos), Offset(pxPos - 3f, pyPos + 9f), strokeWidth = 1.6f)
                    } else {
                        drawRect(weatherColor, Offset(pxPos, pyPos), Size(3.5f, 3.5f))
                    }
                }

                val spriteDrawSize = (h * (if (state.compactStrip) 0.44f else 0.37f)).coerceIn(66f, 128f)
                val spritePx = (spriteDrawSize / 16f).coerceIn(3.6f, 6.2f)

                // 2. Ground Supply Crates
                state.groundCrates.forEach { crate ->
                    val cx = crate.x * w
                    val bob = sin(crate.age * 5f) * 4f
                    val cratePx = spritePx * 0.62f
                    val crateSize = cratePx * 10f
                    drawCircle(crate.rarity.color.copy(alpha = 0.38f), crateSize * 0.72f, Offset(cx, groundY - crateSize * 0.45f + bob))
                    with(PixelSprites) {
                        drawMatrix(crateMatrix(), Offset(cx - crateSize / 2f, groundY - crateSize + bob), cratePx)
                    }
                }

                // 3. Modded DayZ Airdrop Parachute + Red Flare Smoke!
                state.activeAirdrop?.let { drop ->
                    val ax = drop.x * w
                    val dropPx = spritePx * 0.82f
                    val crateSize = dropPx * 10f
                    val ay = if (drop.landed) (groundY - crateSize) else (drop.y * (groundY - crateSize))

                    if (!drop.landed) {
                        drawArc(
                            color = Color(0xFFEAEFE8),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(ax - crateSize * 0.88f, ay - crateSize * 1.35f),
                            size = Size(crateSize * 1.76f, crateSize * 1.1f)
                        )
                        drawLine(Color(0xCC9AA7A0), Offset(ax - crateSize * 0.65f, ay - crateSize * 0.8f), Offset(ax - crateSize * 0.25f, ay), 1.8f)
                        drawLine(Color(0xCC9AA7A0), Offset(ax + crateSize * 0.65f, ay - crateSize * 0.8f), Offset(ax + crateSize * 0.25f, ay), 1.8f)
                    } else {
                        drawCircle(DeadBarColors.BloodRed.copy(alpha = 0.42f * pulse), crateSize * 1.05f, Offset(ax, ay + crateSize * 0.45f))
                        for (sIdx in 0..5) {
                            val smokeY = ay - ((drop.flareAge * 40f + sIdx * 18f) % 95f)
                            val smokeX = ax + sin(drop.flareAge * 3f + sIdx) * 8f
                            drawRect(
                                color = DeadBarColors.BloodRed.copy(alpha = (0.70f - sIdx * 0.09f).coerceAtLeast(0.15f)),
                                topLeft = Offset(smokeX - 4f, smokeY),
                                size = Size(9f + sIdx, 9f + sIdx)
                            )
                        }
                    }
                    with(PixelSprites) {
                        drawMatrix(crateMatrix(), Offset(ax - crateSize / 2f, ay), dropPx, tintFlash = DeadBarColors.Amber)
                    }
                }

                // 4. Survivors (up to 4 HD 64-bit heroes!) with ground shadows, walk bob & recoil
                val heroSpacing = if (state.squad.size >= 4) 0.082f else 0.102f
                val heroSizeInt = spriteDrawSize.roundToInt()
                state.squad.forEachIndexed { idx, hero ->
                    val normX = 0.02f + (state.squad.size - 1 - idx) * heroSpacing
                    val recoil = if (hero.attackFlash > 0.35f) -4.5f else 0f
                    val walkBob = abs(sin(state.animTick * 0.28f + idx * 1.3f)) * 4.5f
                    val hx = normX * w + recoil
                    val hy = groundY - spriteDrawSize - walkBob + 4f

                    // Ground shadow oval
                    drawOval(
                        color = Color(0x88000000),
                        topLeft = Offset(hx + spriteDrawSize * 0.18f, groundY - 6f),
                        size = Size(spriteDrawSize * 0.62f, 10f)
                    )

                    if (state.adrenalineTimer > 0f) {
                        drawCircle(DeadBarColors.ToxicGreen.copy(alpha = 0.25f), spriteDrawSize * 0.56f, Offset(hx + spriteDrawSize / 2f, hy + spriteDrawSize / 2f))
                    }
                    if (hero.shieldTimer > 0f) {
                        drawCircle(DeadBarColors.TacticalCyan.copy(alpha = 0.30f), spriteDrawSize * 0.60f, Offset(hx + spriteDrawSize / 2f, hy + spriteDrawSize / 2f))
                    }

                    atlas.heroes[hero.heroClass]?.let { bmp ->
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset(hx.roundToInt(), hy.roundToInt()),
                            dstSize = IntSize(heroSizeInt, heroSizeInt),
                            alpha = if (hero.currentHp <= 0) 0.35f else 1f,
                            colorFilter = if (hero.attackFlash > 0.45f) ColorFilter.tint(Color(0x33FFD166), BlendMode.SrcAtop) else null,
                            filterQuality = FilterQuality.Low
                        )
                    }

                    // Muzzle flash burst
                    if (hero.attackFlash > 0.42f) {
                        val muzzleX = hx + spriteDrawSize * 0.96f
                        val muzzleY = hy + spriteDrawSize * 0.44f
                        drawCircle(DeadBarColors.Amber.copy(alpha = 0.85f), spriteDrawSize * 0.14f, Offset(muzzleX, muzzleY))
                        drawCircle(Color.White, spriteDrawSize * 0.06f, Offset(muzzleX, muzzleY))
                    }

                    // HP Bar
                    val maxHp = hero.maxHp(items, state.combatBonusPct, state.morphineTimer > 0f).coerceAtLeast(1)
                    val hpFrac = (hero.currentHp.toFloat() / maxHp).coerceIn(0f, 1f)
                    val barW = spriteDrawSize * 0.72f
                    val barX = hx + spriteDrawSize * 0.14f
                    drawRect(Color(0xCC000000), Offset(barX, hy - 9f), Size(barW, 6f))
                    drawRect(
                        color = if (hpFrac > 0.35f) DeadBarColors.ToxicGreen else DeadBarColors.BloodRed,
                        topLeft = Offset(barX, hy - 9f),
                        size = Size(barW * hpFrac, 6f)
                    )
                }

                // 5. Zombies (6 HD 64-bit enemy types!) with ground shadows & hit flash
                state.enemies.forEach { enemy ->
                    val scale = if (enemy.isBoss) 1.48f else 1.02f
                    val eSize = spriteDrawSize * scale
                    val eSizeInt = eSize.roundToInt()
                    val eBob = abs(sin(state.animTick * 0.30f + enemy.id.toFloat())) * (if (enemy.isBoss) 3f else 5f)
                    val ex = enemy.x * w - eSize / 2f
                    val ey = groundY - eSize - eBob + 4f

                    drawOval(
                        color = Color(0x88000000),
                        topLeft = Offset(ex + eSize * 0.18f, groundY - 6f),
                        size = Size(eSize * 0.64f, if (enemy.isBoss) 13f else 10f)
                    )

                    if (enemy.burnTimer > 0f) {
                        drawCircle(DeadBarColors.RustOrange.copy(alpha = 0.34f), eSize * 0.50f, Offset(ex + eSize / 2f, ey + eSize / 2f))
                    }

                    atlas.enemies[enemy.kind]?.let { bmp ->
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset(ex.roundToInt(), ey.roundToInt()),
                            dstSize = IntSize(eSizeInt, eSizeInt),
                            colorFilter = if (enemy.hitFlash > 0.12f) ColorFilter.tint(Color(0x88FFFFFF), BlendMode.SrcAtop) else null,
                            filterQuality = FilterQuality.Low
                        )
                    }

                    val hpFrac = (enemy.hp.toFloat() / enemy.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val barW = eSize * 0.72f
                    val barX = ex + eSize * 0.14f
                    drawRect(Color(0xCC000000), Offset(barX, ey - 9f), Size(barW, if (enemy.isBoss) 8f else 5.5f))
                    drawRect(
                        color = if (enemy.isBoss) DeadBarColors.RarityMythic else DeadBarColors.BloodRed,
                        topLeft = Offset(barX, ey - 9f),
                        size = Size(barW * hpFrac, if (enemy.isBoss) 8f else 5.5f)
                    )
                }

                // 6. Projectiles & AoE blasts
                state.projectiles.forEach { p ->
                    val py = groundY - spriteDrawSize * (1f - p.y)
                    if (p.isAoe) {
                        drawCircle(p.color.copy(alpha = (p.life * 2.5f).coerceIn(0f, 0.5f)), spriteDrawSize * 1.05f, Offset(p.endX * w, groundY - spriteDrawSize * 0.5f))
                    } else {
                        drawLine(p.color.copy(alpha = (p.life * 4f).coerceIn(0f, 1f)), Offset(p.startX * w, py), Offset(p.endX * w, py), strokeWidth = 3.5f)
                    }
                }

                // 7. Hit Impact Particles
                state.particles.forEach { pt ->
                    drawRect(
                        color = pt.color.copy(alpha = (pt.life * 2.2f).coerceIn(0f, 1f)),
                        topLeft = Offset(pt.x * w, pt.y * h),
                        size = Size(4.5f, 4.5f)
                    )
                }

                // 8. Floating Damage / Heal Numbers (clamped inside screen bounds + dark outline for readability on HD bg)
                val outlinePaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.MONOSPACE
                    isFakeBoldText = true
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = 5f
                    textSize = if (state.compactStrip) 26f else 32f
                }
                val textPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.MONOSPACE
                    isFakeBoldText = true
                    textSize = if (state.compactStrip) 26f else 32f
                }
                state.floatingTexts.forEach { ft ->
                    val alpha = ft.life.coerceIn(0f, 1f)
                    outlinePaint.color = Color.Black.copy(alpha = alpha * 0.85f).toArgb()
                    textPaint.color = ft.color.copy(alpha = alpha).toArgb()
                    val clampedX = (ft.x * w).coerceIn(85f, w - 95f)
                    drawContext.canvas.nativeCanvas.drawText(ft.text, clampedX, ft.y * h, outlinePaint)
                    drawContext.canvas.nativeCanvas.drawText(ft.text, clampedX, ft.y * h, textPaint)
                }
            }

            // Priority 1: Dedicated Boss HP Bar
            if (activeBoss != null) {
                val bossFrac = (activeBoss.hp.toFloat() / activeBoss.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xDD160D12))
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
            } else if (state.activeAirdrop != null) {
                // Clickable Airdrop Claim Banner so player never misses a drop while managing menus!
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xEE2B1908))
                        .border(1.5.dp, DeadBarColors.Amber, RoundedCornerShape(8.dp))
                        .clickable { onClaimAirdrop() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (state.activeAirdrop.landed) "🪂 AIRDROP YERDE! DOKUN VE GANİMETİ AL!"
                        else "🪂 AIRDROP İNİYOR — DOKUN VE HEMEN AL!",
                        color = DeadBarColors.Amber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    )
                }
            } else {
                state.statusBanner?.let { msg ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xDD0D1214))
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
                    if (state.energyDrinkTimer > 0f) BuffBadge("⚡${state.energyDrinkTimer.toInt()}s", DeadBarColors.Amber)
                    if (state.morphineTimer > 0f) BuffBadge("💉${state.morphineTimer.toInt()}s", DeadBarColors.TacticalCyan)
                    if (state.radPillTimer > 0f) BuffBadge("☢${state.radPillTimer.toInt()}s", DeadBarColors.ToxicGreen)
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
