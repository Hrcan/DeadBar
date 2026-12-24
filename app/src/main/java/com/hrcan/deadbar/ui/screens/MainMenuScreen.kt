package com.hrcan.deadbar.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.hrcan.deadbar.model.EnemyKind
import com.hrcan.deadbar.model.GameState
import com.hrcan.deadbar.model.HeroClass
import com.hrcan.deadbar.model.Zones
import com.hrcan.deadbar.ui.sprites.PixelSpriteCanvas
import com.hrcan.deadbar.ui.sprites.PixelSprites
import com.hrcan.deadbar.ui.theme.DeadBarColors
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    state: GameState,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onExit: () -> Unit
) {
    var animTick by remember { mutableIntStateOf(0) }
    var showNewGameConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(80L)
            animTick++
        }
    }

    val walkFrame = (animTick / 4) % 2
    val hasSave = state.isCreated && state.squad.isNotEmpty()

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
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Title Block
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 12.dp)
        ) {
            Text(
                text = "DEADBAR",
                color = DeadBarColors.Amber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 36.sp,
                letterSpacing = 5.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "16-BIT ZOMBİ HAYATTA KALMA ŞERİDİ • v0.3",
                color = DeadBarColors.TextSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 1.sp
            )
        }

        // Live 16-bit DayZ Diorama Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.5.dp, DeadBarColors.BorderHighlight, RoundedCornerShape(14.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val groundY = h * 0.76f
                val scroll = (animTick * 4.5f) % 10000f
                val pulse = 0.7f + 0.3f * sin(animTick * 0.25f)

                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF1A1217), Color(0xFF2F1F24))),
                    size = Size(w, groundY)
                )
                drawCircle(
                    color = DeadBarColors.BloodRed.copy(alpha = 0.28f * pulse),
                    radius = h * 0.14f,
                    center = Offset(w * 0.84f, h * 0.24f)
                )

                // Ruined skyline silhouette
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
                    if (idx % 2 == 0) {
                        drawRect(Color(0x55D9A44E), Offset(bx + 14f, groundY - bh + 18f), Size(10f, 8f))
                    }
                    bx += bStep
                    idx++
                }

                // Pine silhouettes
                val tStep = 64f
                val tOff = (scroll * 0.7f) % tStep
                var tx = -tOff
                while (tx < w + tStep) {
                    drawRect(Color(0xFF1A291E), Offset(tx + 8f, groundY - h * 0.20f), Size(22f, h * 0.15f))
                    drawRect(Color(0xFF233827), Offset(tx + 14f, groundY - h * 0.27f), Size(10f, h * 0.08f))
                    tx += tStep
                }

                // Road
                drawRect(Color(0xFF252A28), Offset(0f, groundY), Size(w, h - groundY))
                val rOff = (scroll * 1.4f) % 64f
                var rx = -rOff
                while (rx < w + 64f) {
                    drawRect(Color(0x66C7B575), Offset(rx, groundY + (h - groundY) * 0.45f), Size(28f, 4f))
                    rx += 64f
                }

                val px = (h * 0.032f).coerceIn(3.8f, 5.4f)
                val spriteSize = px * 16f
                val classesToShow = if (hasSave) state.squad.map { it.heroClass } else listOf(
                    HeroClass.SOLDIER, HeroClass.SNIPER, HeroClass.ENGINEER
                )
                classesToShow.forEachIndexed { i, cls ->
                    val hx = w * (0.09f + i * 0.14f)
                    val hy = groundY - spriteSize + 4f
                    with(PixelSprites) {
                        drawMatrix(heroMatrix(cls, walkFrame), Offset(hx, hy), px)
                    }
                }
                // Advancing zombies on the right
                val z1X = w * 0.68f
                val z2X = w * 0.82f
                with(PixelSprites) {
                    drawMatrix(enemyMatrix(EnemyKind.WALKER, walkFrame), Offset(z1X, groundY - spriteSize + 4f), px)
                    drawMatrix(enemyMatrix(EnemyKind.HAZMAT, (walkFrame + 1) % 2), Offset(z2X, groundY - spriteSize + 4f), px)
                }
            }
        }

        // Saved Squad Summary Card (if save exists)
        if (hasSave) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCard),
                border = BorderStroke(1.dp, DeadBarColors.Amber.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0E1416))
                            .border(1.dp, DeadBarColors.BorderMuted, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        PixelSpriteCanvas(
                            matrix = PixelSprites.emblemMatrix(state.emblem),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.squadName,
                            color = DeadBarColors.Amber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        val zoneText = if (state.endlessMode) "Sonsuz Gece #${state.endlessWave}"
                        else "Bölge ${Zones.stageLabel(state.currentZone, state.currentStage)}"
                        val maxLvl = state.squad.maxOfOrNull { it.level } ?: 1
                        Text(
                            text = "$zoneText • ${state.squad.size} Kişi (Sv.$maxLvl) • ${state.totalKills} Zombi",
                            color = DeadBarColors.TextSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${state.scrap} Hurda • ${state.inventory.size} Ekipman",
                            color = DeadBarColors.TextDim,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Kayıtlı ekip bulunamadı. Yeni bir hayatta kalma ekibi kur!",
                color = DeadBarColors.TextSecondary,
                fontSize = 12.sp
            )
        }

        // Main Action Buttons: DEVAM ET / YENİ OYUN / ÇIKIŞ
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (hasSave) {
                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeadBarColors.Amber,
                        contentColor = Color(0xFF14110B)
                    )
                ) {
                    Text(
                        text = "DEVAM ET",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        letterSpacing = 1.5.sp
                    )
                }
            }

            Button(
                onClick = {
                    if (hasSave) showNewGameConfirm = true else onNewGame()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasSave) DeadBarColors.BgCardElevated else DeadBarColors.Amber,
                    contentColor = if (hasSave) DeadBarColors.TextPrimary else Color(0xFF14110B)
                ),
                border = if (hasSave) BorderStroke(1.dp, DeadBarColors.BorderHighlight) else null
            ) {
                Text(
                    text = "YENİ OYUN",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.2.sp
                )
            }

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
        }

        Text(
            text = "Tamamen yerel • Reklamsız • Arka planda otomatik devam",
            color = DeadBarColors.TextDim,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )
    }

    if (showNewGameConfirm) {
        AlertDialog(
            onDismissRequest = { showNewGameConfirm = false },
            containerColor = DeadBarColors.BgCard,
            title = {
                Text(
                    text = "Yeni Oyun Başlatılsın mı?",
                    color = DeadBarColors.BloodRed,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Mevcut ekibin (${state.squadName}) ve tüm ilerlemen sıfırlanacak. Emin misin?",
                    color = DeadBarColors.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNewGameConfirm = false
                        onNewGame()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.BloodRed)
                ) {
                    Text("EVET, SIFIRLA", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewGameConfirm = false }) {
                    Text("Vazgeç", color = DeadBarColors.TextSecondary)
                }
            }
        )
    }
}
