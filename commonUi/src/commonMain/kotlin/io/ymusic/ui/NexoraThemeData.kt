package io.ymusic.ui

// Palettes of the 39 Nexora themes (nexora-theme-kit-v2, registry/themes.json). Colors only — the kit's own
// theme engine, command bar and animated backgrounds are NOT part of this app.

/** bg / surface / variant / text / muted of one mode (RGB, alpha added when used). */
internal class NxPal(val bg: Long, val surface: Long, val variant: Long, val text: Long, val muted: Long)

/** [accentDark] null = the light accent lightened 28% toward white (as in the kit). */
internal class NxTheme(
    val id: String,
    val name: String,
    val category: String,
    val accent: Long,
    val accentDark: Long?,
    val light: NxPal,
    val dark: NxPal,
)

internal val NexoraThemeList: List<NxTheme> = listOf(
    NxTheme("liquid", "Liquid Glass", "core", 0x4F6BED, null,
        light = NxPal(0xCFD6E2, 0xF4F7FC, 0xE3E9F3, 0x141A26, 0x566178),
        dark = NxPal(0x0D1118, 0x1A2130, 0x232C3F, 0xEEF2FB, 0x9AA6BF)),
    NxTheme("material3", "Material 3", "core", 0x6750A4, null,
        light = NxPal(0xFEF7FF, 0xFFFFFF, 0xECE6F0, 0x1D1B20, 0x625B71),
        dark = NxPal(0x141218, 0x211F26, 0x2B2930, 0xE6E0E9, 0xCAC4D0)),
    NxTheme("midnight", "Midnight OLED", "core", 0x60A5FA, null,
        light = NxPal(0xE9EEF7, 0xF8FAFF, 0xDDE5F3, 0x0B1220, 0x4B5A75),
        dark = NxPal(0x000000, 0x0B0D12, 0x14181F, 0xF2F6FF, 0x8D98AD)),
    NxTheme("forest", "Forest", "core", 0x059669, null,
        light = NxPal(0xEAF5EE, 0xF8FDF9, 0xD9ECDF, 0x0F2218, 0x4A6A57),
        dark = NxPal(0x07130C, 0x102018, 0x182D22, 0xE9FBEF, 0x93B9A2)),
    NxTheme("sunset", "Sunset", "core", 0xEA580C, null,
        light = NxPal(0xFFF1E6, 0xFFFAF5, 0xFFE2CC, 0x2A1508, 0x7F5A43),
        dark = NxPal(0x170D07, 0x27150B, 0x361E10, 0xFFF1E6, 0xC9A58B)),
    NxTheme("aurora", "Aurora", "premium", 0x0EA5A4, null,
        light = NxPal(0xE8F6F6, 0xF7FDFD, 0xD8EEEE, 0x0C2222, 0x456767),
        dark = NxPal(0x07141A, 0x0F2229, 0x163038, 0xE6FBFB, 0x8FB7B9)),
    NxTheme("sakura", "Sakura", "premium", 0xDB2777, null,
        light = NxPal(0xFDEEF4, 0xFFF8FB, 0xFBDFEB, 0x2A1019, 0x7A4A5C),
        dark = NxPal(0x170B11, 0x26121B, 0x341A26, 0xFFEEF5, 0xC79BB0)),
    NxTheme("kosmik", "Kosmik", "premium", 0x6D28D9, null,
        light = NxPal(0xEDE8FF, 0xF8F7FF, 0xE0D8FF, 0x0C0919, 0x625E70),
        dark = NxPal(0x0C0919, 0x15102B, 0x201842, 0xF6F4FF, 0x8A8895)),
    NxTheme("cyberpunk", "Cyberpunk", "premium", 0xBE185D, null,
        light = NxPal(0xDDF2FC, 0xF3FAFE, 0xC5E9FA, 0x011017, 0x55666E),
        dark = NxPal(0x070712, 0x0E0E22, 0x171734, 0xEEF9FD, 0x848A91)),
    NxTheme("samudra", "Samudra", "premium", 0x0369A1, null,
        light = NxPal(0xE3F6FE, 0xF5FCFF, 0xCFEFFD, 0x061319, 0x5A6970),
        dark = NxPal(0x061319, 0x0A202A, 0x0F3140, 0xF1FAFF, 0x859095)),
    NxTheme("mori", "Mori Ink", "premium", 0x1A1917, 0xF8F8FA,
        light = NxPal(0xFFFBF2, 0xF7F3E9, 0xE9E3D3, 0x1A1917, 0x6E6A64),
        dark = NxPal(0x141416, 0x1E1E22, 0x26262B, 0xF8F8FA, 0x94949E)),
    NxTheme("clearglass", "Transparan", "transparent", 0x1D4ED8, null,
        light = NxPal(0xF0F2F5, 0xFAFAFB, 0xE5E9EE, 0x0F1012, 0x656668),
        dark = NxPal(0x0F1012, 0x191C1F, 0x262A30, 0xF8F9FA, 0x8D8E8F)),
    NxTheme("frosted", "Frosted", "transparent", 0x0369A1, null,
        light = NxPal(0xF8F9FB, 0xFCFDFE, 0xF3F5F8, 0x141516, 0x6B6C6D),
        dark = NxPal(0x141516, 0x232426, 0x35373A, 0xFBFCFD, 0x919293)),
    NxTheme("snow", "Salju", "snow", 0x3B82C4, 0x8CC4F5,
        light = NxPal(0xEAF2FA, 0xFAFDFF, 0xDCE9F5, 0x0E1A26, 0x56697C),
        dark = NxPal(0x0A1220, 0x111C2E, 0x1B2A42, 0xF2F8FF, 0x9DB2C8)),
)
