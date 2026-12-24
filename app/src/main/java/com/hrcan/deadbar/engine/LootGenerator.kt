package com.hrcan.deadbar.engine

import com.hrcan.deadbar.model.GearItem
import com.hrcan.deadbar.model.ItemRarity
import com.hrcan.deadbar.model.ItemSlot
import java.util.UUID
import kotlin.random.Random

object LootGenerator {

    private val namesBySlot: Map<ItemSlot, Map<ItemRarity, List<String>>> = mapOf(
        ItemSlot.WEAPON to mapOf(
            ItemRarity.COMMON to listOf("Paslı Makarov", "Eski Çift Namlu", "Kırık Balta", "Sivri Levye"),
            ItemRarity.UNCOMMON to listOf("Mosin Nagant", "MP5-K", "Av Tüfeği BK-133", "Taktik Bıçak"),
            ItemRarity.RARE to listOf("AK-74M", "M4A1 Karabin", "SKS Taktik", "UMP-45 Susturuculu"),
            ItemRarity.LEGENDARY to listOf("SVD Dragunov", "AS VAL", "M249 Hafif Makineli", "VSD Nişancı"),
            ItemRarity.MYTHIC to listOf("Prototip Gauss", "Chernarus Kıyameti", "Karanlık M4-X", "Kızıl Dragunov")
        ),
        ItemSlot.HELMET to mapOf(
            ItemRarity.COMMON to listOf("Eski Bere", "İşçi Bareti", "Bisiklet Kaskı"),
            ItemRarity.UNCOMMON to listOf("Polis Şapkası", "Avcı Başlığı", "Hafif Çelik Miğfer"),
            ItemRarity.RARE to listOf("Askeri Miğfer", "Ghillie Başlık", "Taktik Vizör Kask"),
            ItemRarity.LEGENDARY to listOf("Spetsnaz Altyn Kask", "Gece Görüş Kaskı", "Ağır Balistik Başlık"),
            ItemRarity.MYTHIC to listOf("Titan Karantina Başlığı", "Kıyamet Vizörü", "Exo-Başlık X1")
        ),
        ItemSlot.ARMOR to mapOf(
            ItemRarity.COMMON to listOf("Yırtık Mont", "İşçi Yeleği", "Eski Yağmurluk", "Deri Ceket"),
            ItemRarity.UNCOMMON to listOf("Polis Yeleği", "Avcı Pelerini", "Hafif Çelik Yelek", "İtfaiye Ceketi"),
            ItemRarity.RARE to listOf("Askeri Plaka Yelek", "Ghillie Zırh", "Karantina Tulumu", "Kevlar Zırh"),
            ItemRarity.LEGENDARY to listOf("Özel Kuvvet Zırhı", "Spetsnaz Plakası", "Ağır Juggernaut Yeleği"),
            ItemRarity.MYTHIC to listOf("Exo-İskelet Prototip", "Kıyamet Zırhı", "Titan Karantina Zırhı")
        ),
        ItemSlot.GLOVES to mapOf(
            ItemRarity.COMMON to listOf("Yırtık Eldiven", "İşçi Eldiveni", "Bez Sargı"),
            ItemRarity.UNCOMMON to listOf("Deri Eldiven", "Avcı Eldiveni", "Taktik Parmaksız"),
            ItemRarity.RARE to listOf("Kevlar Eldiven", "Askeri Çanta & Eldiven", "Komando Eldiveni"),
            ItemRarity.LEGENDARY to listOf("Özel Kuvvet Eldiveni", "Spetsnaz Zırhlı Eldiven", "Saha Çantası Pro"),
            ItemRarity.MYTHIC to listOf("Exo-Pençe Eldiven", "Kıyamet Kavrayışı", "Prototip Servo Eldiven")
        ),
        ItemSlot.BOOTS to mapOf(
            ItemRarity.COMMON to listOf("Eski Spor Ayakkabı", "Yırtık Çizme", "İş Botu"),
            ItemRarity.UNCOMMON to listOf("Dağcı Botu", "Avcı Çizmesi", "Polis Botu"),
            ItemRarity.RARE to listOf("Askeri Postal", "Taktik Çizme", "Hızlı Koşu Botu"),
            ItemRarity.LEGENDARY to listOf("Komando Botu", "Spetsnaz Çizmesi", "Ağır Arazi Botu"),
            ItemRarity.MYTHIC to listOf("Kinetik Çizme", "Exo-Hız Botu", "Gölge Adım Botu")
        ),
        ItemSlot.AMULET to mapOf(
            ItemRarity.COMMON to listOf("Paslı Künye", "Eski Kolye", "Kırık Madalya"),
            ItemRarity.UNCOMMON to listOf("Askeri Künye", "Gümüş Zincir", "Avcı Tılsımı"),
            ItemRarity.RARE to listOf("Subay Künyesi", "Kızıl Yıldız Madalyası", "Bozkurt Kolyesi"),
            ItemRarity.LEGENDARY to listOf("Komutan Künyesi", "Altın Nişan", "Chernarus Gazisi"),
            ItemRarity.MYTHIC to listOf("Komutan Madalyonu", "Kıyamet Künyesi", "Ebedi Nişan")
        ),
        ItemSlot.RING to mapOf(
            ItemRarity.COMMON to listOf("Demir Yüzük", "Bakır Halka", "Eski Mührü"),
            ItemRarity.UNCOMMON to listOf("Gümüş Yüzük", "Çelik Şövalye Halkası", "Avcı Yüzüğü"),
            ItemRarity.RARE to listOf("Kan Taşı Yüzüğü", "Taktik Titanyum Halka", "Kızıl Mühür"),
            ItemRarity.LEGENDARY to listOf("Yakut Vampir Yüzüğü", "Altın Komutan Halkası", "Karanlık Mühür"),
            ItemRarity.MYTHIC to listOf("Ölümsüzlük Yüzüğü", "Biyo-Kan Halkası", "Kıyamet Yüzüğü")
        ),
        ItemSlot.CHARM to mapOf(
            ItemRarity.COMMON to listOf("Eski Pusula", "Kırık Saat", "El Feneri"),
            ItemRarity.UNCOMMON to listOf("Askeri Dürbün", "Radyo Telsiz", "İlk Yardım Kemeri"),
            ItemRarity.RARE to listOf("Gece Görüş Gözlüğü", "Kırmızı Nokta Nişangah", "Adrenalin Kutusu"),
            ItemRarity.LEGENDARY to listOf("Termal Dürbün", "Askeri GPS", "Özel Mühimmat Kemeri"),
            ItemRarity.MYTHIC to listOf("Biyo-Sensör Çipi", "Nükleer Çekirdek", "Kuantum Saat")
        )
    )

