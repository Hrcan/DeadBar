package com.hrcan.deadbar.engine

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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

    private val _state = MutableStateFlow(GameState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _offlineReport = MutableStateFlow<OfflineReport?>(null)
    val offlineReport: StateFlow<OfflineReport?> = _offlineReport.asStateFlow()

    private val _lastOpenedItem = MutableStateFlow<GearItem?>(null)
    val lastOpenedItem: StateFlow<GearItem?> = _lastOpenedItem.asStateFlow()

    private var entityIdCounter = 1L
    private var spawnCooldown = 0.6f
    private var saveAccumulator = 0f
    private var bannerTimer = 0f
    private var lastPauseEpochMs: Long = 0L
    @Volatile
    private var isSimulationActive: Boolean = false

    init {
        val loaded = repo.load()
        if (loaded != null && loaded.state.isCreated) {
            _state.value = loaded.state
            applyOfflineProgress(loaded.lastSavedEpochMs)
        }
        startGameLoop()
    }

    fun setSimulationActive(active: Boolean) {
        isSimulationActive = active
        if (!active) repo.save(_state.value)
    }

    private fun startGameLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(50L) // 20 FPS simulation
                val current = _state.value
                if (isSimulationActive && current.isCreated && current.squad.isNotEmpty()) {
                    val speed = current.gameSpeed.coerceIn(1, current.maxAllowedSpeed)
                    tick(0.05f * speed)
                    saveAccumulator += 0.05f
                    if (saveAccumulator >= 10f) {
                        saveAccumulator = 0f
                        repo.save(_state.value)
                    }
                }
            }
        }
    }

    fun onAppPaused() {
        lastPauseEpochMs = System.currentTimeMillis()
        repo.save(_state.value)
    }

    fun onAppResumed() {
        val now = System.currentTimeMillis()
        if (lastPauseEpochMs > 0L && _state.value.isCreated) {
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
            (h.atk(items, s.combatBonusPct) * h.heroClass.attacksPerSec).toDouble()
        }.coerceAtLeast(15.0)

        val difficulty = stageDifficulty(s.currentZone, s.currentStage, s.endlessMode, s.endlessWave)
        val avgZombieHp = (45.0 * difficulty).coerceAtLeast(35.0)
        val offlineMult = 0.72 * (1.0 + s.offlineBonusPct)
        val kills = ((totalDps * elapsedSec * offlineMult) / avgZombieHp).toInt().coerceAtLeast(1)
        val scrapPerKill = (6.0 * difficulty * (1.0 + s.scrapBonusPct)).coerceAtLeast(5.0)
        val xpPerKill = (9.0 * difficulty).coerceAtLeast(8.0)

        val scrapEarned = (kills * scrapPerKill).roundToInt()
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
        _offlineReport.value = OfflineReport(
            elapsedSeconds = elapsedSec,
            zombiesKilled = kills,
            scrapEarned = scrapEarned,
            xpEarned = xpEarned,
            cratesEarned = cratesEarned
        )
        repo.save(_state.value)
    }

    fun dismissOfflineReport() {
        _offlineReport.value = null
    }

    fun dismissOpenedItem() {
        _lastOpenedItem.value = null
    }

    fun createSurvivor(
        squadName: String,
        heroName: String,
        heroClass: HeroClass,
        emblem: SquadEmblem
    ) {
        val cleanSquad = squadName.trim().ifEmpty { "Chernarus Ekibi" }
        val cleanHero = heroName.trim().ifEmpty { heroClass.titleTr }
        val starterWeapon = LootGenerator.generateItem(
            zone = 0,
            stage = 0,
            forcedRarity = ItemRarity.UNCOMMON,
            forcedSlot = ItemSlot.WEAPON
        )
        val hero = HeroState(
            id = UUID.randomUUID().toString(),
            name = cleanHero,
            heroClass = heroClass,
            weaponId = starterWeapon.id,
            currentHp = heroClass.baseHp
        )
        val initial = GameState(
            isCreated = true,
            squadName = cleanSquad,
            emblem = emblem,
            scrap = 60,
            squad = listOf(hero),
            inventory = listOf(starterWeapon),
            statusBanner = "$cleanSquad sahaya indi! Zombilere karşı hayatta kal."
        )
        bannerTimer = 4f
        _state.value = initial
        repo.save(initial)
    }

    fun resetGame() {
        repo.clear()
        _offlineReport.value = null
        _lastOpenedItem.value = null
        _state.value = GameState()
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
                squad = s.squad + newHero,
                statusBanner = "$cleanName (${heroClass.titleTr}) ekibe katıldı!"
            )
        }
        repo.save(_state.value)
    }

    fun renameHero(heroId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        _state.update { s ->
            s.copy(squad = s.squad.map { if (it.id == heroId) it.copy(name = clean) else it })
        }
        repo.save(_state.value)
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
                    val maxHp = next.maxHp(items, s.combatBonusPct)
                    next.copy(currentHp = (next.currentHp + if (stat == "HP") 28 * toSpend else 0).coerceAtMost(maxHp))
                }
            }
            s.copy(squad = updated)
        }
        repo.save(_state.value)
    }

    fun upgradeSkill(heroId: String, slot: Int) {
        _state.update { s ->
            val hero = s.squad.find { it.id == heroId } ?: return@update s
            val curLvl = if (slot == 1) hero.skill1Level else hero.skill2Level
            val cost = curLvl * 65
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
        repo.save(_state.value)
    }

    fun equipItem(heroId: String, itemId: String) {
        _state.update { s ->
            val item = s.inventory.find { it.id == itemId } ?: return@update s
            val items = s.itemMap()
            // Unequip from any other hero first
            val cleanedSquad = s.squad.map { h ->
                h.copy(
                    weaponId = if (h.weaponId == itemId) null else h.weaponId,
                    armorId = if (h.armorId == itemId) null else h.armorId,
                    accessoryId = if (h.accessoryId == itemId) null else h.accessoryId
                )
            }
            val updated = cleanedSquad.map { h ->
                if (h.id != heroId) h
                else {
                    val equipped = when (item.slot) {
                        ItemSlot.WEAPON -> h.copy(weaponId = itemId)
                        ItemSlot.ARMOR -> h.copy(armorId = itemId)
                        ItemSlot.ACCESSORY -> h.copy(accessoryId = itemId)
                    }
                    equipped.copy(currentHp = equipped.currentHp.coerceAtMost(equipped.maxHp(items, s.combatBonusPct)))
                }
            }
            s.copy(squad = updated)
        }
        repo.save(_state.value)
    }

    fun autoEquipBest() {
        _state.update { s ->
            if (s.squad.isEmpty() || s.inventory.isEmpty()) return@update s
            val items = s.itemMap()
            val weapons = s.inventory.filter { it.slot == ItemSlot.WEAPON }.sortedByDescending { it.powerScore }
            val armors = s.inventory.filter { it.slot == ItemSlot.ARMOR }.sortedByDescending { it.powerScore }
            val accessories = s.inventory.filter { it.slot == ItemSlot.ACCESSORY }.sortedByDescending { it.powerScore }

            val updatedSquad = s.squad.mapIndexed { idx, hero ->
                val w = weapons.getOrNull(idx)?.id
                val a = armors.getOrNull(idx)?.id
                val acc = accessories.getOrNull(idx)?.id
                val next = hero.copy(weaponId = w, armorId = a, accessoryId = acc)
                next.copy(currentHp = next.currentHp.coerceAtMost(next.maxHp(items, s.combatBonusPct)))
            }
            bannerTimer = 2.5f
            s.copy(
                squad = updatedSquad,
                statusBanner = "En güçlü ekipmanlar ekibe kuşanıldı!"
            )
        }
        repo.save(_state.value)
    }

    fun toggleLockItem(itemId: String) {
        _state.update { s ->
            s.copy(inventory = s.inventory.map { if (it.id == itemId) it.copy(locked = !it.locked) else it })
        }
    }

    fun scrapItem(itemId: String) {
        _state.update { s ->
            val item = s.inventory.find { it.id == itemId } ?: return@update s
            if (item.locked || itemId in s.equippedItemIds()) return@update s
            s.copy(
                scrap = s.scrap + item.scrapRefund,
                inventory = s.inventory.filterNot { it.id == itemId }
            )
        }
        repo.save(_state.value)
    }

    fun scrapAllByRarity(maxRarity: ItemRarity) {
        _state.update { s ->
            val equipped = s.equippedItemIds()
            var gained = 0
            val kept = s.inventory.filter { item ->
                if (!item.locked && item.id !in equipped && item.rarity.ordinal <= maxRarity.ordinal) {
                    gained += item.scrapRefund
                    false
                } else true
            }
            if (gained == 0) return@update s
            bannerTimer = 2.5f
            s.copy(
                scrap = s.scrap + gained,
                inventory = kept,
                statusBanner = "Eşyalar parçalandı: +$gained Hurda"
            )
        }
        repo.save(_state.value)
    }

    fun setAutoScrapRarity(rarity: ItemRarity?) {
        _state.update { it.copy(autoScrapRarity = rarity) }
        repo.save(_state.value)
    }

    /**
     * Safely merges new items into inventory without EVER dropping equipped or locked items.
     * Sorts equipped items first, then by rarity & power descending, and auto-scraps any overflow beyond 45.
     */
    private fun addItemsSafely(
        current: List<GearItem>,
        added: List<GearItem>,
        equippedIds: Set<String>,
        maxSize: Int = 45
    ): Pair<List<GearItem>, Int> {
        val combined = current + added
        val protected = combined.filter { it.id in equippedIds || it.locked }
            .sortedWith(compareByDescending<GearItem> { it.rarity.ordinal }.thenByDescending { it.powerScore })
        val free = combined.filterNot { it.id in equippedIds || it.locked }
            .sortedWith(compareByDescending<GearItem> { it.rarity.ordinal }.thenByDescending { it.powerScore })
        val freeSlots = (maxSize - protected.size).coerceAtLeast(0)
        val keptFree = free.take(freeSlots)
        val overflowScrap = free.drop(freeSlots).sumOf { it.scrapRefund }
        return Pair(protected + keptFree, overflowScrap)
    }

    fun openPendingCrate() {
        _state.update { s ->
            if (s.pendingCrates <= 0) return@update s
            val item = LootGenerator.generateItem(s.currentZone, s.currentStage)
            val auto = s.autoScrapRarity
            if (auto != null && item.rarity.ordinal <= auto.ordinal) {
                bannerTimer = 2f
                s.copy(
                    pendingCrates = s.pendingCrates - 1,
                    scrap = s.scrap + item.scrapRefund,
                    statusBanner = "Oto-Parçala: ${item.name} -> +${item.scrapRefund} Hurda"
                )
            } else {
                val (nextInv, overflowScrap) = addItemsSafely(s.inventory, listOf(item), s.equippedItemIds())
                _lastOpenedItem.value = item
                s.copy(
                    pendingCrates = s.pendingCrates - 1,
                    scrap = s.scrap + overflowScrap,
                    inventory = nextInv
                )
            }
        }
        repo.save(_state.value)
    }

    fun openAllCrates() {
        _state.update { s ->
            if (s.pendingCrates <= 0) return@update s
            val count = s.pendingCrates
            val newItems = mutableListOf<GearItem>()
            var autoScrapGained = 0
            repeat(count) {
                val item = LootGenerator.generateItem(s.currentZone, s.currentStage)
                val auto = s.autoScrapRarity
                if (auto != null && item.rarity.ordinal <= auto.ordinal) {
                    autoScrapGained += item.scrapRefund
                } else {
                    newItems.add(item)
                }
            }
            val (nextInv, overflowScrap) = addItemsSafely(s.inventory, newItems, s.equippedItemIds())
            val totalScrapGained = autoScrapGained + overflowScrap
            val best = newItems.maxByOrNull { it.rarity.ordinal * 1000 + it.powerScore }
            if (best != null) _lastOpenedItem.value = best
            bannerTimer = 2.5f
            s.copy(
                pendingCrates = 0,
                scrap = s.scrap + totalScrapGained,
                inventory = nextInv,
                statusBanner = "$count sandık açıldı! ${newItems.size} eşya, +$totalScrapGained Hurda"
            )
        }
        repo.save(_state.value)
    }

    fun collectGroundCrate(crateId: Long) {
        _state.update { s ->
            val crate = s.groundCrates.find { it.id == crateId } ?: return@update s
            s.copy(
                groundCrates = s.groundCrates.filterNot { it.id == crateId },
                pendingCrates = s.pendingCrates + 1
            )
        }
    }

    fun synthesizeRarity(rarity: ItemRarity) {
        val nextRarity = rarity.next() ?: return
        _state.update { s ->
            val equipped = s.equippedItemIds()
            val candidates = s.inventory.filter {
                it.rarity == rarity && !it.locked && it.id !in equipped
            }
            if (candidates.size < 3) return@update s
            val consumedIds = candidates.take(3).map { it.id }.toSet()
            val crafted = LootGenerator.generateItem(
                zone = s.currentZone,
                stage = s.currentStage,
                forcedRarity = nextRarity
            )
            val remaining = s.inventory.filterNot { it.id in consumedIds }
            val (nextInv, overflowScrap) = addItemsSafely(remaining, listOf(crafted), equipped)
            _lastOpenedItem.value = crafted
            bannerTimer = 3f
            s.copy(
                scrap = s.scrap + overflowScrap,
                inventory = nextInv,
                statusBanner = "Sentez Başarılı! ${crafted.name} (${nextRarity.titleTr})"
            )
        }
        repo.save(_state.value)
    }

    fun synthesizeAll(rarity: ItemRarity) {
        val nextRarity = rarity.next() ?: return
        _state.update { s ->
            val equipped = s.equippedItemIds()
            val candidates = s.inventory.filter {
                it.rarity == rarity && !it.locked && it.id !in equipped
            }
            val pairs = candidates.size / 3
            if (pairs <= 0) return@update s
            val consumedIds = candidates.take(pairs * 3).map { it.id }.toSet()
            val craftedList = List(pairs) {
                LootGenerator.generateItem(
                    zone = s.currentZone,
                    stage = s.currentStage,
                    forcedRarity = nextRarity
                )
            }
            val remaining = s.inventory.filterNot { it.id in consumedIds }
            val (nextInv, overflowScrap) = addItemsSafely(remaining, craftedList, equipped)
            bannerTimer = 3f
            s.copy(
                scrap = s.scrap + overflowScrap,
                inventory = nextInv,
                statusBanner = "Toplu Sentez: ${pairs}x ${nextRarity.titleTr} üretildi!"
            )
        }
        repo.save(_state.value)
    }

    fun upgradeItem(itemId: String) {
        _state.update { s ->
            val item = s.inventory.find { it.id == itemId } ?: return@update s
            if (item.upgradeLevel >= 10 || s.scrap < item.upgradeCost) return@update s
            s.copy(
                scrap = s.scrap - item.upgradeCost,
                inventory = s.inventory.map {
                    if (it.id == itemId) it.copy(upgradeLevel = it.upgradeLevel + 1) else it
                }
            )
        }
        repo.save(_state.value)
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
        repo.save(_state.value)
    }

    fun rerollItem(itemId: String) {
        _state.update { s ->
            val item = s.inventory.find { it.id == itemId } ?: return@update s
            val cost = (45 * item.rarity.statMult).toInt()
            if (s.scrap < cost) return@update s
            val rerolled = LootGenerator.rerollStats(item, s.currentZone, s.currentStage)
            s.copy(
                scrap = s.scrap - cost,
                inventory = s.inventory.map { if (it.id == itemId) rerolled else it }
            )
        }
        repo.save(_state.value)
    }

    fun buyPerk(perk: PerkType) {
        _state.update { s ->
            val curLvl = s.perks[perk] ?: 0
            if (curLvl >= perk.maxLevel) return@update s
            if (perk == PerkType.SQUAD_SLOT_3 && (s.perks[PerkType.SQUAD_SLOT_2] ?: 0) == 0) return@update s
            val cost = perk.costForNext(curLvl)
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
        repo.save(_state.value)
    }

    fun selectStage(zone: Int, stage: Int, endless: Boolean = false) {
        _state.update { s ->
            val items = s.itemMap()
            s.copy(
                currentZone = zone.coerceIn(0, 2),
                currentStage = stage.coerceIn(0, 4),
                endlessMode = endless,
                endlessWave = if (endless) 1 else s.endlessWave,
                waveInStage = 1,
                killsInWave = 0,
                killsNeededForWave = 5,
                enemies = emptyList(),
                projectiles = emptyList(),
                squad = s.squad.map { it.copy(currentHp = it.maxHp(items, s.combatBonusPct)) }
            )
        }
        spawnCooldown = 0.3f
        repo.save(_state.value)
    }

    fun cycleGameSpeed() {
        _state.update { s ->
            val next = if (s.gameSpeed >= s.maxAllowedSpeed) 1 else s.gameSpeed + 1
            s.copy(gameSpeed = next)
        }
    }

    fun toggleCompactStrip() {
        _state.update { it.copy(compactStrip = !it.compactStrip) }
    }

    fun toggleAutoAdvance() {
        _state.update { it.copy(autoAdvance = !it.autoAdvance) }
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

            val adrenalineTimer = (s.adrenalineTimer - dt).coerceAtLeast(0f)
            val adrenalineMult = if (adrenalineTimer > 0f) 1.45f else 1.0f

            val enemies = s.enemies.toMutableList()
            val floating = s.floatingTexts.mapNotNull { ft ->
                val nextLife = ft.life - dt * 1.15f
                if (nextLife <= 0f) null else ft.copy(y = ft.y - dt * 0.22f, life = nextLife)
            }.toMutableList()
            val projectiles = s.projectiles.mapNotNull { p ->
                val nextLife = p.life - dt
                if (nextLife <= 0f) null else p.copy(life = nextLife)
            }.toMutableList()
            val groundCrates = s.groundCrates.map { it.copy(age = it.age + dt) }.toMutableList()

            // Auto-collect & truly auto-open ground crates if perk unlocked (or collect after 8s)
            val crateIter = groundCrates.iterator()
            while (crateIter.hasNext()) {
                val c = crateIter.next()
                if (s.autoOpenCrates || c.age > 8f) {
                    crateIter.remove()
                    if (s.autoOpenCrates) {
                        val dropped = LootGenerator.generateItem(curZone, curStage, forcedRarity = c.rarity)
                        val auto = s.autoScrapRarity
                        if (auto != null && dropped.rarity.ordinal <= auto.ordinal) {
                            scrap += dropped.scrapRefund
                        } else {
                            val (nextInv, overflowScrap) = addItemsSafely(inventory, listOf(dropped), s.equippedItemIds())
                            inventory = nextInv
                            scrap += overflowScrap
                        }
                    } else {
                        pendingCrates += 1
                    }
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
                    spawnCooldown = 2.4f
                } else if (!isBossWave || enemies.size < 3) {
                    enemies.add(spawnEnemy(curZone, curStage, s.endlessMode, endlessWave, forceBoss = false))
                    spawnCooldown = Random.nextFloat() * 0.55f + 0.65f
                }
            }

            // Update squad timers, attacks & skills (with realistic engagement ranges so combat happens visibly on-screen!)
            val squad = s.squad.toMutableList()
            var nextAdrenaline = adrenalineTimer
            var xpToAward = 0
            val frontLineX = 0.28f

            for (i in squad.indices) {
                var h = squad[i]
                val maxHp = h.maxHp(items, s.combatBonusPct)
                h = h.copy(
                    attackFlash = (h.attackFlash - dt * 4f).coerceAtLeast(0f),
                    shieldTimer = (h.shieldTimer - dt).coerceAtLeast(0f),
                    attackTimer = h.attackTimer - dt * h.heroClass.attacksPerSec * adrenalineMult,
                    skill1Timer = h.skill1Timer - dt,
                    skill2Timer = if (s.secondSkillUnlocked) h.skill2Timer - dt else h.skill2Timer
                )

                val heroX = 0.08f + (squad.size - 1 - i) * 0.09f
                val attackRangeX = when (h.heroClass) {
                    HeroClass.SNIPER -> 0.85f
                    HeroClass.MEDIC -> 0.78f
                    HeroClass.ENGINEER -> 0.76f
                    HeroClass.SOLDIER -> 0.70f
                }
                val inRangeIndices = enemies.indices.filter { enemies[it].x <= attackRangeX }

                // Skill 1 trigger
                if (h.skill1Timer <= 0f && inRangeIndices.isNotEmpty()) {
                    val skillMult = 1f + (h.skill1Level - 1) * 0.14f
                    when (h.heroClass) {
                        HeroClass.SOLDIER -> {
                            val heal = (maxHp * 0.25f * skillMult).toInt()
                            h = h.copy(
                                currentHp = (h.currentHp + heal).coerceAtMost(maxHp),
                                shieldTimer = 4.0f
                            )
                            floating.add(FloatingText(nextId(), heroX.coerceIn(0.14f, 0.82f), 0.35f, "+$heal KALKAN", DeadBarColors.TacticalCyan))
                        }
                        HeroClass.SNIPER -> {
                            val targetIdx = inRangeIndices.minByOrNull { enemies[it].x }
                            if (targetIdx != null) {
                                val dmg = (h.atk(items, s.combatBonusPct) * 2.6f * skillMult * adrenalineMult).toInt()
                                val target = enemies[targetIdx]
                                enemies[targetIdx] = target.copy(hp = target.hp - dmg, hitFlash = 1f)
                                projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, target.x, 0.52f, DeadBarColors.Amber))
                                floating.add(FloatingText(nextId(), target.x.coerceIn(0.18f, 0.80f), 0.30f, "HEADSHOT $dmg!", DeadBarColors.Amber))
                            }
                        }
                        HeroClass.MEDIC -> {
                            for (j in squad.indices) {
                                val ally = squad[j]
                                val allyMax = ally.maxHp(items, s.combatBonusPct)
                                val heal = (allyMax * 0.28f * skillMult).toInt()
                                squad[j] = ally.copy(currentHp = (ally.currentHp + heal).coerceAtMost(allyMax))
                                if (j == i) h = squad[j]
                            }
                            floating.add(FloatingText(nextId(), heroX.coerceIn(0.16f, 0.82f), 0.32f, "+EKİP TEDAVİ", DeadBarColors.ToxicGreen))
                        }
                        HeroClass.ENGINEER -> {
                            val dmg = (h.atk(items, s.combatBonusPct) * 1.3f * skillMult * adrenalineMult).toInt()
                            inRangeIndices.forEach { k ->
                                enemies[k] = enemies[k].copy(hp = enemies[k].hp - dmg, hitFlash = 1f, burnTimer = 3.5f)
                            }
                            val avgX = inRangeIndices.map { enemies[it].x }.average().toFloat().coerceIn(0.42f, 0.76f)
                            projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, avgX, 0.45f, DeadBarColors.RustOrange, 0.35f, isAoe = true))
                            floating.add(FloatingText(nextId(), avgX.coerceIn(0.22f, 0.78f), 0.28f, "MOLOTOF -$dmg!", DeadBarColors.RustOrange))
                        }
                    }
                    h = h.copy(skill1Timer = h.heroClass.skill1Cooldown, attackFlash = 1f)
                }

                // Skill 2 trigger (when unlocked)
                if (s.secondSkillUnlocked && h.skill2Timer <= 0f && inRangeIndices.isNotEmpty()) {
                    val skillMult = 1f + (h.skill2Level - 1) * 0.14f
                    when (h.heroClass) {
                        HeroClass.SOLDIER -> {
                            val dmg = (h.atk(items, s.combatBonusPct) * 1.8f * skillMult * adrenalineMult).toInt()
                            inRangeIndices.sortedBy { enemies[it].x }.take(3).forEach { idx ->
                                val e = enemies[idx]
                                enemies[idx] = e.copy(hp = e.hp - dmg, x = (e.x + 0.10f).coerceAtMost(0.88f), hitFlash = 1f)
                            }
                            projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, 0.52f, 0.56f, DeadBarColors.Amber, 0.3f, isAoe = true))
                            floating.add(FloatingText(nextId(), 0.48f, 0.30f, "POMPALI -$dmg!", DeadBarColors.Amber))
                        }
                        HeroClass.SNIPER -> {
                            val dmg = (h.atk(items, s.combatBonusPct) * 1.55f * skillMult * adrenalineMult).toInt()
                            inRangeIndices.forEach { k ->
                                enemies[k] = enemies[k].copy(hp = enemies[k].hp - dmg, hitFlash = 1f)
                            }
                            projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, 0.88f, 0.52f, DeadBarColors.TacticalCyan, 0.3f))
                            floating.add(FloatingText(nextId(), 0.58f, 0.30f, "DELİCİ -$dmg", DeadBarColors.TacticalCyan))
                        }
                        HeroClass.MEDIC -> {
                            nextAdrenaline = 5.0f
                            floating.add(FloatingText(nextId(), heroX.coerceIn(0.18f, 0.80f), 0.28f, "ADRENALİN +45%!", DeadBarColors.ToxicGreen))
                        }
                        HeroClass.ENGINEER -> {
                            val dmg = (h.atk(items, s.combatBonusPct) * 1.7f * skillMult * adrenalineMult).toInt()
                            val targetIdx = inRangeIndices.minByOrNull { enemies[it].x }
                            if (targetIdx != null) {
                                val t = enemies[targetIdx]
                                enemies[targetIdx] = t.copy(hp = t.hp - dmg, hitFlash = 1f)
                                scrap += (6 * skillMult).toInt()
                                projectiles.add(ProjectileFx(nextId(), heroX + 0.05f, t.x, 0.54f, DeadBarColors.RustOrange))
                                floating.add(FloatingText(nextId(), t.x.coerceIn(0.18f, 0.80f), 0.32f, "TARET -$dmg", DeadBarColors.RustOrange))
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
                        val rawDmg = (h.atk(items, s.combatBonusPct) * adrenalineMult * (if (isCrit) 1.85f else 1f)).toInt()
                        val dmg = rawDmg.coerceAtLeast(1)
                        enemies[targetIdx] = target.copy(hp = target.hp - dmg, hitFlash = 0.7f)
                        projectiles.add(
                            ProjectileFx(
                                id = nextId(),
                                startX = heroX + 0.05f,
                                endX = target.x,
                                y = 0.55f + (i * 0.03f),
                                color = if (isCrit) DeadBarColors.Amber else Color(0xFFE0E5DC)
                            )
                        )
                        floating.add(
                            FloatingText(
                                id = nextId(),
                                x = (target.x + (Random.nextFloat() - 0.5f) * 0.04f).coerceIn(0.16f, 0.82f),
                                y = 0.40f,
                                text = if (isCrit) "$dmg!" else "$dmg",
                                color = if (isCrit) DeadBarColors.Amber else DeadBarColors.TextPrimary
                            )
                        )
                        h = h.copy(attackTimer = 1.0f, attackFlash = 0.8f)
                    }
                }
                squad[i] = h
            }

            // Update enemies (movement, burn DoT, attacks, death)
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
                    val baseScrap = (if (e.isBoss) 75 else 7) * diff * (1f + s.scrapBonusPct)
                    val gainedScrap = baseScrap.roundToInt().coerceAtLeast(5)
                    scrap += gainedScrap
                    xpToAward += ((if (e.isBoss) 90 else 11) * diff).roundToInt()

                    // Drop crate chance
                    val crateChance = if (e.isBoss) 100 else 22
                    if (Random.nextInt(100) < crateChance) {
                        val dropRarity = LootGenerator.rollRarity(curZone, curStage, e.isBoss)
                        groundCrates.add(GroundCrate(nextId(), e.x.coerceIn(0.34f, 0.84f), dropRarity))
                    }
                    floating.add(FloatingText(nextId(), e.x.coerceIn(0.18f, 0.80f), 0.50f, "+$gainedScrap Hurda", DeadBarColors.Khaki))
                    continue
                }

                // Move left toward frontline
                if (e.x > frontLineX + 0.05f) {
                    e = e.copy(x = (e.x - e.moveSpeed * dt).coerceAtLeast(frontLineX + 0.05f))
                } else {
                    // Attack frontline hero (index 0)
                    val nextAtk = e.attackTimer - dt
                    if (nextAtk <= 0f && squad.isNotEmpty()) {
                        val front = squad[0]
                        val armor = front.armor(items)
                        val shieldMult = if (front.shieldTimer > 0f) 0.55f else 1f
                        val taken = ((e.damage - armor * 0.55f) * shieldMult).toInt().coerceAtLeast(2)
                        val newHp = (front.currentHp - taken).coerceAtLeast(0)
                        squad[0] = front.copy(currentHp = newHp)
                        floating.add(FloatingText(nextId(), 0.24f, 0.42f, "-$taken", DeadBarColors.BloodRed))
                        e = e.copy(attackTimer = if (e.kind == EnemyKind.RUNNER) 0.85f else 1.25f)
                    } else {
                        e = e.copy(attackTimer = nextAtk)
                    }
                }
                survivingEnemies.add(e)
            }

            // Award XP to squad & passive out-of-combat regen
            for (i in squad.indices) {
                var h = squad[i]
                if (xpToAward > 0) {
                    h = addXpToHero(h, xpToAward, items, s.combatBonusPct)
                }
                // Gentle passive regen so early game feels smooth
                val maxHp = h.maxHp(items, s.combatBonusPct)
                if (h.currentHp > 0 && h.currentHp < maxHp) {
                    val regen = (maxHp * 0.015f * dt).toInt()
                    if (regen > 0) h = h.copy(currentHp = (h.currentHp + regen).coerceAtMost(maxHp))
                }
                squad[i] = h
            }

            // Check squad wipe -> retreat & heal cleanly (no punishing permadeath)
            val allDead = squad.all { it.currentHp <= 0 }
            if (allDead) {
                for (i in squad.indices) {
                    val maxHp = squad[i].maxHp(items, s.combatBonusPct)
                    squad[i] = squad[i].copy(currentHp = maxHp)
                }
                survivingEnemies.clear()
                killsInWave = 0
                statusBanner = "Ekip geri çekildi ve toparlandı! Güçlenip tekrar dene."
                bannerTimer = 3.5f
            } else if (squad[0].currentHp <= 0 && squad.size > 1) {
                // Swap alive hero to front if tank fell briefly, revive fallen at 40% after wave
                val aliveIdx = squad.indexOfFirst { it.currentHp > 0 }
                if (aliveIdx > 0) {
                    val tmp = squad[0]
                    squad[0] = squad[aliveIdx]
                    squad[aliveIdx] = tmp
                }
            }

            // Check wave/stage completion
            val waveCleared = if (isBossWave) {
                killsInWave >= 1 && survivingEnemies.none { it.isBoss }
            } else {
                killsInWave >= killsNeeded
            }

            if (waveCleared) {
                killsInWave = 0
                // Revive/top up squad slightly between waves
                for (i in squad.indices) {
                    val maxHp = squad[i].maxHp(items, s.combatBonusPct)
                    val nextHp = if (squad[i].currentHp <= 0) (maxHp * 0.5f).toInt()
                    else (squad[i].currentHp + (maxHp * 0.2f).toInt()).coerceAtMost(maxHp)
                    squad[i] = squad[i].copy(currentHp = nextHp)
                }

                if (s.endlessMode) {
                    endlessWave += 1
                    killsNeeded = 5 + (endlessWave / 2)
                } else if (waveInStage < 5) {
                    waveInStage += 1
                    killsNeeded = if (curStage == 4 && waveInStage == 5) 1 else 5 + curZone
                } else {
                    // Stage Cleared!
                    waveInStage = 1
                    killsNeeded = 5 + curZone
                    val nextStageIdx = curStage + 1
                    if (nextStageIdx <= 4) {
                        if (curZone > maxZone || (curZone == maxZone && nextStageIdx > maxStage)) {
                            maxZone = curZone
                            maxStage = nextStageIdx
                        }
                        if (s.autoAdvance) {
                            curStage = nextStageIdx
                            statusBanner = "Aşama Geçildi! Bölge ${Zones.stageLabel(curZone, curStage)}"
                            bannerTimer = 3f
                        }
                    } else if (curZone < 2) {
                        val nextZoneIdx = curZone + 1
                        if (nextZoneIdx > maxZone) {
                            maxZone = nextZoneIdx
                            maxStage = 0
                        }
                        if (s.autoAdvance) {
                            curZone = nextZoneIdx
                            curStage = 0
                            statusBanner = "YENİ BÖLGE AÇILDI: ${Zones.all[curZone].nameTr}!"
                            bannerTimer = 4f
                        }
                    } else {
                        statusBanner = "BÖLGE 3 TEMİZLENDİ! Sonsuz Gece modu hazır!"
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
                floatingTexts = floating.takeLast(14),
                projectiles = projectiles.takeLast(10),
                adrenalineTimer = nextAdrenaline,
                scrollOffset = nextScroll,
                animTick = s.animTick + 1,
                statusBanner = statusBanner
            )
        }
    }

    private fun spawnEnemy(
        zone: Int,
        stage: Int,
        endless: Boolean,
        endlessWave: Int,
        forceBoss: Boolean
    ): EnemyEntity {
        val diff = stageDifficulty(zone, stage, endless, endlessWave)
        if (forceBoss) {
            val bossName = if (endless) "Kıyamet Bossu #$endlessWave" else Zones.all[zone].bossNameTr
            val hp = (620 * diff).roundToInt()
            return EnemyEntity(
                id = nextId(),
                kind = EnemyKind.BOSS,
                name = bossName,
                x = 0.96f,
                maxHp = hp,
                hp = hp,
                damage = (24 * diff).roundToInt(),
                moveSpeed = 0.065f,
                isBoss = true
            )
        }
        val roll = Random.nextInt(100)
        val kind = when {
            zone >= 1 && roll < 22 -> EnemyKind.HAZMAT
            roll < 52 -> EnemyKind.RUNNER
            else -> EnemyKind.WALKER
        }
        val (hpMult, dmgMult, speed) = when (kind) {
            EnemyKind.WALKER -> Triple(1.0f, 1.0f, 0.075f)
            EnemyKind.RUNNER -> Triple(0.75f, 1.1f, 0.135f)
            EnemyKind.HAZMAT -> Triple(1.65f, 1.25f, 0.06f)
            EnemyKind.BOSS -> Triple(4.0f, 2.0f, 0.055f)
        }
        val hp = (48 * diff * hpMult).roundToInt().coerceAtLeast(28)
        return EnemyEntity(
            id = nextId(),
            kind = kind,
            name = kind.titleTr,
            x = 0.94f + Random.nextFloat() * 0.05f,
            maxHp = hp,
            hp = hp,
            damage = (9 * diff * dmgMult).roundToInt().coerceAtLeast(5),
            moveSpeed = speed
        )
    }

    private fun stageDifficulty(zone: Int, stage: Int, endless: Boolean, endlessWave: Int): Float {
        return if (endless) {
            (2.8 * Math.pow(1.16, (endlessWave - 1).coerceAtLeast(0).toDouble())).toFloat()
        } else {
            val totalStage = zone * 5 + stage
            1.0f + totalStage * 0.34f + (totalStage * totalStage) * 0.03f
        }
    }

    private fun addXpToHero(
        hero: HeroState,
        xpGain: Int,
        items: Map<String, GearItem>,
        combatBonusPct: Float
    ): HeroState {
        var h = hero.copy(xp = hero.xp + xpGain)
        while (h.xp >= h.xpToNext) {
            val rem = h.xp - h.xpToNext
            h = h.copy(
                level = h.level + 1,
                xp = rem,
                statPoints = h.statPoints + 2
            )
            h = h.copy(currentHp = h.maxHp(items, combatBonusPct))
        }
        return h
    }

    private fun nextId(): Long = entityIdCounter++
}
