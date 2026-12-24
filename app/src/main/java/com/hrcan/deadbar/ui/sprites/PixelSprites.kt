package com.hrcan.deadbar.ui.sprites

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.hrcan.deadbar.model.EnemyKind
import com.hrcan.deadbar.model.HeroClass
import com.hrcan.deadbar.model.ItemSlot
import com.hrcan.deadbar.model.SquadEmblem

/**
 * 16-bit retro pixel-art sprite matrices rendered crisply on Canvas.
 * Each character in the grid maps to a palette color ('.' = transparent).
 */
object PixelSprites {

    private val palette: Map<Char, Color> = mapOf(
        'K' to Color(0xFF14181A), // Outline / Boots / Dark metal
        'W' to Color(0xFFEBEFE8), // White / Medic coat / Highlight
        'G' to Color(0xFF4A6340), // Olive military green
        'g' to Color(0xFF33472C), // Dark olive / Ghillie shadow
        'L' to Color(0xFF6E8A58), // Light olive / Leaf camo
        'S' to Color(0xFFE2B896), // Skin tone
        's' to Color(0xFFC29372), // Skin shadow
        'B' to Color(0xFF5A3E2B), // Brown leather / Wood stock
        'b' to Color(0xFF3B281B), // Dark brown
        'M' to Color(0xFF6D7A80), // Gun metal grey
        'm' to Color(0xFF454E52), // Dark metal
        'R' to Color(0xFFD93B3B), // Crimson / Medic cross / Blood
        'r' to Color(0xFF8C2020), // Dark blood
        'O' to Color(0xFFE67E33), // Hazard orange / Molotov flame
        'Y' to Color(0xFFF2C94C), // Gold / Visor / Hazmat yellow
        'y' to Color(0xFFC49B27), // Dark yellow / Hazmat shadow
        'C' to Color(0xFF57C4D4), // Cyan visor / Goggles
        'Z' to Color(0xFF6E8763), // Zombie pale green skin
        'z' to Color(0xFF4C6344), // Zombie shadow skin
        'D' to Color(0xFF3A4247), // Torn dark clothes
        'd' to Color(0xFF252B2E), // Deeper clothes
        'P' to Color(0xFF8C52B8), // Boss purple aura
        'T' to Color(0xFFB39B6D)  // Khaki / Tactical vest
    )

    // 16x16 Soldier (Asker) — Tactical helmet, visor, rifle, armored vest
    private val soldierFrame0 = listOf(
        ".....GGGGGG.....",
        "....GGGGGGGG....",
        "...GgGGGGGGgG...",
        "...KSSSCCSSSK...",
        "...KSSSSSSSSK...",
        "....KBBKKBBK....",
        "...GGTTTTTTGG...",
        "..GGTTKTTKTTGG..",
        "..GGTTTTTTTTMMm.",
        "..KSTTTTTTKMMMMK",
        "...KTTTTTTK..m..",
        "....KGGGGK......",
        "....KGG.GGK.....",
        "....KGG.GGK.....",
        "...KKK...KKK....",
        "................"
    )
    private val soldierFrame1 = listOf(
        "................",
        ".....GGGGGG.....",
        "....GGGGGGGG....",
        "...GgGGGGGGgG...",
        "...KSSSCCSSSK...",
        "...KSSSSSSSSK...",
        "....KBBKKBBK....",
        "...GGTTTTTTGG...",
        "..GGTTKTTKTTGG..",
        "..GGTTTTTTTTMMm.",
        "..KSTTTTTTKMMMMK",
        "...KTTTTTTK..m..",
        "....KGGGGK......",
        "...KGG...GGK....",
        "..KKK.....KKK...",
        "................"
    )

