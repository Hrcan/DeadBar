package com.hrcan.deadbar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hrcan.deadbar.engine.GameViewModel
import com.hrcan.deadbar.model.GearItem
import com.hrcan.deadbar.model.NumFmt
import com.hrcan.deadbar.model.OfflineReport
import com.hrcan.deadbar.ui.components.BattleStripSection
import com.hrcan.deadbar.ui.screens.*
import com.hrcan.deadbar.ui.theme.DeadBarColors
import com.hrcan.deadbar.ui.theme.DeadBarTheme

private enum class AppScreen {
    MAIN_MENU,
    CHARACTER_CREATION,
    PLAYING
}

private enum class GameTab(val label: String, val icon: ImageVector) {
    SQUAD("Ekip", Icons.Default.Person),
    INVENTORY("Depo", Icons.Default.ShoppingCart),
    WORKBENCH("Tezgah", Icons.Default.Build),
    PERKS("Yetenek", Icons.Default.Star),
    ZONES("Harita", Icons.Default.Place)
}

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DeadBarTheme {
                DeadBarApp(
                    vm = vm,
                    onExitApp = {
                        vm.onAppPaused()
                        finish()
                    }
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        vm.onAppPaused()
    }

    override fun onResume() {
        super.onResume()
        vm.onAppResumed()
    }
}

@Composable
private fun DeadBarApp(
    vm: GameViewModel,
    onExitApp: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val slotSummaries by vm.slotSummaries.collectAsStateWithLifecycle()
    val offlineReport by vm.offlineReport.collectAsStateWithLifecycle()
    val lastOpenedItem by vm.lastOpenedItem.collectAsStateWithLifecycle()

    var screen by remember { mutableStateOf(AppScreen.MAIN_MENU) }
    var targetNewSlot by remember { mutableIntStateOf(0) }
    var currentTab by remember { mutableStateOf(GameTab.SQUAD) }
    var inspectedHeroId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(screen) {
        vm.setSimulationActive(screen == AppScreen.PLAYING)
        if (screen == AppScreen.MAIN_MENU) {
            inspectedHeroId = null
            vm.refreshSlotSummaries()
        }
    }

    when (screen) {
        AppScreen.MAIN_MENU -> {
            MainMenuScreen(
                slots = slotSummaries,
                onContinueSlot = { slot ->
                    if (vm.loadSlot(slot)) {
                        currentTab = GameTab.SQUAD
                        screen = AppScreen.PLAYING
                    }
                },
                onNewGameInSlot = { slot ->
                    targetNewSlot = slot
                    screen = AppScreen.CHARACTER_CREATION
                },
                onDeleteSlot = { slot -> vm.deleteSlot(slot) },
                onExit = onExitApp
            )
            return
        }
        AppScreen.CHARACTER_CREATION -> {
            BackHandler { screen = AppScreen.MAIN_MENU }
            CharacterCreationScreen(
                onStartGame = { squadName, heroName, heroClass, emblem ->
                    vm.createSurvivorInSlot(targetNewSlot, squadName, heroName, heroClass, emblem)
                    currentTab = GameTab.SQUAD
                    screen = AppScreen.PLAYING
                }
            )
            return
        }
        AppScreen.PLAYING -> {
            BackHandler {
                if (inspectedHeroId != null) {
                    inspectedHeroId = null
                } else {
                    screen = AppScreen.MAIN_MENU
                }
            }
        }
    }

    Scaffold(
        containerColor = DeadBarColors.BgDeep,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF101618),
                tonalElevation = 0.dp
            ) {
                GameTab.entries.forEach { tab ->
                    val selected = tab == currentTab && inspectedHeroId == null
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            inspectedHeroId = null
                            currentTab = tab
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (tab == GameTab.INVENTORY && state.pendingCrates > 0) {
                                        Badge(containerColor = DeadBarColors.RustOrange) {
                                            Text("${state.pendingCrates}", fontSize = 9.sp)
                                        }
                                    }
                                }
                            ) {
                                Icon(tab.icon, contentDescription = tab.label)
                            }
                        },
                        label = {
                            Text(tab.label, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = DeadBarColors.Amber,
                            selectedTextColor = DeadBarColors.Amber,
                            indicatorColor = DeadBarColors.BgCardElevated,
                            unselectedIconColor = DeadBarColors.TextSecondary,
                            unselectedTextColor = DeadBarColors.TextSecondary
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            BattleStripSection(
                state = state,
                onCollectCrate = { vm.collectGroundCrate(it) },
                onClaimAirdrop = { vm.claimAirdrop() },
                onCycleSpeed = { vm.cycleGameSpeed() },
                onToggleCompact = { vm.toggleCompactStrip() },
                onToggleSound = { vm.toggleSound() },
                onOpenCrateQuick = {
                    inspectedHeroId = null
                    currentTab = GameTab.INVENTORY
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(DeadBarColors.BgDeep)
            ) {
                val heroDetailId = inspectedHeroId
                if (heroDetailId != null) {
                    CharacterDetailScreen(
                        heroId = heroDetailId,
                        state = state,
                        vm = vm,
                        onBack = { inspectedHeroId = null }
                    )
                } else {
                    when (currentTab) {
                        GameTab.SQUAD -> SquadTab(state, vm, onOpenHero = { inspectedHeroId = it })
                        GameTab.INVENTORY -> InventoryTab(state, vm)
                        GameTab.WORKBENCH -> WorkbenchTab(state, vm)
                        GameTab.PERKS -> PerksTab(state, vm)
                        GameTab.ZONES -> ZonesTab(state, vm, onOpenMainMenu = { screen = AppScreen.MAIN_MENU })
                    }
                }
            }
        }
    }

    offlineReport?.let { report ->
        OfflineReportDialog(report = report, onDismiss = { vm.dismissOfflineReport() })
    }

    lastOpenedItem?.let { item ->
        LootRevealDialog(item = item, onDismiss = { vm.dismissOpenedItem() })
    }
}

