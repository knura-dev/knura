package io.knura.android

import android.content.SharedPreferences
import android.graphics.Color
import java.time.LocalDate

/**
 * The app's themes, the same set as the self-hosted dashboard:
 *
 * - An everyday look: Default, Midnight (darker, always dark), Mono (no orange) or
 *   Your color (one of six accents; no green or red, which mean genuine and rejected).
 * - Holiday themes, shown by date when "Holiday themes by date" is on, or kept all year when picked:
 *   a tinted background and a small decoration on Home. Orange stays the accent and status colors never change.
 *
 * [Ui.color] asks [color] first, so every screen built with [Ui] follows the theme.
 */
object Themes {
    val LOOKS = listOf("default" to "Default", "midnight" to "Midnight", "mono" to "Mono", "custom" to "Your color")
    /** id, name, dark-theme color, light-theme color (darker, for contrast on light cards). */
    val ACCENTS = listOf(
        Accent("orange", "Orange", 0xFFF28C3A.toInt(), 0xFFB45309.toInt()),
        Accent("gold", "Gold", 0xFFF2C14E.toInt(), 0xFF8A5E08.toInt()),
        Accent("pink", "Pink", 0xFFFF7EB6.toInt(), 0xFFB0306E.toInt()),
        Accent("violet", "Violet", 0xFFA98BFF.toInt(), 0xFF6A3FC8.toInt()),
        Accent("blue", "Blue", 0xFF5B9CFF.toInt(), 0xFF1F5FD6.toInt()),
        Accent("ice", "Ice", 0xFF6CCFF6.toInt(), 0xFF0B6E99.toInt()),
    )

    data class Accent(val id: String, val label: String, val dark: Int, val light: Int)

    /** What is showing: the everyday look (default while a holiday shows), its accent, and the holiday. */
    data class Active(val look: String, val accent: String, val holiday: Holidays.Holiday?, val auto: Boolean, val until: LocalDate?)

    var active = Active("default", "orange", null, false, null)
        private set

    /** Works out what to show from saved choices. [look] may also be a holiday id the person picked. */
    fun resolve(look: String?, accent: String?, byDate: Boolean, today: LocalDate): Active {
        val l = look?.takeIf { id -> LOOKS.any { it.first == id } || Holidays.Holiday.byId(id) != null } ?: "default"
        val a = accent?.takeIf { id -> ACCENTS.any { it.id == id } } ?: "orange"
        val now = if (byDate) Holidays.on(today) else null
        val holiday = now?.holiday ?: Holidays.Holiday.byId(l)
        return Active(if (holiday != null) "default" else l, a, holiday, now != null, now?.until)
    }

    fun load(prefs: SharedPreferences, today: LocalDate = LocalDate.now()): Active {
        active = resolve(prefs.getString("look", null), prefs.getString("accent", null), prefs.getBoolean("holidays", true), today)
        return active
    }

    /** The mark's orange, changed only by Midnight and Your color. */
    fun markAccent(): Int? = when {
        active.holiday != null -> null
        active.look == "midnight" -> c(0xFFE07F33)
        active.look == "custom" -> ACCENTS.firstOrNull { it.id == active.accent && it.id != "orange" }?.dark
        else -> null
    }

    /** Midnight is always dark, whatever the light or dark setting says. */
    val alwaysDark: Boolean get() = active.look == "midnight"

    // ---------------------------------------------------------------- colors

    /** The holiday extras, for the background, decorations and the mark. */
    data class Season(val glow2: Int, val a: Int, val b: Int, val c: Int, val particle: Int, val decor: Int, val core: Int?, val cap: Int?,
                      val moon: Int? = null, val dirt: Int = 0, val grave: Int = 0, val face: Int = 0)

    fun season(night: Boolean): Season? {
        val h = active.holiday ?: return null
        val n = night || alwaysDark
        return when (h) {
            Holidays.Holiday.CHRISTMAS -> if (n) Season(c(0x5C1F7A55), c(0xFFFFB86B), c(0xFFCFE6FF), c(0xFF4FB58A), c(0x99F4F8FF), c(0xFF4FB58A), null, c(0xFFF4F8FF))
                else Season(c(0x3D2E8C60), c(0xFFE06B12), c(0xFF6F9CC8), c(0xFF1F7A55), c(0x616E8CAA), c(0xFF1F7A55), null, c(0xFFFFFFFF))
            Holidays.Holiday.HALLOWEEN -> if (n) Season(c(0x66683AB8), c(0xFFFF9A3D), c(0xFFB39BFF), c(0xFFFFD27A), c(0xFFFF9A3D), c(0xFFB39BFF), c(0xFFFFB86B), null,
                    moon = c(0xEBFFECCD), dirt = c(0xFF24170F), grave = c(0x33B39BFF), face = c(0xFF2A1406))
                else Season(c(0x428C5AD2), c(0xFFE06B12), c(0xFF7A4FD0), c(0xFFC98A12), c(0xFFE06B12), c(0xFF6A3FC8), c(0xFFE06B12), null,
                    moon = c(0xF2FFD6A0), dirt = c(0xFF7A5A40), grave = c(0x336A3FC8), face = c(0xFF3A1A05))
            Holidays.Holiday.THANKSGIVING -> if (n) Season(c(0x66965F1E), c(0xFFE3B04B), c(0xFFC9682A), c(0xFF9DB062), c(0xFFE3B04B), c(0xFFE3B04B), c(0xFFE3B04B), null)
                else Season(c(0x4DCD913C), c(0xFFB07A12), c(0xFFB4501A), c(0xFF5E7A2E), c(0xFFB07A12), c(0xFF8A5E08), c(0xFFB07A12), null)
            Holidays.Holiday.NEW_YEAR -> if (n) Season(c(0x663C50AA), c(0xFFF2D27A), c(0xFFDCE3EE), c(0xFFFFB86B), c(0xFFF2D27A), c(0xFFF2D27A), c(0xFFF2D27A), null)
                else Season(c(0x3D6E82D2), c(0xFFB8860B), c(0xFF7A8699), c(0xFFE06B12), c(0xFFB8860B), c(0xFF8A6A10), c(0xFFB8860B), null)
            Holidays.Holiday.VALENTINE -> if (n) Season(c(0x57C83C82), c(0xFFFF8FC0), c(0xFFFFB86B), c(0xFFFFD1E3), c(0xFFFF8FC0), c(0xFFFF8FC0), c(0xFFFF8FC0), null)
                else Season(c(0x42EB78AA), c(0xFFC2307A), c(0xFFE06B12), c(0xFFE58AB0), c(0xFFC2307A), c(0xFFB0306E), c(0xFFC2307A), null)
            Holidays.Holiday.JULY4 -> if (n) Season(c(0x6B2846AA), c(0xFF5B85F0), c(0xFFF4F7FF), c(0xFFFF9A3D), c(0xFFF4F7FF), c(0xFF8FB0FF), c(0xFFF4F7FF), null)
                else Season(c(0x3D5A78DC), c(0xFF2347A8), c(0xFFC9D2E3), c(0xFFE06B12), c(0xFF2347A8), c(0xFF2347A8), c(0xFF2347A8), null)
        }
    }