    // 16x16 Sniper (Keskin Nişancı) — Ghillie hood, scarf, long Mosin/SVD rifle
    private val sniperFrame0 = listOf(
        "....LgGLgGL.....",
        "...GgLGGGGgL....",
        "...GgKSSSSgG....",
        "...gKSCKKCSg....",
        "...gKBBBBBBg....",
        "..LgGBBBBBGLg...",
        "..GgGGGGGGGGg...",
        "..gGGLGggGLGG...",
        "..KSGGBBBBGMMMMM",
        "...KGGGBBBK.m.m.",
        "....KggggK......",
        "....Kgg.ggK.....",
        "....Kgg.ggK.....",
        "...KKK...KKK....",
        "................",
        "................"
    )
    private val sniperFrame1 = listOf(
        "................",
        "....LgGLgGL.....",
        "...GgLGGGGgL....",
        "...GgKSSSSgG....",
        "...gKSCKKCSg....",
        "...gKBBBBBBg....",
        "..LgGBBBBBGLg...",
        "..GgGGGGGGGGg...",
        "..gGGLGggGLGG...",
        "..KSGGBBBBGMMMMM",
        "...KGGGBBBK.m.m.",
        "....KggggK......",
        "...Kgg...ggK....",
        "..KKK.....KKK...",
        "................",
        "................"
    )

    // 16x16 Medic (Sıhhiye) — White paramedic jacket, red cross, cap, SMG
    private val medicFrame0 = listOf(
        ".....WWWWWW.....",
        "....WWWRRWWW....",
        "...KSSSSSSSSK...",
        "...KSKSSSKSSK...",
        "....KSSSSSSK....",
        "...WWWWWWWWWW...",
        "..WWWWWWRWWWWW..",
        "..WWWWWRRRWWWW..",
        "..KSWWWWRWWMMm..",
        "...KWWWWWWKMMK..",
        "....KDDDDK......",
        "....KDD.DDK.....",
        "....KDD.DDK.....",
        "...KKK...KKK....",
        "................",
        "................"
    )
    private val medicFrame1 = listOf(
        "................",
        ".....WWWWWW.....",
        "....WWWRRWWW....",
        "...KSSSSSSSSK...",
        "...KSKSSSKSSK...",
        "....KSSSSSSK....",
        "...WWWWWWWWWW...",
        "..WWWWWWRWWWWW..",
        "..WWWWWRRRWWWW..",
        "..KSWWWWRWWMMm..",
        "...KWWWWWWKMMK..",
        "....KDDDDK......",
        "...KDD...DDK....",
        "..KKK.....KKK...",
        "................",
        "................"
    )

    // 16x16 Engineer (Mühendis) — Welding goggles, hazard orange vest, Molotov
    private val engineerFrame0 = listOf(
        ".....BBBBBB.....",
        "....BBBBBBBB....",
        "...KCCKSSKCCK...",
        "...KSSSSSSSSK...",
        "....KssKKssK....",
        "...OOOOOOOOOO...",
        "..OOYYOOOOYYOO..",
        "..OOTTOOOOTTOO.Y",
        "..KSOOOOOOOK..O.",
        "...KOOOOOOOK.BR.",
        "....KDDDDK...BB.",
        "....KDD.DDK.....",
        "....KDD.DDK.....",
        "...KKK...KKK....",
        "................",
        "................"
    )
    private val engineerFrame1 = listOf(
        "................",
        ".....BBBBBB.....",
        "....BBBBBBBB....",
        "...KCCKSSKCCK...",
        "...KSSSSSSSSK...",
        "....KssKKssK....",
        "...OOOOOOOOOO...",
        "..OOYYOOOOYYOO.O",
        "..OOTTOOOOTTOO.Y",
        "..KSOOOOOOOK.BR.",
        "...KOOOOOOOK.BB.",
        "....KDDDDK......",
        "...KDD...DDK....",
        "..KKK.....KKK...",
        "................",
        "................"
    )

    // 16x16 Zombie Walker (facing left)
    private val walkerFrame0 = listOf(
        ".....zzzzzz.....",
        "....zZZZZZZz....",
        "....zZRZZRZz....",
        "....zZZZZZZz....",
        ".....zrRRrz.....",
        "..ZZZDDDDDD.....",
        ".ZZzDDDDDDDD....",
        "....DDDrDDDD....",
        "....DDDDdDDD....",
        ".....KDDDDK.....",
        ".....KDD.DDK....",
        ".....Kdd.ddK....",
        "....KKK...KKK...",
        "................",
        "................",
        "................"
    )
    private val walkerFrame1 = listOf(
        "................",
        ".....zzzzzz.....",
        "....zZZZZZZz....",
        "....zZRZZRZz....",
        "....zZZZZZZz....",
        ".ZZZ.zrRRrz.....",
        "ZZz..DDDDDD.....",
        "....DDDDDDDD....",
        "....DDDrDDDD....",
        ".....KDDDDK.....",
        "....KDD...DDK...",
        "...Kdd.....ddK..",
        "..KKK.......KKK.",
        "................",
        "................",
        "................"
    )

