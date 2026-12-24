package com.hrcan.deadbar.model

import androidx.compose.ui.graphics.Color
import com.hrcan.deadbar.ui.theme.DeadBarColors
import java.util.Locale

object NumFmt {
    fun short(value: Long): String {
        val abs = kotlin.math.abs(value)
        val sign = if (value < 0) "-" else ""
        return when {
            abs >= 1_000_000_000L -> String.format(Locale.US, "%s%.2fB", sign, abs / 1_000_000_000.0)
            abs >= 1_000_000L -> String.format(Locale.US, "%s%.2fM", sign, abs / 1_000_000.0)
            abs >= 10_000L -> String.format(Locale.US, "%s%.1fK", sign, abs / 1_000.0)
            else -> value.toString()
        }
    }

    fun short(value: Int): String = short(value.toLong())
}

enum class HeroClass(
    val titleTr: String,
    val roleTr: String,
    val loreTr: String,
    val baseHp: Int,
    val baseAtk: Int,
    val baseArmor: Int,
    val baseCrit: Int,
    val attacksPerSec: Float,
    val skill1Name: String,
    val skill1Desc: String,
    val skill1Cooldown: Float,
    val skill2Name: String,
    val skill2Desc: String,
    val skill2Cooldown: Float,
    val accentColor: Color
) {
    SOLDIER(
        titleTr = "Asker",
        roleTr = "Ön Saf Tank",
        loreTr = "Eski Chernarus piyadesi. Ağır zırhı ve pompalısıyla sürüyü önde tutar.",
        baseHp = 185,
        baseAtk = 19,
        baseArmor = 13,
        baseCrit = 10,
        attacksPerSec = 1.0f,
        skill1Name = "Taktik Barikat",
        skill1Desc = "Kendini %25 iyileştirir ve 4 sn hasarı azaltır.",
        skill1Cooldown = 8.0f,
        skill2Name = "Pompalı Patlaması",
        skill2Desc = "Yakındaki 3 zombiye %180 hasar verir ve geri iter.",
        skill2Cooldown = 6.5f,
        accentColor = DeadBarColors.Khaki
    ),
    SNIPER(
        titleTr = "Keskin Nişancı",
        roleTr = "Kritik Hasar (DPS)",
        loreTr = "Ghillie peleriniyle ormandan avlanır. Tek atışta baş düşmanları indirir.",
        baseHp = 115,
        baseAtk = 31,
        baseArmor = 5,
        baseCrit = 28,
        attacksPerSec = 1.15f,
        skill1Name = "Kafadan Vuruş",
        skill1Desc = "En öndeki hedefe garantili 2.6x kritik atış yapar.",
        skill1Cooldown = 5.5f,
        skill2Name = "Delici Mermi",
        skill2Desc = "Sıradaki tüm zombileri delip %155 hasar vurur.",
        skill2Cooldown = 7.5f,
        accentColor = DeadBarColors.Amber
    ),
    MEDIC(
        titleTr = "Sıhhiye",
        roleTr = "İyileştirme & Destek",
        loreTr = "Saha doktoru. Ekibi ayakta tutar ve adrenalinle saldırı gücünü katlar.",
        baseHp = 140,
        baseAtk = 16,
        baseArmor = 8,
        baseCrit = 12,
        attacksPerSec = 1.25f,
        skill1Name = "İlk Yardım Kiti",
        skill1Desc = "Tüm ekibin canını %28 oranında yeniler.",
        skill1Cooldown = 7.0f,
        skill2Name = "Adrenalin İğnesi",
        skill2Desc = "5 sn boyunca tüm ekibe +%45 hasar ve hız verir.",
        skill2Cooldown = 10.0f,
        accentColor = DeadBarColors.ToxicGreen
    ),
    ENGINEER(
        titleTr = "Mühendis",
        roleTr = "Alan Hasarı & Hurda",
        loreTr = "Atölye ustası. Molotof ve hurda taretlerle kalabalık dalgaları eritir.",
        baseHp = 135,
        baseAtk = 23,
        baseArmor = 9,
        baseCrit = 15,
        attacksPerSec = 1.1f,
        skill1Name = "Molotof Kokteyli",
        skill1Desc = "Tüm düşmanlara %130 ateş hasarı verir ve yakar.",
        skill1Cooldown = 6.5f,
        skill2Name = "Hurda Taret",
        skill2Desc = "Hızlı taret atışı yapar ve ekstra hurda düşürür.",
        skill2Cooldown = 8.0f,
        accentColor = DeadBarColors.RustOrange
    )
}