    /** The theme's color for a color resource, or null to use the app's own. */
    fun color(id: Int, night: Boolean): Int? {
        if (alwaysDark) MIDNIGHT[id]?.let { return it }
        active.holiday?.let { h -> holidayColor(h, id, night)?.let { return it } }
        if (active.look == "mono") (if (night) MONO_DARK else MONO_LIGHT)[id]?.let { return it }
        if (active.look == "custom") customColor(id, night)?.let { return it }
        return null
    }

    private fun holidayColor(h: Holidays.Holiday, id: Int, night: Boolean): Int? {
        val n = night || alwaysDark
        val (bg, line) = when (h) {
            Holidays.Holiday.CHRISTMAS -> if (n) 0xFF080D0CL to 0x26CFE6FFL else 0xFFF7FAF6L to 0xFFE2E8E3L
            Holidays.Holiday.HALLOWEEN -> if (n) 0xFF0B0912L to 0x26C8B4FFL else 0xFFFBF7FFL to 0xFFE8E2F2L
            Holidays.Holiday.THANKSGIVING -> if (n) 0xFF0F0B08L to 0x24FFDCAAL else 0xFFFFF6EAL to 0xFFEFE4D4L
            Holidays.Holiday.NEW_YEAR -> if (n) 0xFF070A14L to 0x24FFE6B4L else 0xFFF8F8FCL to 0xFFE3E5EEL
            Holidays.Holiday.VALENTINE -> if (n) 0xFF0F0A0EL to 0x24FFBEDCL else 0xFFFFF6F9L to 0xFFF1E1E8L
            Holidays.Holiday.JULY4 -> if (n) 0xFF070B16L to 0x24C8D7FFL else 0xFFF6F8FDL to 0xFFE0E5F1L
        }
        return when (id) {
            R.color.bg -> bg.toInt()
            R.color.line -> line.toInt()
            else -> null
        }
    }

    private fun customColor(id: Int, night: Boolean): Int? {
        val a = ACCENTS.firstOrNull { it.id == active.accent } ?: return null
        if (a.id == "orange") return null
        val main = if (night) a.dark else a.light
        return when (id) {
            R.color.accent, R.color.accent_stroke, R.color.accent_text -> main
            R.color.on_accent -> if (night) c(0xFF0A0D12) else Color.WHITE
            else -> null
        }
    }

    /** Mono: no orange; the main action is white on dark, black on light. */
    private val MONO_DARK = mapOf(R.color.accent to c(0xFFE8EDF3), R.color.accent_text to c(0xFFE8EDF3), R.color.accent_stroke to c(0xFFE8EDF3),
        R.color.on_accent to c(0xFF0B0E13))
    private val MONO_LIGHT = mapOf(R.color.accent to c(0xFF0B1220), R.color.accent_text to c(0xFF0B1220), R.color.accent_stroke to c(0xFF0B1220),
        R.color.on_accent to Color.WHITE)
    /** Midnight: darker than dark, and dark even when the phone is light, so every color is here. */
    private val MIDNIGHT = mapOf(
        R.color.bg to c(0xFF05070A), R.color.card to c(0xFF0B0F15), R.color.s2 to c(0xFF10141B), R.color.s3 to c(0xFF161B23),
        R.color.line to c(0xFF171C24), R.color.line_strong to c(0xFF222933), R.color.icon_bg to c(0xFF161B23),
        R.color.fg to c(0xFFD5DCE4), R.color.soft to c(0xFFA8B1BC), R.color.muted to c(0xFF7E8996),
        R.color.accent to c(0xFFE07F33), R.color.accent_stroke to c(0xFFE07F33), R.color.accent_text to c(0xFFE8A666), R.color.on_accent to c(0xFF140A02),
        R.color.ok to c(0xFF3FC98B), R.color.ok_text to c(0xFF3FC98B), R.color.bad to c(0xFFF07070), R.color.bad_text to c(0xFFF07070),
        R.color.warn to c(0xFFE9B44C), R.color.bar to c(0xFF3A4350), R.color.nav_bg to c(0xFF080B10), R.color.ripple to c(0x1FFFFFFF),
        R.color.scrim to c(0x99000000),
    )

    private fun c(argb: Long): Int = argb.toInt()
    fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha shl 24)
}