    // 16x16 Zombie Runner (fast, hunched, bloodstained, facing left)
    private val runnerFrame0 = listOf(
        "................",
        "...zzzzzz.......",
        "..zZZZZZZz......",
        "..zRZZRZZz......",
        "...zrRRrz.......",
        ".ZZrRRRRDDD.....",
        "ZZz.DDRDDDDD....",
        ".....DDDDDD.....",
        "......KDDDK.....",
        ".....KDD.DDK....",
        "....KDD...DDK...",
        "...KKK.....KKK..",
        "................",
        "................",
        "................",
        "................"
    )
    private val runnerFrame1 = listOf(
        "................",
        "................",
        "..zzzzzz........",
        ".zZZZZZZz.......",
        ".zRZZRZZz.......",
        "ZZz.rRRrz.......",
        ".ZZrRRRRDDD.....",
        "....DDRDDDDD....",
        ".....KDDDDK.....",
        "......KDDDK.....",
        ".....KDD.DDK....",
        "....KKK...KKK...",
        "................",
        "................",
        "................",
        "................"
    )

    // 16x16 Hazmat Infected (yellow hazmat suit, cracked visor, high HP)
    private val hazmatFrame0 = listOf(
        "....YYYYYYYY....",
        "...YYYYYYYYYY...",
        "...YCCCKKCCCY...",
        "...YCRCKKCRCY...",
        "...YYYYYYYYYY...",
        ".YYYyyyyYYYYYY..",
        "YYy.YYYYYYYYYY..",
        "....YYyKKyYYYY..",
        "....YYYYYYYYYY..",
        ".....KYYYYK.....",
        ".....KYY.YYK....",
        ".....Kyy.yyK....",
        "....KKK...KKK...",
        "................",
        "................",
        "................"
    )
    private val hazmatFrame1 = listOf(
        "................",
        "....YYYYYYYY....",
        "...YYYYYYYYYY...",
        "...YCCCKKCCCY...",
        "...YCRCKKCRCY...",
        "YYY.YYYYYYYYYY..",
        "YYy.yyyyYYYYYY..",
        "....YYYYYYYYYY..",
        "....YYyKKyYYYY..",
        ".....KYYYYK.....",
        "....KYY...YYK...",
        "...Kyy.....yyK..",
        "..KKK.......KKK.",
        "................",
        "................",
        "................"
    )

    // 16x16 Boss Juggernaut / Mutant (armored, glowing red eyes, purple/crimson aura)
    private val bossFrame0 = listOf(
        "...P.mmmmmm.P...",
        "..P.mMMMMMMm.P..",
        "...mMRRmmRRMm...",
        "...mMMMMMMMMm...",
        "..P.mRrrrrRm.P..",
        ".MMmKKKKKKKKmMM.",
        "MMmKKRKKKKRKKmMM",
        "Mm.KKKKKKKKKK.mM",
        "...KKmKKKKmKK...",
        "...KKKKKKKKKK...",
        "...KKKmmmmKKK...",
        "...KKK....KKK...",
        "..KKKK....KKKK..",
        "..KKKK....KKKK..",
        ".KKKK......KKKK.",
        "................"
    )
    private val bossFrame1 = listOf(
        "..P..mmmmmm..P..",
        "...PmMMMMMMmP...",
        "...mMRRmmRRMm...",
        "...mMMMMMMMMm...",
        "...PmRrrrrRmP...",
        "MMm.KKKKKKKK.mMM",
        "Mm.KKRKKKKRKK.mM",
        "...KKKKKKKKKK...",
        "...KKmKKKKmKK...",
        "...KKKKKKKKKK...",
        "...KKKmmmmKKK...",
        "..KKKK....KKKK..",
        "..KKK......KKK..",
        ".KKKK......KKKK.",
        ".KKK........KKK.",
        "................"
    )

