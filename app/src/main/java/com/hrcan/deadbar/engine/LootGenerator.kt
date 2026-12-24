package com.hrcan.deadbar.engine

import com.hrcan.deadbar.model.GearItem
import com.hrcan.deadbar.model.ItemRarity
import com.hrcan.deadbar.model.ItemSlot
import java.util.UUID
import kotlin.random.Random

object LootGenerator {

    private val weaponNames = mapOf(
        ItemRarity.COMMON to listOf("Paslı Makarov", "Eski Çift Namlu", "Kırık Balta", "Sivri Levye"),
        ItemRarity.UNCOMMON to listOf("Mosin Nagant", "MP5-K", "Av Tüfeği BK-133", "Taktik Bıçak"),
        ItemRarity.RARE to listOf("AK-74M", "M4A1 Karabin", "SKS Taktik", "UMP-45 Susturuculu"),
        ItemRarity.LEGENDARY to listOf("SVD Dragunov", "AS VAL", "M249 Hafif Makineli", "VSD Nişancı"),
        ItemRarity.MYTHIC to listOf("Prototip Gauss", "Chernarus Kıyameti", "Karanlık M4-X", "Kızıl Dragunov")
    )

    private val armorNames = mapOf(
        ItemRarity.COMMON to listOf("Yırtık Mont", "İşçi Yeleği", "Eski Yağmurluk", "Deri Ceket"),
        ItemRarity.UNCOMMON to listOf("Polis Yeleği", "Avcı Pelerini", "Hafif Çelik Yelek", "İtfaiye Ceketi"),
        ItemRarity.RARE to listOf("Askeri Plaka Yelek", "Ghillie Zırh", "Karantina Tulumu", "Kevlar Zırh"),
        ItemRarity.LEGENDARY to listOf("Özel Kuvvet Zırhı", "Spetsnaz Plakası", "Ağır Juggernaut Yeleği"),
        ItemRarity.MYTHIC to listOf("Exo-İskelet Prototip", "Kıyamet Zırhı", "Titan Karantina Zırhı")
    )

    private val accessoryNames = mapOf(
        ItemRarity.COMMON to listOf("Eski Pusula", "Kırık Saat", "Konserve Çantası", "El Feneri"),
        ItemRarity.UNCOMMON to listOf("Askeri Dürbün", "İlk Yardım Kemeri", "Radyo Telsiz", "Taktik Eldiven"),
        ItemRarity.RARE to listOf("Gece Görüş Gözlüğü", "Kırmızı Nokta Nişangah", "Adrenalin Kutusu"),
        ItemRarity.LEGENDARY to listOf("Termal Dürbün", "Askeri GPS", "Özel Mühimmat Kemeri"),
        ItemRarity.MYTHIC to listOf("Biyo-Sensör Çipi", "Komutan Madalyonu", "Nükleer Çekirdek")
    )

    fun rollRarity(zone: Int, stage: Int, isBoss: Boolean): ItemRarity {
        val tierBonus = zone * 12 + stage * 2 + if (isBoss) 25 else 0
        val roll = Random.nextInt(100) + tierBonus
        return when {
            roll >= 132 -> ItemRarity.MYTHIC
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
        isBoss: Boolean = false
    ): GearItem {
        val rarity = forcedRarity ?: rollRarity(zone, stage, isBoss)
        val slot = forcedSlot ?: ItemSlot.entries.random()
        val stageScale = 1f + (zone * 5 + stage) * 0.22f
        val mult = rarity.statMult * stageScale

        val name = when (slot) {
            ItemSlot.WEAPON -> weaponNames[rarity]!!.random()
            ItemSlot.ARMOR -> armorNames[rarity]!!.random()
            ItemSlot.ACCESSORY -> accessoryNames[rarity]!!.random()
        }

        val variance = Random.nextFloat() * 0.24f + 0.88f
        return when (slot) {
            ItemSlot.WEAPON -> GearItem(
                id = UUID.randomUUID().toString(),
                name = name,
                slot = slot,
                rarity = rarity,
                atkBonus = (9 * mult * variance).toInt().coerceAtLeast(3),
                critBonus = (if (rarity.ordinal >= 1) (2 + rarity.ordinal * 2 + Random.nextInt(3)) else Random.nextInt(3))
            )
            ItemSlot.ARMOR -> GearItem(
                id = UUID.randomUUID().toString(),
                name = name,
                slot = slot,
                rarity = rarity,
                hpBonus = (42 * mult * variance).toInt().coerceAtLeast(15),
                armorBonus = (3 * mult * variance).toInt().coerceAtLeast(1)
            )
            ItemSlot.ACCESSORY -> GearItem(
                id = UUID.randomUUID().toString(),
                name = name,
                slot = slot,
                rarity = rarity,
                atkBonus = (4 * mult * variance).toInt().coerceAtLeast(1),
                hpBonus = (20 * mult * variance).toInt().coerceAtLeast(8),
                critBonus = (2 + rarity.ordinal * 2 + Random.nextInt(4))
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
            critBonus = fresh.critBonus
        )
    }
}
