package com.movtery.zalithlauncher.utils

import com.movtery.zalithlauncher.setting.AllSettings

/**
 * Oyun penceresinin (render yüzeyinin) boyutunu hesaplar.
 * Özel çözünürlük kapalıyken eski yüzde ölçeğiyle aynı sonucu verir.
 */
object GameWindowScale {
    @Volatile private var customX: Float = 1f
    @Volatile private var customY: Float = 1f

    private fun isCustom(): Boolean = AllSettings.customResolutionEnabled.getValue()

    /** Ekran pikselinden oyun penceresi pikseline yatay ölçek */
    fun x(): Float =
        if (isCustom()) customX else AllSettings.resolutionRatio.getValue() / 100f

    /** Ekran pikselinden oyun penceresi pikseline dikey ölçek */
    fun y(): Float =
        if (isCustom()) customY else AllSettings.resolutionRatio.getValue() / 100f

    fun compute(screenWidth: Int, screenHeight: Int): Pair<Int, Int> {
        if (!isCustom() || screenWidth <= 0 || screenHeight <= 0) {
            val ratio = AllSettings.resolutionRatio.getValue().toFloat() / 100f
            return getDisplayFriendlyRes(screenWidth, ratio) to getDisplayFriendlyRes(screenHeight, ratio)
        }

        val requestedW = AllSettings.customResolutionWidth.getValue().coerceAtLeast(2)
        val requestedH = AllSettings.customResolutionHeight.getValue().coerceAtLeast(2)

        val (w, h) = if (AllSettings.customResolutionStretched.getValue()) {
            requestedW to requestedH
        } else {
            val scale = minOf(
                requestedW / screenWidth.toFloat(),
                requestedH / screenHeight.toFloat()
            )
            (screenWidth * scale).toInt() to (screenHeight * scale).toInt()
        }

        //çift sayıya yuvarla
        val evenW = (w and 1.inv()).coerceAtLeast(2)
        val evenH = (h and 1.inv()).coerceAtLeast(2)
        customX = evenW.toFloat() / screenWidth
        customY = evenH.toFloat() / screenHeight
        return evenW to evenH
    }
}