    // 10x10 Supply Crate
    private val supplyCrate = listOf(
        "KKKKKKKKKK",
        "KBBBBBBBBK",
        "KBYYBBYYBK",
        "KBBBBBBBBK",
        "KBBYYYYBBK",
        "KBBYKKYBBK",
        "KBBBBBBBBK",
        "KBYYBBYYBK",
        "KBBBBBBBBK",
        "KKKKKKKKKK"
    )

    // 10x10 Tactical Emblems for Character Creation
    private val emblemWolf = listOf(
        ".K......K.",
        ".KK....KK.",
        ".KKK..KKK.",
        ".KWWKKWWK.",
        ".KWRKKRWK.",
        "..KWWWWK..",
        "..KWKKWK..",
        "...KWWK...",
        "....KK....",
        ".........."
    )
    private val emblemShield = listOf(
        ".KKKKKKKK.",
        ".KGGGGGGK.",
        ".KGYYYYGK.",
        ".KGYKKYGK.",
        ".KGYKKYGK.",
        "..KGYYGK..",
        "..KGGGGK..",
        "...KGGK...",
        "....KK....",
        ".........."
    )
    private val emblemCrosshair = listOf(
        "....RR....",
        "..KKRRKK..",
        ".K..RR..K.",
        ".K......K.",
        "RRRR..RRRR",
        "RRRR..RRRR",
        ".K......K.",
        ".K..RR..K.",
        "..KKRRKK..",
        "....RR...."
    )
    private val emblemBiohazard = listOf(
        "...YYYY...",
        "..YY..YY..",
        "...Y..Y...",
        ".YY.KK.YY.",
        "YY.KYYK.YY",
        "YY.KYYK.YY",
        ".YY.KK.YY.",
        "...Y..Y...",
        "..YY..YY..",
        "...YYYY..."
    )

    // 16x16 NBC Specialist (Yellow Hazmat + Gas Mask + Green Filter)
    private val nbcFrame0 = listOf(
        "....YYYYYYYY....",
        "...YYYYYYYYYY...",
        "...YKKCCKKCCY...",
        "...YKKKKKKKKY...",
        "....YKLLKKYY....",
        "...YYYYYYYYYY...",
        "..YYYyyyyYYYYY..",
        "..YYYYYYYYYYMMm.",
        "..KYYYYYYYYKMMMK",
        "...KYYYYYYK..m..",
        "....KyyyyK......",
        "....Kyy.yyK.....",
        "....Kyy.yyK.....",
        "...KKK...KKK....",
        "................",
        "................"
    )
    private val nbcFrame1 = listOf(
        "................",
        "....YYYYYYYY....",
        "...YYYYYYYYYY...",
        "...YKKCCKKCCY...",
        "...YKKKKKKKKY...",
        "....YKLLKKYY....",
        "...YYYYYYYYYY...",
        "..YYYyyyyYYYYY..",
        "..YYYYYYYYYYMMm.",
        "..KYYYYYYYYKMMMK",
        "...KYYYYYYK..m..",
        "....KyyyyK......",
        "...Kyy...yyK....",
        "..KKK.....KKK...",
        "................",
        "................"
    )

    // 16x16 Chernarus Bandit (Black Balaclava + Dark Hood + AK-74U)
    private val banditFrame0 = listOf(
        "....dddddddd....",
        "...ddKKKKKKdd...",
        "...dKKSKKSSKd...",
        "...dKKKKKKKKd...",
        "....dKRRRRKd....",
        "...dddddddddd...",
        "..dddDDDDDDddd..",
        "..ddDDDDDDDDMMm.",
        "..KSDDDDDDKBMMMK",
        "...KDDDDDDK..m..",
        "....KddddK......",
        "....Kdd.ddK.....",
        "....Kdd.ddK.....",
        "...KKK...KKK....",
        "................",
        "................"
    )
    private val banditFrame1 = listOf(
        "................",
        "....dddddddd....",
        "...ddKKKKKKdd...",
        "...dKKSKKSSKd...",
        "...dKKKKKKKKd...",
        "....dKRRRRKd....",
        "...dddddddddd...",
        "..dddDDDDDDddd..",
        "..ddDDDDDDDDMMm.",
        "..KSDDDDDDKBMMMK",
        "...KDDDDDDK..m..",
        "....KddddK......",
        "...Kdd...ddK....",
        "..KKK.....KKK...",
        "................",
        "................"
    )

