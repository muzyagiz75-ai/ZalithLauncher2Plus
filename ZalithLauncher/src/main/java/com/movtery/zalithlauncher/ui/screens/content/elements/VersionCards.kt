/*
 * Mahirinmekan-client
 * Based on Zalith Launcher 2 (GPL-3.0). This is an unofficial modified version.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.ui.screens.content.elements

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

/**
 * Oyunun kendi jar dosyasındaki ana menü panorama görselini okur.
 * Görsel uygulamaya gömülmez; yalnızca kullanıcının cihazına indirdiği oyun dosyasından okunur.
 */
private object PanoramaCache {
    // Sırayla denenir: ana menü panoraması, sonra oyunun kendi blok/menü dokuları
    private val ENTRIES = listOf(
        "assets/minecraft/textures/gui/title/background/panorama_0.png",
        "assets/minecraft/textures/gui/title/background/panorama_1.png",
        "assets/minecraft/textures/gui/title/background/panorama_2.png",
        "assets/minecraft/textures/gui/title/background/panorama_3.png",
        "assets/minecraft/textures/block/grass_block_side.png",
        "assets/minecraft/textures/block/dirt.png",
        "assets/minecraft/textures/block/stone.png",
    )
    private val cache = LruCache<String, Bitmap>(12)
    private val missing = HashSet<String>()

    @Synchronized
    fun get(jar: File): Bitmap? {
        val key = jar.absolutePath
        cache.get(key)?.let { return it }
        if (key in missing) return null

        val bitmap = runCatching {
            ZipFile(jar).use { zip ->
                val entry = ENTRIES.firstNotNullOfOrNull { zip.getEntry(it) }
                if (entry == null) {
                    null
                } else {
                    zip.getInputStream(entry).use { input ->
                        val decoded = BitmapFactory.decodeStream(input)
                        // Küçük dokular (16x16) kart boyutuna keskin şekilde büyütülür
                        if (decoded != null && decoded.width < 128) {
                            Bitmap.createScaledBitmap(decoded, 512, 512, false)
                        } else {
                            decoded
                        }
                    }
                }
            }
        }.getOrNull()

        if (bitmap != null) cache.put(key, bitmap) else missing.add(key)
        return bitmap
    }
}

/**
 * Sürümün jar dosyasını bulur. Mod yükleyicili sürümlerde kendi jar'ı yoksa,
 * temel Minecraft sürümünün jar dosyasına bakar.
 */
private fun findClientJar(version: Version): File? {
    val own = version.getClientJar()
    if (own.isFile) return own
    val mc = version.getVersionInfo()?.minecraftVersion ?: return null
    val base = File(File(version.getVersionsFolder(), mc), "$mc.jar")
    return base.takeIf { it.isFile }
}

/**
 * Panorama görseli bulunamazsa kullanılan, sürüme göre seçilen renk geçişi.
 */
private fun themeColors(mcVersion: String): Pair<Color, Color> {
    val minor = Regex("""^1\.(\d+)""").find(mcVersion)?.groupValues?.get(1)?.toIntOrNull()
        ?: return Color(0xFF3B1F4D) to Color(0xFF8A3FC9)

    return when {
        minor >= 21 -> Color(0xFF1D6B6B) to Color(0xFFC0713A)
        minor == 20 -> Color(0xFFD96B9A) to Color(0xFFF4A7C3)
        minor == 19 -> Color(0xFF02161A) to Color(0xFF0F5A63)
        minor >= 17 -> Color(0xFF3A4A5A) to Color(0xFF6C8BA3)
        minor >= 16 -> Color(0xFF3A0D0D) to Color(0xFFD6502A)
        minor >= 9 -> Color(0xFF1F4D2B) to Color(0xFF3FA957)
        else -> Color(0xFF4D3A1F) to Color(0xFFC98A2C)
    }
}

@Composable
fun VersionCard(
    version: Version,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null,
    onOpenFiles: (() -> Unit)? = null,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val jar = remember(version) { findClientJar(version) }
    val panorama by produceState<ImageBitmap?>(initialValue = null, jar) {
        value = jar?.let { file ->
            withContext(Dispatchers.IO) { PanoramaCache.get(file) }?.asImageBitmap()
        }
    }
    val mcVersion = remember(version) {
        version.getVersionInfo()?.minecraftVersion ?: version.getVersionName()
    }
    val loaderName = remember(version) {
        version.getVersionInfo()?.loaderInfo?.loader?.displayName?.takeIf { it.isNotBlank() }
    }
    val colors = remember(mcVersion) { themeColors(mcVersion) }

    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else if (selected) 1.02f else 1f,
        animationSpec = tween(150),
        label = "cardScale"
    )
    val accent by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(250),
        label = "cardAccent"
    )

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .border(BorderStroke(1.2.dp, com.movtery.zalithlauncher.ui.components.GlassRim), shape)
            .border(BorderStroke(2.dp, accent), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(colors.first, colors.second)))
        )
        panorama?.let { image ->
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(com.movtery.zalithlauncher.ui.components.GlassFill)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xAA000000))
                    )
                )
        )

        if (onOpenSettings != null || onOpenFiles != null) {
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .padding(6.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0x8C000000))
                        .clickable { menuOpen = true }
                        .padding(4.dp)
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (onOpenSettings != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.versions_manage_settings)) },
                            onClick = { menuOpen = false; onOpenSettings() }
                        )
                    }
                    if (onOpenFiles != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.version_card_files)) },
                            onClick = { menuOpen = false; onOpenFiles() }
                        )
                    }
                }
            }
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(10.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }

        if (loaderName != null) {
            Text(
                text = loaderName,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0x40FFFFFF))
                    .border(1.dp, com.movtery.zalithlauncher.ui.components.GlassRim, RoundedCornerShape(99.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = version.getVersionName(),
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mcVersion,
                color = Color(0xFFCFD3DA),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Ana ekranda gösterilen, sürümleri kart olarak listeleyen ızgara.
 * Bir karta dokunmak o sürümü seçer; sağdaki panel seçili sürümü gösterir.
 */
@Composable
fun VersionCardGrid(
    onNavigateToStats: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenVersionSettings: (Version) -> Unit = {},
    onOpenVersionFiles: (String) -> Unit = {},
) {
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    val current by VersionsManager.currentVersion.collectAsStateWithLifecycle()

    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.home_versions_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.home_versions_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(versions, key = { it.getVersionName() }) { version ->
                VersionCard(
                    version = version,
                    selected = current?.getVersionName() == version.getVersionName(),
                    onClick = { VersionsManager.saveVersion(version) },
                    onOpenSettings = { onOpenVersionSettings(version) },
                    onOpenFiles = { onOpenVersionFiles(version.getGameDir().absolutePath) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                )
            }
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(com.movtery.zalithlauncher.ui.components.GlassFill)
                        .border(1.2.dp, com.movtery.zalithlauncher.ui.components.GlassRim, RoundedCornerShape(16.dp))
                        .clickable(onClick = onNavigateToStats)
                        .padding(12.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(
                        text = stringResource(R.string.home_stats_card),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
