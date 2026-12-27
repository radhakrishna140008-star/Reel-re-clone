package com.example.model

import androidx.compose.ui.graphics.Color

enum class EffectCategory(val label: String) {
    ALL("All"),
    TRANSITIONS("Transitions"),
    COLOR_LUTS("Color LUTs"),
    MOTION("Motion"),
    TEXT_ANIM("Text Anim"),
    FX_LOOKS("FX Looks")
}

data class EffectPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: EffectCategory,
    val isHot: Boolean = false,
    val accentStart: Color,
    val accentEnd: Color,
    val transitionName: String? = null,
    val cameraMotion: String? = null,
    val speedFactor: Double? = null,
    val textAnimation: String? = null,
    val lutName: String? = null,
    val brightness: Double? = null,
    val contrast: Double? = null,
    val saturation: Double? = null,
    val temperature: Double? = null
)

object EffectCatalog {
    val presets: List<EffectPreset> = listOf(
        // Transitions
        EffectPreset(
            id = "tr_whip_pan",
            title = "Whip Pan",
            subtitle = "Fast directional snap cut",
            category = EffectCategory.TRANSITIONS,
            isHot = true,
            accentStart = Color(0xFF4338CA),
            accentEnd = Color(0xFF22D3EE),
            transitionName = "Whip Pan"
        ),
        EffectPreset(
            id = "tr_zoom_pulse",
            title = "Zoom Pulse",
            subtitle = "Beat-locked optical punch",
            category = EffectCategory.TRANSITIONS,
            isHot = true,
            accentStart = Color(0xFF7C3AED),
            accentEnd = Color(0xFFE879F9),
            transitionName = "Zoom"
        ),
        EffectPreset(
            id = "tr_glitch",
            title = "RGB Glitch",
            subtitle = "Chromatic split jump cut",
            category = EffectCategory.TRANSITIONS,
            isHot = true,
            accentStart = Color(0xFF0F172A),
            accentEnd = Color(0xFFFF4F79),
            transitionName = "Glitch"
        ),
        EffectPreset(
            id = "tr_flash",
            title = "Flash Cut",
            subtitle = "Strobe white peak exposure",
            category = EffectCategory.TRANSITIONS,
            accentStart = Color(0xFF334155),
            accentEnd = Color(0xFFFFB038),
            transitionName = "Flash"
        ),
        EffectPreset(
            id = "tr_spin",
            title = "Spin Warp",
            subtitle = "360° whip twist blend",
            category = EffectCategory.TRANSITIONS,
            accentStart = Color(0xFF312E81),
            accentEnd = Color(0xFF6370FF),
            transitionName = "Spin"
        ),
        EffectPreset(
            id = "tr_crossfade",
            title = "Crossfade",
            subtitle = "Smooth editorial dissolve",
            category = EffectCategory.TRANSITIONS,
            accentStart = Color(0xFF1E293B),
            accentEnd = Color(0xFF64748B),
            transitionName = "Crossfade"
        ),
        EffectPreset(
            id = "tr_slide",
            title = "Slide Wipe",
            subtitle = "Kinetic side push",
            category = EffectCategory.TRANSITIONS,
            accentStart = Color(0xFF0C4A6E),
            accentEnd = Color(0xFF34D399),
            transitionName = "Slide"
        ),
        EffectPreset(
            id = "tr_hard_cut",
            title = "Hard Cut",
            subtitle = "Clean instant beat edit",
            category = EffectCategory.TRANSITIONS,
            accentStart = Color(0xFF111827),
            accentEnd = Color(0xFF4F46E5),
            transitionName = "Hard Cut"
        ),

        // Color LUTs
        EffectPreset(
            id = "lut_cyber_indigo",
            title = "Cyber Indigo",
            subtitle = "Midnight blue + neon cyan",
            category = EffectCategory.COLOR_LUTS,
            isHot = true,
            accentStart = Color(0xFF1E1B4B),
            accentEnd = Color(0xFF22D3EE),
            lutName = "Cyber Indigo",
            brightness = -0.04,
            contrast = 1.24,
            saturation = 1.22,
            temperature = -0.26
        ),
        EffectPreset(
            id = "lut_teal_amber",
            title = "Teal & Amber",
            subtitle = "Blockbuster cinema grade",
            category = EffectCategory.COLOR_LUTS,
            isHot = true,
            accentStart = Color(0xFF0E7490),
            accentEnd = Color(0xFFFFB038),
            lutName = "Teal & Amber",
            brightness = 0.02,
            contrast = 1.18,
            saturation = 1.16,
            temperature = 0.12
        ),
        EffectPreset(
            id = "lut_violet_dusk",
            title = "Violet Dusk",
            subtitle = "Dreamy twilight magenta",
            category = EffectCategory.COLOR_LUTS,
            accentStart = Color(0xFF581C87),
            accentEnd = Color(0xFFF472B6),
            lutName = "Violet Dusk",
            brightness = 0.01,
            contrast = 1.14,
            saturation = 1.28,
            temperature = -0.14
        ),
        EffectPreset(
            id = "lut_noir_mono",
            title = "Silver Noir",
            subtitle = "Crisp high-contrast B&W",
            category = EffectCategory.COLOR_LUTS,
            accentStart = Color(0xFF0F172A),
            accentEnd = Color(0xFF94A3B8),
            lutName = "Silver Noir",
            brightness = -0.02,
            contrast = 1.38,
            saturation = 0.0,
            temperature = 0.0
        ),
        EffectPreset(
            id = "lut_golden_hour",
            title = "Golden Hour",
            subtitle = "Warm sun-kissed highlights",
            category = EffectCategory.COLOR_LUTS,
            accentStart = Color(0xFF92400E),
            accentEnd = Color(0xFFFBBF24),
            lutName = "Golden Hour",
            brightness = 0.06,
            contrast = 1.08,
            saturation = 1.20,
            temperature = 0.34
        ),
        EffectPreset(
            id = "lut_emerald",
            title = "Emerald Film",
            subtitle = "Rich moody Kodak greens",
            category = EffectCategory.COLOR_LUTS,
            accentStart = Color(0xFF064E3B),
            accentEnd = Color(0xFF34D399),
            lutName = "Emerald Film",
            brightness = -0.03,
            contrast = 1.15,
            saturation = 0.96,
            temperature = -0.10
        ),

        // Camera Motion
        EffectPreset(
            id = "mot_zoom_in",
            title = "Slow Zoom In",
            subtitle = "Smooth dramatic push",
            category = EffectCategory.MOTION,
            isHot = true,
            accentStart = Color(0xFF1D4ED8),
            accentEnd = Color(0xFF818CF8),
            cameraMotion = "Slow Zoom In",
            speedFactor = 1.0
        ),
        EffectPreset(
            id = "mot_speed_ramp",
            title = "Bullet Ramp",
            subtitle = "Fast-in slow-mo burst",
            category = EffectCategory.MOTION,
            isHot = true,
            accentStart = Color(0xFF9D174D),
            accentEnd = Color(0xFFFF6B57),
            cameraMotion = "Speed Ramp",
            speedFactor = 0.75
        ),
        EffectPreset(
            id = "mot_hyper_lapse",
            title = "CineLapse",
            subtitle = "2.0x kinetic flow",
            category = EffectCategory.MOTION,
            accentStart = Color(0xFF0F766E),
            accentEnd = Color(0xFF2DD4BF),
            cameraMotion = "Tracking Push",
            speedFactor = 2.0
        ),
        EffectPreset(
            id = "mot_handheld",
            title = "Handheld Drift",
            subtitle = "Organic doc camera shake",
            category = EffectCategory.MOTION,
            accentStart = Color(0xFF3730A3),
            accentEnd = Color(0xFFA78BFA),
            cameraMotion = "Handheld Pan",
            speedFactor = 1.0
        ),

        // Text Animations
        EffectPreset(
            id = "txt_pop",
            title = "Pop Bounce",
            subtitle = "Springy hook caption",
            category = EffectCategory.TEXT_ANIM,
            accentStart = Color(0xFF4F46E5),
            accentEnd = Color(0xFF38BDF8),
            textAnimation = "Pop"
        ),
        EffectPreset(
            id = "txt_type",
            title = "Typewriter",
            subtitle = "Crisp frame-by-frame reveal",
            category = EffectCategory.TEXT_ANIM,
            accentStart = Color(0xFF1E293B),
            accentEnd = Color(0xFF34D399),
            textAnimation = "Typewriter"
        ),
        EffectPreset(
            id = "txt_slide",
            title = "Kinetic Slide",
            subtitle = "Snappy lower-third sweep",
            category = EffectCategory.TEXT_ANIM,
            accentStart = Color(0xFF701A75),
            accentEnd = Color(0xFFE879F9),
            textAnimation = "Slide"
        ),
        EffectPreset(
            id = "txt_fade",
            title = "Glow Fade",
            subtitle = "Soft editorial subtitle",
            category = EffectCategory.TEXT_ANIM,
            accentStart = Color(0xFF334155),
            accentEnd = Color(0xFFFDE047),
            textAnimation = "Fade"
        ),

        // FX Looks
        EffectPreset(
            id = "fx_vhs",
            title = "VHS Retro",
            subtitle = "90s scanline warm glow",
            category = EffectCategory.FX_LOOKS,
            isHot = true,
            accentStart = Color(0xFF4C1D95),
            accentEnd = Color(0xFFFB7185),
            lutName = "VHS Retro",
            contrast = 0.94,
            saturation = 1.30,
            temperature = 0.22
        ),
        EffectPreset(
            id = "fx_anamorphic",
            title = "Lens Glow",
            subtitle = "Soft cinema halation",
            category = EffectCategory.FX_LOOKS,
            accentStart = Color(0xFF1E3A8A),
            accentEnd = Color(0xFF22D3EE),
            lutName = "Anamorphic Glow",
            brightness = 0.05,
            contrast = 1.20,
            saturation = 1.12,
            temperature = -0.18
        )
    )
}
