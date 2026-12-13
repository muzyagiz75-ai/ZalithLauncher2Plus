package com.movtery.zalithlauncher.game.download.assets

import java.io.File

/**
 * Oyunun options.txt dosyasına FPS dostu ayarlar yazar. Diğer ayarlara (FOV, tuşlar, ses vb.) dokunmaz.
 * Dosyanın yedeği options.txt.mahir.bak olarak alınır.
 * Bilinmeyen anahtarlar oyun tarafından yok sayılır, bu yüzden eski ve yeni sürümlerin
 * anahtarları birlikte yazılır.
 */
object OptimizedOptions {
    private val OPTIONS = linkedMapOf(
        "renderDistance" to "8",
        "simulationDistance" to "6",
        "graphicsMode" to "0",
        "fancyGraphics" to "false",
        "particles" to "2",
        "entityShadows" to "false",
        "ao" to "false",
        "biomeBlendRadius" to "0",
        "mipmapLevels" to "0",
        "entityDistanceScaling" to "0.5",
        "enableVsync" to "false",
        "cloudRenderMode" to "\"off\"",
        "renderClouds" to "\"false\"",
        "menuBackgroundBlurriness" to "0",
        "bobView" to "false",
    )

    /** @return değiştirilen/eklenen ayar sayısı */
    fun apply(gameDir: File): Int {
        val file = File(gameDir, "options.txt")
        val lines = if (file.exists()) {
            file.copyTo(File(gameDir, "options.txt.mahir.bak"), overwrite = true)
            file.readLines().toMutableList()
        } else {
            mutableListOf()
        }

        var changed = 0
        for ((key, value) in OPTIONS) {
            val index = lines.indexOfFirst { it.startsWith("$key:") }
            val newLine = "$key:$value"
            if (index >= 0) {
                if (lines[index] != newLine) {
                    lines[index] = newLine
                    changed++
                }
            } else {
                lines.add(newLine)
                changed++
            }
        }
        gameDir.mkdirs()
        file.writeText(lines.joinToString("\n") + "\n")
        return changed
    }
}
