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

    fun save(state: GameState) {
        if (!state.isCreated) return
        val root = JSONObject().apply {
            put("isCreated", state.isCreated)
            put("squadName", state.squadName)
            put("emblem", state.emblem.name)
            put("scrap", state.scrap)
            put("totalKills", state.totalKills)
            put("pendingCrates", state.pendingCrates)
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
                    put("weaponId", h.weaponId ?: "")
                    put("armorId", h.armorId ?: "")
                    put("accessoryId", h.accessoryId ?: "")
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
                    put("locked", item.locked)
                })
            }
            put("inventory", invArr)

            val perksObj = JSONObject()
            state.perks.forEach { (k, v) -> perksObj.put(k.name, v) }
            put("perks", perksObj)
        }

        prefs.edit()
            .putString("state_json", root.toString())
            .putLong("last_saved_ms", System.currentTimeMillis())
            .apply()
    }

    fun load(): LoadedSave? {
        val raw = prefs.getString("state_json", null) ?: return null
        val lastSaved = prefs.getLong("last_saved_ms", System.currentTimeMillis())
        return try {
            val root = JSONObject(raw)
            val squad = mutableListOf<HeroState>()
            val squadArr = root.optJSONArray("squad") ?: JSONArray()
            for (i in 0 until squadArr.length()) {
                val o = squadArr.getJSONObject(i)
                val cls = runCatching { HeroClass.valueOf(o.getString("heroClass")) }
                    .getOrDefault(HeroClass.SOLDIER)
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
                        weaponId = o.optString("weaponId").ifEmpty { null },
                        armorId = o.optString("armorId").ifEmpty { null },
                        accessoryId = o.optString("accessoryId").ifEmpty { null },
                        currentHp = o.optInt("currentHp", cls.baseHp)
                    )
                )
            }

            val inventory = mutableListOf<GearItem>()
            val invArr = root.optJSONArray("inventory") ?: JSONArray()
            for (i in 0 until invArr.length()) {
                val o = invArr.getJSONObject(i)
                val slot = runCatching { ItemSlot.valueOf(o.getString("slot")) }
                    .getOrDefault(ItemSlot.WEAPON)
                val rarity = runCatching { ItemRarity.valueOf(o.getString("rarity")) }
                    .getOrDefault(ItemRarity.COMMON)
                inventory.add(
                    GearItem(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        slot = slot,
                        rarity = rarity,
                        upgradeLevel = o.optInt("upgradeLevel", 0),
                        atkBonus = o.optInt("atkBonus", 0),
                        hpBonus = o.optInt("hpBonus", 0),
                        armorBonus = o.optInt("armorBonus", 0),
                        critBonus = o.optInt("critBonus", 0),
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
                isCreated = root.optBoolean("isCreated", false),
                squadName = root.optString("squadName", "Hayatta Kalanlar"),
                emblem = runCatching { SquadEmblem.valueOf(root.optString("emblem")) }
                    .getOrDefault(SquadEmblem.WOLF),
                scrap = root.optInt("scrap", 50),
                totalKills = root.optInt("totalKills", 0),
                pendingCrates = root.optInt("pendingCrates", 0),
                currentZone = root.optInt("currentZone", 0),
                currentStage = root.optInt("currentStage", 0),
                maxUnlockedZone = root.optInt("maxUnlockedZone", 0),
                maxUnlockedStage = root.optInt("maxUnlockedStage", 0),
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

    fun clear() {
        prefs.edit().clear().apply()
    }
}
