package com.hrcan.deadbar.data

import android.content.Context
import com.hrcan.deadbar.model.*
import org.json.JSONArray
import org.json.JSONObject

class SaveRepository(context: Context) {
    private val prefs = context.getSharedPreferences("deadbar_save_v1", Context.MODE_PRIVATE)

    data class LoadedSave(
        val state: GameState,
        val lastSavedEpochMs: Long
    )

    init {
        migrateLegacySingleSaveIfNeeded()
    }

    private fun migrateLegacySingleSaveIfNeeded() {
        val legacy = prefs.getString("state_json", null)
        val slot0 = prefs.getString(slotKey(0), null)
        if (legacy != null && slot0 == null) {
            val legacyTime = prefs.getLong("last_saved_ms", System.currentTimeMillis())
            prefs.edit()
                .putString(slotKey(0), legacy)
                .putLong(slotTimeKey(0), legacyTime)
                .remove("state_json")
                .remove("last_saved_ms")
                .apply()
        }
    }

    private fun slotKey(slot: Int) = "slot_${slot}_json"
    private fun slotTimeKey(slot: Int) = "slot_${slot}_saved_ms"

    fun listSlotSummaries(): List<SaveSlotSummary> {
        return (0..2).map { slot ->
            val loaded = load(slot)
            if (loaded == null || !loaded.state.isCreated || loaded.state.squad.isEmpty()) {
                SaveSlotSummary(slotIndex = slot, exists = false)
            } else {
                val s = loaded.state
                val zoneLabel = if (s.endlessMode) "Sonsuz #${s.endlessWave}"
                else "Bölge ${Zones.stageLabel(s.currentZone, s.currentStage)}"
                SaveSlotSummary(
                    slotIndex = slot,
                    exists = true,
                    squadName = s.squadName,
                    emblem = s.emblem,
                    zoneLabel = zoneLabel,
                    maxLevel = s.squad.maxOfOrNull { it.level } ?: 1,
                    squadSize = s.squad.size,
                    totalKills = s.totalKills,
                    scrap = s.scrap,
                    prestigeMedals = s.prestigeMedals
                )
            }
        }
    }

    fun save(slot: Int, state: GameState) {
        if (!state.isCreated) return
        val root = JSONObject().apply {
            put("isCreated", state.isCreated)
            put("squadName", state.squadName)
            put("emblem", state.emblem.name)
            put("scrap", state.scrap)
            put("totalKills", state.totalKills)
            put("pendingCrates", state.pendingCrates)
            put("prestigeMedals", state.prestigeMedals)
            put("soundEnabled", state.soundEnabled)
            put("currentZone", state.currentZone)
            put("currentStage", state.currentStage)
            put("maxUnlockedZone", state.maxUnlockedZone)
            put("maxUnlockedStage", state.maxUnlockedStage)
            put("endlessMode", state.endlessMode)
            put("endlessWave", state.endlessWave)
            put("waveInStage", state.waveInStage)
            put("killsInWave", state.killsInWave)
            put("killsNeededForWave", state.killsNeededForWave)
            put("autoAdvance", state.autoAdvance)
            put("gameSpeed", state.gameSpeed)
            put("compactStrip", state.compactStrip)
            put("autoScrapRarity", state.autoScrapRarity?.name ?: "")

            val squadArr = JSONArray()
            state.squad.forEach { h ->
                val eqObj = JSONObject()
                h.equipped.forEach { (slotType, itemId) -> eqObj.put(slotType.name, itemId) }
                squadArr.put(JSONObject().apply {
                    put("id", h.id)
                    put("name", h.name)
                    put("heroClass", h.heroClass.name)
                    put("level", h.level)
                    put("xp", h.xp)
                    put("statPoints", h.statPoints)
                    put("atkPts", h.atkPts)
                    put("hpPts", h.hpPts)
                    put("armorPts", h.armorPts)
                    put("critPts", h.critPts)
                    put("skill1Level", h.skill1Level)
                    put("skill2Level", h.skill2Level)
                    put("equipped", eqObj)
                    put("currentHp", h.currentHp)
                })
            }
            put("squad", squadArr)

            val invArr = JSONArray()
            state.inventory.forEach { item ->
                invArr.put(JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("slot", item.slot.name)
                    put("rarity", item.rarity.name)
                    put("upgradeLevel", item.upgradeLevel)
                    put("atkBonus", item.atkBonus)
                    put("hpBonus", item.hpBonus)
                    put("armorBonus", item.armorBonus)
                    put("critBonus", item.critBonus)
                    put("lifestealPct", item.lifestealPct)
                    put("attackSpeedPct", item.attackSpeedPct)
                    put("scrapPct", item.scrapPct)
                    put("weaponMod", item.weaponMod?.name ?: "")
                    put("locked", item.locked)
                })
            }
            put("inventory", invArr)

            val perksObj = JSONObject()
            state.perks.forEach { (k, v) -> perksObj.put(k.name, v) }
            put("perks", perksObj)
        }

