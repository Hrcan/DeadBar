package com.hrcan.deadbar.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.hrcan.deadbar.model.*
import com.hrcan.deadbar.ui.sprites.PixelSpriteCanvas
import com.hrcan.deadbar.ui.sprites.PixelSprites
import com.hrcan.deadbar.ui.sprites.rememberHdSpriteAtlas
import com.hrcan.deadbar.ui.theme.DeadBarColors
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    slots: List<SaveSlotSummary>,
    onContinueSlot: (Int) -> Unit,
    onNewGameInSlot: (Int) -> Unit,
    onDeleteSlot: (Int) -> Unit,
    onExit: () -> Unit
) {
    var animTick by remember { mutableIntStateOf(0) }
    var slotPendingDelete by remember { mutableStateOf<SaveSlotSummary?>(null) }
    val atlas = rememberHdSpriteAtlas()

    LaunchedEffect(Unit) {
        while (true) {
            delay(60L)
            animTick++
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0F11), Color(0xFF141D20), DeadBarColors.BgDeep)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Title
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "DEADBAR",
                color = DeadBarColors.Amber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 34.sp,
                letterSpacing = 5.sp
            )
            Text(
                text = "MODLU DAYZ 64-BIT PİKSEL • v0.6",
                color = DeadBarColors.TextSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 1.sp
            )
        }

        // Live 64-bit HD Pixel Art Diorama Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.5.dp, DeadBarColors.BorderHighlight, RoundedCornerShape(14.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val groundY = h * 0.88f

                // HD 64-bit Elektro background
                val bg = atlas.backgrounds[0]
                drawImage(
                    image = bg,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                    filterQuality = FilterQuality.Low
                )
                // Subtle dark bottom vignette so characters pop
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0x22000000), Color.Transparent, Color(0x66000000))
                    ),
                    size = Size(w, h)
                )

                val heroSize = (h * 0.48f).roundToInt()
                val bob1 = abs(sin(animTick * 0.22f)) * 5f
                val bob2 = abs(sin(animTick * 0.22f + 1.4f)) * 5f

                listOf(HeroClass.SPEC_OPS, HeroClass.SNIPER, HeroClass.SOLDIER).forEachIndexed { i, cls ->
                    val sprite = atlas.heroes[cls] ?: return@forEachIndexed
                    val hx = (w * (0.04f + i * 0.13f)).roundToInt()
                    val bob = if (i % 2 == 0) bob1 else bob2
                    val hy = (groundY - heroSize - bob).roundToInt()
                    drawOval(Color(0x88000000), Offset(hx + heroSize * 0.22f, groundY - 6f), Size(heroSize * 0.56f, 9f))
                    drawImage(
                        image = sprite,
                        dstOffset = IntOffset(hx, hy),
                        dstSize = IntSize(heroSize, heroSize),
                        filterQuality = FilterQuality.Low
                    )
                }

                atlas.enemies[EnemyKind.WOLF]?.let { wolf ->
                    val ws = (heroSize * 0.86f).roundToInt()
                    val wx = (w * 0.56f).roundToInt()
                    val wy = (groundY - ws - bob2).roundToInt()
                    drawOval(Color(0x88000000), Offset(wx + ws * 0.18f, groundY - 5f), Size(ws * 0.64f, 8f))
                    drawImage(wolf, dstOffset = IntOffset(wx, wy), dstSize = IntSize(ws, ws), filterQuality = FilterQuality.Low)
                }
                atlas.enemies[EnemyKind.BOSS]?.let { boss ->
                    val bs = (heroSize * 1.24f).roundToInt()
                    val bx = (w * 0.72f).roundToInt()
                    val by = (groundY - bs - bob1 * 0.6f).roundToInt()
                    drawOval(Color(0x99000000), Offset(bx + bs * 0.18f, groundY - 6f), Size(bs * 0.64f, 10f))
                    drawImage(boss, dstOffset = IntOffset(bx, by), dstSize = IntSize(bs, bs), filterQuality = FilterQuality.Low)
                }
            }
        }

        // 3 Independent Save Slots
        Text(
            text = "OYUN KAYIT SLOTLARI (3 BAĞIMSIZ OYUN)",
            color = DeadBarColors.Amber,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )

        slots.forEach { slot ->
            if (slot.exists) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCard),
                    border = BorderStroke(1.dp, DeadBarColors.Amber.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onContinueSlot(slot.slotIndex) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0E1416))
                                .border(1.dp, DeadBarColors.BorderMuted, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            PixelSpriteCanvas(PixelSprites.emblemMatrix(slot.emblem), Modifier.size(32.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "SLOT ${slot.slotIndex + 1} • ${slot.squadName}",
                                    color = DeadBarColors.Amber,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                                if (slot.prestigeMedals > 0) {
                                    Text("🚁${slot.prestigeMedals}", color = DeadBarColors.RarityMythic, fontSize = 11.sp)
                                }
                            }
                            Text(
                                text = "${slot.zoneLabel} • ${slot.squadSize} Kişi (Sv.${slot.maxLevel}) • ${NumFmt.short(slot.totalKills)} Zombi",
                                color = DeadBarColors.TextSecondary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${NumFmt.short(slot.scrap)} Hurda",
                                color = DeadBarColors.TextDim,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = { onContinueSlot(slot.slotIndex) },
                                colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.Amber, contentColor = Color.Black),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("DEVAM ET", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                            Text(
                                text = "Slotu Sil",
                                color = DeadBarColors.BloodRed.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                modifier = Modifier.clickable { slotPendingDelete = slot }
                            )
                        }
                    }
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgSurface),
                    border = BorderStroke(1.dp, DeadBarColors.BorderMuted),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNewGameInSlot(slot.slotIndex) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "SLOT ${slot.slotIndex + 1} — BOŞ",
                                color = DeadBarColors.TextPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Diğer kayıtların silinmeden yeni oyun başlat.",
                                color = DeadBarColors.TextDim,
                                fontSize = 11.sp
                            )
                        }
                        OutlinedButton(
                            onClick = { onNewGameInSlot(slot.slotIndex) },
                            border = BorderStroke(1.dp, DeadBarColors.ToxicGreen),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("+ YENİ OYUN", color = DeadBarColors.ToxicGreen, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Exit Button
        OutlinedButton(
            onClick = onExit,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, DeadBarColors.BloodRed.copy(alpha = 0.65f))
        ) {
            Text(
                text = "ÇIKIŞ",
                color = DeadBarColors.BloodRed,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp
            )
        }

        Text(
            text = "3 Bağımsız Kayıt • 8 Ekipman Slotu • 200 Depo • 8-Bit SFX",
            color = DeadBarColors.TextDim,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )
    }

    slotPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { slotPendingDelete = null },
            containerColor = DeadBarColors.BgCard,
            title = {
                Text("Slot ${target.slotIndex + 1} Silinsin mi?", color = DeadBarColors.BloodRed, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            },
            text = {
                Text("${target.squadName} kaydı kalıcı olarak silinecek. Diğer slotlar etkilenmez.", color = DeadBarColors.TextSecondary)
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSlot(target.slotIndex)
                        slotPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.BloodRed)
                ) {
                    Text("SİL", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { slotPendingDelete = null }) { Text("Vazgeç", color = DeadBarColors.TextSecondary) }
            }
        )
    }
}
