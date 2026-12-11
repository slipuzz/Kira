package com.kira.shell.data

data class KiraSettings(
    val title: String = DEFAULT_TITLE,
    val wallpaperPath: String = "",
    val bannerImagePath: String = "",
    val blurRadius: Float = 24f,
    val acrylicOpacity: Float = 0.58f,
    val accentColor: Long = DEFAULT_ACCENT_COLOR,
    val privateDnsCustomDomain: String = "",
    val animationScale: Float = 1.0f,
    val consoleHistory: List<String> = emptyList(),
) {
    companion object {
        const val DEFAULT_TITLE = "KIRA // キラ"
        const val DEFAULT_ACCENT_COLOR: Long = 0xFF7C4DFF
    }
}