enum class SquadEmblem(val titleTr: String) {
    WOLF("Bozkurt"),
    SHIELD("Kalkan"),
    CROSSHAIR("Nişangah"),
    BIOHAZARD("Karantina")
}

enum class ItemRarity(
    val titleTr: String,
    val color: Color,
    val statMult: Float,
    val scrapValue: Int
) {
    COMMON("Hurda", DeadBarColors.RarityCommon, 1.0f, 15),
    UNCOMMON("Sağlam", DeadBarColors.RarityUncommon, 1.45f, 35),
    RARE("Askeri", DeadBarColors.RarityRare, 2.1f, 80),
    LEGENDARY("Efsanevi", DeadBarColors.RarityLegendary, 3.2f, 190),
    MYTHIC("Prototip", DeadBarColors.RarityMythic, 4.8f, 450);

    fun next(): ItemRarity? = when (this) {
        COMMON -> UNCOMMON
        UNCOMMON -> RARE
        RARE -> LEGENDARY
        LEGENDARY -> MYTHIC
        MYTHIC -> null
    }
}

enum class ItemCategory(val titleTr: String) {
    ALL("Tümü"),
    WEAPON("Silah"),
    GEAR("Giysi/Zırh"),
    JEWELRY("Takı")
}

enum class ItemSlot(
    val titleTr: String,
    val shortTr: String,
    val category: ItemCategory
) {
    WEAPON("Silah", "Silah", ItemCategory.WEAPON),
    HELMET("Kask", "Kask", ItemCategory.GEAR),
    ARMOR("Zırh", "Zırh", ItemCategory.GEAR),
    GLOVES("Eldiven", "Eldiv.", ItemCategory.GEAR),
    BOOTS("Bot", "Bot", ItemCategory.GEAR),
    AMULET("Künye", "Künye", ItemCategory.JEWELRY),
    RING("Yüzük", "Yüzük", ItemCategory.JEWELRY),
    CHARM("Tılsım", "Tılsım", ItemCategory.JEWELRY);

    companion object {
        fun fromLegacyName(name: String): ItemSlot = when (name) {
            "ACCESSORY" -> AMULET
            else -> runCatching { valueOf(name) }.getOrDefault(WEAPON)
        }
    }
}

enum class WeaponModType(
    val titleTr: String,
    val bonusDesc: String
) {
    SCOPE("Taktik Dürbün", "+%12 Kritik Şansı"),
    SUPPRESSOR("Susturucu", "+%20 Saldırı Hızı"),
    EXTENDED_MAG("Uzatılmış Şarjör", "+%28 Silah Hasarı")
}

data class GearItem(
    val id: String,
    val name: String,
    val slot: ItemSlot,
    val rarity: ItemRarity,
    val upgradeLevel: Int = 0,
    val atkBonus: Int = 0,
    val hpBonus: Int = 0,
    val armorBonus: Int = 0,
    val critBonus: Int = 0,
    val lifestealPct: Int = 0,
    val attackSpeedPct: Int = 0,
    val scrapPct: Int = 0,
    val weaponMod: WeaponModType? = null,
    val locked: Boolean = false
) {
    private val upgradeMult: Float get() = 1f + upgradeLevel * 0.14f
    private val modAtkMult: Float get() = if (weaponMod == WeaponModType.EXTENDED_MAG) 1.28f else 1f

    val effectiveAtk: Int get() = (atkBonus * upgradeMult * modAtkMult).toInt()
    val effectiveHp: Int get() = (hpBonus * upgradeMult).toInt()
    val effectiveArmor: Int get() = (armorBonus * upgradeMult).toInt()
    val effectiveCrit: Int get() = critBonus + (upgradeLevel / 3) + (if (weaponMod == WeaponModType.SCOPE) 12 else 0)
    val effectiveSpeedPct: Int get() = attackSpeedPct + (if (weaponMod == WeaponModType.SUPPRESSOR) 20 else 0)
    val effectiveLifestealPct: Int get() = lifestealPct
    val effectiveScrapPct: Int get() = scrapPct

    val powerScore: Int
        get() = effectiveAtk * 4 + effectiveHp / 3 + effectiveArmor * 5 +
            effectiveCrit * 4 + effectiveSpeedPct * 3 + effectiveLifestealPct * 8 + effectiveScrapPct * 2

    val upgradeCost: Int get() = ((upgradeLevel + 1) * 40 * rarity.statMult).toInt()
    val scrapRefund: Int get() = rarity.scrapValue + upgradeLevel * 20
}

