/*
 * Blanc Client
 * OneClient-style premium landscape launcher UI: Home, Versions, Browse, Stats.
 *
 * Banners: drop images into res/drawable named banner_<mc version with underscores>
 * (e.g. banner_26_2.jpg, banner_1_21_11.jpg, banner_1_21.jpg). The exact version is tried first,
 * then major.minor, then the older built-in artwork.
 */

package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.navigateTo
import com.movtery.zalithlauncher.ui.screens.removeAndNavigateTo
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel

private val OcBg = Color(0xFF0B1020)
private val OcPanel = Color(0xFF131A2C)
private val OcPanelStroke = Color(0x33FFFFFF)
private val OcAccent = Color(0xFF3347FF)
private val OcText = Color(0xFFE6E9FF)
private val OcMuted = Color(0xFF8E96B8)

private enum class OcTab(val label: String) {
    HOME("Home"), VERSIONS("Versions"), BROWSE("Browse"), STATS("Stats")
}

/** Resolves the banner for a version, preferring user supplied banner_* drawables. */
@Composable
private fun bannerFor(version: Version?): Int {
    val ctx = LocalContext.current
    return remember(version?.getVersionName()) {
        val mc = version?.getVersionInfo()?.minecraftVersion ?: version?.getVersionName().orEmpty()
        val full = mc.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val majorMinor = full.split("_").take(2).joinToString("_")
        val names = listOf("banner_$full", "banner_$majorMinor", "banner_default")
        var id = 0
        for (n in names) {
            id = ctx.resources.getIdentifier(n, "drawable", ctx.packageName)
            if (id != 0) break
        }
        if (id != 0) id else getHeroArtForVersion(version)
    }
}

private fun Version.loaderName(): String =
    getVersionInfo()?.loaderInfo?.loader?.displayName?.takeIf { it.isNotBlank() } ?: "Vanilla"

private fun Version.mcName(): String =
    getVersionInfo()?.minecraftVersion?.takeIf { it.isNotBlank() } ?: getVersionName()

