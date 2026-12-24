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
import com.hrcan.deadbar.ui.sprites.PixelSpriteCanvas
import com.hrcan.deadbar.ui.sprites.PixelSprites
import com.hrcan.deadbar.ui.theme.DeadBarColors

// ======================== 1. SQUAD TAB ========================
@Composable
fun SquadTab(
    state: GameState,
    vm: GameViewModel,
    onOpenHero: (String) -> Unit
) {
    val items = state.itemMap()
    val frame = (state.animTick / 8) % 2
    var showRecruitDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EKİP (${state.squad.size}/${state.maxSquadSlots})",
                    color = DeadBarColors.Amber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                if (state.squad.size < state.maxSquadSlots) {
                    Button(
                        onClick = { showRecruitDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeadBarColors.ToxicGreen,
                            contentColor = Color(0xFF0C140D)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("+ ÜYE AL", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                } else if (state.maxSquadSlots < 3) {
                    Text("Yeni slot: Yetenek sekmesi", color = DeadBarColors.TextDim, fontSize = 11.sp)
                }
            }
        }

        items(state.squad, key = { it.id }) { hero ->
            HeroCard(
                hero = hero,
                isFrontline = state.squad.firstOrNull()?.id == hero.id,
                items = items,
                state = state,
                animFrame = frame,
                onOpenDetail = { onOpenHero(hero.id) },
                onSpendStat = { stat, amount -> vm.spendStatPoint(hero.id, stat, amount) },
                onUpgradeSkill = { slot -> vm.upgradeSkill(hero.id, slot) }
            )
        }
    }

    if (showRecruitDialog) {
        RecruitHeroDialog(
            onDismiss = { showRecruitDialog = false },
            onRecruit = { name, cls ->
                vm.recruitHero(name, cls)
                showRecruitDialog = false
            }
        )
    }
}