data class HeroState(
    val id: String,
    val name: String,
    val heroClass: HeroClass,
    val level: Int = 1,
    val xp: Int = 0,
    val statPoints: Int = 0,
    val atkPts: Int = 0,
    val hpPts: Int = 0,
    val armorPts: Int = 0,
    val critPts: Int = 0,
    val skill1Level: Int = 1,
    val skill2Level: Int = 1,
    val equipped: Map<ItemSlot, String> = emptyMap(),
    val currentHp: Int = heroClass.baseHp,
    val attackTimer: Float = 0f,
    val skill1Timer: Float = 2f,
    val skill2Timer: Float = 4f,
    val attackFlash: Float = 0f,
    val shieldTimer: Float = 0f
) {
    val xpToNext: Int get() = 50 + (level - 1) * 45 + (level - 1) * (level - 1) * 8

    fun itemIn(slot: ItemSlot, items: Map<String, GearItem>): GearItem? = equipped[slot]?.let { items[it] }

    private fun equippedItems(items: Map<String, GearItem>): List<GearItem> =
        equipped.values.mapNotNull { items[it] }

    fun maxHp(items: Map<String, GearItem>, bonusPct: Float = 0f): Int {
        val gear = equippedItems(items).sumOf { it.effectiveHp }
        val base = heroClass.baseHp + (level - 1) * 22 + hpPts * 28 + gear
        return (base * (1f + bonusPct)).toInt()
    }

    fun atk(items: Map<String, GearItem>, bonusPct: Float = 0f): Int {
        val gear = equippedItems(items).sumOf { it.effectiveAtk }
        val base = heroClass.baseAtk + (level - 1) * 4 + atkPts * 5 + gear
        return (base * (1f + bonusPct)).toInt()
    }

    fun armor(items: Map<String, GearItem>): Int {
        val gear = equippedItems(items).sumOf { it.effectiveArmor }
        return heroClass.baseArmor + (level - 1) * 1 + armorPts * 3 + gear
    }

    fun critChance(items: Map<String, GearItem>, perkCritBonus: Int = 0): Int {
        val gear = equippedItems(items).sumOf { it.effectiveCrit }
        return (heroClass.baseCrit + critPts * 3 + gear + perkCritBonus).coerceAtMost(90)
    }

    fun attackSpeedMult(items: Map<String, GearItem>): Float {
        val pct = equippedItems(items).sumOf { it.effectiveSpeedPct }
        return 1f + pct / 100f
    }

    fun lifestealPct(items: Map<String, GearItem>): Int =
        equippedItems(items).sumOf { it.effectiveLifestealPct }.coerceAtMost(35)

    fun scrapBonusPct(items: Map<String, GearItem>): Float =
        equippedItems(items).sumOf { it.effectiveScrapPct } / 100f
}

enum class EnemyKind(val titleTr: String) {
    WALKER("Yürüyen"),
    RUNNER("Koşucu"),
    HAZMAT("Karantina"),
    SPITTER("Asit Tüküren"),
    WOLF("Zombi Kurt"),
    BOSS("Bölge Bossu")
}

data class EnemyEntity(
    val id: Long,
    val kind: EnemyKind,
    val name: String,
    val x: Float,
    val maxHp: Int,
    val hp: Int,
    val damage: Int,
    val moveSpeed: Float,
    val attackTimer: Float = 0.8f,
    val hitFlash: Float = 0f,
    val burnTimer: Float = 0f,
    val isBoss: Boolean = false
)

data class GroundCrate(
    val id: Long,
    val x: Float,
    val rarity: ItemRarity,
    val age: Float = 0f
)

data class FloatingText(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val life: Float = 1.0f
)