@Composable
fun OneClientScreen(
    backStackViewModel: ScreenBackStackViewModel,
    navigateToVersions: (Version) -> Unit,
    onLaunchGame: (Version?) -> Unit,
) {
    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) { _ ->
        val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
        val current by VersionsManager.currentVersion.collectAsStateWithLifecycle()
        val all by VersionsManager.versions.collectAsStateWithLifecycle()
        var tab by rememberSaveable { mutableStateOf(OcTab.HOME) }
        val selected = current ?: all.firstOrNull()

        Box(Modifier.fillMaxSize().background(OcBg)) {
            Crossfade(targetState = bannerFor(selected), label = "banner") { res ->
                Image(
                    painter = painterResource(res),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            // Scrim: heavier on Versions/Browse/Stats so panels stay readable.
            val scrim = if (tab == OcTab.HOME) 0.30f else 0.78f
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(OcBg.copy(alpha = scrim + 0.1f), OcBg.copy(alpha = scrim), OcBg.copy(alpha = if (tab == OcTab.HOME) 0.85f else 0.95f))
                    )
                )
            )

            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                OcTopBar(
                    tab = tab,
                    onTab = { tab = it },
                    username = account?.username ?: "Player",
                    onSettings = {
                        backStackViewModel.mainScreen.removeAndNavigateTo(
                            removes = backStackViewModel.clearBeforeNavKeys,
                            screenKey = backStackViewModel.settingsScreen
                        )
                    },
                    onAccount = { backStackViewModel.mainScreen.navigateTo(NormalNavKey.AccountManager()) }
                )
                Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 28.dp)) {
                    when (tab) {
                        OcTab.HOME -> OcHome(
                            selected = selected,
                            all = all,
                            onPick = { VersionsManager.saveVersion(it) },
                            onLaunch = { onLaunchGame(selected) },
                            onTune = { selected?.let(navigateToVersions) },
                            onGrid = { tab = OcTab.VERSIONS }
                        )
                        OcTab.VERSIONS -> OcVersions(
                            selected = selected,
                            all = all,
                            onPick = { VersionsManager.saveVersion(it) },
                            onLaunch = { onLaunchGame(selected) },
                            onView = { selected?.let(navigateToVersions) },
                            onBack = { tab = OcTab.HOME }
                        )
                        OcTab.BROWSE -> OcBrowse(
                            selected = selected,
                            onOpen = { target -> backStackViewModel.navigateToDownload(target) },
                            vm = backStackViewModel,
                            onBack = { tab = OcTab.HOME }
                        )
                        OcTab.STATS -> OcStats(
                            versions = all.size,
                            username = account?.username ?: "Player",
                            current = selected,
                            onBack = { tab = OcTab.HOME }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OcTopBar(
    tab: OcTab,
    onTab: (OcTab) -> Unit,
    username: String,
    onSettings: () -> Unit,
    onAccount: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 28.dp)) {
        Text(
            "BLANC CLIENT",
            color = OcText, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp,
            modifier = Modifier.align(Alignment.CenterStart)
        )
        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            OcTab.entries.forEach { t ->
                val active = t == tab
                Column(
                    Modifier.clickable { onTab(t) }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        t.label,
                        color = if (active) OcText else OcMuted,
                        fontSize = 16.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.width(22.dp).height(2.dp)
                            .background(if (active) OcAccent else Color.Transparent, RoundedCornerShape(1.dp))
                    )
                }
            }
        }
        Row(
            Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OcRoundButton("⚙", onSettings)
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(OcAccent).clickable(onClick = onAccount),
                contentAlignment = Alignment.Center
            ) {
                Text(username.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun OcRoundButton(glyph: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(OcPanel.copy(alpha = 0.7f))
            .border(BorderStroke(1.dp, OcPanelStroke), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(glyph, color = OcText, fontSize = 18.sp) }
}

@Composable
private fun OcPrimaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(46.dp).clip(RoundedCornerShape(10.dp)).background(OcAccent).clickable(onClick = onClick)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun OcGhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(46.dp).clip(RoundedCornerShape(10.dp)).background(OcPanel.copy(alpha = 0.6f))
            .border(BorderStroke(1.dp, OcPanelStroke), RoundedCornerShape(10.dp)).clickable(onClick = onClick)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = OcText, fontSize = 16.sp) }
}

@Composable
private fun OcChip(text: String) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(Color(0x55FFFFFF).copy(alpha = 0.18f))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) { Text(text, color = OcText, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun OcVersionCard(version: Version, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.aspectRatio(1.9f).clip(shape)
            .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) OcAccent else OcPanelStroke), shape)
            .clickable(onClick = onClick)
    ) {
        Image(painterResource(bannerFor(version)), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))))
        Box(Modifier.padding(10.dp).align(Alignment.TopStart)) { OcChip(version.loaderName()) }
        Text(
            version.mcName(),
            color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
        )
    }
}

@Composable
private fun OcEmpty(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = OcMuted, fontSize = 16.sp)
    }
}

// ---------------------------------------------------------------- Home

@Composable
private fun OcHome(
    selected: Version?,
    all: List<Version>,
    onPick: (Version) -> Unit,
    onLaunch: () -> Unit,
    onTune: () -> Unit,
    onGrid: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
        Text(
            selected?.mcName()?.let { "$it ${selected.loaderName()}" } ?: "No version installed",
            color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Black, maxLines = 1
        )
        Text(
            selected?.getVersionName() ?: "Open Versions to install one",
            color = OcMuted, fontSize = 18.sp, modifier = Modifier.padding(top = 2.dp)
        )
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OcPrimaryButton("Launch", onClick = onLaunch)
            if (selected != null) OcRoundButton("☰", onTune)
        }
        Spacer(Modifier.height(22.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp)
        ) {
            items(all.take(6), key = { it.getVersionName() }) { v ->
                OcVersionCard(
                    v, selected?.getVersionName() == v.getVersionName(),
                    Modifier.width(250.dp)
                ) { onPick(v) }
            }
            item {
                Box(
                    Modifier.width(70.dp).fillMaxHeight().aspectRatio(0.45f)
                        .clip(RoundedCornerShape(14.dp)).background(OcPanel.copy(alpha = 0.7f))
                        .border(BorderStroke(1.dp, OcPanelStroke), RoundedCornerShape(14.dp))
                        .clickable(onClick = onGrid),
                    contentAlignment = Alignment.Center
                ) { Text("▓", color = OcText, fontSize = 26.sp) }
            }
        }
    }
}

