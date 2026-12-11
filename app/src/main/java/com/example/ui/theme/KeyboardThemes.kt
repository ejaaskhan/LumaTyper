package com.example.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.core.model.KeyboardSettings
import com.example.core.model.KeyboardThemeType

data class KeyboardThemePalette(
    val type: KeyboardThemeType,
    val backgroundGradient: Brush,
    @DrawableRes val backgroundDrawableRes: Int? = null,
    val customBackgroundUri: String? = null,
    val backdropScrim: Color,
    val toolbarSurface: Color,
    val keySurface: Color,
    val keyPressedSurface: Color,
    val specialKeySurface: Color,
    val actionKeySurface: Color,
    val actionKeyContent: Color,
    val keyText: Color,
    val keySubText: Color,
    val keyBorder: Color,
    val keyHighlight: Color,
    val accent: Color,
    val accentSoft: Color,
    val chipSurface: Color,
    val chipText: Color,
    val isDark: Boolean
)

object KeyboardThemeManager {

    fun resolve(settings: KeyboardSettings): KeyboardThemePalette {
        return when (settings.themeType) {
            KeyboardThemeType.CLASSIC_ART -> KeyboardThemePalette(
                type = KeyboardThemeType.CLASSIC_ART,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFF202B3A), Color(0xFF1A222E))
                ),
                backgroundDrawableRes = R.drawable.img_classic_art_bg_1796925654758,
                backdropScrim = Color(0x88161E2A),
                toolbarSurface = Color(0xCC1B2432),
                keySurface = Color(0xDCF6EFE2),
                keyPressedSurface = Color(0xFFEADBC0),
                specialKeySurface = Color(0xCC29374B),
                actionKeySurface = Color(0xFFD4A73B),
                actionKeyContent = Color(0xFF1A1407),
                keyText = Color(0xFF1D232E),
                keySubText = Color(0xFF635B4C),
                keyBorder = Color(0x44FFFFFF),
                keyHighlight = Color(0x66FFFDF7),
                accent = Color(0xFFE5BE5E),
                accentSoft = Color(0x33E5BE5E),
                chipSurface = Color(0xCC243143),
                chipText = Color(0xFFF6EFE2),
                isDark = true
            )

            KeyboardThemeType.RENAISSANCE_GOLD -> KeyboardThemePalette(
                type = KeyboardThemeType.RENAISSANCE_GOLD,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFF231812), Color(0xFF170F0B))
                ),
                backgroundDrawableRes = R.drawable.img_renaissance_bg_1796957553835,
                backdropScrim = Color(0x7A160E09),
                toolbarSurface = Color(0xD91E140E),
                keySurface = Color(0xD9332319),
                keyPressedSurface = Color(0xFF4F3727),
                specialKeySurface = Color(0xD9241811),
                actionKeySurface = Color(0xFFD9A84E),
                actionKeyContent = Color(0xFF1E1305),
                keyText = Color(0xFFFAF1E2),
                keySubText = Color(0xFFCBB598),
                keyBorder = Color(0x45E2B76A),
                keyHighlight = Color(0x2EFFE8B8),
                accent = Color(0xFFE4B963),
                accentSoft = Color(0x33E4B963),
                chipSurface = Color(0xD92B1D15),
                chipText = Color(0xFFFAF1E2),
                isDark = true
            )

            KeyboardThemeType.INDIGO_WOODBLOCK -> KeyboardThemePalette(
                type = KeyboardThemeType.INDIGO_WOODBLOCK,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFFECE6D8), Color(0xFFDFD7C6))
                ),
                backgroundDrawableRes = R.drawable.img_ukiyoe_bg_1796957569308,
                backdropScrim = Color(0x52EFEAE0),
                toolbarSurface = Color(0xDDE7E1D3),
                keySurface = Color(0xE8FBF8F1),
                keyPressedSurface = Color(0xFFD6E0EA),
                specialKeySurface = Color(0xD9D4DBE2),
                actionKeySurface = Color(0xFF244564),
                actionKeyContent = Color(0xFFF8F5EE),
                keyText = Color(0xFF1B2B3A),
                keySubText = Color(0xFF56687A),
                keyBorder = Color(0x4D2C4A66),
                keyHighlight = Color(0xB8FFFFFF),
                accent = Color(0xFF244564),
                accentSoft = Color(0x22244564),
                chipSurface = Color(0xE6F7F3EA),
                chipText = Color(0xFF1B2B3A),
                isDark = false
            )

            KeyboardThemeType.PARCHMENT -> KeyboardThemePalette(
                type = KeyboardThemeType.PARCHMENT,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFFF3EBD8), Color(0xFFE8DCC2))
                ),
                backgroundDrawableRes = R.drawable.img_parchment_bg_1796925659392,
                backdropScrim = Color(0x55F3EBD8),
                toolbarSurface = Color(0xDDECE1CA),
                keySurface = Color(0xE8FCF8EE),
                keyPressedSurface = Color(0xFFE9DBC0),
                specialKeySurface = Color(0xD9DED0B6),
                actionKeySurface = Color(0xFF8C3D2E),
                actionKeyContent = Color(0xFFFFF8F0),
                keyText = Color(0xFF2B2118),
                keySubText = Color(0xFF73624E),
                keyBorder = Color(0x55A7916E),
                keyHighlight = Color(0xAAFFFFFF),
                accent = Color(0xFF8C3D2E),
                accentSoft = Color(0x228C3D2E),
                chipSurface = Color(0xE6F7F0E0),
                chipText = Color(0xFF2B2118),
                isDark = false
            )

            KeyboardThemeType.MIDNIGHT -> KeyboardThemePalette(
                type = KeyboardThemeType.MIDNIGHT,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFF0C121C), Color(0xFF152033), Color(0xFF0E1522))
                ),
                backdropScrim = Color(0x33000000),
                toolbarSurface = Color(0xFF111A29),
                keySurface = Color(0xFF212E42),
                keyPressedSurface = Color(0xFF314461),
                specialKeySurface = Color(0xFF182233),
                actionKeySurface = Color(0xFFDFB553),
                actionKeyContent = Color(0xFF171206),
                keyText = Color(0xFFF3EFE6),
                keySubText = Color(0xFF9AA8BC),
                keyBorder = Color(0x337D97BC),
                keyHighlight = Color(0x26FFFFFF),
                accent = Color(0xFFDFB553),
                accentSoft = Color(0x29DFB553),
                chipSurface = Color(0xFF1C2739),
                chipText = Color(0xFFF0EAE0),
                isDark = true
            )

            KeyboardThemeType.AMOLED_BLACK -> KeyboardThemePalette(
                type = KeyboardThemeType.AMOLED_BLACK,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFF000000), Color(0xFF000000))
                ),
                backdropScrim = Color.Transparent,
                toolbarSurface = Color(0xFF000000),
                keySurface = Color(0xFF0C0D10),
                keyPressedSurface = Color(0xFF22252E),
                specialKeySurface = Color(0xFF060709),
                actionKeySurface = Color(0xFFE8C15A),
                actionKeyContent = Color(0xFF000000),
                keyText = Color(0xFFF8F9FA),
                keySubText = Color(0xFF8A919E),
                keyBorder = Color(0xFF252932),
                keyHighlight = Color(0xFF2E333E),
                accent = Color(0xFFE8C15A),
                accentSoft = Color(0x29E8C15A),
                chipSurface = Color(0xFF0B0C0F),
                chipText = Color(0xFFF5F6F8),
                isDark = true
            )

            KeyboardThemeType.OBSIDIAN_TEAL -> KeyboardThemePalette(
                type = KeyboardThemeType.OBSIDIAN_TEAL,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFF071318), Color(0xFF0B1F28), Color(0xFF08171E))
                ),
                backdropScrim = Color.Transparent,
                toolbarSurface = Color(0xFF091921),
                keySurface = Color(0xFF122C38),
                keyPressedSurface = Color(0xFF1D4454),
                specialKeySurface = Color(0xFF0D222C),
                actionKeySurface = Color(0xFF38D9C0),
                actionKeyContent = Color(0xFF041A17),
                keyText = Color(0xFFEAF7F6),
                keySubText = Color(0xFF82B0BA),
                keyBorder = Color(0x3D4CE0C8),
                keyHighlight = Color(0x24A8FFF2),
                accent = Color(0xFF38D9C0),
                accentSoft = Color(0x2938D9C0),
                chipSurface = Color(0xFF102732),
                chipText = Color(0xFFEAF7F6),
                isDark = true
            )

            KeyboardThemeType.VELVET_ROSE -> KeyboardThemePalette(
                type = KeyboardThemeType.VELVET_ROSE,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFF1A0D15), Color(0xFF27131F), Color(0xFF1D0E17))
                ),
                backdropScrim = Color.Transparent,
                toolbarSurface = Color(0xFF21101A),
                keySurface = Color(0xFF351B2A),
                keyPressedSurface = Color(0xFF4D273D),
                specialKeySurface = Color(0xFF281420),
                actionKeySurface = Color(0xFFF0A6B8),
                actionKeyContent = Color(0xFF210B14),
                keyText = Color(0xFFFDF2F5),
                keySubText = Color(0xFFC99BAA),
                keyBorder = Color(0x40F0A6B8),
                keyHighlight = Color(0x24FFE0E9),
                accent = Color(0xFFF0A6B8),
                accentSoft = Color(0x2BF0A6B8),
                chipSurface = Color(0xFF2F1725),
                chipText = Color(0xFFFDF2F5),
                isDark = true
            )

            KeyboardThemeType.NORDIC_FROST -> KeyboardThemePalette(
                type = KeyboardThemeType.NORDIC_FROST,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFFECF2F8), Color(0xFFDFE9F3))
                ),
                backdropScrim = Color.Transparent,
                toolbarSurface = Color(0xFFF3F7FB),
                keySurface = Color(0xFFFFFFFF),
                keyPressedSurface = Color(0xFFD6E5F4),
                specialKeySurface = Color(0xFFD4E1EE),
                actionKeySurface = Color(0xFF235789),
                actionKeyContent = Color(0xFFFFFFFF),
                keyText = Color(0xFF142436),
                keySubText = Color(0xFF5D738A),
                keyBorder = Color(0x33235789),
                keyHighlight = Color(0xDDFFFFFF),
                accent = Color(0xFF235789),
                accentSoft = Color(0x20235789),
                chipSurface = Color(0xFFF9FBFD),
                chipText = Color(0xFF142436),
                isDark = false
            )

            KeyboardThemeType.BOTANICAL_SAGE -> KeyboardThemePalette(
                type = KeyboardThemeType.BOTANICAL_SAGE,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFFE5ECE5), Color(0xFFD6E2D7), Color(0xFFCDDACC))
                ),
                backdropScrim = Color.Transparent,
                toolbarSurface = Color(0xFFEAF0EA),
                keySurface = Color(0xFFF9FBF8),
                keyPressedSurface = Color(0xFFD2E2D5),
                specialKeySurface = Color(0xFFC8D8C9),
                actionKeySurface = Color(0xFF3A624E),
                actionKeyContent = Color(0xFFF7FBF8),
                keyText = Color(0xFF1D2E24),
                keySubText = Color(0xFF566C5F),
                keyBorder = Color(0x403A624E),
                keyHighlight = Color(0xCCFFFFFF),
                accent = Color(0xFF3A624E),
                accentSoft = Color(0x223A624E),
                chipSurface = Color(0xFFF4F8F4),
                chipText = Color(0xFF1D2E24),
                isDark = false
            )

            KeyboardThemeType.MINIMAL -> KeyboardThemePalette(
                type = KeyboardThemeType.MINIMAL,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFFF1F2F4), Color(0xFFE9ECEF))
                ),
                backdropScrim = Color.Transparent,
                toolbarSurface = Color(0xFFF6F7F9),
                keySurface = Color(0xFFFFFFFF),
                keyPressedSurface = Color(0xFFE2E7EE),
                specialKeySurface = Color(0xFFDDE2E8),
                actionKeySurface = Color(0xFF1F354D),
                actionKeyContent = Color(0xFFFFFFFF),
                keyText = Color(0xFF181C23),
                keySubText = Color(0xFF667080),
                keyBorder = Color(0x26000000),
                keyHighlight = Color(0xCCFFFFFF),
                accent = Color(0xFF1F354D),
                accentSoft = Color(0x1F1F354D),
                chipSurface = Color(0xFFFFFFFF),
                chipText = Color(0xFF181C23),
                isDark = false
            )

            KeyboardThemeType.CUSTOM -> {
                val bg = Color(settings.customBgColor)
                val key = Color(settings.customKeyColor)
                val accent = Color(settings.customAccentColor)
                val text = Color(settings.customTextColor)
                val isDark = luminance(bg) < 0.45f
                val specialKey = if (isDark) {
                    key.copy(alpha = 0.78f)
                } else {
                    Color(
                        red = (key.red * 0.88f).coerceIn(0f, 1f),
                        green = (key.green * 0.88f).coerceIn(0f, 1f),
                        blue = (key.blue * 0.88f).coerceIn(0f, 1f),
                        alpha = 0.92f
                    )
                }
                val actionText = if (luminance(accent) > 0.55f) Color(0xFF161616) else Color(0xFFFFFFFF)
                KeyboardThemePalette(
                    type = KeyboardThemeType.CUSTOM,
                    backgroundGradient = Brush.verticalGradient(listOf(bg, bg.copy(alpha = 0.94f))),
                    customBackgroundUri = settings.customBackgroundUri,
                    backdropScrim = bg.copy(alpha = settings.customOverlayOpacity.coerceIn(0.15f, 0.85f)),
                    toolbarSurface = bg.copy(alpha = 0.90f),
                    keySurface = key.copy(alpha = 0.90f),
                    keyPressedSurface = accent.copy(alpha = 0.45f),
                    specialKeySurface = specialKey,
                    actionKeySurface = accent,
                    actionKeyContent = actionText,
                    keyText = text,
                    keySubText = text.copy(alpha = 0.65f),
                    keyBorder = text.copy(alpha = 0.16f),
                    keyHighlight = Color.White.copy(alpha = if (isDark) 0.14f else 0.55f),
                    accent = accent,
                    accentSoft = accent.copy(alpha = 0.22f),
                    chipSurface = key.copy(alpha = 0.85f),
                    chipText = text,
                    isDark = isDark
                )
            }
        }
    }

    private fun luminance(color: Color): Float =
        0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
}