data class ProjectileFx(
    val id: Long,
    val startX: Float,
    val endX: Float,
    val y: Float,
    val color: Color,
    val life: Float = 0.25f,
    val isAoe: Boolean = false
)

data class ImpactParticle(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val life: Float = 0.45f
)

enum class PerkType(
    val titleTr: String,
    val descTr: String,
    val maxLevel: Int,
    val baseCost: Int,
    val costStep: Int
) {
    SQUAD_SLOT_2("2. Ekip Slotu", "Ekibine 2. hayatta kalanı almanı sağlar.", 1, 140, 0),
    SQUAD_SLOT_3("3. Ekip Slotu", "Tam 3 kişilik tam teşekküllü ekip kur.", 1, 850, 0),
    SKILL_SLOT_2("2. Aktif Yetenek", "Tüm kahramanların 2. özel yeteneğini açar.", 1, 360, 0),
    AUTO_OPEN_CRATES("Otomatik Sandık", "Yere düşen sandıkları otomatik toplar ve açar.", 1, 260, 0),
    SPEED_UNLOCK("Hız Kontrolü", "Sv1: 2x Hız, Sv2: 3x Hız modunu açar.", 2, 180, 480),
    SCRAP_HUNTER("Hurda Avcısı", "Her seviye +%20 daha fazla Hurda kazandırır.", 5, 100, 110),
    COMBAT_TRAINING("Savaş Eğitimi", "Her seviye tüm ekibe +%15 Hasar ve Can verir.", 5, 120, 130),
    CRIT_MASTERY("Kritik Ustalığı", "Her seviye +%4 Kritik Şansı kazandırır.", 5, 130, 140),
    OFFLINE_CAMP("Gece Nöbeti", "Arka planda/kapalıyken +%25 daha fazla kazanç.", 4, 150, 150);

    fun costForNext(currentLevel: Int): Int = baseCost + currentLevel * costStep
}

data class ZoneInfo(
    val zoneIndex: Int,
    val nameTr: String,
    val subtitleTr: String,
    val bossNameTr: String,
    val skyTop: Color,
    val skyBottom: Color,
    val groundColor: Color,
    val accentFog: Color
)

object Zones {
    val all = listOf(
        ZoneInfo(
            zoneIndex = 0,
            nameTr = "Bölge 1: Kıyı Kasabası",
            subtitleTr = "Elektro — Sisli sahil şeridi ve terk edilmiş bloklar",
            bossNameTr = "Elektro Kasabı",
            skyTop = Color(0xFF15222B),
            skyBottom = Color(0xFF2D434D),
            groundColor = Color(0xFF282E2B),
            accentFog = Color(0x2ADCE6E0)
        ),
        ZoneInfo(
            zoneIndex = 1,
            nameTr = "Bölge 2: Karanlık Orman",
            subtitleTr = "Stary Sobor — Çam ormanları ve karantina noktası",
            bossNameTr = "Orman Dehşeti",
            skyTop = Color(0xFF0E1B14),
            skyBottom = Color(0xFF1F3827),
            groundColor = Color(0xFF212B1E),
            accentFog = Color(0x2A78B88A)
        ),
        ZoneInfo(
            zoneIndex = 2,
            nameTr = "Bölge 3: Askeri Havaalanı",
            subtitleTr = "NWAF — Radar kulesi, bunker ve zırhlı sürüler",
            bossNameTr = "Zırhlı Komutan",
            skyTop = Color(0xFF241115),
            skyBottom = Color(0xFF421F23),
            groundColor = Color(0xFF2B2626),
            accentFog = Color(0x28D95A5A)
        ),
        ZoneInfo(
            zoneIndex = 3,
            nameTr = "Bölge 4: Tisy Askeri Üssü",
            subtitleTr = "Tisy — Radyoaktif sis, radar kubbesi ve zombi kurtlar",
            bossNameTr = "Radyoaktif Dev",
            skyTop = Color(0xFF1A2210),
            skyBottom = Color(0xFF33421B),
            groundColor = Color(0xFF282B1E),
            accentFog = Color(0x30A8D94A)
        ),
        ZoneInfo(
            zoneIndex = 4,
            nameTr = "Bölge 5: Yeraltı Bunkeri",
            subtitleTr = "Livonia Bunkeri — Acil durum ışıkları ve mutasyon merkezi",
            bossNameTr = "Hasta Sıfır",
            skyTop = Color(0xFF130F1D),
            skyBottom = Color(0xFF2B1D3B),
            groundColor = Color(0xFF24212B),
            accentFog = Color(0x2CB86BFF)
        )
    )

