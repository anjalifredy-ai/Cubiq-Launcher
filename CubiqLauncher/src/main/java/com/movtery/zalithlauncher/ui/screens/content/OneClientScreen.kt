/*
 * Blanc Client
 * OneClient-style premium landscape launcher UI: Home, Versions, Browse, Stats.
 *
 * Banners: drop images into res/drawable named banner_<mc version with underscores>
 * (e.g. banner_26_2.jpg, banner_1_21_11.jpg, banner_1_21.jpg). The exact version is tried first,
 * then major.minor, then banner_default, then the older built-in artwork.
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
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.game.versioninfo.MinecraftVersion
import com.movtery.zalithlauncher.game.versioninfo.MinecraftVersions
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.addIfEmpty
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel

internal val OcBg = Color(0xFF0B1020)
internal val OcPanel = Color(0xFF131A2C)
internal val OcPanelStroke = Color(0x33FFFFFF)
internal val OcAccent = Color(0xFF3347FF)
internal val OcText = Color(0xFFE6E9FF)
internal val OcMuted = Color(0xFF8E96B8)

/** The design is drawn for a desktop-sized window; a phone in landscape is much shorter, so scale it down. */
private const val OC_SCALE = 0.72f

@Composable
internal fun OcScaled(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density * OC_SCALE, d.fontScale)) {
        content()
    }
}

internal object OneClientNav {
    var tab by mutableStateOf(OcTab.HOME)
}

internal enum class OcTab(val label: String) {
    HOME("Home"), VERSIONS("Versions"), BROWSE("Browse"), STATS("Stats")
}

/** One card: either an installed version, or a Minecraft release that can be downloaded. */
private data class OcEntry(val mc: String, val installed: Version?) {
    val key: String get() = "$mc|${installed?.getVersionName().orEmpty()}"
}

private fun heroFallback(mc: String): Int = when {
    mc.startsWith("26") -> R.drawable.img_hero_26_3
    mc.contains("1.21") -> R.drawable.img_mc_hero_1_21
    mc.contains("1.20") -> R.drawable.img_mc_hero_1_20
    mc.contains("1.19") -> R.drawable.img_mc_hero_1_19
    mc.contains("1.18") || mc.contains("1.17") -> R.drawable.img_mc_hero_1_18
    mc.contains("1.16") -> R.drawable.img_mc_hero_1_16
    mc.contains("1.15") || mc.contains("1.14") -> R.drawable.img_mc_hero_1_14
    mc.contains("1.13") -> R.drawable.img_mc_hero_1_13
    else -> R.drawable.img_mc_hero_latest
}

/** Resolves the banner for a Minecraft version, preferring user supplied banner_* drawables. */
@Composable
private fun bannerFor(mc: String): Int {
    val ctx = LocalContext.current
    return remember(mc) {
        val full = mc.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val majorMinor = full.split("_").take(2).joinToString("_")
        var id = 0
        for (n in listOf("banner_$full", "banner_$majorMinor", "banner_default")) {
            id = ctx.resources.getIdentifier(n, "drawable", ctx.packageName)
            if (id != 0) break
        }
        if (id != 0) id else heroFallback(mc)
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
        val available by MinecraftVersions.allVersions.collectAsStateWithLifecycle()
        var tab by OneClientNav::tab
        var picked by rememberSaveable { mutableStateOf<String?>(null) }

        LaunchedEffect(Unit) { runCatching { MinecraftVersions.refreshVersions(force = false) } }

        val entries = remember(all, available) {
            val installed = all.map { OcEntry(it.mcName(), it) }
            val have = installed.map { it.mc }.toSet()
            val extra = available
                .filter { it.type == MinecraftVersion.Type.Release }
                .map { it.version.id }
                .filter { it !in have }
                .take(12)
                .map { OcEntry(it, null) }
            installed + extra
        }
        val selected: OcEntry? = entries.firstOrNull { it.key == picked }
            ?: entries.firstOrNull { it.installed != null && it.installed.getVersionName() == current?.getVersionName() }
            ?: entries.firstOrNull()

        val pick: (OcEntry) -> Unit = { e ->
            picked = e.key
            e.installed?.let { VersionsManager.saveVersion(it) }
        }
        val create: (String?) -> Unit = { mc ->
            val g = backStackViewModel.downloadGameScreen
            g.backStack.addIfEmpty(NormalNavKey.DownloadGame.SelectGameVersion)
            if (mc != null) g.navigateTo(NormalNavKey.DownloadGame.Addons(mc))
            backStackViewModel.navigateToDownload(g)
        }
        val primary: () -> Unit = {
            val inst = selected?.installed
            if (inst != null) onLaunchGame(inst) else create(selected?.mc)
        }

        OcScaled {
            Box(Modifier.fillMaxSize().background(OcBg)) {
                Crossfade(targetState = bannerFor(selected?.mc ?: ""), label = "banner") { res ->
                    Image(
                        painter = painterResource(res),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                val home = tab == OcTab.HOME
                val scrim = if (home) 0.25f else 0.80f
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(
                                OcBg.copy(alpha = scrim + 0.15f),
                                OcBg.copy(alpha = scrim),
                                OcBg.copy(alpha = if (home) 0.88f else 0.96f)
                            )
                        )
                    )
                )

                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
                    OcTopBar(
                        tab = tab,
                        onTab = { t ->
                            if (t == OcTab.BROWSE) backStackViewModel.navigateToDownload() else tab = t
                        },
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
                                entries = entries,
                                onPick = pick,
                                onPrimary = primary,
                                onTune = { selected?.installed?.let(navigateToVersions) },
                                onGrid = { tab = OcTab.VERSIONS }
                            )
                            OcTab.VERSIONS -> OcVersions(
                                selected = selected,
                                entries = entries,
                                onPick = pick,
                                onPrimary = primary,
                                onCreate = { create(null) },
                                onView = { selected?.installed?.let(navigateToVersions) },
                                onBack = { tab = OcTab.HOME }
                            )
                            OcTab.BROWSE -> Box(Modifier.fillMaxSize())
                            OcTab.STATS -> OcStats(
                                versions = all.size,
                                username = account?.username ?: "Player",
                                current = current,
                                onBack = { tab = OcTab.HOME }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OcTopBar(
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
internal fun OcRoundButton(glyph: String, onClick: () -> Unit) {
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
internal fun OcChip(text: String) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(Color(0x2EFFFFFF))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) { Text(text, color = OcText, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun OcVersionCard(entry: OcEntry, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.aspectRatio(1.9f).clip(shape)
            .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) OcAccent else OcPanelStroke), shape)
            .clickable(onClick = onClick)
    ) {
        Image(painterResource(bannerFor(entry.mc)), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))))
        Box(Modifier.padding(10.dp).align(Alignment.TopStart)) {
            OcChip(entry.installed?.loaderName() ?: "Download")
        }
        Text(
            entry.mc,
            color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
        )
    }
}