@Composable
private fun OfflineReportDialog(report: OfflineReport, onDismiss: () -> Unit) {
    val mins = report.elapsedSeconds / 60
    val secs = report.elapsedSeconds % 60
    val timeStr = if (mins > 0) "${mins} dk ${secs} sn" else "${secs} sn"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeadBarColors.BgCard,
        title = { Text("YOKLUĞUNDA NELER OLDU?", color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ekibin $timeStr boyunca zombilere karşı savaşmaya devam etti:", color = DeadBarColors.TextSecondary, fontSize = 12.sp)
                ReportRow("Temizlenen Zombi", NumFmt.short(report.zombiesKilled), DeadBarColors.BloodRed)
                ReportRow("Kazanılan Hurda", "+${NumFmt.short(report.scrapEarned)}", DeadBarColors.Amber)
                ReportRow("Kazanılan XP", "+${NumFmt.short(report.xpEarned)}", DeadBarColors.TacticalCyan)
                ReportRow("İkmal Sandığı", "+${report.cratesEarned} 📦", DeadBarColors.ToxicGreen)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = DeadBarColors.Amber, contentColor = Color.Black)) {
                Text("TOPLA & DEVAM ET", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun ReportRow(label: String, value: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = DeadBarColors.TextPrimary, fontSize = 13.sp)
        Text(value, color = color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun LootRevealDialog(item: GearItem, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeadBarColors.BgCard,
        title = { Text("${item.rarity.titleTr.uppercase()} EKİPMAN!", color = item.rarity.color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.name, color = DeadBarColors.TextPrimary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Slot: ${item.slot.titleTr}", color = DeadBarColors.TextSecondary, fontSize = 12.sp)
                Text(formatGearStats(item), color = DeadBarColors.Amber, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = item.rarity.color, contentColor = Color.Black)) {
                Text("DEPOYA AL", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }
    )
}