    // 16x16 Spec-Ops (Quad-NVG glowing green 4-lens helmet + Black Tactical Armor + HK416)
    private val specOpsFrame0 = listOf(
        "....KKKKKKKK....",
        "...KLLLLLLLLK...",
        "...KLKLKLKLKK...",
        "...KKKKKKKKKK...",
        "....KmmKKmmK....",
        "...KKmmmmmmKK...",
        "..KKmmKmmKmmKK..",
        "..KKmmmmmmmmMMm.",
        "..KmKmmmmmmKMMMK",
        "...KmmmmmmK..m..",
        "....KKKKKK......",
        "....KKK.KKK.....",
        "....KKK.KKK.....",
        "...KKK...KKK....",
        "................",
        "................"
    )
    private val specOpsFrame1 = listOf(
        "................",
        "....KKKKKKKK....",
        "...KLLLLLLLLK...",
        "...KLKLKLKLKK...",
        "...KKKKKKKKKK...",
        "....KmmKKmmK....",
        "...KKmmmmmmKK...",
        "..KKmmKmmKmmKK..",
        "..KKmmmmmmmmMMm.",
        "..KmKmmmmmmKMMMK",
        "...KmmmmmmK..m..",
        "....KKKKKK......",
        "...KKK...KKK....",
        "..KKK.....KKK...",
        "................",
        "................"
    )

    // 16x16 Forest Hunter (Fur Ushanka Hat + Camo Jacket + Double-Barrel Shotgun)
    private val hunterFrame0 = listOf(
        "....BBBBBBBB....",
        "...BBbBBBBbBB...",
        "...bKSSSSSSKb...",
        "...bKSKSSKSKb...",
        "....KBBBBBBK....",
        "...BGGGGGGGGB...",
        "..BGGLGGGGLLGB..",
        "..BGGGGGGGGGBBMm",
        "..KSGGGGGGKBBMMK",
        "...KGGGGGGK..m..",
        "....KBBBBK......",
        "....KBB.BBK.....",
        "....KBB.BBK.....",
        "...KKK...KKK....",
        "................",
        "................"
    )
    private val hunterFrame1 = listOf(
        "................",
        "....BBBBBBBB....",
        "...BBbBBBBbBB...",
        "...bKSSSSSSKb...",
        "...bKSKSSKSKb...",
        "....KBBBBBBK....",
        "...BGGGGGGGGB...",
        "..BGGLGGGGLLGB..",
        "..BGGGGGGGGGBBMm",
        "..KSGGGGGGKBBMMK",
        "...KGGGGGGK..m..",
        "....KBBBBK......",
        "...KBB...BBK....",
        "..KKK.....KKK...",
        "................",
        "................"
    )

