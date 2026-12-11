package com.movtery.zalithlauncher.game.download.assets

import android.content.Context
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.download.assets.platform.Platform
import com.movtery.zalithlauncher.game.download.assets.platform.PlatformReleaseType
import com.movtery.zalithlauncher.game.download.assets.platform.PlatformVersion
import com.movtery.zalithlauncher.game.download.assets.platform.getVersions
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel
import java.io.File

/**
 * "FPS Boost": seçili Fabric sürümüne bilinen performans modlarını Modrinth'ten kurar.
 * Modlar uygulamaya gömülmez; kullanıcı isteyince, kendi sürümü için resmi kaynaktan indirilir.
 */
object FpsBoost {
    /** Modrinth proje adı ve mods klasöründe aranacak dosya adı öneki */
    private val MODS = listOf(
        "fabric-api" to "fabric-api",
        "sodium" to "sodium",
        "lithium" to "lithium",
        "ferrite-core" to "ferritecore",
        "entityculling" to "entityculling",
        "immediatelyfast" to "immediatelyfast",
        "modernfix" to "modernfix",
    )

    fun isSupported(version: Version): Boolean =
        version.getVersionInfo()?.loaderInfo?.loader == ModLoader.FABRIC

    private fun isAlreadyInstalled(modsDir: File, token: String): Boolean {
        val regex = Regex("^" + Regex.escape(token) + "-(fabric-)?(mc)?\\d")
        return modsDir.listFiles()?.any { file ->
            file.isFile && regex.containsMatchIn(file.name.lowercase())
        } == true
    }

    suspend fun install(
        context: Context,
        version: Version,
        submitError: (ErrorViewModel.ThrowableMessage) -> Unit
    ) {
        val mcVersion = version.getVersionInfo()?.minecraftVersion ?: return
        val modsDir = File(version.getGameDir(), VersionFolders.MOD.folderName)
        val problems = mutableListOf<String>()

        MODS.forEach { (slug, token) ->
            //Zaten kuruluysa atla; aynı modun iki sürümü oyunu çökertir
            if (isAlreadyInstalled(modsDir, token)) return@forEach

            try {
                @Suppress("UNCHECKED_CAST")
                val all = getVersions(projectID = slug, platform = Platform.MODRINTH) as List<PlatformVersion>

                val candidates = all
                    .mapNotNull { v -> runCatching { if (v.initFile(slug)) v else null }.getOrNull() }
                    .filter { v ->
                        mcVersion in v.platformGameVersion() &&
                                v.platformLoaders().any { it.getDisplayName().equals("Fabric", ignoreCase = true) }
                    }
                    .sortedByDescending { it.platformDatePublished() }

                val best = candidates.firstOrNull { it.platformReleaseType() == PlatformReleaseType.RELEASE }
                    ?: candidates.firstOrNull()

                if (best == null) {
                    problems += "$slug: $mcVersion için uyumlu sürüm bulunamadı"
                    return@forEach
                }

                downloadSingleForVersions(
                    context = context,
                    version = best,
                    versions = listOf(version),
                    folder = VersionFolders.MOD.folderName,
                    submitError = submitError
                )
            } catch (e: Exception) {
                problems += "$slug: ${e.message ?: e.javaClass.simpleName}"
            }
        }

        if (problems.isNotEmpty()) {
            submitError(
                ErrorViewModel.ThrowableMessage(
                    title = androidText(R.string.download_assets_install_failed),
                    message = androidText(problems.joinToString("\n"))
                )
            )
        }
    }
}
