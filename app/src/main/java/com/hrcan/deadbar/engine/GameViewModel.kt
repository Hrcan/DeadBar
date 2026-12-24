package com.hrcan.deadbar.engine

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hrcan.deadbar.audio.RetroSoundEngine
import com.hrcan.deadbar.data.SaveRepository
import com.hrcan.deadbar.model.*
import com.hrcan.deadbar.ui.theme.DeadBarColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SaveRepository(application)
    private val sfx = RetroSoundEngine()

    private val _state = MutableStateFlow(GameState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _slotSummaries = MutableStateFlow<List<SaveSlotSummary>>(emptyList())
    val slotSummaries: StateFlow<List<SaveSlotSummary>> = _slotSummaries.asStateFlow()

    private val _offlineReport = MutableStateFlow<OfflineReport?>(null)
    val offlineReport: StateFlow<OfflineReport?> = _offlineReport.asStateFlow()

    private val _lastOpenedItem = MutableStateFlow<GearItem?>(null)
    val lastOpenedItem: StateFlow<GearItem?> = _lastOpenedItem.asStateFlow()

    private var entityIdCounter = 1L
    private var spawnCooldown = 0.6f
    private var airdropCooldown = 28f
    private var saveAccumulator = 0f
    private var bannerTimer = 0f
    private var lastPauseEpochMs: Long = 0L

    @Volatile
    private var isSimulationActive: Boolean = false

    init {
        refreshSlotSummaries()
        startGameLoop()
    }

    fun refreshSlotSummaries() {
        _slotSummaries.value = repo.listSlotSummaries()
    }

    fun setSimulationActive(active: Boolean) {
        isSimulationActive = active
        if (!active && _state.value.isCreated) {
            repo.save(_state.value.activeSlot, _state.value)
            refreshSlotSummaries()
        }
    }

    fun loadSlot(slot: Int): Boolean {
        val loaded = repo.load(slot) ?: return false
        if (!loaded.state.isCreated || loaded.state.squad.isEmpty()) return false
        sfx.enabled = loaded.state.soundEnabled
        val s = loaded.state.copy(
            activeSlot = slot,
            blackMarket = if (loaded.state.blackMarket.isEmpty()) generateBlackMarket(loaded.state.currentZone, loaded.state.currentStage, loaded.state.prestigeMedals) else loaded.state.blackMarket
        )
        _state.value = s
        applyOfflineProgress(loaded.lastSavedEpochMs)
        return true
    }

    fun deleteSlot(slot: Int) {
        repo.clearSlot(slot)
        if (_state.value.activeSlot == slot) {
            _state.value = GameState(activeSlot = slot)
        }
        refreshSlotSummaries()
    }

    private fun startGameLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(50L)
                val current = _state.value
                if (isSimulationActive && current.isCreated && current.squad.isNotEmpty()) {
                    val speed = current.gameSpeed.coerceIn(1, current.maxAllowedSpeed)
                    tick(0.05f * speed)
                    saveAccumulator += 0.05f
                    if (saveAccumulator >= 10f) {
                        saveAccumulator = 0f
                        repo.save(_state.value.activeSlot, _state.value)
                    }
                }
            }
        }
    }

    fun onAppPaused() {
        lastPauseEpochMs = System.currentTimeMillis()
        if (_state.value.isCreated) {
            repo.save(_state.value.activeSlot, _state.value)
            refreshSlotSummaries()
        }
    }

    fun onAppResumed() {
        val now = System.currentTimeMillis()
        if (lastPauseEpochMs > 0L && isSimulationActive && _state.value.isCreated) {
            applyOfflineProgress(lastPauseEpochMs, now)
            lastPauseEpochMs = 0L
        }
    }

    private fun applyOfflineProgress(fromEpochMs: Long, toEpochMs: Long = System.currentTimeMillis()) {
        val elapsedSec = ((toEpochMs - fromEpochMs) / 1000L).coerceIn(0L, 12 * 3600L)
        if (elapsedSec < 15L) return
        val s = _state.value
        if (!s.isCreated || s.squad.isEmpty()) return

        val items = s.itemMap()
        val totalDps = s.squad.sumOf { h ->
            (h.atk(items, s.combatBonusPct) * h.heroClass.attacksPerSec * h.attackSpeedMult(items)).toDouble()
        }.coerceAtLeast(15.0)

        val difficulty = stageDifficulty(s.currentZone, s.currentStage, s.endlessMode, s.endlessWave)
        val avgZombieHp = (48.0 * difficulty).coerceAtLeast(35.0)
        val offlineMult = 0.72 * (1.0 + s.offlineBonusPct)
        val kills = ((totalDps * elapsedSec * offlineMult) / avgZombieHp).toInt().coerceAtLeast(1)
        val gearScrapBonus = s.squad.sumOf { it.scrapBonusPct(items).toDouble() }
        val scrapPerKill = (6.5 * difficulty * (1.0 + s.scrapBonusPct + gearScrapBonus)).coerceAtLeast(5.0)
        val xpPerKill = (9.0 * difficulty).coerceAtLeast(8.0)

        val scrapEarned = (kills * scrapPerKill).toLong().coerceAtLeast(5L)
        val xpEarned = (kills * xpPerKill).roundToInt()
        val cratesEarned = (kills / 12).coerceIn(1, 25)

        _state.update { cur ->
            val leveledSquad = cur.squad.map { hero -> addXpToHero(hero, xpEarned, cur.itemMap(), cur.combatBonusPct) }
            cur.copy(
                scrap = cur.scrap + scrapEarned,
                totalKills = cur.totalKills + kills,
                pendingCrates = cur.pendingCrates + cratesEarned,
                squad = leveledSquad
            )
        }
        _offlineReport.value = OfflineReport(elapsedSec, kills, scrapEarned, xpEarned, cratesEarned)
        saveCurrent()
        refreshSlotSummaries()
    }

    fun dismissOfflineReport() { _offlineReport.value = null }
    fun dismissOpenedItem() { _lastOpenedItem.value = null }

    fun createSurvivorInSlot(
        slot: Int,
        squadName: String,
        heroName: String,
        heroClass: HeroClass,
        emblem: SquadEmblem
    ) {
        val cleanSquad = squadName.trim().ifEmpty { "Chernarus Ekibi" }
        val cleanHero = heroName.trim().ifEmpty { heroClass.titleTr }
        val starterWeapon = LootGenerator.generateItem(0, 0, ItemRarity.UNCOMMON, ItemSlot.WEAPON)
        val hero = HeroState(
            id = UUID.randomUUID().toString(),
            name = cleanHero,
            heroClass = heroClass,
            equipped = mapOf(ItemSlot.WEAPON to starterWeapon.id),
            currentHp = heroClass.baseHp
        )
        val initial = GameState(
            activeSlot = slot,
            isCreated = true,
            squadName = cleanSquad,
            emblem = emblem,
            scrap = 75L,
            squad = listOf(hero),
            inventory = listOf(starterWeapon),
            blackMarket = generateBlackMarket(0, 0, 0),
            statusBanner = "$cleanSquad sahaya indi! Zombilere karşı hayatta kal."
        )
        bannerTimer = 4f
        sfx.enabled = true
        _state.value = initial
        repo.save(slot, initial)
        refreshSlotSummaries()
    }

    fun recruitHero(name: String, heroClass: HeroClass) {
        _state.update { s ->
            if (s.squad.size >= s.maxSquadSlots) return@update s
            val cleanName = name.trim().ifEmpty { heroClass.titleTr }
            val avgLvl = (s.squad.map { it.level }.average().roundToInt()).coerceAtLeast(1)
            val newHero = HeroState(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                heroClass = heroClass,
                level = avgLvl,
                statPoints = (avgLvl - 1) * 2,
                currentHp = heroClass.baseHp + (avgLvl - 1) * 22
            )
            bannerTimer = 3f
            s.copy(
                squad = restoreFrontlineOrder(s.squad + newHero),
                statusBanner = "$cleanName (${heroClass.titleTr}) ekibe katıldı!"
            )
        }
        saveCurrent()
    }

    fun renameHero(heroId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        _state.update { s ->
            s.copy(squad = s.squad.map { if (it.id == heroId) it.copy(name = clean) else it })
        }
        saveCurrent()
    }

    fun moveHeroToFront(heroId: String) {
        _state.update { s ->
            val target = s.squad.find { it.id == heroId } ?: return@update s
            val others = s.squad.filterNot { it.id == heroId }
            bannerTimer = 2.5f
            s.copy(squad = listOf(target) + others, statusBanner = "${target.name} ön safa geçti!")
        }
        saveCurrent()
    }

    fun spendStatPoint(heroId: String, stat: String, amount: Int = 1) {
        _state.update { s ->
            val items = s.itemMap()
            val updated = s.squad.map { h ->
                if (h.id != heroId || h.statPoints <= 0) h
                else {
                    val toSpend = amount.coerceIn(1, h.statPoints)
                    val next = when (stat) {
                        "ATK" -> h.copy(statPoints = h.statPoints - toSpend, atkPts = h.atkPts + toSpend)
                        "HP" -> h.copy(statPoints = h.statPoints - toSpend, hpPts = h.hpPts + toSpend)
                        "ARMOR" -> h.copy(statPoints = h.statPoints - toSpend, armorPts = h.armorPts + toSpend)
                        "CRIT" -> h.copy(statPoints = h.statPoints - toSpend, critPts = h.critPts + toSpend)
                        else -> h
                    }
                    val maxHp = next.maxHp(items, s.combatBonusPct, s.morphineTimer > 0f)
                    next.copy(currentHp = (next.currentHp + if (stat == "HP") 28 * toSpend else 0).coerceAtMost(maxHp))
                }
            }
            s.copy(squad = updated)
        }
        saveCurrent()
    }

    fun upgradeSkill(heroId: String, slot: Int) {
        _state.update { s ->
            val hero = s.squad.find { it.id == heroId } ?: return@update s
            val curLvl = if (slot == 1) hero.skill1Level else hero.skill2Level
            val cost = (curLvl * 65).toLong()
            if (s.scrap < cost || curLvl >= 10) return@update s
            s.copy(
                scrap = s.scrap - cost,
                squad = s.squad.map {
                    if (it.id != heroId) it
                    else if (slot == 1) it.copy(skill1Level = it.skill1Level + 1)
                    else it.copy(skill2Level = it.skill2Level + 1)
                }
            )
        }
        saveCurrent()
    }

    fun upgradeSkillMax(heroId: String, slot: Int) {
        _state.update { s ->
            val hero = s.squad.find { it.id == heroId } ?: return@update s
            var curLvl = if (slot == 1) hero.skill1Level else hero.skill2Level
            var scrap = s.scrap
            var upgraded = 0
            while (curLvl < 10) {
                val cost = (curLvl * 65).toLong()
                if (scrap < cost) break
                scrap -= cost
                curLvl++
                upgraded++
            }
            if (upgraded == 0) return@update s
            sfx.playSkill()
            s.copy(
                scrap = scrap,
                squad = s.squad.map {
                    if (it.id != heroId) it
                    else if (slot == 1) it.copy(skill1Level = curLvl)
                    else it.copy(skill2Level = curLvl)
                }
            )
        }
        saveCurrent()
    }

    fun equipItem(heroId: String, itemId: String) {
        _state.update { s ->
            val item = s.inventory.find { it.id == itemId } ?: return@update s
            val items = s.itemMap()
            val cleanedSquad = s.squad.map { h -> h.copy(equipped = h.equipped.filterValues { it != itemId }) }
            val updated = cleanedSquad.map { h ->
                if (h.id != heroId) h
                else {
                    val nextEq = h.equipped.toMutableMap().apply { put(item.slot, itemId) }
                    val equipped = h.copy(equipped = nextEq)
                    equipped.copy(currentHp = equipped.currentHp.coerceAtMost(equipped.maxHp(items, s.combatBonusPct, s.morphineTimer > 0f)))
                }
            }
            val (sortedInv, _) = addItemsSafely(s.inventory, emptyList(), updated.flatMap { it.equipped.values }.toSet())
            s.copy(squad = updated, inventory = sortedInv)
        }
        saveCurrent()
    }

    fun unequipSlot(heroId: String, slot: ItemSlot) {
        _state.update { s ->
            val items = s.itemMap()
            val updated = s.squad.map { h ->
                if (h.id != heroId) h
                else {
                    val nextEq = h.equipped.toMutableMap().apply { remove(slot) }
                    val next = h.copy(equipped = nextEq)
                    next.copy(currentHp = next.currentHp.coerceAtMost(next.maxHp(items, s.combatBonusPct, s.morphineTimer > 0f)))
                }
            }
            s.copy(squad = updated)
        }
        saveCurrent()
    }

    /**
     * Role-Smart Auto-Equip across up to 4 heroes x 8 slots:
     * Tanks get priority on highest HP/Armor (Armor/Helmet/Boots), DPS get priority on highest ATK/Crit (Weapon/Amulet/Ring).
     */
    fun autoEquipBest() {
        _state.update { s ->
            if (s.squad.isEmpty() || s.inventory.isEmpty()) return@update s
            val items = s.itemMap()
            val assignedByHero = s.squad.associate { it.id to mutableMapOf<ItemSlot, String>() }

            ItemSlot.entries.forEach { slot ->
                val isDefensiveSlot = slot == ItemSlot.ARMOR || slot == ItemSlot.HELMET || slot == ItemSlot.BOOTS
                val heroOrder = if (isDefensiveSlot) {
                    s.squad.sortedByDescending { it.heroClass.isTankRole }
                } else {
                    s.squad.sortedBy { it.heroClass.isTankRole }
                }
                val candidates = s.inventory.filter { it.slot == slot }.sortedByDescending {
                    if (isDefensiveSlot) it.tankScore else it.powerScore
                }
                heroOrder.forEachIndexed { idx, hero ->
                    candidates.getOrNull(idx)?.let { assignedByHero[hero.id]?.put(slot, it.id) }
                }
            }

            val updatedSquad = s.squad.map { hero ->
                val nextEq = assignedByHero[hero.id] ?: emptyMap()
                val next = hero.copy(equipped = nextEq)
                next.copy(currentHp = next.currentHp.coerceAtMost(next.maxHp(items, s.combatBonusPct, s.morphineTimer > 0f)))
            }
            val (sortedInv, _) = addItemsSafely(s.inventory, emptyList(), updatedSquad.flatMap { it.equipped.values }.toSet())
            bannerTimer = 2.5f
            s.copy(
                squad = updatedSquad,
                inventory = sortedInv,
                statusBanner = "Role göre en iyi ekipmanlar kuşanıldı!"
            )
        }
        saveCurrent()
    }

    fun toggleLockItem(itemId: String) {
        _state.update { s ->
            s.copy(inventory = s.inventory.map { if (it.id == itemId) it.copy(locked = !it.locked) else it })
        }
        saveCurrent()
    }

    fun scrapItem(itemId: String) {
        _state.update { s ->
            val item = s.inventory.find { it.id == itemId } ?: return@update s
            if (item.locked || itemId in s.equippedItemIds()) return@update s
            s.copy(scrap = s.scrap + item.scrapRefund, inventory = s.inventory.filterNot { it.id == itemId })
        }
        saveCurrent()
    }

    fun scrapAllByRarity(maxRarity: ItemRarity) {
        _state.update { s ->
            val equipped = s.equippedItemIds()
            var gained = 0L
            val kept = s.inventory.filter { item ->
                if (!item.locked && item.id !in equipped && item.rarity.ordinal <= maxRarity.ordinal) {
                    gained += item.scrapRefund
                    false
                } else true
            }
            if (gained == 0L) return@update s
            bannerTimer = 2.5f
            s.copy(scrap = s.scrap + gained, inventory = kept, statusBanner = "Eşyalar parçalandı: +${NumFmt.short(gained)} Hurda")
        }
        saveCurrent()
    }

    fun setAutoScrapRarity(rarity: ItemRarity?) {
        _state.update { it.copy(autoScrapRarity = rarity) }
        saveCurrent()
    }

    private fun addItemsSafely(
        current: List<GearItem>,
        added: List<GearItem>,
        equippedIds: Set<String>,
        maxSize: Int = GameState.MAX_INVENTORY_SIZE
    ): Pair<List<GearItem>, Long> {
        val combined = current + added
        val protected = combined.filter { it.id in equippedIds || it.locked }
            .sortedWith(compareByDescending<GearItem> { it.rarity.ordinal }.thenByDescending { it.powerScore })
        val free = combined.filterNot { it.id in equippedIds || it.locked }
            .sortedWith(compareByDescending<GearItem> { it.rarity.ordinal }.thenByDescending { it.powerScore })
        val freeSlots = (maxSize - protected.size).coerceAtLeast(0)
        val keptFree = free.take(freeSlots)
        val overflowScrap = free.drop(freeSlots).sumOf { it.scrapRefund.toLong() }
        return Pair(protected + keptFree, overflowScrap)
    }

    fun openPendingCrate() {
        _state.update { s ->
            if (s.pendingCrates <= 0) return@update s
            val item = LootGenerator.generateItem(s.currentZone, s.currentStage, prestigeMedals = s.prestigeMedals)
            sfx.playCrate()
            val auto = s.autoScrapRarity
            if (auto != null && item.rarity.ordinal <= auto.ordinal) {
                bannerTimer = 2f
                s.copy(pendingCrates = s.pendingCrates - 1, scrap = s.scrap + item.scrapRefund, statusBanner = "Oto-Parçala: +${item.scrapRefund} Hurda")
            } else {
                val (nextInv, overflowScrap) = addItemsSafely(s.inventory, listOf(item), s.equippedItemIds())
                _lastOpenedItem.value = item
                s.copy(pendingCrates = s.pendingCrates - 1, scrap = s.scrap + overflowScrap, inventory = nextInv)
            }
        }
        saveCurrent()
    }

    fun openAllCrates() {
        _state.update { s ->
            if (s.pendingCrates <= 0) return@update s
            val count = s.pendingCrates
            val newItems = mutableListOf<GearItem>()
            var autoScrapGained = 0L
            repeat(count) {
                val item = LootGenerator.generateItem(s.currentZone, s.currentStage, prestigeMedals = s.prestigeMedals)
                val auto = s.autoScrapRarity
                if (auto != null && item.rarity.ordinal <= auto.ordinal) autoScrapGained += item.scrapRefund
                else newItems.add(item)
            }
            sfx.playCrate()
            val (nextInv, overflowScrap) = addItemsSafely(s.inventory, newItems, s.equippedItemIds())
            val totalScrapGained = autoScrapGained + overflowScrap
            val best = newItems.maxByOrNull { it.rarity.ordinal * 1000 + it.powerScore }
            if (best != null) _lastOpenedItem.value = best
            bannerTimer = 2.5f
            s.copy(
                pendingCrates = 0,
                scrap = s.scrap + totalScrapGained,
                inventory = nextInv,
                statusBanner = "$count sandık açıldı! ${newItems.size} eşya, +${NumFmt.short(totalScrapGained)} Hurda"
            )
        }
        saveCurrent()
    }

    fun collectGroundCrate(crateId: Long) {
        _state.update { s ->
            if (s.groundCrates.none { it.id == crateId }) return@update s
            sfx.playCrate()
            s.copy(groundCrates = s.groundCrates.filterNot { it.id == crateId }, pendingCrates = s.pendingCrates + 1)
        }
    }

    fun claimAirdrop() {
        _state.update { s ->
            if (s.activeAirdrop == null) return@update s
            val rarity = if (Random.nextInt(100) < 40 + s.prestigeMedals * 10) ItemRarity.MYTHIC else ItemRarity.LEGENDARY
            val item = LootGenerator.generateItem(s.currentZone, s.currentStage, forcedRarity = rarity, prestigeMedals = s.prestigeMedals)
            val bonusScrap = (300L * (s.currentZone + 1) * (1 + s.prestigeMedals))
            val (nextInv, overflowScrap) = addItemsSafely(s.inventory, listOf(item), s.equippedItemIds())
            sfx.playCrate()
            _lastOpenedItem.value = item
            bannerTimer = 3.5f
            s.copy(
                activeAirdrop = null,
                scrap = s.scrap + bonusScrap + overflowScrap,
                inventory = nextInv,
                statusBanner = "🪂 AIRDROP ALINDI: ${item.name} (+${NumFmt.short(bonusScrap)} H)"
            )
        }
        saveCurrent()
    }

    // ---- Black Market Trader ----
    private fun generateBlackMarket(zone: Int, stage: Int, prestigeMedals: Int): List<BlackMarketOffer> {
        return List(3) { idx ->
            val rarity = if (idx == 0) ItemRarity.MYTHIC else ItemRarity.LEGENDARY
            val item = LootGenerator.generateItem(zone, stage, forcedRarity = rarity, prestigeMedals = prestigeMedals)
            val cost = if (rarity == ItemRarity.MYTHIC) 25_000L * (zone + 1) else 9_000L * (zone + 1)
            BlackMarketOffer(id = UUID.randomUUID().toString(), item = item, cost = cost)
        }
    }

    fun refreshBlackMarket() {
        _state.update { s ->
            val cost = 1500L
            if (s.scrap < cost) return@update s
            s.copy(
                scrap = s.scrap - cost,
                blackMarket = generateBlackMarket(s.currentZone, s.currentStage, s.prestigeMedals),
                statusBanner = "Karaborsa stokları yenilendi!"
            )
        }
        bannerTimer = 2.5f
        saveCurrent()
    }

    fun buyBlackMarketOffer(offerId: String) {
        _state.update { s ->
            val offer = s.blackMarket.find { it.id == offerId } ?: return@update s
            if (offer.sold || s.scrap < offer.cost) return@update s
            val (nextInv, overflowScrap) = addItemsSafely(s.inventory, listOf(offer.item), s.equippedItemIds())
            sfx.playCrate()
            bannerTimer = 2.5f
            s.copy(
                scrap = s.scrap - offer.cost + overflowScrap,
                inventory = nextInv,
                blackMarket = s.blackMarket.map { if (it.id == offerId) it.copy(sold = true) else it },
                statusBanner = "Karaborsa'dan alındı: ${offer.item.name} (${offer.item.rarity.titleTr})"
            )
        }
        saveCurrent()
    }

    fun buyConsumableBuff(buff: ConsumableBuff) {
        _state.update { s ->
            if (s.scrap < buff.cost) return@update s
            sfx.playSkill()
            bannerTimer = 2.5f
            when (buff) {
                ConsumableBuff.ENERGY_DRINK -> s.copy(scrap = s.scrap - buff.cost, energyDrinkTimer = 180f, statusBanner = "⚡ Enerji İçeceği aktif (3 dk +%35 Hız)!")
                ConsumableBuff.MORPHINE -> s.copy(scrap = s.scrap - buff.cost, morphineTimer = 180f, statusBanner = "💉 Morfin aktif (3 dk +%40 Can & Zırh)!")
                ConsumableBuff.RAD_PILL -> s.copy(scrap = s.scrap - buff.cost, radPillTimer = 180f, statusBanner = "☢ Radyasyon Hapı aktif (3 dk +%50 Hasar)!")
            }
        }
        saveCurrent()
    }

    fun synthesizeRarity(rarity: ItemRarity) {
        val nextRarity = rarity.next() ?: return
        _state.update { s ->
            val equipped = s.equippedItemIds()
            val candidates = s.inventory.filter { it.rarity == rarity && !it.locked && it.id !in equipped }
            if (candidates.size < 3) return@update s
            val consumedIds = candidates.take(3).map { it.id }.toSet()
            val crafted = LootGenerator.generateItem(s.currentZone, s.currentStage, forcedRarity = nextRarity)
            val remaining = s.inventory.filterNot { it.id in consumedIds }
            val (nextInv, overflowScrap) = addItemsSafely(remaining, listOf(crafted), equipped)
            sfx.playCrate()
            _lastOpenedItem.value = crafted
            bannerTimer = 3f
            s.copy(scrap = s.scrap + overflowScrap, inventory = nextInv, statusBanner = "Sentez: ${crafted.name} (${nextRarity.titleTr})")
        }
        saveCurrent()
    }

    fun synthesizeAll(rarity: ItemRarity) {
        val nextRarity = rarity.next() ?: return
        _state.update { s ->
            val equipped = s.equippedItemIds()
            val candidates = s.inventory.filter { it.rarity == rarity && !it.locked && it.id !in equipped }
            val pairs = candidates.size / 3
            if (pairs <= 0) return@update s
            val consumedIds = candidates.take(pairs * 3).map { it.id }.toSet()
            val craftedList = List(pairs) { LootGenerator.generateItem(s.currentZone, s.currentStage, forcedRarity = nextRarity) }
            val remaining = s.inventory.filterNot { it.id in consumedIds }
            val (nextInv, overflowScrap) = addItemsSafely(remaining, craftedList, equipped)
            sfx.playCrate()
            bannerTimer = 3f
            s.copy(scrap = s.scrap + overflowScrap, inventory = nextInv, statusBanner = "Toplu Sentez: ${pairs}x ${nextRarity.titleTr} üretildi!")
        }
        saveCurrent()
    }

    fun upgradeItem(itemId: String) {
        _state.update { s ->
            val item = s.inventory.find { it.id == itemId } ?: return@update s
            if (item.upgradeLevel >= 10 || s.scrap < item.upgradeCost) return@update s
            s.copy(
                scrap = s.scrap - item.upgradeCost,
                inventory = s.inventory.map { if (it.id == itemId) it.copy(upgradeLevel = it.upgradeLevel + 1) else it }
            )
        }
        saveCurrent()
    }

    fun upgradeItemMax(itemId: String) {
        _state.update { s ->
            var item = s.inventory.find { it.id == itemId } ?: return@update s
            var scrap = s.scrap
            var upgraded = 0
            while (item.upgradeLevel < 10 && scrap >= item.upgradeCost) {
                scrap -= item.upgradeCost
                item = item.copy(upgradeLevel = item.upgradeLevel + 1)
                upgraded++
            }
            if (upgraded == 0) return@update s
            bannerTimer = 2.5f
            s.copy(
                scrap = scrap,
                inventory = s.inventory.map { if (it.id == itemId) item else it },
                statusBanner = "${item.name} → +${item.upgradeLevel} yükseltildi!"
            )
        }
        saveCurrent()
    }

    fun upgradeAllEquippedMax() {
        _state.update { s ->
            val eqIds = s.equippedItemIds()
            var scrap = s.scrap
            var totalUpgrades = 0
            val nextInv = s.inventory.map { raw ->
                if (raw.id !in eqIds || raw.upgradeLevel >= 10) raw
                else {
                    var item = raw
                    while (item.upgradeLevel < 10 && scrap >= item.upgradeCost) {
                        scrap -= item.upgradeCost
                        item = item.copy(upgradeLevel = item.upgradeLevel + 1)
                        totalUpgrades++
                    }
                    item
                }
            }
            if (totalUpgrades == 0) return@update s
            sfx.playCrate()
            bannerTimer = 2.5f
            s.copy(scrap = scrap, inventory = nextInv, statusBanner = "Tüm kuşanılı ekipmanlar yükseltildi (+$totalUpgrades sv)!")
        }
        saveCurrent()
    }

    fun rerollItem(itemId: String) {
        _state.update { s ->
            val item = s.inventory.find { it.id == itemId } ?: return@update s
            val cost = (45 * item.rarity.statMult).toLong()
            if (s.scrap < cost) return@update s
            val rerolled = LootGenerator.rerollStats(item, s.currentZone, s.currentStage)
            s.copy(scrap = s.scrap - cost, inventory = s.inventory.map { if (it.id == itemId) rerolled else it })
        }
        saveCurrent()
    }

    fun attachWeaponMod(itemId: String, mod: WeaponModType) {
        _state.update { s ->
            val item = s.inventory.find { it.id == itemId } ?: return@update s
            if (item.slot != ItemSlot.WEAPON) return@update s
            val cost = (600 * item.rarity.statMult).toLong()
            if (s.scrap < cost) return@update s
            sfx.playCrate()
            bannerTimer = 2.5f
            s.copy(
                scrap = s.scrap - cost,
                inventory = s.inventory.map { if (it.id == itemId) it.copy(weaponMod = mod) else it },
                statusBanner = "${item.name}: ${mod.titleTr} takıldı!"
            )
        }
        saveCurrent()
    }

    fun canEvacuatePrestige(): Boolean {
        val s = _state.value
        return (s.maxUnlockedZone >= 4 && s.maxUnlockedStage >= 4) || (s.endlessMode && s.endlessWave >= 25)
    }

    fun evacuatePrestige() {
        if (!canEvacuatePrestige()) return
        _state.update { s ->
            val nextMedals = s.prestigeMedals + 1
            val resetSquad = restoreFrontlineOrder(s.squad).map { h ->
                h.copy(level = 1, xp = 0, statPoints = nextMedals * 5, atkPts = 0, hpPts = 0, armorPts = 0, critPts = 0, currentHp = h.heroClass.baseHp)
            }
            sfx.playCrate()
            bannerTimer = 4.5f
            s.copy(
                prestigeMedals = nextMedals,
                scrap = 250L * nextMedals,
                currentZone = 0,
                currentStage = 0,
                maxUnlockedZone = 0,
                maxUnlockedStage = 0,
                endlessMode = false,
                endlessWave = 1,
                waveInStage = 1,
                killsInWave = 0,
                killsNeededForWave = 5,
                enemies = emptyList(),
                projectiles = emptyList(),
                particles = emptyList(),
                squad = resetSquad,
                statusBanner = "🚁 TAHLİYE TAMAMLANDI! Madalya #$nextMedals (+%${nextMedals * 50} Güç & Hurda)"
            )
        }
        saveCurrent()
    }

    fun buyPerk(perk: PerkType) {
        _state.update { s ->
            val curLvl = s.perks[perk] ?: 0
            if (curLvl >= perk.maxLevel) return@update s
            if (perk == PerkType.SQUAD_SLOT_3 && (s.perks[PerkType.SQUAD_SLOT_2] ?: 0) == 0) return@update s
            if (perk == PerkType.SQUAD_SLOT_4 && (s.perks[PerkType.SQUAD_SLOT_3] ?: 0) == 0) return@update s
            val cost = perk.costForNext(curLvl).toLong()
            if (s.scrap < cost) return@update s
            val nextLvl = curLvl + 1
            val nextPerks = s.perks.toMutableMap().apply { put(perk, nextLvl) }
            val nextSpeed = if (perk == PerkType.SPEED_UNLOCK) (1 + nextLvl) else s.gameSpeed
            bannerTimer = 2.5f
            s.copy(
                scrap = s.scrap - cost,
                perks = nextPerks,
                gameSpeed = nextSpeed,
                statusBanner = if (perk == PerkType.SPEED_UNLOCK) "Oyun hızı ${nextSpeed}x yapıldı!" else "${perk.titleTr} açıldı!"
            )
        }
        saveCurrent()
    }

    fun selectStage(zone: Int, stage: Int, endless: Boolean = false) {
        _state.update { s ->
            val items = s.itemMap()
            val orderedSquad = restoreFrontlineOrder(s.squad)
            s.copy(
                currentZone = zone.coerceIn(0, 4),
                currentStage = stage.coerceIn(0, 4),
                endlessMode = endless,
                endlessWave = if (endless) 1 else s.endlessWave,
                waveInStage = 1,
                killsInWave = 0,
                killsNeededForWave = 5,
                enemies = emptyList(),
                projectiles = emptyList(),
                particles = emptyList(),
                squad = orderedSquad.map { it.copy(currentHp = it.maxHp(items, s.combatBonusPct, s.morphineTimer > 0f)) }
            )
        }
        spawnCooldown = 0.3f
        saveCurrent()
    }

    fun cycleGameSpeed() {
        _state.update { s -> s.copy(gameSpeed = if (s.gameSpeed >= s.maxAllowedSpeed) 1 else s.gameSpeed + 1) }
    }

    fun toggleCompactStrip() { _state.update { it.copy(compactStrip = !it.compactStrip) } }
    fun toggleAutoAdvance() { _state.update { it.copy(autoAdvance = !it.autoAdvance) } }
    fun toggleSound() {
        _state.update { s ->
            val next = !s.soundEnabled
            sfx.enabled = next
            s.copy(soundEnabled = next)
        }
        saveCurrent()
    }

    private fun restoreFrontlineOrder(squad: List<HeroState>): List<HeroState> {
        val tankIdx = squad.indexOfFirst { it.heroClass.isTankRole }
        if (tankIdx <= 0) return squad
        val mutable = squad.toMutableList()
        val tank = mutable.removeAt(tankIdx)
        mutable.add(0, tank)
        return mutable
    }

    private fun saveCurrent() {
        val s = _state.value
        if (s.isCreated) repo.save(s.activeSlot, s)
    }

    // ---- Core Real-time Simulation Tick ----
    private fun tick(dt: Float) {
        _state.update { s ->
            val items = s.itemMap()
            var scrap = s.scrap
            var totalKills = s.totalKills
            var pendingCrates = s.pendingCrates
            var inventory = s.inventory
            var waveInStage = s.waveInStage
            var killsInWave = s.killsInWave
            var killsNeeded = s.killsNeededForWave
            var curZone = s.currentZone
            var curStage = s.currentStage
            var maxZone = s.maxUnlockedZone
            var maxStage = s.maxUnlockedStage
            var endlessWave = s.endlessWave
            var statusBanner = s.statusBanner

            if (bannerTimer > 0f) {
                bannerTimer -= dt
                if (bannerTimer <= 0f) statusBanner = null
            }

            val energyTimer = (s.energyDrinkTimer - dt).coerceAtLeast(0f)
            val morphTimer = (s.morphineTimer - dt).coerceAtLeast(0f)
            val radTimer = (s.radPillTimer - dt).coerceAtLeast(0f)
            val adrenalineTimer = (s.adrenalineTimer - dt).coerceAtLeast(0f)
            val adrenalineMult = if (adrenalineTimer > 0f) 1.45f else 1.0f
            val gearScrapPct = s.squad.sumOf { it.scrapBonusPct(items).toDouble() }.toFloat()

            // Airdrop event spawning & falling
            var activeAirdrop = s.activeAirdrop
            if (activeAirdrop == null) {
                airdropCooldown -= dt
                if (airdropCooldown <= 0f) {
                    activeAirdrop = AirdropCrate(id = nextId(), x = 0.56f + Random.nextFloat() * 0.22f, y = 0.08f, landed = false)
                    airdropCooldown = 42f + Random.nextFloat() * 18f
                    statusBanner = "🪂 AIRDROP İNİYOR! Dokun ve Efsanevi ganimeti al!"
                    bannerTimer = 3.5f
                }
            } else {
                activeAirdrop = if (!activeAirdrop.landed) {
                    val ny = activeAirdrop.y + dt * 0.32f
                    if (ny >= 1.0f) activeAirdrop.copy(y = 1.0f, landed = true)
                    else activeAirdrop.copy(y = ny)
                } else {
                    val nextAge = activeAirdrop.flareAge + dt
                    if (nextAge > 22f) null else activeAirdrop.copy(flareAge = nextAge)
                }
            }

            val enemies = s.enemies.toMutableList()
            val floating = s.floatingTexts.mapNotNull { ft ->
                val nextLife = ft.life - dt * 1.15f
                if (nextLife <= 0f) null else ft.copy(y = ft.y - dt * 0.22f, life = nextLife)
            }.toMutableList()
            val projectiles = s.projectiles.mapNotNull { p ->
                val nextLife = p.life - dt
                if (nextLife <= 0f) null else p.copy(life = nextLife)
            }.toMutableList()
            val particles = s.particles.mapNotNull { pt ->
                val nextLife = pt.life - dt
                if (nextLife <= 0f) null else pt.copy(x = pt.x + pt.vx * dt, y = pt.y + pt.vy * dt, vy = pt.vy + 0.9f * dt, life = nextLife)
            }.toMutableList()
            val groundCrates = s.groundCrates.map { it.copy(age = it.age + dt) }.toMutableList()

            val crateIter = groundCrates.iterator()
            while (crateIter.hasNext()) {
                val c = crateIter.next()
                if (s.autoOpenCrates || c.age > 8f) {
                    crateIter.remove()
                    if (s.autoOpenCrates) {
                        val dropped = LootGenerator.generateItem(curZone, curStage, forcedRarity = c.rarity, prestigeMedals = s.prestigeMedals)
                        val auto = s.autoScrapRarity
                        if (auto != null && dropped.rarity.ordinal <= auto.ordinal) scrap += dropped.scrapRefund
                        else {
                            val (nextInv, overflowScrap) = addItemsSafely(inventory, listOf(dropped), s.equippedItemIds())
                            inventory = nextInv
                            scrap += overflowScrap
                        }
                    } else pendingCrates += 1
                }
            }

            // Spawn zombies
            val isBossWave = (!s.endlessMode && curStage == 4 && waveInStage == 5) ||
                (s.endlessMode && endlessWave % 5 == 0)
            spawnCooldown -= dt
            val maxConcurrent = if (isBossWave) 3 else 5
            if (spawnCooldown <= 0f && enemies.size < maxConcurrent) {
                val hasBoss = enemies.any { it.isBoss }
                if (isBossWave && !hasBoss) {
                    enemies.add(spawnEnemy(curZone, curStage, s.endlessMode, endlessWave, forceBoss = true))
                    statusBanner = "BOSS GELDİ: ${Zones.all[curZone].bossNameTr}!"
                    bannerTimer = 3.5f
                    sfx.playBoss()
                    spawnCooldown = 2.4f
                } else if (!isBossWave || enemies.size < 3) {
                    enemies.add(spawnEnemy(curZone, curStage, s.endlessMode, endlessWave, forceBoss = false))
                    spawnCooldown = Random.nextFloat() * 0.52f + 0.60f
                }
            }

            var squad = s.squad.toMutableList()
            var nextAdrenaline = adrenalineTimer
            var xpToAward = 0
            val frontLineX = 0.30f

            for (i in squad.indices) {
                var h = squad[i]
                if (h.currentHp <= 0) continue
                val maxHp = h.maxHp(items, s.combatBonusPct, morphTimer > 0f)
                val spdMult = h.attackSpeedMult(items, energyTimer > 0f) * adrenalineMult
                h = h.copy(
                    attackFlash = (h.attackFlash - dt * 4f).coerceAtLeast(0f),
                    shieldTimer = (h.shieldTimer - dt).coerceAtLeast(0f),
                    attackTimer = h.attackTimer - dt * h.heroClass.attacksPerSec * spdMult,
                    skill1Timer = h.skill1Timer - dt,
                    skill2Timer = if (s.secondSkillUnlocked) h.skill2Timer - dt else h.skill2Timer
                )

                val spacing = if (squad.size >= 4) 0.072f else 0.09f
                val heroX = 0.04f + (squad.size - 1 - i) * spacing
                val attackRangeX = when (h.heroClass) {
                    HeroClass.SNIPER -> 0.86f
                    HeroClass.SPEC_OPS, HeroClass.HUNTER -> 0.82f
                    HeroClass.MEDIC, HeroClass.ENGINEER, HeroClass.BANDIT -> 0.78f
                    HeroClass.SOLDIER, HeroClass.NBC_SPEC -> 0.72f
                }
                val inRangeIndices = enemies.indices.filter { enemies[it].x <= attackRangeX }

                // Skill 1 for all 8 classes
                if (h.skill1Timer <= 0f && inRangeIndices.isNotEmpty()) {
                    val skillMult = 1f + (h.skill1Level - 1) * 0.14f
                    val baseAtk = h.atk(items, s.combatBonusPct, radTimer > 0f)
                    sfx.playSkill()
                    when (h.heroClass) {
                        HeroClass.SOLDIER -> {
                            val heal = (maxHp * 0.25f * skillMult).toInt()
                            h = h.copy(currentHp = (h.currentHp + heal).coerceAtMost(maxHp), shieldTimer = 4.0f)
                            floating.add(FloatingText(nextId(), heroX.coerceIn(0.14f, 0.82f), 0.35f, "+${NumFmt.short(heal)} KALKAN", DeadBarColors.TacticalCyan))
                        }
                        HeroClass.SNIPER -> {
                            inRangeIndices.minByOrNull { enemies[it].x }?.let { idx ->
                                val dmg = (baseAtk * 2.7f * skillMult * adrenalineMult).toInt()
                                val t = enemies[idx]
                                enemies[idx] = t.copy(hp = t.hp - dmg, hitFlash = 1f)
                                projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, t.x, 0.52f, DeadBarColors.Amber))
                                spawnHitParticles(particles, t.x, 0.62f, DeadBarColors.Amber, 4)
                                floating.add(FloatingText(nextId(), t.x.coerceIn(0.18f, 0.80f), 0.30f, "HEADSHOT ${NumFmt.short(dmg)}!", DeadBarColors.Amber))
                            }
                        }
                        HeroClass.MEDIC -> {
                            for (j in squad.indices) {
                                val ally = squad[j]
                                val allyMax = ally.maxHp(items, s.combatBonusPct, morphTimer > 0f)
                                val heal = (allyMax * 0.28f * skillMult).toInt()
                                squad[j] = ally.copy(currentHp = (ally.currentHp + heal).coerceAtMost(allyMax))
                                if (j == i) h = squad[j]
                            }
                            floating.add(FloatingText(nextId(), heroX.coerceIn(0.16f, 0.82f), 0.32f, "+EKİP TEDAVİ", DeadBarColors.ToxicGreen))
                        }
                        HeroClass.ENGINEER -> {
                            val dmg = (baseAtk * 1.35f * skillMult * adrenalineMult).toInt()
                            inRangeIndices.forEach { k -> enemies[k] = enemies[k].copy(hp = enemies[k].hp - dmg, hitFlash = 1f, burnTimer = 3.5f) }
                            val avgX = inRangeIndices.map { enemies[it].x }.average().toFloat().coerceIn(0.42f, 0.76f)
                            projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, avgX, 0.45f, DeadBarColors.RustOrange, 0.35f, isAoe = true))
                            floating.add(FloatingText(nextId(), avgX, 0.28f, "MOLOTOF -${NumFmt.short(dmg)}", DeadBarColors.RustOrange))
                        }
                        HeroClass.NBC_SPEC -> {
                            val dmg = (baseAtk * 1.40f * skillMult * adrenalineMult).toInt()
                            inRangeIndices.forEach { k -> enemies[k] = enemies[k].copy(hp = enemies[k].hp - dmg, hitFlash = 1f, burnTimer = 4.0f) }
                            projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, 0.62f, 0.48f, DeadBarColors.ToxicGreen, 0.38f, isAoe = true))
                            floating.add(FloatingText(nextId(), 0.56f, 0.28f, "GAZ -${NumFmt.short(dmg)}", DeadBarColors.ToxicGreen))
                        }
                        HeroClass.BANDIT -> {
                            inRangeIndices.minByOrNull { enemies[it].x }?.let { idx ->
                                val dmg = (baseAtk * 2.1f * skillMult * adrenalineMult).toInt()
                                val t = enemies[idx]
                                enemies[idx] = t.copy(hp = t.hp - dmg, hitFlash = 1f)
                                val steal = (dmg * 0.30f).toInt().coerceAtLeast(1)
                                h = h.copy(currentHp = (h.currentHp + steal).coerceAtMost(maxHp))
                                projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, t.x, 0.54f, DeadBarColors.BloodRed))
                                floating.add(FloatingText(nextId(), t.x.coerceIn(0.18f, 0.80f), 0.30f, "BASKIN -${NumFmt.short(dmg)}", DeadBarColors.BloodRed))
                            }
                        }
                        HeroClass.SPEC_OPS -> {
                            val dmg = (baseAtk * 2.0f * skillMult * adrenalineMult).toInt()
                            inRangeIndices.sortedBy { enemies[it].x }.take(2).forEach { idx ->
                                val t = enemies[idx]
                                enemies[idx] = t.copy(hp = t.hp - dmg, hitFlash = 1f)
                                projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, t.x, 0.50f, DeadBarColors.TacticalCyan))
                            }
                            floating.add(FloatingText(nextId(), 0.55f, 0.30f, "TERMAL -${NumFmt.short(dmg)}", DeadBarColors.TacticalCyan))
                        }
                        HeroClass.HUNTER -> {
                            val dmg = (baseAtk * 1.7f * skillMult * adrenalineMult).toInt()
                            inRangeIndices.sortedBy { enemies[it].x }.take(2).forEach { idx ->
                                val e = enemies[idx]
                                enemies[idx] = e.copy(hp = e.hp - dmg, x = (e.x + 0.12f).coerceAtMost(0.88f), burnTimer = 3f, hitFlash = 1f)
                            }
                            floating.add(FloatingText(nextId(), 0.52f, 0.30f, "AYI TUZAĞI -${NumFmt.short(dmg)}", Color(0xFFD9A44E)))
                        }
                    }
                    h = h.copy(skill1Timer = h.heroClass.skill1Cooldown, attackFlash = 1f)
                }

                // Skill 2 for all 8 classes
                if (s.secondSkillUnlocked && h.skill2Timer <= 0f && inRangeIndices.isNotEmpty()) {
                    val skillMult = 1f + (h.skill2Level - 1) * 0.14f
                    val baseAtk = h.atk(items, s.combatBonusPct, radTimer > 0f)
                    sfx.playSkill()
                    when (h.heroClass) {
                        HeroClass.SOLDIER -> {
                            val dmg = (baseAtk * 1.8f * skillMult * adrenalineMult).toInt()
                            inRangeIndices.sortedBy { enemies[it].x }.take(3).forEach { idx ->
                                val e = enemies[idx]
                                enemies[idx] = e.copy(hp = e.hp - dmg, x = (e.x + 0.10f).coerceAtMost(0.88f), hitFlash = 1f)
                            }
                            projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, 0.52f, 0.56f, DeadBarColors.Amber, 0.3f, isAoe = true))
                            floating.add(FloatingText(nextId(), 0.48f, 0.30f, "POMPALI -${NumFmt.short(dmg)}", DeadBarColors.Amber))
                        }
                        HeroClass.SNIPER -> {
                            val dmg = (baseAtk * 1.6f * skillMult * adrenalineMult).toInt()
                            inRangeIndices.forEach { k -> enemies[k] = enemies[k].copy(hp = enemies[k].hp - dmg, hitFlash = 1f) }
                            projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, 0.88f, 0.52f, DeadBarColors.TacticalCyan, 0.3f))
                            floating.add(FloatingText(nextId(), 0.58f, 0.30f, ".50 CAL -${NumFmt.short(dmg)}", DeadBarColors.TacticalCyan))
                        }
                        HeroClass.MEDIC -> {
                            nextAdrenaline = 5.0f
                            floating.add(FloatingText(nextId(), heroX.coerceIn(0.18f, 0.80f), 0.28f, "ADRENALİN +45%!", DeadBarColors.ToxicGreen))
                        }
                        HeroClass.ENGINEER -> {
                            inRangeIndices.minByOrNull { enemies[it].x }?.let { idx ->
                                val dmg = (baseAtk * 1.7f * skillMult * adrenalineMult).toInt()
                                val t = enemies[idx]
                                enemies[idx] = t.copy(hp = t.hp - dmg, hitFlash = 1f)
                                scrap += (8 * skillMult).toLong()
                                projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, t.x, 0.54f, DeadBarColors.RustOrange))
                                floating.add(FloatingText(nextId(), t.x.coerceIn(0.18f, 0.80f), 0.32f, "TARET -${NumFmt.short(dmg)}", DeadBarColors.RustOrange))
                            }
                        }
                        HeroClass.NBC_SPEC -> {
                            for (j in squad.indices) {
                                val ally = squad[j]
                                val allyMax = ally.maxHp(items, s.combatBonusPct, morphTimer > 0f)
                                squad[j] = ally.copy(currentHp = (ally.currentHp + (allyMax * 0.15f).toInt()).coerceAtMost(allyMax), shieldTimer = 4f)
                                if (j == i) h = squad[j]
                            }
                            floating.add(FloatingText(nextId(), heroX.coerceIn(0.16f, 0.80f), 0.30f, "NBC KALKANI!", Color(0xFFE8D44D)))
                        }
                        HeroClass.BANDIT -> {
                            val bonus = (35L * (curZone + 1) * skillMult).toLong()
                            scrap += bonus
                            if (Random.nextInt(100) < 22) pendingCrates += 1
                            floating.add(FloatingText(nextId(), heroX.coerceIn(0.18f, 0.80f), 0.30f, "+${NumFmt.short(bonus)} YAĞMA!", DeadBarColors.Amber))
                        }
                        HeroClass.SPEC_OPS -> {
                            val dmg = (baseAtk * 1.95f * skillMult * adrenalineMult).toInt()
                            inRangeIndices.forEach { k -> enemies[k] = enemies[k].copy(hp = enemies[k].hp - dmg, hitFlash = 1f) }
                            projectiles.add(ProjectileFx(nextId(), 0.55f, 0.62f, 0.42f, DeadBarColors.BloodRed, 0.4f, isAoe = true))
                            floating.add(FloatingText(nextId(), 0.58f, 0.26f, "HAVA DESTEĞİ -${NumFmt.short(dmg)}!", DeadBarColors.BloodRed))
                        }
                        HeroClass.HUNTER -> {
                            val bossOrStrong = inRangeIndices.maxByOrNull { enemies[it].hp }
                            if (bossOrStrong != null) {
                                val t = enemies[bossOrStrong]
                                val mult = if (t.isBoss) 3.6f else 2.9f
                                val dmg = (baseAtk * mult * skillMult * adrenalineMult).toInt()
                                enemies[bossOrStrong] = t.copy(hp = t.hp - dmg, hitFlash = 1f)
                                projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, t.x, 0.52f, DeadBarColors.Amber))
                                floating.add(FloatingText(nextId(), t.x.coerceIn(0.18f, 0.80f), 0.28f, "BOSS AVI ${NumFmt.short(dmg)}!", DeadBarColors.Amber))
                            }
                        }
                    }
                    h = h.copy(skill2Timer = h.heroClass.skill2Cooldown, attackFlash = 1f)
                }

                // Basic attack
                if (h.attackTimer <= 0f && inRangeIndices.isNotEmpty()) {
                    val targetIdx = inRangeIndices.minByOrNull { enemies[it].x }
                    if (targetIdx != null) {
                        val target = enemies[targetIdx]
                        val isCrit = Random.nextInt(100) < h.critChance(items, s.critBonusPct)
                        val rawDmg = (h.atk(items, s.combatBonusPct, radTimer > 0f) * adrenalineMult * (if (isCrit) 1.85f else 1f)).toInt()
                        val dmg = rawDmg.coerceAtLeast(1)
                        enemies[targetIdx] = target.copy(hp = target.hp - dmg, hitFlash = 0.7f)
                        if (isCrit) sfx.playCrit() else sfx.playShot()

                        val ls = h.lifestealPct(items)
                        if (ls > 0 && h.currentHp < maxHp) {
                            h = h.copy(currentHp = (h.currentHp + (dmg * ls / 100).coerceAtLeast(1)).coerceAtMost(maxHp))
                        }
                        projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, target.x, 0.55f + (i * 0.025f), if (isCrit) DeadBarColors.Amber else Color(0xFFE0E5DC)))
                        spawnHitParticles(particles, target.x, 0.65f, if (isCrit) DeadBarColors.Amber else DeadBarColors.BloodRed, 3)
                        floating.add(FloatingText(nextId(), (target.x + (Random.nextFloat() - 0.5f) * 0.04f).coerceIn(0.16f, 0.82f), 0.40f, if (isCrit) "${NumFmt.short(dmg)}!" else NumFmt.short(dmg), if (isCrit) DeadBarColors.Amber else DeadBarColors.TextPrimary))
                        h = h.copy(attackTimer = 1.0f, attackFlash = 0.8f)
                    }
                }
                squad[i] = h
            }

            // Update enemies
            val survivingEnemies = mutableListOf<EnemyEntity>()
            val diff = stageDifficulty(curZone, curStage, s.endlessMode, endlessWave)
            for (rawE in enemies) {
                var e = rawE.copy(hitFlash = (rawE.hitFlash - dt * 4f).coerceAtLeast(0f))
                if (e.burnTimer > 0f) {
                    val burnDmg = max(2, (e.maxHp * 0.06f * dt).toInt())
                    e = e.copy(hp = e.hp - burnDmg, burnTimer = (e.burnTimer - dt).coerceAtLeast(0f))
                }
                if (e.hp <= 0) {
                    totalKills += 1
                    killsInWave += 1
                    val baseScrap = (if (e.isBoss) 80 else 7) * diff * (1f + s.scrapBonusPct + gearScrapPct)
                    val gainedScrap = baseScrap.toLong().coerceAtLeast(5L)
                    scrap += gainedScrap
                    xpToAward += ((if (e.isBoss) 95 else 11) * diff).roundToInt()

                    val crateChance = if (e.isBoss) 100 else 22
                    if (Random.nextInt(100) < crateChance) {
                        val dropRarity = LootGenerator.rollRarity(curZone, curStage, e.isBoss, s.prestigeMedals)
                        groundCrates.add(GroundCrate(nextId(), e.x.coerceIn(0.36f, 0.84f), dropRarity))
                    }
                    spawnHitParticles(particles, e.x, 0.64f, DeadBarColors.BloodRed, 5)
                    floating.add(FloatingText(nextId(), e.x.coerceIn(0.18f, 0.80f), 0.50f, "+${NumFmt.short(gainedScrap)} Hurda", DeadBarColors.Khaki))
                    continue
                }

                val stopX = if (e.kind == EnemyKind.SPITTER) 0.56f else (frontLineX + 0.05f)
                if (e.x > stopX) {
                    e = e.copy(x = (e.x - e.moveSpeed * dt).coerceAtLeast(stopX))
                } else {
                    val nextAtk = e.attackTimer - dt
                    if (nextAtk <= 0f && squad.isNotEmpty()) {
                        val front = squad[0]
                        val armor = front.armor(items, morphTimer > 0f)
                        val shieldMult = if (front.shieldTimer > 0f) 0.55f else 1f
                        val taken = ((e.damage - armor * 0.55f) * shieldMult).toInt().coerceAtLeast(2)
                        squad[0] = front.copy(currentHp = (front.currentHp - taken).coerceAtLeast(0))
                        if (e.kind == EnemyKind.SPITTER) projectiles.add(ProjectileFx(nextId(), e.x, frontLineX, 0.54f, DeadBarColors.ToxicGreen))
                        floating.add(FloatingText(nextId(), 0.24f, 0.42f, "-${NumFmt.short(taken)}", DeadBarColors.BloodRed))
                        e = e.copy(attackTimer = when (e.kind) { EnemyKind.WOLF -> 0.72f; EnemyKind.RUNNER -> 0.85f; EnemyKind.SPITTER -> 1.55f; else -> 1.25f })
                    } else e = e.copy(attackTimer = nextAtk)
                }
                survivingEnemies.add(e)
            }

            // Award XP & regen
            for (i in squad.indices) {
                var h = squad[i]
                if (xpToAward > 0) h = addXpToHero(h, xpToAward, items, s.combatBonusPct)
                val maxHp = h.maxHp(items, s.combatBonusPct, morphTimer > 0f)
                if (h.currentHp > 0 && h.currentHp < maxHp) {
                    val regen = (maxHp * 0.015f * dt).toInt()
                    if (regen > 0) h = h.copy(currentHp = (h.currentHp + regen).coerceAtMost(maxHp))
                }
                squad[i] = h
            }

            // Wipe check & Tank frontline restore
            if (squad.all { it.currentHp <= 0 }) {
                squad = restoreFrontlineOrder(squad).map { it.copy(currentHp = it.maxHp(items, s.combatBonusPct, morphTimer > 0f)) }.toMutableList()
                survivingEnemies.clear()
                killsInWave = 0
                statusBanner = "Ekip geri çekildi ve toparlandı! Güçlenip tekrar dene."
                bannerTimer = 3.5f
            } else if (squad[0].currentHp <= 0 && squad.size > 1) {
                val aliveIdx = squad.indexOfFirst { it.currentHp > 0 }
                if (aliveIdx > 0) {
                    val tmp = squad[0]; squad[0] = squad[aliveIdx]; squad[aliveIdx] = tmp
                }
            }

            val waveCleared = if (isBossWave) killsInWave >= 1 && survivingEnemies.none { it.isBoss } else killsInWave >= killsNeeded
            if (waveCleared) {
                killsInWave = 0
                squad = restoreFrontlineOrder(squad).map { hero ->
                    val maxHp = hero.maxHp(items, s.combatBonusPct, morphTimer > 0f)
                    val nextHp = if (hero.currentHp <= 0) (maxHp * 0.6f).toInt() else (hero.currentHp + (maxHp * 0.25f).toInt()).coerceAtMost(maxHp)
                    hero.copy(currentHp = nextHp)
                }.toMutableList()

                if (s.endlessMode) {
                    endlessWave += 1
                    killsNeeded = 5 + (endlessWave / 2)
                } else if (waveInStage < 5) {
                    waveInStage += 1
                    killsNeeded = if (curStage == 4 && waveInStage == 5) 1 else 5 + curZone
                } else {
                    waveInStage = 1
                    killsNeeded = 5 + curZone
                    val nextStageIdx = curStage + 1
                    if (nextStageIdx <= 4) {
                        if (curZone > maxZone || (curZone == maxZone && nextStageIdx > maxStage)) { maxZone = curZone; maxStage = nextStageIdx }
                        if (s.autoAdvance) { curStage = nextStageIdx; statusBanner = "Aşama Geçildi! Bölge ${Zones.stageLabel(curZone, curStage)}"; bannerTimer = 3f }
                    } else if (curZone < 4) {
                        val nextZoneIdx = curZone + 1
                        if (nextZoneIdx > maxZone) { maxZone = nextZoneIdx; maxStage = 0 }
                        if (s.autoAdvance) { curZone = nextZoneIdx; curStage = 0; statusBanner = "YENİ BÖLGE AÇILDI: ${Zones.all[curZone].nameTr}!"; bannerTimer = 4f }
                    } else {
                        statusBanner = "TÜM 5 BÖLGE TEMİZLENDİ! Sonsuz Gece & Tahliye hazır!"
                        bannerTimer = 4.5f
                    }
                }
            }

            val isWalking = survivingEnemies.none { it.x <= frontLineX + 0.08f }
            val nextScroll = if (isWalking) (s.scrollOffset + dt * 42f) % 10000f else s.scrollOffset

            s.copy(
                scrap = scrap,
                totalKills = totalKills,
                pendingCrates = pendingCrates,
                inventory = inventory,
                currentZone = curZone,
                currentStage = curStage,
                maxUnlockedZone = maxZone,
                maxUnlockedStage = maxStage,
                endlessWave = endlessWave,
                waveInStage = waveInStage,
                killsInWave = killsInWave,
                killsNeededForWave = killsNeeded,
                squad = squad,
                enemies = survivingEnemies,
                groundCrates = groundCrates,
                activeAirdrop = activeAirdrop,
                energyDrinkTimer = energyTimer,
                morphineTimer = morphTimer,
                radPillTimer = radTimer,
                floatingTexts = floating.takeLast(14),
                projectiles = projectiles.takeLast(10),
                particles = particles.takeLast(28),
                adrenalineTimer = nextAdrenaline,
                scrollOffset = nextScroll,
                animTick = s.animTick + 1,
                statusBanner = statusBanner
            )
        }
    }

    private fun spawnHitParticles(list: MutableList<ImpactParticle>, x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            list.add(ImpactParticle(nextId(), x, y, (Random.nextFloat() - 0.5f) * 0.28f, -Random.nextFloat() * 0.35f - 0.1f, color, 0.32f + Random.nextFloat() * 0.2f))
        }
    }

    private fun spawnEnemy(zone: Int, stage: Int, endless: Boolean, endlessWave: Int, forceBoss: Boolean): EnemyEntity {
        val diff = stageDifficulty(zone, stage, endless, endlessWave)
        if (forceBoss) {
            val bossName = if (endless) "Kıyamet Bossu #$endlessWave" else Zones.all[zone].bossNameTr
            val hp = (620 * diff).roundToInt()
            return EnemyEntity(nextId(), EnemyKind.BOSS, bossName, 0.96f, hp, hp, (24 * diff).roundToInt(), 0.065f, isBoss = true)
        }
        val roll = Random.nextInt(100)
        val kind = when {
            zone >= 3 && roll < 22 -> EnemyKind.WOLF
            zone >= 2 && roll < 40 -> EnemyKind.SPITTER
            zone >= 1 && roll < 58 -> EnemyKind.HAZMAT
            roll < 78 -> EnemyKind.RUNNER
            else -> EnemyKind.WALKER
        }
        val (hpMult, dmgMult, speed) = when (kind) {
            EnemyKind.WALKER -> Triple(1.0f, 1.0f, 0.075f)
            EnemyKind.RUNNER -> Triple(0.75f, 1.1f, 0.135f)
            EnemyKind.HAZMAT -> Triple(1.65f, 1.25f, 0.06f)
            EnemyKind.SPITTER -> Triple(0.9f, 1.35f, 0.08f)
            EnemyKind.WOLF -> Triple(0.85f, 1.3f, 0.165f)
            EnemyKind.BOSS -> Triple(4.0f, 2.0f, 0.065f)
        }
        val hp = (48 * diff * hpMult).roundToInt().coerceAtLeast(28)
        return EnemyEntity(nextId(), kind, kind.titleTr, 0.94f + Random.nextFloat() * 0.05f, hp, hp, (9 * diff * dmgMult).roundToInt().coerceAtLeast(5), speed)
    }

    private fun stageDifficulty(zone: Int, stage: Int, endless: Boolean, endlessWave: Int): Float {
        return if (endless) (3.2 * Math.pow(1.18, (endlessWave - 1).coerceAtLeast(0).toDouble())).toFloat()
        else {
            val totalStage = zone * 5 + stage
            val base = 1.0f + totalStage * 0.38f + (totalStage * totalStage) * 0.055f
            if (zone >= 3) base * (1f + (zone - 2) * 0.55f) else base
        }
    }

    private fun addXpToHero(hero: HeroState, xpGain: Int, items: Map<String, GearItem>, combatBonusPct: Float): HeroState {
        var h = hero.copy(xp = hero.xp + xpGain)
        while (h.xp >= h.xpToNext) {
            val rem = h.xp - h.xpToNext
            h = h.copy(level = h.level + 1, xp = rem, statPoints = h.statPoints + 2)
            h = h.copy(currentHp = h.maxHp(items, combatBonusPct))
        }
        return h
    }

    private fun nextId(): Long = entityIdCounter++
}
