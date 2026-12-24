package com.hrcan.deadbar.model

import androidx.compose.ui.graphics.Color
import com.hrcan.deadbar.ui.theme.DeadBarColors

enum class HeroClass(
    val titleTr: String,
    val roleTr: String,
    val loreTr: String,
    val baseHp: Int,
    val baseAtk: Int,
    val baseArmor: Int,
    val baseCrit: Int, // percentage 0..100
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
        baseHp = 180,
        baseAtk = 18,
        baseArmor = 12,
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
        baseHp = 110,
        baseAtk = 30,
        baseArmor = 4,
        baseCrit = 28,
        attacksPerSec = 1.15f,
        skill1Name = "Kafadan Vuruş",
        skill1Desc = "En öndeki hedefe garantili 2.6x kritik atış yapar.",
        skill1Cooldown = 5.5f,
        skill2Name = "Delici Mermi",
        skill2Desc = "Sıradaki tüm zombileri delip %150 hasar vurur.",
        skill2Cooldown = 7.5f,
        accentColor = DeadBarColors.Amber
    ),
    MEDIC(
        titleTr = "Sıhhiye",
        roleTr = "İyileştirme & Destek",
        loreTr = "Saha doktoru. Ekibi ayakta tutar ve adrenalinle saldırı gücünü katlar.",
        baseHp = 135,
        baseAtk = 15,
        baseArmor = 7,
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
        baseHp = 130,
        baseAtk = 22,
        baseArmor = 8,
        baseCrit = 15,
        attacksPerSec = 1.1f,
        skill1Name = "Molotof Kokteyli",
        skill1Desc = "Tüm düşmanlara %130 ateş hasarı verir ve yakar.",
        skill1Cooldown = 6.5f,
        skill2Name = "Hurda Taret",
        skill2Desc = "4 hızlı seri atış yapar ve +%25 hurda düşürür.",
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

enum class ItemSlot(val titleTr: String) {
    WEAPON("Silah"),
    ARMOR("Zırh"),
    ACCESSORY("Teçhizat")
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
    val locked: Boolean = false
) {
    private val upgradeMult: Float get() = 1f + upgradeLevel * 0.14f
    val effectiveAtk: Int get() = (atkBonus * upgradeMult).toInt()
    val effectiveHp: Int get() = (hpBonus * upgradeMult).toInt()
    val effectiveArmor: Int get() = (armorBonus * upgradeMult).toInt()
    val effectiveCrit: Int get() = critBonus + (upgradeLevel / 3)
    val powerScore: Int get() = effectiveAtk * 4 + effectiveHp / 3 + effectiveArmor * 5 + effectiveCrit * 3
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
    val weaponId: String? = null,
    val armorId: String? = null,
    val accessoryId: String? = null,
    val currentHp: Int = heroClass.baseHp,
    val attackTimer: Float = 0f,
    val skill1Timer: Float = 2f,
    val skill2Timer: Float = 4f,
    val attackFlash: Float = 0f,
    val shieldTimer: Float = 0f
) {
    val xpToNext: Int get() = 50 + (level - 1) * 45 + (level - 1) * (level - 1) * 8

    fun maxHp(items: Map<String, GearItem>, bonusPct: Float = 0f): Int {
        val gear = (items[weaponId]?.effectiveHp ?: 0) +
            (items[armorId]?.effectiveHp ?: 0) +
            (items[accessoryId]?.effectiveHp ?: 0)
        val base = heroClass.baseHp + (level - 1) * 22 + hpPts * 28 + gear
        return (base * (1f + bonusPct)).toInt()
    }

    fun atk(items: Map<String, GearItem>, bonusPct: Float = 0f): Int {
        val gear = (items[weaponId]?.effectiveAtk ?: 0) +
            (items[armorId]?.effectiveAtk ?: 0) +
            (items[accessoryId]?.effectiveAtk ?: 0)
        val base = heroClass.baseAtk + (level - 1) * 4 + atkPts * 5 + gear
        return (base * (1f + bonusPct)).toInt()
    }

    fun armor(items: Map<String, GearItem>): Int {
        val gear = (items[weaponId]?.effectiveArmor ?: 0) +
            (items[armorId]?.effectiveArmor ?: 0) +
            (items[accessoryId]?.effectiveArmor ?: 0)
        return heroClass.baseArmor + (level - 1) * 1 + armorPts * 3 + gear
    }

    fun critChance(items: Map<String, GearItem>, perkCritBonus: Int = 0): Int {
        val gear = (items[weaponId]?.effectiveCrit ?: 0) +
            (items[armorId]?.effectiveCrit ?: 0) +
            (items[accessoryId]?.effectiveCrit ?: 0)
        return (heroClass.baseCrit + critPts * 3 + gear + perkCritBonus).coerceAtMost(85)
    }
}

enum class EnemyKind(val titleTr: String) {
    WALKER("Yürüyen"),
    RUNNER("Koşucu"),
    HAZMAT("Karantina"),
    BOSS("Bölge Bossu")
}

data class EnemyEntity(
    val id: Long,
    val kind: EnemyKind,
    val name: String,
    val x: Float, // 0.0 (left) .. 1.0 (right)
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

enum class PerkType(
    val titleTr: String,
    val descTr: String,
    val maxLevel: Int,
    val baseCost: Int,
    val costStep: Int
) {
    SQUAD_SLOT_2(
        "2. Ekip Slotu",
        "Ekibine 2. hayatta kalanı almanı sağlar.",
        1, 140, 0
    ),
    SQUAD_SLOT_3(
        "3. Ekip Slotu",
        "Tam 3 kişilik tam teşekküllü ekip kur.",
        1, 850, 0
    ),
    SKILL_SLOT_2(
        "2. Aktif Yetenek",
        "Tüm kahramanların 2. özel yeteneğini açar.",
        1, 360, 0
    ),
    AUTO_OPEN_CRATES(
        "Otomatik Sandık",
        "Yere düşen sandıkları otomatik toplar ve açar.",
        1, 260, 0
    ),
    SPEED_UNLOCK(
        "Hız Kontrolü",
        "Sv1: 2x Hız, Sv2: 3x Hız modunu açar.",
        2, 180, 480
    ),
    SCRAP_HUNTER(
        "Hurda Avcısı",
        "Her seviye +%20 daha fazla Hurda kazandırır.",
        5, 100, 110
    ),
    COMBAT_TRAINING(
        "Savaş Eğitimi",
        "Her seviye tüm ekibe +%15 Hasar ve Can verir.",
        5, 120, 130
    ),
    CRIT_MASTERY(
        "Kritik Ustalığı",
        "Her seviye +%4 Kritik Şansı kazandırır.",
        5, 130, 140
    ),
    OFFLINE_CAMP(
        "Gece Nöbeti",
        "Arka planda/kapalıyken +%25 daha fazla kazanç.",
        4, 150, 150
    );

    fun costForNext(currentLevel: Int): Int = baseCost + currentLevel * costStep
}

data class ZoneInfo(
    val zoneIndex: Int, // 0, 1, 2
    val nameTr: String,
    val subtitleTr: String,
    val bossNameTr: String,
    val skyTop: Color,
    val skyBottom: Color,
    val groundColor: Color
)

object Zones {
    val all = listOf(
        ZoneInfo(
            zoneIndex = 0,
            nameTr = "Bölge 1: Kıyı Kasabası",
            subtitleTr = "Elektro — Sisli sahil şeridi ve terk edilmiş bloklar",
            bossNameTr = "Elektro Kasabı",
            skyTop = Color(0xFF172229),
            skyBottom = Color(0xFF2F424A),
            groundColor = Color(0xFF282E2B)
        ),
        ZoneInfo(
            zoneIndex = 1,
            nameTr = "Bölge 2: Karanlık Orman",
            subtitleTr = "Stary Sobor — Çam ormanları ve karantina noktası",
            bossNameTr = "Orman Dehşeti",
            skyTop = Color(0xFF121C16),
            skyBottom = Color(0xFF253B2B),
            groundColor = Color(0xFF232B20)
        ),
        ZoneInfo(
            zoneIndex = 2,
            nameTr = "Bölge 3: Askeri Havaalanı",
            subtitleTr = "NWAF — Radar kulesi, bunker ve zırhlı sürüler",
            bossNameTr = "Zırhlı Komutan",
            skyTop = Color(0xFF241316),
            skyBottom = Color(0xFF422224),
            groundColor = Color(0xFF2B2727)
        )
    )

    fun stageLabel(zone: Int, stage: Int): String = "${zone + 1}-${stage + 1}"
}

data class OfflineReport(
    val elapsedSeconds: Long,
    val zombiesKilled: Int,
    val scrapEarned: Int,
    val xpEarned: Int,
    val cratesEarned: Int
)

data class GameState(
    val isCreated: Boolean = false,
    val squadName: String = "",
    val emblem: SquadEmblem = SquadEmblem.WOLF,
    val scrap: Int = 50,
    val totalKills: Int = 0,
    val pendingCrates: Int = 0,
    val currentZone: Int = 0, // 0..2
    val currentStage: Int = 0, // 0..4 (stage 4 has boss at wave 5)
    val maxUnlockedZone: Int = 0,
    val maxUnlockedStage: Int = 0,
    val endlessMode: Boolean = false,
    val endlessWave: Int = 1,
    val waveInStage: Int = 1, // 1..5
    val killsInWave: Int = 0,
    val killsNeededForWave: Int = 5,
    val autoAdvance: Boolean = true,
    val gameSpeed: Int = 1, // 1, 2, 3
    val compactStrip: Boolean = false,
    val autoScrapRarity: ItemRarity? = null, // if set, auto-scrap <= this rarity
    val squad: List<HeroState> = emptyList(),
    val inventory: List<GearItem> = emptyList(),
    val perks: Map<PerkType, Int> = emptyMap(),
    val enemies: List<EnemyEntity> = emptyList(),
    val groundCrates: List<GroundCrate> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val projectiles: List<ProjectileFx> = emptyList(),
    val adrenalineTimer: Float = 0f,
    val scrollOffset: Float = 0f,
    val animTick: Int = 0,
    val statusBanner: String? = null
) {
    val maxSquadSlots: Int
        get() = 1 + (if ((perks[PerkType.SQUAD_SLOT_2] ?: 0) > 0) 1 else 0) +
            (if ((perks[PerkType.SQUAD_SLOT_3] ?: 0) > 0) 1 else 0)

    val secondSkillUnlocked: Boolean get() = (perks[PerkType.SKILL_SLOT_2] ?: 0) > 0
    val autoOpenCrates: Boolean get() = (perks[PerkType.AUTO_OPEN_CRATES] ?: 0) > 0
    val maxAllowedSpeed: Int get() = 1 + (perks[PerkType.SPEED_UNLOCK] ?: 0)
    val scrapBonusPct: Float get() = (perks[PerkType.SCRAP_HUNTER] ?: 0) * 0.20f
    val combatBonusPct: Float get() = (perks[PerkType.COMBAT_TRAINING] ?: 0) * 0.15f
    val critBonusPct: Int get() = (perks[PerkType.CRIT_MASTERY] ?: 0) * 4
    val offlineBonusPct: Float get() = (perks[PerkType.OFFLINE_CAMP] ?: 0) * 0.25f

    fun itemMap(): Map<String, GearItem> = inventory.associateBy { it.id }

    fun equippedItemIds(): Set<String> = squad.flatMap {
        listOfNotNull(it.weaponId, it.armorId, it.accessoryId)
    }.toSet()
}
