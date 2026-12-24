package com.hrcan.deadbar.ui.sprites

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import com.hrcan.deadbar.R
import com.hrcan.deadbar.model.EnemyKind
import com.hrcan.deadbar.model.HeroClass
import com.hrcan.deadbar.model.ItemSlot

object HdSprites {

    @DrawableRes
    fun heroRes(cls: HeroClass): Int = when (cls) {
        HeroClass.SOLDIER -> R.drawable.hero_soldier
        HeroClass.SNIPER -> R.drawable.hero_sniper
        HeroClass.MEDIC -> R.drawable.hero_medic
        HeroClass.ENGINEER -> R.drawable.hero_engineer
        HeroClass.NBC_SPEC -> R.drawable.hero_nbc
        HeroClass.BANDIT -> R.drawable.hero_bandit
        HeroClass.SPEC_OPS -> R.drawable.hero_specops
        HeroClass.HUNTER -> R.drawable.hero_hunter
    }

    @DrawableRes
    fun enemyRes(kind: EnemyKind): Int = when (kind) {
        EnemyKind.WALKER -> R.drawable.enemy_walker
        EnemyKind.RUNNER -> R.drawable.enemy_runner
        EnemyKind.HAZMAT -> R.drawable.enemy_hazmat
        EnemyKind.SPITTER -> R.drawable.enemy_spitter
        EnemyKind.WOLF -> R.drawable.enemy_wolf
        EnemyKind.BOSS -> R.drawable.enemy_boss
    }

    @DrawableRes
    fun itemRes(slot: ItemSlot): Int = when (slot) {
        ItemSlot.WEAPON -> R.drawable.item_weapon
        ItemSlot.HELMET -> R.drawable.item_helmet
        ItemSlot.ARMOR -> R.drawable.item_armor
        ItemSlot.GLOVES -> R.drawable.item_gloves
        ItemSlot.BOOTS -> R.drawable.item_boots
        ItemSlot.AMULET -> R.drawable.item_amulet
        ItemSlot.RING -> R.drawable.item_ring
        ItemSlot.CHARM -> R.drawable.item_charm
    }

    @DrawableRes
    fun zoneBgRes(zoneIndex: Int): Int = when (zoneIndex.coerceIn(0, 4)) {
        0 -> R.drawable.bg_zone1
        1 -> R.drawable.bg_zone2
        2 -> R.drawable.bg_zone3
        3 -> R.drawable.bg_zone4
        else -> R.drawable.bg_zone5
    }
}

class HdSpriteAtlas(
    val heroes: Map<HeroClass, ImageBitmap>,
    val enemies: Map<EnemyKind, ImageBitmap>,
    val backgrounds: List<ImageBitmap>
)

@Composable
fun rememberHdSpriteAtlas(): HdSpriteAtlas {
    val res = LocalContext.current.resources
    return remember(res) {
        HdSpriteAtlas(
            heroes = HeroClass.entries.associateWith { ImageBitmap.imageResource(res, HdSprites.heroRes(it)) },
            enemies = EnemyKind.entries.associateWith { ImageBitmap.imageResource(res, HdSprites.enemyRes(it)) },
            backgrounds = (0..4).map { ImageBitmap.imageResource(res, HdSprites.zoneBgRes(it)) }
        )
    }
}

@Composable
fun HdHeroSprite(
    heroClass: HeroClass,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = HdSprites.heroRes(heroClass)),
        contentDescription = heroClass.titleTr,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

@Composable
fun HdItemIcon(
    slot: ItemSlot,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = HdSprites.itemRes(slot)),
        contentDescription = slot.titleTr,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}