    // 10x10 Grid Inventory Item Icons
    private val iconWeapon = listOf(
        "..........",
        "......MM..",
        ".....MMMM.",
        ".BBMMMMMMM",
        "BBBMMMMm..",
        "BB..M.m...",
        "....M.....",
        "..........",
        "..........",
        ".........."
    )
    private val iconHelmet = listOf(
        "..........",
        "..GGGGGG..",
        ".GGGGGGGG.",
        ".GGCCCCGG.",
        ".GGCCCCGG.",
        ".GGGGGGGG.",
        "..GKKKKG..",
        "..........",
        "..........",
        ".........."
    )
    private val iconArmor = listOf(
        "..........",
        ".GG....GG.",
        ".GGGGGGGG.",
        ".GTTTTTTG.",
        ".GTTKKTTG.",
        ".GTTTTTTG.",
        ".GGGGGGGG.",
        "..GGGGGG..",
        "..........",
        ".........."
    )
    private val iconGloves = listOf(
        "..........",
        "..B.B.B...",
        ".BBBBBBB..",
        ".BTTTTTB..",
        ".BBBBBBB..",
        "..BBBBB...",
        "..KKKKK...",
        "..........",
        "..........",
        ".........."
    )
    private val iconBoots = listOf(
        "..........",
        "...BBB....",
        "...BBB....",
        "...BBB....",
        "...BBBB...",
        "..BBBBBB..",
        "..BBBBBBB.",
        "..KKKKKKK.",
        "..........",
        ".........."
    )
    private val iconAmulet = listOf(
        "....YY....",
        "...Y..Y...",
        "..Y....Y..",
        "...Y..Y...",
        "...MMMM...",
        "...MYYM...",
        "...MYYM...",
        "...MMMM...",
        "..........",
        ".........."
    )
    private val iconRing = listOf(
        "..........",
        "....RR....",
        "...RRRR...",
        "..YYRRYY..",
        ".YY....YY.",
        ".YY....YY.",
        "..YY..YY..",
        "...YYYY...",
        "..........",
        ".........."
    )
    private val iconCharm = listOf(
        "..........",
        "...KKKK...",
        "..KCCCCK..",
        ".KCWWWWCK.",
        ".KCWRRWCK.",
        ".KCWWWWCK.",
        "..KCCCCK..",
        "...KKKK...",
        "..........",
        ".........."
    )

    fun itemIconMatrix(slot: ItemSlot): List<String> = when (slot) {
        ItemSlot.WEAPON -> iconWeapon
        ItemSlot.HELMET -> iconHelmet
        ItemSlot.ARMOR -> iconArmor
        ItemSlot.GLOVES -> iconGloves
        ItemSlot.BOOTS -> iconBoots
        ItemSlot.AMULET -> iconAmulet
        ItemSlot.RING -> iconRing
        ItemSlot.CHARM -> iconCharm
    }

    fun heroMatrix(heroClass: HeroClass, frame: Int): List<String> {
        val f = frame % 2
        return when (heroClass) {
            HeroClass.SOLDIER -> if (f == 0) soldierFrame0 else soldierFrame1
            HeroClass.SNIPER -> if (f == 0) sniperFrame0 else sniperFrame1
            HeroClass.MEDIC -> if (f == 0) medicFrame0 else medicFrame1
            HeroClass.ENGINEER -> if (f == 0) engineerFrame0 else engineerFrame1
            HeroClass.NBC_SPEC -> if (f == 0) nbcFrame0 else nbcFrame1
            HeroClass.BANDIT -> if (f == 0) banditFrame0 else banditFrame1
            HeroClass.SPEC_OPS -> if (f == 0) specOpsFrame0 else specOpsFrame1
            HeroClass.HUNTER -> if (f == 0) hunterFrame0 else hunterFrame1
        }
    }

    // 16x16 Acid Spitter (glowing toxic green mutant, facing left)
    private val spitterFrame0 = listOf(
        "....LLLLLL......",
        "...LZZZZZZL.....",
        "...ZRYZZRYZ.....",
        "...ZLLLLLLZ.....",
        "....zLyyLz......",
        ".LLLDZZZZDD.....",
        "LL..DDDDDDDD....",
        "....DDLLDDDD....",
        "....DDDDdDDD....",
        ".....KDDDDK.....",
        ".....KDD.DDK....",
        ".....Kdd.ddK....",
        "....KKK...KKK...",
        "................",
        "................",
        "................"
    )
    private val spitterFrame1 = listOf(
        "................",
        "....LLLLLL......",
        "...LZZZZZZL.....",
        "...ZRYZZRYZ.....",
        "..LLZLLLLLLZ....",
        ".LL..zLyyLz.....",
        "....DZZZZDD.....",
        "....DDLLDDDD....",
        "....DDDDdDDD....",
        ".....KDDDDK.....",
        "....KDD...DDK...",
        "...Kdd.....ddK..",
        "..KKK.......KKK.",
        "................",
        "................",
        "................"
    )

