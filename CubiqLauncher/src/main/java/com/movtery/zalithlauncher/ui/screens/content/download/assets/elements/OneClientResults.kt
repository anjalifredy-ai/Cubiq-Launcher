/*
 * Blanc Client
 * OneClient-style search results: 3-column asset cards with a numbered pager.
 */

package com.movtery.zalithlauncher.ui.screens.content.download.assets.elements

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.game.download.assets.platform.Platform
import com.movtery.zalithlauncher.game.download.assets.platform.PlatformClasses
import com.movtery.zalithlauncher.game.download.assets.utils.getMcmodTitle
import com.movtery.zalithlauncher.game.version.mod.InstalledMod
import com.movtery.zalithlauncher.ui.screens.content.OcAccent
import com.movtery.zalithlauncher.ui.screens.content.OcMuted
import com.movtery.zalithlauncher.ui.screens.content.OcPanel
import com.movtery.zalithlauncher.ui.screens.content.OcPanelStroke
import com.movtery.zalithlauncher.ui.screens.content.OcText
import com.movtery.zalithlauncher.utils.formatNumberByLocale

@Composable
fun OcResultGrid(
    modifier: Modifier = Modifier,
    classes: PlatformClasses,
    searchState: SearchAssetsState,
    onReload: () -> Unit,
    onPreviousPage: (pageNumber: Int) -> Unit,
    onNextPage: (pageNumber: Int, isLastPage: Boolean) -> Unit,
    onNavigatePage: (Int) -> Unit,
    swapToDownload: (Platform, projectId: String, iconUrl: String?) -> Unit,
    installedInfo: ((Platform, projectId: String) -> InstalledMod?)? = null,
) {
    when (searchState) {
        is SearchAssetsState.Searching -> {
            Box(modifier, contentAlignment = Alignment.Center) {
                Text("Searching…", color = OcMuted, fontSize = 16.sp)
            }
        }
        is SearchAssetsState.Error -> {
            Box(modifier.clickable(onClick = onReload), contentAlignment = Alignment.Center) {
                Text("Could not load results. Tap to retry.", color = OcMuted, fontSize = 16.sp)
            }
        }
        is SearchAssetsState.Success -> {
            val page = searchState.page
            val context = LocalContext.current
            Column(modifier) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(page.data) { (item, mcmod) ->
                        val platform = remember(item) { item.platform() }
                        val title = remember(item) { item.platformTitle() }
                        val description = remember(item) { item.platformDescription() }
                        val iconUrl = remember(item) { item.platformIconUrl() }
                        val author = remember(item) { item.platformAuthor() }
                        val downloads = remember(item) { item.platformDownloadCount() }
                        val installed = installedInfo?.invoke(platform, item.platformId()) != null
                        OcAssetCard(
                            title = mcmod.getMcmodTitle(title, context),
                            author = author,
                            platformName = platform.displayName,
                            description = description,
                            iconUrl = iconUrl,
                            downloads = downloads,
                            installed = installed,
                            onClick = { swapToDownload(platform, item.platformId(), iconUrl) }
                        )
                    }
                }
                OcPager(
                    pageNumber = page.pageNumber,
                    totalPage = page.totalPage,
                    isLastPage = page.isLastPage,
                    onPrevious = { onPreviousPage(page.pageNumber) },
                    onNext = { onNextPage(page.pageNumber, page.isLastPage) },
                    onNavigate = onNavigatePage
                )
            }
        }
    }
}

@Composable
private fun OcAssetCard(
    title: String,
    author: String?,
    platformName: String,
    description: String,
    iconUrl: String?,
    downloads: Long,
    installed: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(OcPanel.copy(alpha = 0.92f))
            .border(BorderStroke(1.dp, OcPanelStroke), shape).clickable(onClick = onClick)
    ) {
        Box(
            Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .background(Color(0xFF1B2440)),
            contentAlignment = Alignment.Center
        ) {
            AssetsIcon(
                modifier = Modifier.blur(24.dp),
                size = 150.dp,
                iconUrl = iconUrl
            )
            Box(Modifier.fillMaxSize().background(Color(0x77000000)))
            AssetsIcon(
                modifier = Modifier.clip(RoundedCornerShape(12.dp)),
                size = 56.dp,
                iconUrl = iconUrl
            )
        }
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!author.isNullOrBlank()) {
                Text("by $author \u00b7 $platformName", color = OcMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(description, color = OcMuted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("↓ " + formatNumberByLocale(context, downloads), color = OcMuted, fontSize = 12.sp)
                if (installed) {
                    Box(Modifier.clip(RoundedCornerShape(50)).background(OcAccent.copy(alpha = 0.25f)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                        Text("Installed", color = OcText, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun OcPager(
    pageNumber: Int,
    totalPage: Int,
    isLastPage: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onNavigate: (Int) -> Unit,
) {
    val last = totalPage.coerceAtLeast(pageNumber)
    val numbers = remember(pageNumber, last) {
        buildList {
            add(1)
            for (n in (pageNumber - 1)..(pageNumber + 1)) if (n in 2 until last) add(n)
            if (last > 1) add(last)
        }.distinct()
    }
    Row(
        Modifier.fillMaxWidth().padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PagerButton("←", enabled = pageNumber > 1, active = false, onClick = onPrevious)
        var prev = 0
        numbers.forEach { n ->
            if (prev != 0 && n - prev > 1) Text("…", color = OcMuted, modifier = Modifier.width(18.dp))
            PagerButton(n.toString(), enabled = true, active = n == pageNumber) { onNavigate(n) }
            prev = n
        }
        PagerButton("→", enabled = !isLastPage, active = false, onClick = onNext)
    }
}

@Composable
private fun PagerButton(text: String, enabled: Boolean, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.size(38.dp).clip(shape)
            .background(if (active) OcAccent.copy(alpha = 0.25f) else OcPanel.copy(alpha = 0.85f))
            .border(BorderStroke(1.dp, if (active) OcAccent else OcPanelStroke), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (enabled) OcText else OcMuted.copy(alpha = 0.4f), fontSize = 14.sp)
    }
}