        prefs.edit()
            .putString(slotKey(slot), root.toString())
            .putLong(slotTimeKey(slot), System.currentTimeMillis())
            .apply()
    }

    fun load(slot: Int): LoadedSave? {
        val raw = prefs.getString(slotKey(slot), null) ?: return null
        val lastSaved = prefs.getLong(slotTimeKey(slot), System.currentTimeMillis())
        return try {
            val root = JSONObject(raw)
            val squad = mutableListOf<HeroState>()
            val squadArr = root.optJSONArray("squad") ?: JSONArray()
            for (i in 0 until squadArr.length()) {
                val o = squadArr.getJSONObject(i)
                val cls = runCatching { HeroClass.valueOf(o.getString("heroClass")) }
                    .getOrDefault(HeroClass.SOLDIER)

                val eqMap = mutableMapOf<ItemSlot, String>()
                val eqObj = o.optJSONObject("equipped")
                if (eqObj != null) {
                    ItemSlot.entries.forEach { s ->
                        val id = eqObj.optString(s.name, "")
                        if (id.isNotEmpty()) eqMap[s] = id
                    }
                } else {
                    // Backward-compatible migration from v0.1..v0.3
                    o.optString("weaponId", "").takeIf { it.isNotEmpty() }?.let { eqMap[ItemSlot.WEAPON] = it }
                    o.optString("armorId", "").takeIf { it.isNotEmpty() }?.let { eqMap[ItemSlot.ARMOR] = it }
                    o.optString("accessoryId", "").takeIf { it.isNotEmpty() }?.let { eqMap[ItemSlot.AMULET] = it }
                }

                squad.add(
                    HeroState(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        heroClass = cls,
                        level = o.optInt("level", 1),
                        xp = o.optInt("xp", 0),
                        statPoints = o.optInt("statPoints", 0),
                        atkPts = o.optInt("atkPts", 0),
                        hpPts = o.optInt("hpPts", 0),
                        armorPts = o.optInt("armorPts", 0),
                        critPts = o.optInt("critPts", 0),
                        skill1Level = o.optInt("skill1Level", 1),
                        skill2Level = o.optInt("skill2Level", 1),
                        equipped = eqMap,
                        currentHp = o.optInt("currentHp", cls.baseHp)
                    )
                )
            }

            val inventory = mutableListOf<GearItem>()
            val invArr = root.optJSONArray("inventory") ?: JSONArray()
            for (i in 0 until invArr.length()) {
                val o = invArr.getJSONObject(i)
                val slotType = ItemSlot.fromLegacyName(o.optString("slot", "WEAPON"))
                val rarity = runCatching { ItemRarity.valueOf(o.getString("rarity")) }
                    .getOrDefault(ItemRarity.COMMON)
                val modStr = o.optString("weaponMod", "")
                val weaponMod = if (modStr.isNotEmpty()) runCatching { WeaponModType.valueOf(modStr) }.getOrNull() else null
                inventory.add(
                    GearItem(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        slot = slotType,
                        rarity = rarity,
                        upgradeLevel = o.optInt("upgradeLevel", 0),
                        atkBonus = o.optInt("atkBonus", 0),
                        hpBonus = o.optInt("hpBonus", 0),
                        armorBonus = o.optInt("armorBonus", 0),
                        critBonus = o.optInt("critBonus", 0),
                        lifestealPct = o.optInt("lifestealPct", 0),
                        attackSpeedPct = o.optInt("attackSpeedPct", 0),
                        scrapPct = o.optInt("scrapPct", 0),
                        weaponMod = weaponMod,
                        locked = o.optBoolean("locked", false)
                    )
                )
            }

            val perks = mutableMapOf<PerkType, Int>()
            val perksObj = root.optJSONObject("perks")
            if (perksObj != null) {
                PerkType.entries.forEach { p ->
                    val lvl = perksObj.optInt(p.name, 0)
                    if (lvl > 0) perks[p] = lvl
                }
            }

            val autoScrapStr = root.optString("autoScrapRarity", "")
            val autoScrap = if (autoScrapStr.isNotEmpty()) {
                runCatching { ItemRarity.valueOf(autoScrapStr) }.getOrNull()
            } else null

            val state = GameState(
                activeSlot = slot,
                isCreated = root.optBoolean("isCreated", false),
                squadName = root.optString("squadName", "Hayatta Kalanlar"),
                emblem = runCatching { SquadEmblem.valueOf(root.optString("emblem")) }
                    .getOrDefault(SquadEmblem.WOLF),
                scrap = root.optLong("scrap", 60L),
                totalKills = root.optInt("totalKills", 0),
                pendingCrates = root.optInt("pendingCrates", 0),
                prestigeMedals = root.optInt("prestigeMedals", 0),
                soundEnabled = root.optBoolean("soundEnabled", true),
                currentZone = root.optInt("currentZone", 0).coerceIn(0, 4),
                currentStage = root.optInt("currentStage", 0).coerceIn(0, 4),
                maxUnlockedZone = root.optInt("maxUnlockedZone", 0).coerceIn(0, 4),
                maxUnlockedStage = root.optInt("maxUnlockedStage", 0).coerceIn(0, 4),
                endlessMode = root.optBoolean("endlessMode", false),
                endlessWave = root.optInt("endlessWave", 1),
                waveInStage = root.optInt("waveInStage", 1),
                killsInWave = root.optInt("killsInWave", 0),
                killsNeededForWave = root.optInt("killsNeededForWave", 5),
                autoAdvance = root.optBoolean("autoAdvance", true),
                gameSpeed = root.optInt("gameSpeed", 1),
                compactStrip = root.optBoolean("compactStrip", false),
                autoScrapRarity = autoScrap,
                squad = squad,
                inventory = inventory,
                perks = perks
            )
            LoadedSave(state, lastSaved)
        } catch (_: Exception) {
            null
        }
    }

    fun clearSlot(slot: Int) {
        prefs.edit()
            .remove(slotKey(slot))
            .remove(slotTimeKey(slot))
            .apply()
    }
}
