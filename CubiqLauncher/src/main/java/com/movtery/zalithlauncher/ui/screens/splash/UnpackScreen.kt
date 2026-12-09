/*
 * Cubiq Launcher
 * Minecraft PC Launcher Initial Unpack & Dependencies Screen
 */

package com.movtery.zalithlauncher.ui.screens.splash

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.components.InstallableItem
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.screens.content.OcAccent
import com.movtery.zalithlauncher.ui.screens.content.OcBg
import com.movtery.zalithlauncher.ui.screens.content.OcMuted
import com.movtery.zalithlauncher.ui.screens.content.OcPanel
import com.movtery.zalithlauncher.ui.screens.content.OcPanelStroke
import com.movtery.zalithlauncher.ui.screens.content.OcScaled
import com.movtery.zalithlauncher.ui.screens.content.OcText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.viewmodel.SplashBackStackViewModel

@Composable
fun UnpackScreen(
    items: List<InstallableItem>,
    screenViewModel: SplashBackStackViewModel,
    onAgreeClick: () -> Unit = {}
) {
    BaseScreen(
        screenKey = NormalNavKey.UnpackDeps,
        currentKey = screenViewModel.splashScreen.currentKey
    ) { _ ->
        var installing by remember { mutableStateOf(false) }

        OcScaled {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF1B2A5E), OcPanel, OcBg)))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.displayCutout)
                        .padding(horizontal = 32.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(0.9f).fillMaxHeight(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "BLANC CLIENT",
                            color = OcText, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            if (installing) "Setting things up" else "Let's get you ready",
                            color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold, lineHeight = 46.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (installing)
                                "Unpacking Java runtimes, libraries and native files. This only happens once."
                            else
                                "Blanc Client needs to unpack Java runtimes (8, 17, 21), libraries and native files before you can play.",
                            color = OcMuted, fontSize = 16.sp, lineHeight = 22.sp
                        )
                        Spacer(Modifier.height(26.dp))
                        Box(
                            modifier = Modifier
                                .width(260.dp)
                                .height(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (installing) OcPanel else OcAccent)
                                .clickable(enabled = !installing) {
                                    installing = true
                                    onAgreeClick()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (installing) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White, strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("Installing...", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                Text("Install & Play", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1.1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(items) { item ->
                            SetupTaskItem(item = item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupTaskItem(
    item: InstallableItem,
    modifier: Modifier = Modifier
) {
    val state by item.state.collectAsStateWithLifecycle()
    val message by item.task.taskMessage.collectAsStateWithLifecycle()

    val borderColor = when (state) {
        InstallableItem.State.FINISHED -> Color(0xFF3DDC84)
        InstallableItem.State.RUNNING -> OcAccent
        else -> OcPanelStroke
    }

    val itemNameLower = item.name.lowercase()
    val iconRes = when {
        itemNameLower.contains("internal") || itemNameLower.contains("java") || itemNameLower.contains("jre") -> R.drawable.ic_java
        itemNameLower.contains("authlib") -> R.drawable.ic_shield_auth
        itemNameLower.contains("cacio") -> R.drawable.ic_display_gui
        itemNameLower.contains("jna") || itemNameLower.contains("native") -> R.drawable.ic_chip_native
        else -> R.drawable.img_minecraft
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(OcPanel)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(painter = painterResource(iconRes), contentDescription = item.name, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f).animateContentSize()) {
            Text(item.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            item.summary?.let {
                Text(it, color = OcMuted, fontSize = 13.sp, maxLines = 1)
            }
            if (state == InstallableItem.State.RUNNING) {
                message?.let { Text(it, color = Color(0xFF8FA0FF), fontSize = 12.sp, maxLines = 1) }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = OcAccent,
                    trackColor = Color(0x33FFFFFF)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        when (state) {
            InstallableItem.State.NOT_STARTED -> Icon(painterResource(R.drawable.ic_folder_zip_outlined), null, tint = OcMuted, modifier = Modifier.size(22.dp))
            InstallableItem.State.PENDING -> Icon(painterResource(R.drawable.ic_update), null, tint = Color(0xFFFFB84D), modifier = Modifier.size(22.dp))
            InstallableItem.State.RUNNING -> CircularProgressIndicator(modifier = Modifier.size(22.dp), color = OcAccent, strokeWidth = 2.dp)
            InstallableItem.State.FINISHED -> Icon(painterResource(R.drawable.ic_check), null, tint = Color(0xFF3DDC84), modifier = Modifier.size(24.dp))
            else -> {}
        }
    }
}