// ---------------------------------------------------------------- Home

@Composable
private fun OcHome(
    selected: OcEntry?,
    entries: List<OcEntry>,
    onPick: (OcEntry) -> Unit,
    onPrimary: () -> Unit,
    onTune: () -> Unit,
    onGrid: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
        Text(
            selected?.let { e -> e.mc + (e.installed?.let { " " + it.loaderName() } ?: "") } ?: "Loading versions…",
            color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Black, maxLines = 1
        )
        Text(
            selected?.installed?.getVersionName() ?: "Not installed yet",
            color = OcMuted, fontSize = 18.sp, modifier = Modifier.padding(top = 2.dp)
        )
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OcPrimaryButton(if (selected?.installed != null) "Launch" else "Create instance", onClick = onPrimary)
            if (selected?.installed != null) OcRoundButton("☰", onTune)
        }
        Spacer(Modifier.height(22.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp)
        ) {
            items(entries.take(10), key = { it.key }) { e ->
                OcVersionCard(e, selected?.key == e.key, Modifier.width(240.dp)) { onPick(e) }
            }
            item {
                Box(
                    Modifier.width(60.dp).height(126.dp)
                        .clip(RoundedCornerShape(14.dp)).background(OcPanel.copy(alpha = 0.7f))
                        .border(BorderStroke(1.dp, OcPanelStroke), RoundedCornerShape(14.dp))
                        .clickable(onClick = onGrid),
                    contentAlignment = Alignment.Center
                ) { Text("▓", color = OcText, fontSize = 24.sp) }
            }
        }
    }
}

// ---------------------------------------------------------------- Versions

@Composable
private fun OcVersions(
    selected: OcEntry?,
    entries: List<OcEntry>,
    onPick: (OcEntry) -> Unit,
    onPrimary: () -> Unit,
    onCreate: () -> Unit,
    onView: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text("← Back to Home", color = OcText, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onBack))
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Versions", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            OcGhostButton("\uFF0B New instance", onClick = onCreate)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxSize().padding(bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(2f).fillMaxHeight()
            ) {
                items(entries, key = { it.key }) { e ->
                    OcVersionCard(e, selected?.key == e.key) { onPick(e) }
                }
            }
            if (selected != null) {
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(shape).background(OcPanel.copy(alpha = 0.85f))
                        .border(BorderStroke(1.dp, OcPanelStroke), shape).padding(12.dp)
                ) {
                    Image(
                        painterResource(bannerFor(selected.mc)), null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1.9f).clip(RoundedCornerShape(10.dp))
                    )
                    Text(
                        selected.installed?.getVersionName() ?: ("Minecraft " + selected.mc),
                        color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 12.dp)
                    )
                    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OcChip(selected.installed?.loaderName() ?: "Not installed")
                        OcChip(selected.mc)
                    }
                    Text(
                        selected.installed?.getVersionSummary() ?: "Create an instance to download and play this version.",
                        color = OcMuted, fontSize = 14.sp, maxLines = 4, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OcPrimaryButton(if (selected.installed != null) "Launch" else "Create instance", Modifier.weight(1f), onPrimary)
                        if (selected.installed != null) OcGhostButton("View →", Modifier.weight(1f), onView)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Stats

@Composable
private fun OcStats(versions: Int, username: String, current: Version?, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("← Back to Home", color = OcText, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onBack))
        Text("Stats", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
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