    fun rollRarity(zone: Int, stage: Int, isBoss: Boolean, prestigeMedals: Int = 0): ItemRarity {
        val tierBonus = zone * 10 + stage * 2 + (if (isBoss) 25 else 0) + (prestigeMedals * 6).coerceAtMost(30)
        val roll = Random.nextInt(100) + tierBonus
        return when {
            roll >= 134 -> ItemRarity.MYTHIC
            roll >= 106 -> ItemRarity.LEGENDARY
            roll >= 76 -> ItemRarity.RARE
            roll >= 42 -> ItemRarity.UNCOMMON
            else -> ItemRarity.COMMON
        }
    }

    fun generateItem(
        zone: Int,
        stage: Int,
        forcedRarity: ItemRarity? = null,
        forcedSlot: ItemSlot? = null,
        isBoss: Boolean = false,
        prestigeMedals: Int = 0
    ): GearItem {
        val rarity = forcedRarity ?: rollRarity(zone, stage, isBoss, prestigeMedals)
        val slot = forcedSlot ?: ItemSlot.entries.random()
        val stageScale = 1f + (zone * 5 + stage) * 0.22f
        val mult = rarity.statMult * stageScale
        val name = namesBySlot[slot]!![rarity]!!.random()
        val variance = Random.nextFloat() * 0.24f + 0.88f

        return when (slot) {
            ItemSlot.WEAPON -> GearItem(
                id = UUID.randomUUID().toString(),
                name = name,
                slot = slot,
                rarity = rarity,
                atkBonus = (10 * mult * variance).toInt().coerceAtLeast(3),
                critBonus = if (rarity.ordinal >= 1) (2 + rarity.ordinal * 2 + Random.nextInt(3)) else Random.nextInt(3)
            )
            ItemSlot.HELMET -> GearItem(
                id = UUID.randomUUID().toString(),
                name = name,
                slot = slot,
                rarity = rarity,
                hpBonus = (28 * mult * variance).toInt().coerceAtLeast(10),
                armorBonus = (2.5f * mult * variance).toInt().coerceAtLeast(1),
                critBonus = if (rarity.ordinal >= 2) (2 + rarity.ordinal) else 0
            )
            ItemSlot.ARMOR -> GearItem(
                id = UUID.randomUUID().toString(),
                name = name,
                slot = slot,
                rarity = rarity,
                hpBonus = (44 * mult * variance).toInt().coerceAtLeast(16),
                armorBonus = (3.5f * mult * variance).toInt().coerceAtLeast(1)
            )
            ItemSlot.GLOVES -> GearItem(
                id = UUID.randomUUID().toString(),
                name = name,
                slot = slot,
                rarity = rarity,
                atkBonus = (5 * mult * variance).toInt().coerceAtLeast(2),
                armorBonus = (1.5f * mult * variance).toInt().coerceAtLeast(1),
                scrapPct = (4 + rarity.ordinal * 5)
            )
            ItemSlot.BOOTS -> GearItem(
                id = UUID.randomUUID().toString(),
                name = name,
                slot = slot,
                rarity = rarity,
                hpBonus = (22 * mult * variance).toInt().coerceAtLeast(8),
                armorBonus = (1.8f * mult * variance).toInt().coerceAtLeast(1),
                attackSpeedPct = (4 + rarity.ordinal * 4)
            )
            ItemSlot.AMULET -> GearItem(
                id = UUID.randomUUID().toString(),
                name = name,
                slot = slot,
                rarity = rarity,
                atkBonus = (6 * mult * variance).toInt().coerceAtLeast(2),
                hpBonus = (18 * mult * variance).toInt().coerceAtLeast(6),
                critBonus = (3 + rarity.ordinal * 2)
            )
            ItemSlot.RING -> GearItem(
                id = UUID.randomUUID().toString(),
                name = name,
                slot = slot,
                rarity = rarity,
                atkBonus = (4 * mult * variance).toInt().coerceAtLeast(1),
                critBonus = (2 + rarity.ordinal * 2),
                lifestealPct = (2 + rarity.ordinal * 2)
            )
            ItemSlot.CHARM -> GearItem(
                id = UUID.randomUUID().toString(),
                name = name,
                slot = slot,
                rarity = rarity,
                hpBonus = (24 * mult * variance).toInt().coerceAtLeast(8),
                attackSpeedPct = (3 + rarity.ordinal * 3),
                scrapPct = (5 + rarity.ordinal * 6)
            )
        }
    }

    fun rerollStats(item: GearItem, zone: Int, stage: Int): GearItem {
        val fresh = generateItem(
            zone = zone,
            stage = stage,
            forcedRarity = item.rarity,
            forcedSlot = item.slot
        )
        return item.copy(
            atkBonus = fresh.atkBonus,
            hpBonus = fresh.hpBonus,
            armorBonus = fresh.armorBonus,
            critBonus = fresh.critBonus,
            lifestealPct = fresh.lifestealPct,
            attackSpeedPct = fresh.attackSpeedPct,
            scrapPct = fresh.scrapPct
        )
    }
}
