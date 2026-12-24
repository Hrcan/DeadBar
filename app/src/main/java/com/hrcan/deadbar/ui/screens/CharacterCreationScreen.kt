package com.hrcan.deadbar.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hrcan.deadbar.model.HeroClass
import com.hrcan.deadbar.model.SquadEmblem
import com.hrcan.deadbar.ui.sprites.PixelSpriteCanvas
import com.hrcan.deadbar.ui.sprites.PixelSprites
import com.hrcan.deadbar.ui.theme.DeadBarColors
import kotlinx.coroutines.delay

@Composable
fun CharacterCreationScreen(
    onStartGame: (squadName: String, heroName: String, heroClass: HeroClass, emblem: SquadEmblem) -> Unit
) {
    var squadName by remember { mutableStateOf("Chernarus Ekibi") }
    var heroName by remember { mutableStateOf("Hrcan") }
    var selectedClass by remember { mutableStateOf(HeroClass.SOLDIER) }
    var selectedEmblem by remember { mutableStateOf(SquadEmblem.WOLF) }
    var animFrame by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(360L)
            animFrame = (animFrame + 1) % 2
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0F11), Color(0xFF131B1E), DeadBarColors.BgDeep)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Title Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DeadBarColors.BgCard)
                .border(1.dp, DeadBarColors.BorderHighlight, RoundedCornerShape(12.dp))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "DEADBAR // v0.5 ALPHA",
                color = DeadBarColors.Amber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = 1.5.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Modlu DayZ Zombi Şeridi • 8 Sınıf • 4 Kişilik Ekip",
                color = DeadBarColors.TextSecondary,
                fontSize = 12.sp
            )
        }

        // Inputs: Squad Name & Hero Name
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = squadName,
                onValueChange = { if (it.length <= 20) squadName = it },
                label = { Text("Ekip Adı", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeadBarColors.Amber,
                    unfocusedBorderColor = DeadBarColors.BorderMuted,
                    focusedLabelColor = DeadBarColors.Amber,
                    unfocusedLabelColor = DeadBarColors.TextSecondary
                )
            )
            OutlinedTextField(
                value = heroName,
                onValueChange = { if (it.length <= 16) heroName = it },
                label = { Text("Karakter Adı", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeadBarColors.Amber,
                    unfocusedBorderColor = DeadBarColors.BorderMuted,
                    focusedLabelColor = DeadBarColors.Amber,
                    unfocusedLabelColor = DeadBarColors.TextSecondary
                )
            )
        }

        // Emblem Picker
        Text(
            text = "EKİP AMBLEMİ",
            color = DeadBarColors.TextSecondary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SquadEmblem.entries.forEach { emblem ->
                val isSel = emblem == selectedEmblem
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) DeadBarColors.BgCardElevated else DeadBarColors.BgCard)
                        .border(
                            width = if (isSel) 1.5.dp else 1.dp,
                            color = if (isSel) DeadBarColors.Amber else DeadBarColors.BorderMuted,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { selectedEmblem = emblem }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PixelSpriteCanvas(
                        matrix = PixelSprites.emblemMatrix(emblem),
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = emblem.titleTr,
                        color = if (isSel) DeadBarColors.Amber else DeadBarColors.TextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Class Selection 2x4 Grid (8 Modded DayZ Classes!)
        Text(
            text = "BAŞLANGIÇ KARAKTERİNİ SEÇ (8 SINIF)",
            color = DeadBarColors.TextSecondary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        HeroClass.entries.chunked(4).forEach { rowClasses ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowClasses.forEach { cls ->
                    val isSel = cls == selectedClass
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) DeadBarColors.BgCardElevated else DeadBarColors.BgCard)
                            .border(
                                width = if (isSel) 2.dp else 1.dp,
                                color = if (isSel) cls.accentColor else DeadBarColors.BorderMuted,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedClass = cls }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PixelSpriteCanvas(
                            matrix = PixelSprites.heroMatrix(cls, animFrame),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = cls.titleTr,
                            color = if (isSel) cls.accentColor else DeadBarColors.TextPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Selected Class Showcase Card
        Card(
            colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCard),
            border = BorderStroke(1.dp, selectedClass.accentColor.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0E1416))
                            .border(1.dp, DeadBarColors.BorderMuted, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        PixelSpriteCanvas(
                            matrix = PixelSprites.heroMatrix(selectedClass, animFrame),
                            modifier = Modifier.size(68.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedClass.titleTr.uppercase(),
                            color = selectedClass.accentColor,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = selectedClass.roleTr,
                            color = DeadBarColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = selectedClass.loreTr,
                            color = DeadBarColors.TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                // Stat Bars
                StatBarRow("CAN", selectedClass.baseHp, 200, DeadBarColors.ToxicGreen)
                StatBarRow("HASAR", selectedClass.baseAtk, 35, DeadBarColors.Amber)
                StatBarRow("ZIRH", selectedClass.baseArmor, 15, DeadBarColors.TacticalCyan)
                StatBarRow("KRİTİK", selectedClass.baseCrit, 35, DeadBarColors.RustOrange, suffix = "%")

                HorizontalDivider(color = DeadBarColors.BorderMuted)

                // Skills Preview
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "• ${selectedClass.skill1Name}: ${selectedClass.skill1Desc}",
                        color = DeadBarColors.TextPrimary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "• ${selectedClass.skill2Name} (2. Slot): ${selectedClass.skill2Desc}",
                        color = DeadBarColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Start Button
        Button(
            onClick = { onStartGame(squadName, heroName, selectedClass, selectedEmblem) },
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
                text = "SAHAYA İN — HAYATTA KALMAYA BAŞLA",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun StatBarRow(
    label: String,
    value: Int,
    max: Int,
    color: Color,
    suffix: String = ""
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = DeadBarColors.TextSecondary,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier.width(56.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF0E1314))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((value.toFloat() / max).coerceIn(0.08f, 1f))
                    .background(color)
            )
        }
        Text(
            text = "$value$suffix",
            color = DeadBarColors.TextPrimary,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier.width(36.dp)
        )
    }
}