    fun stageLabel(zone: Int, stage: Int): String = "${zone + 1}-${stage + 1}"
}

data class SaveSlotSummary(
    val slotIndex: Int, // 0, 1, 2
    val exists: Boolean,
    val squadName: String = "",
    val emblem: SquadEmblem = SquadEmblem.WOLF,
    val zoneLabel: String = "",
    val maxLevel: Int = 1,
    val squadSize: Int = 0,
    val totalKills: Int = 0,
    val scrap: Long = 0L,
    val prestigeMedals: Int = 0
)

data class OfflineReport(
    val elapsedSeconds: Long,
    val zombiesKilled: Int,
    val scrapEarned: Long,
    val xpEarned: Int,
    val cratesEarned: Int
)

data class GameState(
    val activeSlot: Int = 0,
    val isCreated: Boolean = false,
    val squadName: String = "",
    val emblem: SquadEmblem = SquadEmblem.WOLF,
    val scrap: Long = 60L,
    val totalKills: Int = 0,
    val pendingCrates: Int = 0,
    val prestigeMedals: Int = 0,
    val soundEnabled: Boolean = true,
    val currentZone: Int = 0, // 0..4
    val currentStage: Int = 0, // 0..4
    val maxUnlockedZone: Int = 0,
    val maxUnlockedStage: Int = 0,
    val endlessMode: Boolean = false,
    val endlessWave: Int = 1,
    val waveInStage: Int = 1,
    val killsInWave: Int = 0,
    val killsNeededForWave: Int = 5,
    val autoAdvance: Boolean = true,
    val gameSpeed: Int = 1,
    val compactStrip: Boolean = false,
    val autoScrapRarity: ItemRarity? = null,
    val squad: List<HeroState> = emptyList(),
    val inventory: List<GearItem> = emptyList(),
    val perks: Map<PerkType, Int> = emptyMap(),
    val enemies: List<EnemyEntity> = emptyList(),
    val groundCrates: List<GroundCrate> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val projectiles: List<ProjectileFx> = emptyList(),
    val particles: List<ImpactParticle> = emptyList(),
    val adrenalineTimer: Float = 0f,
    val scrollOffset: Float = 0f,
    val animTick: Int = 0,
    val statusBanner: String? = null
) {
    companion object {
        const val MAX_INVENTORY_SIZE = 200
        const val ITEMS_PER_PAGE = 50
    }

    val maxSquadSlots: Int
        get() = 1 + (if ((perks[PerkType.SQUAD_SLOT_2] ?: 0) > 0) 1 else 0) +
            (if ((perks[PerkType.SQUAD_SLOT_3] ?: 0) > 0) 1 else 0)

    val secondSkillUnlocked: Boolean get() = (perks[PerkType.SKILL_SLOT_2] ?: 0) > 0
    val autoOpenCrates: Boolean get() = (perks[PerkType.AUTO_OPEN_CRATES] ?: 0) > 0
    val maxAllowedSpeed: Int get() = 1 + (perks[PerkType.SPEED_UNLOCK] ?: 0)
    val prestigeMult: Float get() = 1f + prestigeMedals * 0.50f
    val scrapBonusPct: Float get() = (perks[PerkType.SCRAP_HUNTER] ?: 0) * 0.20f + prestigeMedals * 0.50f
    val combatBonusPct: Float get() = (perks[PerkType.COMBAT_TRAINING] ?: 0) * 0.15f + prestigeMedals * 0.50f
    val critBonusPct: Int get() = (perks[PerkType.CRIT_MASTERY] ?: 0) * 4
    val offlineBonusPct: Float get() = (perks[PerkType.OFFLINE_CAMP] ?: 0) * 0.25f

    fun itemMap(): Map<String, GearItem> = inventory.associateBy { it.id }

    fun equippedItemIds(): Set<String> = squad.flatMap { it.equipped.values }.toSet()
}
