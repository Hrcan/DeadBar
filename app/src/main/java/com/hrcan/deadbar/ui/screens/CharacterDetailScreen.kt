package com.hrcan.deadbar.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hrcan.deadbar.engine.GameViewModel
import com.hrcan.deadbar.model.*
import com.hrcan.deadbar.ui.sprites.HdHeroSprite
import com.hrcan.deadbar.ui.sprites.HdItemIcon
import com.hrcan.deadbar.ui.theme.DeadBarColors

@Composable
fun CharacterDetailScreen(
    heroId: String,
    state: GameState,
    vm: GameViewModel,
    onBack: () -> Unit
) {
    val hero = state.squad.find { it.id == heroId } ?: run {
        onBack()
        return
    }
    val itemsById = state.itemMap()
    var selectedSlot by remember { mutableStateOf(ItemSlot.WEAPON) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val isFrontline = state.squad.firstOrNull()?.id == hero.id
    val maxHp = hero.maxHp(itemsById, state.combatBonusPct)
    val atk = hero.atk(itemsById, state.combatBonusPct)
    val armor = hero.armor(itemsById)
    val crit = hero.critChance(itemsById, state.critBonusPct)
    val atkSpdPct = ((hero.attackSpeedMult(itemsById) - 1f) * 100f).toInt()
    val lifesteal = hero.lifestealPct(itemsById)
    val scrapBonus = (hero.scrapBonusPct(itemsById) * 100f).toInt()

    val currentSlotItem = hero.itemIn(selectedSlot, itemsById)
    val slotCandidates = state.inventory.filter { it.slot == selectedSlot }
        .sortedWith(compareByDescending<GearItem> { it.id == currentSlotItem?.id }.thenByDescending { it.powerScore })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeadBarColors.BgDeep)
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101618))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = onBack,
                border = BorderStroke(1.dp, DeadBarColors.BorderHighlight),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("← Ekip", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
            Text(
                text = "${hero.name} • Sv.${hero.level}",
                color = DeadBarColors.TextPrimary,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!isFrontline) {
                    OutlinedButton(
                        onClick = { vm.moveHeroToFront(hero.id) },
                        border = BorderStroke(1.dp, DeadBarColors.TacticalCyan),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Ön Saf", color = DeadBarColors.TacticalCyan, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    }
                }
                OutlinedButton(
                    onClick = { showRenameDialog = true },
                    border = BorderStroke(1.dp, DeadBarColors.BorderMuted),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("İsim", color = DeadBarColors.TextSecondary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Character Showcase + Derived Stats
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCard),
                    border = BorderStroke(1.dp, hero.heroClass.accentColor.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0E1416))
                                .border(1.dp, hero.heroClass.accentColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            HdHeroSprite(
                                heroClass = hero.heroClass,
                                modifier = Modifier.size(78.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${hero.heroClass.titleTr} • ${if (isFrontline) "ÖN SAF" else hero.heroClass.roleTr}",
                                color = hero.heroClass.accentColor,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "CAN: ${NumFmt.short(hero.currentHp)}/${NumFmt.short(maxHp)} • ZIRH: $armor",
                                color = DeadBarColors.ToxicGreen,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "HASAR: ${NumFmt.short(atk)} • KRİTİK: $crit%",
                                color = DeadBarColors.Amber,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "HIZ: +$atkSpdPct% • CAN ÇALMA: %$lifesteal • HURDA: +$scrapBonus%",
                                color = DeadBarColors.TacticalCyan,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            // 8 Equipment Slots Grid (Row 1: DayZ Combat/Clothing, Row 2: Boots + Idle Jewelry)
            item {
                Text(
                    text = "KARAKTER EKİPMANLARI (8 SLOT — SEÇ VE DEĞİŞTİR)",
                    color = DeadBarColors.Amber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(6.dp))
                val row1 = listOf(ItemSlot.WEAPON, ItemSlot.HELMET, ItemSlot.ARMOR, ItemSlot.GLOVES)
                val row2 = listOf(ItemSlot.BOOTS, ItemSlot.AMULET, ItemSlot.RING, ItemSlot.CHARM)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        row1.forEach { slot ->
                            SlotTile(
                                slot = slot,
                                item = hero.itemIn(slot, itemsById),
                                selected = selectedSlot == slot,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedSlot = slot }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        row2.forEach { slot ->
                            SlotTile(
                                slot = slot,
                                item = hero.itemIn(slot, itemsById),
                                selected = selectedSlot == slot,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedSlot = slot }
                            )
                        }
                    }
                }
            }

            // Individual Slot Inventory Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedSlot.titleTr.uppercase()} ÇANTASI (${slotCandidates.size})",
                        color = DeadBarColors.TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    if (currentSlotItem != null) {
                        TextButton(onClick = { vm.unequipSlot(hero.id, selectedSlot) }) {
                            Text("Slotu Çıkar", color = DeadBarColors.BloodRed, fontSize = 11.sp)
                        }
                    }
                }
            }

            if (slotCandidates.isEmpty()) {
                item {
                    Text(
                        text = "Çantanda henüz ${selectedSlot.titleTr} yok. Sandıkları açarak toplayabilirsin.",
                        color = DeadBarColors.TextDim,
                        fontSize = 12.sp
                    )
                }
            }

            items(slotCandidates, key = { it.id }) { candidate ->
                val isWornByThisHero = currentSlotItem?.id == candidate.id
                val owner = state.squad.find { it.equipped.values.contains(candidate.id) }
                val delta = candidate.powerScore - (currentSlotItem?.powerScore ?: 0)
                val deltaColor = when {
                    isWornByThisHero -> DeadBarColors.ToxicGreen
                    delta > 0 -> DeadBarColors.ToxicGreen
                    delta < 0 -> DeadBarColors.BloodRed
                    else -> DeadBarColors.TextSecondary
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCard),
                    border = BorderStroke(1.dp, candidate.rarity.color.copy(alpha = if (isWornByThisHero) 0.95f else 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${candidate.name}${if (candidate.upgradeLevel > 0) " +${candidate.upgradeLevel}" else ""}",
                                    color = candidate.rarity.color,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                if (candidate.weaponMod != null) {
                                    Text("[${candidate.weaponMod.titleTr}]", color = DeadBarColors.TacticalCyan, fontSize = 9.sp)
                                }
                            }
                            Text(
                                text = formatGearStats(candidate),
                                color = DeadBarColors.TextSecondary,
                                fontSize = 10.sp
                            )
                            Text(
                                text = when {
                                    isWornByThisHero -> "✓ Bu karakterde takılı"
                                    owner != null -> "Takılı: ${owner.name} • ${if (delta >= 0) "▲ +$delta" else "▼ $delta"} Güç"
                                    else -> if (delta >= 0) "▲ +$delta Güç" else "▼ $delta Güç"
                                },
                                color = deltaColor,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                        if (!isWornByThisHero) {
                            Button(
                                onClick = { vm.equipItem(hero.id, candidate.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.Amber, contentColor = Color.Black),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("TAK", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        var newName by remember { mutableStateOf(hero.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = DeadBarColors.BgCard,
            title = { Text("Karakter Adını Değiştir", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { if (it.length <= 16) newName = it },
                    singleLine = true,
                    label = { Text("Yeni İsim") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.renameHero(hero.id, newName)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.Amber, contentColor = Color.Black)
                ) { Text("KAYDET", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("İptal", color = DeadBarColors.TextSecondary) }
            }
        )
    }
}

@Composable
private fun SlotTile(
    slot: ItemSlot,
    item: GearItem?,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) DeadBarColors.BgCardElevated else DeadBarColors.BgCard)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) DeadBarColors.Amber else (item?.rarity?.color?.copy(alpha = 0.6f) ?: DeadBarColors.BorderMuted),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() }
            .padding(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HdItemIcon(
            slot = slot,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = slot.shortTr.uppercase(),
            color = if (selected) DeadBarColors.Amber else DeadBarColors.TextDim,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp
        )
        Text(
            text = item?.let { "${it.name}${if (it.upgradeLevel > 0) " +${it.upgradeLevel}" else ""}" } ?: "Boş",
            color = item?.rarity?.color ?: DeadBarColors.TextDim,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

fun formatGearStats(item: GearItem): String {
    val parts = mutableListOf<String>()
    if (item.effectiveAtk > 0) parts.add("+${NumFmt.short(item.effectiveAtk)} Hasar")
    if (item.effectiveHp > 0) parts.add("+${NumFmt.short(item.effectiveHp)} Can")
    if (item.effectiveArmor > 0) parts.add("+${item.effectiveArmor} Zırh")
    if (item.effectiveCrit > 0) parts.add("+${item.effectiveCrit}% Krit")
    if (item.effectiveSpeedPct > 0) parts.add("+${item.effectiveSpeedPct}% Hız")
    if (item.effectiveLifestealPct > 0) parts.add("+${item.effectiveLifestealPct}% CanÇal")
    if (item.effectiveScrapPct > 0) parts.add("+${item.effectiveScrapPct}% Hurda")
    return parts.joinToString(" • ")
}
