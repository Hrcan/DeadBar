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
import com.hrcan.deadbar.model.*
import com.hrcan.deadbar.ui.sprites.PixelSpriteCanvas
import com.hrcan.deadbar.ui.sprites.PixelSprites
import com.hrcan.deadbar.ui.theme.DeadBarColors
import kotlinx.coroutines.delay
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

    LaunchedEffect(Unit) {
        while (true) {
            delay(80L)
            animTick++
        }
    }

    val walkFrame = (animTick / 4) % 2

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
                text = "16-BIT DAYZ ZOMBİ HAYATTA KALMA • v0.4",
                color = DeadBarColors.TextSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 1.sp
            )
        }

        // Live 16-bit Diorama Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.5.dp, DeadBarColors.BorderHighlight, RoundedCornerShape(14.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val groundY = h * 0.78f
                val scroll = (animTick * 4.5f) % 10000f
                val pulse = 0.7f + 0.3f * sin(animTick * 0.25f)

                drawRect(Brush.verticalGradient(listOf(Color(0xFF1A1217), Color(0xFF2F1F24))), size = Size(w, groundY))
                drawCircle(DeadBarColors.BloodRed.copy(alpha = 0.30f * pulse), h * 0.14f, Offset(w * 0.84f, h * 0.24f))

                val bStep = 115f
                val bOff = (scroll * 0.3f) % (bStep * 3f)
                var bx = -bOff - bStep
                var idx = 0
                while (bx < w + bStep) {
                    val bh = when (idx % 3) {
                        0 -> h * 0.42f
                        1 -> h * 0.25f
                        else -> h * 0.34f
                    }
                    drawRect(Color(0xFF12181A), Offset(bx, groundY - bh), Size(64f, bh))
                    if (idx % 2 == 0) drawRect(Color(0x55D9A44E), Offset(bx + 14f, groundY - bh + 18f), Size(10f, 8f))
                    bx += bStep
                    idx++
                }

                drawRect(Color(0xFF252A28), Offset(0f, groundY), Size(w, h - groundY))
                val rOff = (scroll * 1.4f) % 64f
                var rx = -rOff
                while (rx < w + 64f) {
                    drawRect(Color(0x66C7B575), Offset(rx, groundY + (h - groundY) * 0.45f), Size(28f, 4f))
                    rx += 64f
                }

                val px = (h * 0.034f).coerceIn(3.6f, 5.0f)
                val spriteSize = px * 16f
                listOf(HeroClass.SOLDIER, HeroClass.SNIPER, HeroClass.ENGINEER).forEachIndexed { i, cls ->
                    val hx = w * (0.07f + i * 0.14f)
                    val hy = groundY - spriteSize + 4f
                    drawOval(Color(0x66000000), Offset(hx + 8f, groundY - 3f), Size(spriteSize * 0.7f, 7f))
                    with(PixelSprites) { drawMatrix(heroMatrix(cls, walkFrame), Offset(hx, hy), px) }
                }
                with(PixelSprites) {
                    drawMatrix(enemyMatrix(EnemyKind.WOLF, walkFrame), Offset(w * 0.63f, groundY - spriteSize + 4f), px)
                    drawMatrix(enemyMatrix(EnemyKind.SPITTER, (walkFrame + 1) % 2), Offset(w * 0.80f, groundY - spriteSize + 4f), px)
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
