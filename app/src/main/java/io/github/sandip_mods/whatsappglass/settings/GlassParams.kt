package io.github.sandip_mods.whatsappglass.settings

/**
 * Default tuning values for WhatsApp Glass. Mutable so [Settings.apply] updates
 * them from remote SharedPreferences or live app controls.
 */
internal object GlassParams {

    @JvmField var ENABLED = true
    @JvmField var FLOATING_BAR = true
    @JvmField var PILL_DRAG = true
    @JvmField var COMPACT_ON_SCROLL = true
    @JvmField var RENDER_THREAD = true
    @JvmField var RAIL_GLASS = true
    @JvmField var CHROMATIC_ABERRATION = false

    // ---- Capsule ----
    @JvmField var CAPSULE_HEIGHT_DP = 72f
    @JvmField var CAPSULE_MARGIN_H_DP = 8f
    @JvmField var CAPSULE_MARGIN_BOTTOM_DP = 10f
    @JvmField var CAPSULE_PADDING_H_DP = 0f
    @JvmField var CAPSULE_BLUR_DP = 4f
    @JvmField var CAPSULE_SATURATION = 1.4f
    @JvmField var CAPSULE_LENS_HEIGHT_DP = 24f
    @JvmField var CAPSULE_LENS_AMOUNT_DP = 24f
    @JvmField var CAPSULE_TINT_ALPHA = 0.55f
    @JvmField var CAPSULE_TINT_ALPHA_LIGHT = 0.72f
    @JvmField var CAPSULE_EDGE_ALPHA = 0.14f
    @JvmField var CAPSULE_RESOLUTION_SCALE = 0.5f

    // ---- Rim ----
    @JvmField var RIM_ALPHA = 0.55f
    @JvmField var RIM_WIDTH_DP = 1.25f
    @JvmField var RIM_ANGLE_DEG = 45f
    @JvmField var RIM_FALLOFF = 1.0f

    // ---- Pill ----
    @JvmField var TINT_ALPHA = 0.12f
    @JvmField var TINT_ALPHA_LIGHT = 0.08f
    @JvmField var PILL_INSET_H_DP = 3f
    @JvmField var PILL_INSET_V_DP = 5f
    @JvmField var PILL_LIFT_DP = 6f
    @JvmField var PILL_SQUASH = 0.18f

    // ---- Touch ----
    @JvmField var PRESS_SCALE = 0.025f
    @JvmField var PRESS_STRETCH = 0.015f
    @JvmField var PRESS_STRETCH_ACROSS = 0.005f
    @JvmField var PRESS_THINNING = 0.01f
    @JvmField var PRESS_MAX_SHIFT_DP = 5f
    @JvmField var PRESS_MAX_SHIFT_ACROSS_DP = 2f
    @JvmField var PRESS_GLOW_ALPHA = 0.25f
    @JvmField var PRESS_GLOW_RADIUS_DP = 88f

    // ---- Scrolling ----
    @JvmField var COMPACT_SCALE = 0.84f
    @JvmField var COMPACT_DROP_DP = 6f
    @JvmField var COMPACT_TRIGGER_DP = 28f
    @JvmField var EXPAND_TRIGGER_DP = 16f
    @JvmField var COMPACT_HIDE_LABELS = true
    @JvmField var COMPACT_LABEL_FADE = 2.5f
    val NO_COMPACT_TABS: Set<String> = emptySet()

    // ---- Tablet rail ----
    @JvmField var RAIL_CAPSULE_MARGIN_H_DP = 8f
    @JvmField var RAIL_CAPSULE_PADDING_V_DP = 8f
    @JvmField var RAIL_PILL_INSET_H_DP = 6f

    // ---- Fallback without RenderThread ----
    const val TAB_SWITCH_DELAY_MS = 60L
}