@Composable
private fun HeroCard(
    hero: HeroState,
    isFrontline: Boolean,
    items: Map<String, GearItem>,
    state: GameState,
    animFrame: Int,
    onOpenDetail: () -> Unit,
    onSpendStat: (String, Int) -> Unit,
    onUpgradeSkill: (Int) -> Unit
) {
    val maxHp = hero.maxHp(items, state.combatBonusPct)
    val atk = hero.atk(items, state.combatBonusPct)
    val armor = hero.armor(items)
    val crit = hero.critChance(items, state.critBonusPct)
    var spendMode by remember { mutableIntStateOf(1) }

    Card(
        colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCard),
        border = BorderStroke(1.dp, hero.heroClass.accentColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0E1416))
                        .border(1.dp, DeadBarColors.BorderMuted, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    PixelSpriteCanvas(PixelSprites.heroMatrix(hero.heroClass, animFrame), Modifier.size(50.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = hero.name,
                            color = DeadBarColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text("Sv.${hero.level}", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        if (isFrontline) {
                            Text("ÖN SAF", color = DeadBarColors.TacticalCyan, fontFamily = FontFamily.Monospace, fontSize = 9.sp)
                        }
                    }
                    Text(
                        text = "${hero.heroClass.titleTr} • ${hero.equipped.size}/8 Ekipman",
                        color = hero.heroClass.accentColor,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF0E1314))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((hero.xp.toFloat() / hero.xpToNext.coerceAtLeast(1)).coerceIn(0f, 1f))
                                .background(DeadBarColors.TacticalCyan)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(DeadBarColors.Amber.copy(alpha = 0.16f))
                        .border(1.dp, DeadBarColors.Amber, RoundedCornerShape(8.dp))
                        .clickable { onOpenDetail() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text("Ekipman →", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MiniStat("CAN", "${NumFmt.short(hero.currentHp)}/${NumFmt.short(maxHp)}", DeadBarColors.ToxicGreen)
                MiniStat("HASAR", NumFmt.short(atk), DeadBarColors.Amber)
                MiniStat("ZIRH", "$armor", DeadBarColors.TacticalCyan)
                MiniStat("KRİTİK", "$crit%", DeadBarColors.RustOrange)
            }

            if (hero.statPoints > 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF131D1F))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("+${hero.statPoints} Stat Puanı", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(1 to "x1", 5 to "x5", 999 to "HEPSİ").forEach { (amt, lbl) ->
                                val active = spendMode == amt
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (active) DeadBarColors.Amber else DeadBarColors.BgCardElevated)
                                        .clickable { spendMode = amt }
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(lbl, color = if (active) Color.Black else DeadBarColors.TextSecondary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val realAmt = if (spendMode >= 999) hero.statPoints else spendMode.coerceAtMost(hero.statPoints)
                        SmallActionChip("+HASAR ($realAmt)") { onSpendStat("ATK", realAmt) }
                        SmallActionChip("+CAN ($realAmt)") { onSpendStat("HP", realAmt) }
                        SmallActionChip("+ZIRH ($realAmt)") { onSpendStat("ARMOR", realAmt) }
                        SmallActionChip("+KRİT ($realAmt)") { onSpendStat("CRIT", realAmt) }
                    }
                }
            }

            // Skills upgrade row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val s1Cost = (hero.skill1Level * 65).toLong()
                SkillButton(
                    title = "${hero.heroClass.skill1Name} (Sv.${hero.skill1Level})",
                    costText = if (hero.skill1Level >= 10) "MAX" else "${s1Cost}H",
                    enabled = state.scrap >= s1Cost && hero.skill1Level < 10,
                    modifier = Modifier.weight(1f),
                    onClick = { onUpgradeSkill(1) }
                )
                val s2Cost = (hero.skill2Level * 65).toLong()
                SkillButton(
                    title = if (state.secondSkillUnlocked) "${hero.heroClass.skill2Name} (Sv.${hero.skill2Level})" else "2. Yetenek Kilitli",
                    costText = if (!state.secondSkillUnlocked) "🔒" else if (hero.skill2Level >= 10) "MAX" else "${s2Cost}H",
                    enabled = state.secondSkillUnlocked && state.scrap >= s2Cost && hero.skill2Level < 10,
                    modifier = Modifier.weight(1f),
                    onClick = { onUpgradeSkill(2) }
                )
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = DeadBarColors.TextDim, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        Text(value, color = color, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SmallActionChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(DeadBarColors.Amber.copy(alpha = 0.2f))
            .border(1.dp, DeadBarColors.Amber, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(text, color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
    }
}

@Composable
private fun SkillButton(
    title: String,
    costText: String,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (enabled) DeadBarColors.Amber.copy(alpha = 0.14f) else Color(0xFF111618))
            .border(1.dp, if (enabled) DeadBarColors.Amber.copy(alpha = 0.75f) else DeadBarColors.BorderMuted, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = if (enabled) DeadBarColors.TextPrimary else DeadBarColors.TextDim, fontSize = 10.sp, maxLines = 1, modifier = Modifier.weight(1f))
        Text(if (enabled) "↑ $costText" else costText, color = if (enabled) DeadBarColors.Amber else DeadBarColors.TextDim, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
    }
}

@Composable
private fun RecruitHeroDialog(onDismiss: () -> Unit, onRecruit: (String, HeroClass) -> Unit) {
    var name by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(HeroClass.SNIPER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeadBarColors.BgCard,
        title = { Text("Yeni Hayatta Kalan Al", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { if (it.length <= 16) name = it }, label = { Text("Karakter Adı (Opsiyonel)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HeroClass.entries.forEach { cls ->
                        val isSel = cls == selected
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) DeadBarColors.BgCardElevated else DeadBarColors.BgSurface)
                                .border(1.5.dp, if (isSel) cls.accentColor else DeadBarColors.BorderMuted, RoundedCornerShape(8.dp))
                                .clickable { selected = cls }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PixelSpriteCanvas(PixelSprites.heroMatrix(cls, 0), Modifier.size(36.dp))
                            Text(cls.titleTr, color = if (isSel) cls.accentColor else DeadBarColors.TextSecondary, fontSize = 9.sp, maxLines = 1)
                        }
                    }
                }
                Text(selected.loreTr, color = DeadBarColors.TextSecondary, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = { onRecruit(name, selected) }, colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.Amber, contentColor = Color.Black)) {
                Text("EKİBE KAT", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal", color = DeadBarColors.TextSecondary) } }
    )
}

// ======================== 2. INVENTORY TAB (200 SLOTS / 4 PAGES + CATEGORIES) ========================
@Composable
fun InventoryTab(state: GameState, vm: GameViewModel) {
    val itemsById = state.itemMap()
    val equippedIds = state.equippedItemIds()
    val ownerByItemId = remember(state.squad) {
        buildMap {
            state.squad.forEach { h ->
                h.equipped.values.forEach { id -> put(id, h.name) }
            }
        }
    }
    var selectedCategory by remember { mutableStateOf(ItemCategory.ALL) }
    var currentPage by remember { mutableIntStateOf(0) }
    var equipTargetItem by remember { mutableStateOf<GearItem?>(null) }

    val filtered = remember(state.inventory, selectedCategory) {
        if (selectedCategory == ItemCategory.ALL) state.inventory
        else state.inventory.filter { it.slot.category == selectedCategory }
    }
    val totalPages = ((filtered.size - 1).coerceAtLeast(0) / GameState.ITEMS_PER_PAGE) + 1
    val safePage = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val pageItems = filtered.drop(safePage * GameState.ITEMS_PER_PAGE).take(GameState.ITEMS_PER_PAGE)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Supply Crates Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCardElevated),
                border = BorderStroke(1.dp, DeadBarColors.RustOrange.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("📦 İKMAL SANDIKLARI: ${state.pendingCrates}", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            text = if (state.autoOpenCrates) "Otomatik Sandık açık — düşenler direkt depoya gelir." else "Sandıkları aç ve 8 slota ekipman topla.",
                            color = DeadBarColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { vm.openPendingCrate() },
                            enabled = state.pendingCrates > 0,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.Amber, contentColor = Color.Black)
                        ) { Text("AÇ", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                        if (state.pendingCrates > 1) {
                            OutlinedButton(onClick = { vm.openAllCrates() }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                                Text("TÜMÜ", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = DeadBarColors.Amber)
                            }
                        }
                    }
                }
            }
        }

        // Actions & Capacity row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DEPO (${state.inventory.size}/${GameState.MAX_INVENTORY_SIZE})",
                        color = DeadBarColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DeadBarColors.ToxicGreen.copy(alpha = 0.22f))
                                .border(1.dp, DeadBarColors.ToxicGreen, RoundedCornerShape(6.dp))
                                .clickable { vm.autoEquipBest() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text("Oto-Kuşan", color = DeadBarColors.ToxicGreen, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                        SmallActionChip(
                            text = when (state.autoScrapRarity) {
                                null -> "Oto: Kapalı"
                                ItemRarity.COMMON -> "Oto: Hurda"
                                else -> "Oto: Sağlam-"
                            }
                        ) {
                            val next = when (state.autoScrapRarity) {
                                null -> ItemRarity.COMMON
                                ItemRarity.COMMON -> ItemRarity.UNCOMMON
                                else -> null
                            }
                            vm.setAutoScrapRarity(next)
                        }
                        SmallActionChip("Askeri- Sat") { vm.scrapAllByRarity(ItemRarity.RARE) }
                    }
                }

                // Category Filter Tabs
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ItemCategory.entries.forEach { cat ->
                        val active = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) DeadBarColors.Amber else DeadBarColors.BgCard)
                                .border(1.dp, if (active) DeadBarColors.Amber else DeadBarColors.BorderMuted, RoundedCornerShape(7.dp))
                                .clickable {
                                    selectedCategory = cat
                                    currentPage = 0
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.titleTr,
                                color = if (active) Color.Black else DeadBarColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // Pagination Bar (Sayfa 1/4 .. 4/4)
                if (totalPages > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (p in 0 until totalPages) {
                            val active = p == safePage
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) DeadBarColors.Amber else DeadBarColors.BgCardElevated)
                                    .clickable { currentPage = p }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Sayfa ${p + 1}",
                                    color = if (active) Color.Black else DeadBarColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        if (pageItems.isEmpty()) {
            item {
                Text("Bu kategoride eşya yok.", color = DeadBarColors.TextDim, fontSize = 12.sp, modifier = Modifier.padding(vertical = 20.dp))
            }
        }

        items(pageItems, key = { it.id }) { item ->
            val isEquipped = item.id in equippedIds
            val ownerName = ownerByItemId[item.id]
            Card(
                colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCard),
                border = BorderStroke(1.dp, item.rarity.color.copy(alpha = if (isEquipped) 0.9f else 0.45f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${if (item.locked) "🔒 " else ""}${item.name}${if (item.upgradeLevel > 0) " +${item.upgradeLevel}" else ""}",
                                color = item.rarity.color,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            if (ownerName != null) {
                                Text("• $ownerName", color = DeadBarColors.ToxicGreen, fontFamily = FontFamily.Monospace, fontSize = 9.sp)
                            }
                        }
                        Text(
                            text = "${item.rarity.titleTr} ${item.slot.titleTr}${item.weaponMod?.let { " [${it.titleTr}]" } ?: ""} • ${formatGearStats(item)}",
                            color = DeadBarColors.TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        SmallActionChip(if (item.locked) "🔓" else "🔒") { vm.toggleLockItem(item.id) }
                        SmallActionChip("Kuşan") {
                            if (state.squad.size == 1) vm.equipItem(state.squad.first().id, item.id)
                            else equipTargetItem = item
                        }
                        if (!isEquipped && !item.locked) {
                            SmallActionChip("+${item.scrapRefund}H") { vm.scrapItem(item.id) }
                        }
                    }
                }
            }
        }
    }

    equipTargetItem?.let { item ->
        AlertDialog(
            onDismissRequest = { equipTargetItem = null },
            containerColor = DeadBarColors.BgCard,
            title = {
                Column {
                    Text("${item.name}${if (item.upgradeLevel > 0) " +${item.upgradeLevel}" else ""}", color = item.rarity.color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("${item.rarity.titleTr} ${item.slot.titleTr} • ${formatGearStats(item)}", color = DeadBarColors.TextSecondary, fontSize = 11.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.squad.forEach { hero ->
                        val currentItem = hero.itemIn(item.slot, itemsById)
                        val alreadyWearing = currentItem?.id == item.id
                        val powerDelta = item.powerScore - (currentItem?.powerScore ?: 0)
                        val deltaColor = when {
                            alreadyWearing -> DeadBarColors.TextDim
                            powerDelta > 0 -> DeadBarColors.ToxicGreen
                            powerDelta < 0 -> DeadBarColors.BloodRed
                            else -> DeadBarColors.TextSecondary
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(DeadBarColors.BgCardElevated)
                                .border(1.dp, if (powerDelta > 0 && !alreadyWearing) DeadBarColors.ToxicGreen.copy(alpha = 0.65f) else DeadBarColors.BorderMuted, RoundedCornerShape(8.dp))
                                .clickable(enabled = !alreadyWearing) {
                                    vm.equipItem(hero.id, item.id)
                                    equipTargetItem = null
                                }
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("${hero.name} (${hero.heroClass.titleTr})", color = DeadBarColors.TextPrimary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Mevcut: ${currentItem?.name ?: "Boş"}", color = DeadBarColors.TextDim, fontSize = 10.sp)
                            Text(
                                text = when {
                                    alreadyWearing -> "Zaten takılı"
                                    currentItem == null -> "▲ YENİ (+${item.powerScore} Güç)"
                                    powerDelta > 0 -> "▲ +$powerDelta Güç"
                                    powerDelta < 0 -> "▼ $powerDelta Güç"
                                    else -> "= Eşit güç"
                                },
                                color = deltaColor,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { equipTargetItem = null }) { Text("Kapat", color = DeadBarColors.TextSecondary) } }
        )
    }
}

// ======================== 3. WORKBENCH TAB (SYNTHESIZE + UPGRADE + WEAPON MODS) ========================
@Composable
fun WorkbenchTab(state: GameState, vm: GameViewModel) {
    val equippedIds = state.equippedItemIds()
    var modTargetWeapon by remember { mutableStateOf<GearItem?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("ATÖLYE TEZGAHI — SENTEZ (3 → 1 ÜST NADİRLİK)", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        items(listOf(ItemRarity.COMMON, ItemRarity.UNCOMMON, ItemRarity.RARE, ItemRarity.LEGENDARY)) { rarity ->
            val next = rarity.next()!!
            val count = state.inventory.count { it.rarity == rarity && !it.locked && it.id !in equippedIds }
            Card(
                colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCard),
                border = BorderStroke(1.dp, rarity.color.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("3x ${rarity.titleTr} → 1x ${next.titleTr}", color = next.color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Uygun eşya: $count / 3", color = if (count >= 3) DeadBarColors.ToxicGreen else DeadBarColors.TextDim, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { vm.synthesizeRarity(rarity) },
                            enabled = count >= 3,
                            colors = ButtonDefaults.buttonColors(containerColor = next.color, contentColor = Color.Black),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text("1x", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                        if (count >= 6) {
                            OutlinedButton(
                                onClick = { vm.synthesizeAll(rarity) },
                                border = BorderStroke(1.dp, next.color),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("TÜMÜ (${count / 3}x)", color = next.color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("EKİPMAN GELİŞTİRME (+1..+10), REROLL & SİLAH MODU", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        val equippedItems = state.inventory.filter { it.id in equippedIds }
        items(equippedItems, key = { it.id }) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCard),
                border = BorderStroke(1.dp, item.rarity.color.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.name} +${item.upgradeLevel}", color = item.rarity.color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(formatGearStats(item), color = DeadBarColors.TextSecondary, fontSize = 10.sp)
                            if (item.weaponMod != null) {
                                Text("Mod: ${item.weaponMod.titleTr} (${item.weaponMod.bonusDesc})", color = DeadBarColors.TacticalCyan, fontSize = 10.sp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (item.upgradeLevel >= 10) {
                                SmallActionChip("MAX") {}
                            } else {
                                SmallActionChip("+1 (${NumFmt.short(item.upgradeCost)}H)") { vm.upgradeItem(item.id) }
                                SmallActionChip("MAX") { vm.upgradeItemMax(item.id) }
                            }
                            if (item.slot == ItemSlot.WEAPON) {
                                SmallActionChip("MOD") { modTargetWeapon = item }
                            }
                            SmallActionChip("Zar") { vm.rerollItem(item.id) }
                        }
                    }
                }
            }
        }
    }

    modTargetWeapon?.let { weapon ->
        val modCost = (600 * weapon.rarity.statMult).toLong()
        AlertDialog(
            onDismissRequest = { modTargetWeapon = null },
            containerColor = DeadBarColors.BgCard,
            title = { Text("Silah Modu Tak — ${weapon.name}", color = DeadBarColors.TacticalCyan, fontFamily = FontFamily.Monospace, fontSize = 14.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Maliyet: ${NumFmt.short(modCost)} Hurda", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    WeaponModType.entries.forEach { mod ->
                        val active = weapon.weaponMod == mod
                        Button(
                            onClick = {
                                vm.attachWeaponMod(weapon.id, mod)
                                modTargetWeapon = null
                            },
                            enabled = !active && state.scrap >= modCost,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.BgCardElevated)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${mod.titleTr}${if (active) " (TAKILI)" else ""}", color = DeadBarColors.TacticalCyan, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(mod.bonusDesc, color = DeadBarColors.TextSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { modTargetWeapon = null }) { Text("Kapat", color = DeadBarColors.TextSecondary) } }
        )
    }
}

// ======================== 4. PERKS TAB ========================
@Composable
fun PerksTab(state: GameState, vm: GameViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("HAYATTA KALMA AĞACI (KALICI YETENEKLER)", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        items(PerkType.entries) { perk ->
            val lvl = state.perks[perk] ?: 0
            val isMax = lvl >= perk.maxLevel
            val cost = perk.costForNext(lvl).toLong()
            val lockedByPrereq = perk == PerkType.SQUAD_SLOT_3 && (state.perks[PerkType.SQUAD_SLOT_2] ?: 0) == 0
            val canAfford = !isMax && !lockedByPrereq && state.scrap >= cost

            Card(
                colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCard),
                border = BorderStroke(1.dp, if (isMax) DeadBarColors.ToxicGreen.copy(alpha = 0.6f) else if (canAfford) DeadBarColors.Amber.copy(alpha = 0.7f) else DeadBarColors.BorderMuted),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${perk.titleTr} ($lvl/${perk.maxLevel})", color = if (isMax) DeadBarColors.ToxicGreen else DeadBarColors.TextPrimary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(perk.descTr, color = DeadBarColors.TextSecondary, fontSize = 11.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { vm.buyPerk(perk) },
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.Amber, contentColor = Color.Black, disabledContainerColor = DeadBarColors.BgCardElevated),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = when {
                                isMax -> "AÇIK"
                                lockedByPrereq -> "🔒"
                                else -> "${NumFmt.short(cost)} H"
                            },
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

// ======================== 5. ZONES, ENDLESS & PRESTIGE TAB ========================
@Composable
fun ZonesTab(state: GameState, vm: GameViewModel, onOpenMainMenu: () -> Unit) {
    var showPrestigeConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("CHERNARUS HARİTASI (5 BÖLGE)", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Oto-İlerle", color = DeadBarColors.TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = state.autoAdvance, onCheckedChange = { vm.toggleAutoAdvance() })
                }
            }
        }

        items(Zones.all) { zone ->
            Card(
                colors = CardDefaults.cardColors(containerColor = DeadBarColors.BgCard),
                border = BorderStroke(1.dp, if (state.currentZone == zone.zoneIndex && !state.endlessMode) DeadBarColors.Amber else DeadBarColors.BorderMuted),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(zone.nameTr, color = DeadBarColors.TextPrimary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("${zone.subtitleTr} • Boss: ${zone.bossNameTr}", color = DeadBarColors.TextSecondary, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (st in 0..4) {
                            val unlocked = zone.zoneIndex < state.maxUnlockedZone || (zone.zoneIndex == state.maxUnlockedZone && st <= state.maxUnlockedStage)
                            val active = !state.endlessMode && state.currentZone == zone.zoneIndex && state.currentStage == st
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(when { active -> DeadBarColors.Amber; unlocked -> DeadBarColors.BgCardElevated; else -> Color(0xFF101517) })
                                    .border(1.dp, if (active) DeadBarColors.Amber else DeadBarColors.BorderMuted, RoundedCornerShape(8.dp))
                                    .clickable(enabled = unlocked) { vm.selectStage(zone.zoneIndex, st, endless = false) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (!unlocked) "🔒" else if (st == 4) "${zone.zoneIndex + 1}-5💀" else "${zone.zoneIndex + 1}-${st + 1}",
                                    color = if (active) Color.Black else if (unlocked) DeadBarColors.TextPrimary else DeadBarColors.TextDim,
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

        // Endless Mode Card
        item {
            val endlessUnlocked = state.maxUnlockedZone >= 2 && state.maxUnlockedStage >= 4
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF21161C)),
                border = BorderStroke(1.dp, if (state.endlessMode) DeadBarColors.RarityMythic else DeadBarColors.BorderMuted),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SONSUZ GECE MODU", color = DeadBarColors.RarityMythic, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(if (endlessUnlocked) "Üstel zorluk ve yüksek nadirlikli ganimet!" else "Bölge 3-5'e ulaşınca açılır.", color = DeadBarColors.TextSecondary, fontSize = 11.sp)
                    }
                    Button(
                        onClick = { vm.selectStage(4.coerceAtMost(state.maxUnlockedZone), 4, endless = true) },
                        enabled = endlessUnlocked,
                        colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.RarityMythic, contentColor = Color.Black)
                    ) { Text("GİR", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                }
            }
        }

        // Prestige (Helicopter Evacuation) Card
        item {
            val canEvac = vm.canEvacuatePrestige()
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF17221B)),
                border = BorderStroke(1.dp, if (canEvac) DeadBarColors.ToxicGreen else DeadBarColors.BorderMuted),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🚁 HELİKOPTER TAHLİYESİ (Madalya: ${state.prestigeMedals})",
                            color = DeadBarColors.ToxicGreen,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = if (canEvac) "Tahliye ol: +1 Madalya (+%50 kalıcı Hasar, Can, Hurda!)"
                            else "Bölge 5-5 veya Sonsuz #25'te açılır.",
                            color = DeadBarColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Button(
                        onClick = { showPrestigeConfirm = true },
                        enabled = canEvac,
                        colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.ToxicGreen, contentColor = Color.Black)
                    ) { Text("TAHLİYE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                }
            }
        }

        // Main Menu Return
        item {
            HorizontalDivider(color = DeadBarColors.BorderMuted, modifier = Modifier.padding(vertical = 4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onOpenMainMenu,
                    border = BorderStroke(1.dp, DeadBarColors.BorderHighlight),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) { Text("← Ana Menü (Slotlar)", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontSize = 11.sp) }
                Text("Slot ${state.activeSlot + 1} • Otomatik Kayıt", color = DeadBarColors.TextDim, fontSize = 11.sp)
            }
        }
    }

    if (showPrestigeConfirm) {
        AlertDialog(
            onDismissRequest = { showPrestigeConfirm = false },
            containerColor = DeadBarColors.BgCard,
            title = { Text("🚁 Helikopterle Tahliye Ol?", color = DeadBarColors.ToxicGreen, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Bölgeler ve karakter seviyeleri sıfırlanır; tüm ekipmanların, Yetenek Ağacın ve +1 Tahliye Madalyan (+%50 kalıcı Hasar, Can ve Hurda) korunur!",
                    color = DeadBarColors.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPrestigeConfirm = false
                        vm.evacuatePrestige()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.ToxicGreen, contentColor = Color.Black)
                ) { Text("TAHLİYE OL", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showPrestigeConfirm = false }) { Text("Vazgeç", color = DeadBarColors.TextSecondary) } }
        )
    }
}