// ---------------------------------------------------------------- Versions

@Composable
private fun OcVersions(
    selected: Version?,
    all: List<Version>,
    onPick: (Version) -> Unit,
    onLaunch: () -> Unit,
    onView: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text("← Back to Home", color = OcText, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onBack))
        Text("Versions", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
        Spacer(Modifier.height(10.dp))
        if (all.isEmpty()) {
            OcEmpty("No versions installed yet. Use Browse to download one.")
            return
        }
        Row(Modifier.fillMaxSize().padding(bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(2f).fillMaxHeight()
            ) {
                items(all, key = { it.getVersionName() }) { v ->
                    OcVersionCard(v, selected?.getVersionName() == v.getVersionName()) { onPick(v) }
                }
            }
            if (selected != null) {
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(shape).background(OcPanel.copy(alpha = 0.85f))
                        .border(BorderStroke(1.dp, OcPanelStroke), shape).padding(12.dp)
                ) {
                    Image(
                        painterResource(bannerFor(selected)), null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1.9f).clip(RoundedCornerShape(10.dp))
                    )
                    Text(
                        selected.getVersionName(), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 12.dp)
                    )
                    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OcChip(selected.loaderName()); OcChip(selected.mcName())
                    }
                    Text(selected.getVersionSummary(), color = OcMuted, fontSize = 14.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OcPrimaryButton("Launch", Modifier.weight(1f), onLaunch)
                        OcGhostButton("View →", Modifier.weight(1f), onView)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Browse

@Composable
private fun OcBrowse(
    selected: Version?,
    onOpen: (com.movtery.zalithlauncher.ui.screens.TitledNavKey?) -> Unit,
    vm: ScreenBackStackViewModel,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text("← Back to Home", color = OcText, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onBack))
        Text("Browse", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
        Text(
            "for ${selected?.getVersionName() ?: "any version"}",
            color = OcMuted, fontSize = 16.sp
        )
        Spacer(Modifier.height(20.dp))
        val categories = listOf(
            "Mods" to vm.downloadModScreen,
            "Modpacks" to vm.downloadModPackScreen,
            "Resource Packs" to vm.downloadResourcePackScreen,
            "Shaders" to vm.downloadShadersScreen,
            "Worlds" to vm.downloadSavesScreen,
            "Game Versions" to vm.downloadGameScreen,
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().padding(bottom = 22.dp)
        ) {
            items(categories) { (label, target) ->
                val shape = RoundedCornerShape(14.dp)
                Box(
                    Modifier.height(110.dp).clip(shape).background(OcPanel.copy(alpha = 0.85f))
                        .border(BorderStroke(1.dp, OcPanelStroke), shape)
                        .clickable { onOpen(target) },
                    contentAlignment = Alignment.Center
                ) { Text(label, color = OcText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

// ---------------------------------------------------------------- Stats

@Composable
private fun OcStats(versions: Int, username: String, current: Version?, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("← Back to Home", color = OcText, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onBack))
        Text("Stats", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(
                "Player" to username,
                "Installed versions" to versions.toString(),
                "Selected" to (current?.mcName() ?: "-")
            ).forEach { (k, v) ->
                val shape = RoundedCornerShape(14.dp)
                Column(
                    Modifier.weight(1f).clip(shape).background(OcPanel.copy(alpha = 0.85f))
                        .border(BorderStroke(1.dp, OcPanelStroke), shape).padding(20.dp)
                ) {
                    Text(k, color = OcMuted, fontSize = 14.sp)
                    Text(v, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