    // 16x16 Zombie Wolf (fast quadruped, glowing red eyes, facing left)
    private val wolfFrame0 = listOf(
        "................",
        "................",
        "................",
        "................",
        "................",
        "..KK..KK........",
        ".KDDKKDDK.......",
        "KDRDDDDDDKKKK...",
        "KDDDDDDDDDDDDK..",
        ".KRRDDDDDDDDDDK.",
        "..KKDDDDDDDDDK..",
        "...KDDK...KDDK..",
        "..KDDK.....KDDK.",
        ".KKK.........KKK",
        "................",
        "................"
    )
    private val wolfFrame1 = listOf(
        "................",
        "................",
        "................",
        "................",
        "................",
        "..KK..KK........",
        ".KDDKKDDK.......",
        "KDRDDDDDDKKKK...",
        "KDDDDDDDDDDDDK..",
        ".KRRDDDDDDDDDDK.",
        "..KKDDDDDDDDDK..",
        "....KDDK.KDDK...",
        "....KDDK.KDDK...",
        "....KKK...KKK...",
        "................",
        "................"
    )

    fun enemyMatrix(kind: EnemyKind, frame: Int): List<String> {
        val f = frame % 2
        return when (kind) {
            EnemyKind.WALKER -> if (f == 0) walkerFrame0 else walkerFrame1
            EnemyKind.RUNNER -> if (f == 0) runnerFrame0 else runnerFrame1
            EnemyKind.HAZMAT -> if (f == 0) hazmatFrame0 else hazmatFrame1
            EnemyKind.SPITTER -> if (f == 0) spitterFrame0 else spitterFrame1
            EnemyKind.WOLF -> if (f == 0) wolfFrame0 else wolfFrame1
            EnemyKind.BOSS -> if (f == 0) bossFrame0 else bossFrame1
        }
    }

    fun crateMatrix(): List<String> = supplyCrate

    fun emblemMatrix(emblem: SquadEmblem): List<String> = when (emblem) {
        SquadEmblem.WOLF -> emblemWolf
        SquadEmblem.SHIELD -> emblemShield
        SquadEmblem.CROSSHAIR -> emblemCrosshair
        SquadEmblem.BIOHAZARD -> emblemBiohazard
    }

    fun DrawScope.drawMatrix(
        matrix: List<String>,
        topLeft: Offset,
        pixelSize: Float,
        flipX: Boolean = false,
        tintFlash: Color? = null,
        alpha: Float = 1f
    ) {
        val rows = matrix.size
        if (rows == 0) return
        val cols = matrix[0].length
        for (r in 0 until rows) {
            val row = matrix[r]
            for (c in 0 until cols) {
                val ch = row[c]
                if (ch == '.' || ch == ' ') continue
                val baseColor = palette[ch] ?: continue
                val drawColor = if (tintFlash != null) {
                    Color(
                        red = (baseColor.red * 0.45f + tintFlash.red * 0.55f).coerceIn(0f, 1f),
                        green = (baseColor.green * 0.45f + tintFlash.green * 0.55f).coerceIn(0f, 1f),
                        blue = (baseColor.blue * 0.45f + tintFlash.blue * 0.55f).coerceIn(0f, 1f),
                        alpha = alpha
                    )
                } else {
                    baseColor.copy(alpha = alpha)
                }
                val drawCol = if (flipX) (cols - 1 - c) else c
                drawRect(
                    color = drawColor,
                    topLeft = Offset(
                        x = topLeft.x + drawCol * pixelSize,
                        y = topLeft.y + r * pixelSize
                    ),
                    size = Size(pixelSize + 0.5f, pixelSize + 0.5f)
                )
            }
        }
    }
}

@Composable
fun PixelSpriteCanvas(
    matrix: List<String>,
    modifier: Modifier = Modifier,
    flipX: Boolean = false
) {
    Canvas(modifier = modifier) {
        val rows = matrix.size
        val cols = matrix.firstOrNull()?.length ?: 1
        val px = minOf(size.width / cols, size.height / rows)
        val offsetX = (size.width - px * cols) / 2f
        val offsetY = (size.height - px * rows) / 2f
        with(PixelSprites) {
            drawMatrix(
                matrix = matrix,
                topLeft = Offset(offsetX, offsetY),
                pixelSize = px,
                flipX = flipX
            )
        }
    }
}
