package io.knura.android

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.materialswitch.MaterialSwitch

/**
 * Builds the app's views in code with Material components, in the flat look the dashboards use:
 * grey cards with 12dp corners, list rows with a 36dp icon box, one type scale (12, 13, 14, 15, 17,
 * 20, 22, 26 and 32 sp) in Inter, and orange only for the main action.
 *
 * Colors go through [color], so the looks in Settings ([Themes]) reach every screen.
 */
class Ui(val ctx: Context) {
    val density = ctx.resources.displayMetrics.density

    fun dp(value: Number): Int = (value.toFloat() * density + 0.5f).toInt()

    /** Whether the phone (or this app's setting) is in dark mode. */
    val night: Boolean = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    /** A color resource, as the chosen look (see [Themes]) has it. */
    fun color(id: Int): Int = Themes.color(id, night) ?: ctx.getColor(id)

    fun csl(color: Int): ColorStateList = ColorStateList.valueOf(color)

    /** Dark cards have no border; light ones have a hairline, like the dashboards. */
    private val darkCards: Boolean get() = night || Themes.alwaysDark

    // ---------------------------------------------------------------- type

    private val inter400: Typeface by lazy { ctx.resources.getFont(R.font.inter_400) }
    private val inter500: Typeface by lazy { ctx.resources.getFont(R.font.inter_500) }
    private val inter600: Typeface by lazy { ctx.resources.getFont(R.font.inter_600) }
    private val mono400: Typeface by lazy { ctx.resources.getFont(R.font.jetbrains_mono_400) }

    /** Inter 400, 500 or 600, or JetBrains Mono for UIDs, codes and addresses. */
    fun font(weight: Int, mono: Boolean = false): Typeface = when {
        mono -> mono400
        weight >= 600 -> inter600
        weight >= 500 -> inter500
        else -> inter400
    }

    fun text(value: CharSequence, sp: Float, color: Int, weight: Int = 400, mono: Boolean = false): TextView = TextView(ctx).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(color)
        typeface = font(weight, mono)
        // Inter's own spacing, 1.35 lines for body text.
        setLineSpacing(0f, if (sp >= 20f) 1.15f else 1.3f)
        if (sp >= 20f) letterSpacing = -0.015f
    }

    fun singleLine(view: TextView, middle: Boolean = false): TextView = view.apply {
        maxLines = 1
        ellipsize = if (middle) TextUtils.TruncateAt.MIDDLE else TextUtils.TruncateAt.END
    }

    /** The small grey label above a group of rows, like "Today". */
    fun group(value: String): TextView = text(value, 12f, color(R.color.muted), 500)

    // ---------------------------------------------------------------- shapes

    fun rounded(fill: Int, radiusDp: Float, stroke: Int? = null, strokeDp: Float = 1f): GradientDrawable = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radiusDp).toFloat()
        if (stroke != null) setStroke(dp(strokeDp).coerceAtLeast(1), stroke)
    }

    fun oval(fill: Int, stroke: Int? = null): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fill)
        if (stroke != null) setStroke(dp(1), stroke)
    }

    /** A ripple for a pressable area with no background of its own. */
    fun ripple(radiusDp: Float = 0f): Drawable =
        RippleDrawable(csl(color(R.color.ripple)), null, rounded(Color.WHITE, radiusDp))

    fun line(): View = View(ctx).apply { setBackgroundColor(color(R.color.line)) }

    /** [res] as a drawable tinted [tint], [sizeDp] square. */
    fun drawable(res: Int, tint: Int, sizeDp: Int = 20): Drawable? = ctx.getDrawable(res)?.mutate()?.apply {
        setTint(tint)
        setBounds(0, 0, dp(sizeDp), dp(sizeDp))
    }

    fun icon(res: Int, sizeDp: Int, tint: Int): ImageView = ImageView(ctx).apply {
        setImageResource(res)
        imageTintList = csl(tint)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
    }

    /** The grey rounded box with an icon that starts each list row. */
    fun iconBox(res: Int, boxDp: Int = 36, iconDp: Int = 20, tint: Int = color(R.color.soft), fill: Int = color(R.color.s3),
                radiusDp: Float = 8f): FrameLayout = FrameLayout(ctx).apply {
        background = if (radiusDp >= boxDp / 2f) oval(fill) else rounded(fill, radiusDp)
        addView(icon(res, iconDp, tint), FrameLayout.LayoutParams(dp(iconDp), dp(iconDp), Gravity.CENTER))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        layoutParams = LinearLayout.LayoutParams(dp(boxDp), dp(boxDp))
    }

    /** A 6dp status dot. */
    fun dot(fill: Int): View = View(ctx).apply {
        background = oval(fill)
        layoutParams = LinearLayout.LayoutParams(dp(6), dp(6))
    }

    // ---------------------------------------------------------------- surfaces

    /** A flat card holding [rows] with hairlines between them; pressable when [onClick] is set. */
    fun card(rows: List<View> = emptyList(), onClick: (() -> Unit)? = null): MaterialCardView = MaterialCardView(ctx).apply {
        setCardBackgroundColor(color(R.color.card))
        radius = dp(12).toFloat()
        cardElevation = 0f
        strokeWidth = if (darkCards) 0 else dp(1)
        strokeColor = color(R.color.line)
        rippleColor = csl(color(R.color.ripple))
        val inner = vertical()
        rows.forEachIndexed { i, row ->
            if (i > 0) inner.addView(line(), lp(height = 1))
            inner.addView(row, lp())
        }
        addView(inner, FrameLayout.LayoutParams(MATCH, WRAP))
        if (onClick != null) {
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }

    /** The column inside a [card], to add to directly. */
    fun inside(card: MaterialCardView): LinearLayout = card.getChildAt(0) as LinearLayout

    /** A card tinted toward [tone] (bad or warn), for a problem that needs a look. */
    fun alertCard(tone: Int, onClick: (() -> Unit)?): MaterialCardView = card(onClick = onClick).apply {
        setCardBackgroundColor(mix(tone, color(R.color.card), 0.07f))
        strokeWidth = dp(1)
        strokeColor = mix(tone, color(R.color.line), 0.35f)
    }

    /**
     * A list row: icon box, title, an optional second line, and [end] (a chevron by default when
     * pressable). [sub] may be a view for a line with a status dot.
     */
    fun row(lead: Int?, title: CharSequence, sub: CharSequence? = null, end: View? = null, titleMono: Boolean = false,
            subView: View? = null, iconTint: Int = color(R.color.soft), titleColor: Int = color(R.color.fg),
            wrapSub: Boolean = false, onClick: (() -> Unit)? = null): LinearLayout {
        val row = horizontal(14)
        row.minimumHeight = dp(60)
        row.setPadding(dp(16), dp(10), dp(16), dp(10))
        if (lead != null) row.addView(iconBox(lead, tint = iconTint))
        val words = vertical(2)
        words.addView(singleLine(text(title, if (titleMono) 14f else 15f, titleColor, 500, mono = titleMono)))
        when {
            subView != null -> words.addView(subView)
            sub != null -> words.addView(text(sub, 13f, color(R.color.muted)).also { if (!wrapSub) singleLine(it) })
        }
        row.addView(words, LinearLayout.LayoutParams(0, WRAP, 1f))
        val tail = end ?: if (onClick != null) icon(R.drawable.ic_k_chev, 18, color(R.color.muted)) else null
        if (tail != null) row.addView(tail)
        if (onClick != null) {
            row.background = ripple()
            row.isClickable = true
            row.isFocusable = true
            row.setOnClickListener { onClick() }
        }
        return row
    }

    /** "● Genuine" under a tap's name, red for a stopped tap. */
    fun statusLine(word: String, tone: Int, colorWord: Boolean): LinearLayout = horizontal(6).apply {
        addView(dot(tone))
        addView(singleLine(text(word, 13f, if (colorWord) tone else color(R.color.muted))))
    }

    /** A label and value row, like "Tap number  #117". */
    fun keyValue(key: String, value: CharSequence, mono: Boolean = false, valueColor: Int = color(R.color.fg), lead: View? = null): LinearLayout =
        horizontal(12).apply {
            setPadding(dp(16), dp(14), dp(16), dp(14))
            gravity = Gravity.TOP
            addView(text(key, 14f, color(R.color.soft)))
            val right = horizontal(6).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL }
            if (lead != null) right.addView(lead)
            right.addView(text(value, if (mono) 13f else 14f, valueColor, mono = mono).apply {
                gravity = Gravity.END
                setTextIsSelectable(true)
            })
            addView(right, LinearLayout.LayoutParams(0, WRAP, 1f))
        }

    /** A section heading with an optional link or note on the right, like "Recent taps   See all". */
    fun section(title: String, link: String? = null, note: String? = null, onClick: (() -> Unit)? = null): LinearLayout =
        horizontal().apply {
            minimumHeight = dp(44)
            setPadding(dp(4), 0, dp(4), 0)
            addView(text(title, 14f, color(R.color.fg), 600), LinearLayout.LayoutParams(0, WRAP, 1f))
            if (link != null && onClick != null) {
                addView(text(link, 13f, color(R.color.soft), 500).apply {
                    setPadding(dp(8), dp(10), dp(4), dp(10))
                    background = ripple(8f)
                    setOnClickListener { onClick() }
                })
            } else if (note != null) {
                addView(text(note, 12f, color(R.color.muted)))
            }
        }

    /** A rounded pill like "Knura keys"; [tone] colors its text and border. */
    fun pill(word: String, tone: Int? = null, icon: Int? = null): TextView = text(word, 12f, tone ?: color(R.color.soft), 500).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(3), dp(8), dp(3))
        background = rounded(Color.TRANSPARENT, 11f, if (tone == null) color(R.color.line_strong) else mix(tone, color(R.color.line_strong), 0.4f))
        if (icon != null) {
            setCompoundDrawablesRelative(drawable(icon, tone ?: color(R.color.soft), 12), null, null, null)
            compoundDrawablePadding = dp(4)
        }
    }

    // ---------------------------------------------------------------- controls

    enum class Kind { FILLED, OUTLINED, TONAL, TEXT, DANGER }

    /** A Material button: 40dp, or 48dp across the screen when [full]. */
    fun button(label: String, kind: Kind = Kind.FILLED, icon: Int? = null, full: Boolean = false, small: Boolean = false,
               onClick: () -> Unit): MaterialButton = MaterialButton(ctx).apply {
        text = label
        isAllCaps = false
        typeface = font(600)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, if (small) 13f else 14f)
        insetTop = 0
        insetBottom = 0
        val h = dp(if (full) 48 else if (small) 32 else 40)
        minHeight = h
        minimumHeight = h
        cornerRadius = h / 2
        elevation = 0f
        stateListAnimator = null
        setPadding(dp(if (small) 12 else 16), 0, dp(if (small) 12 else 16), 0)
        val (fill, fg, stroke) = when (kind) {
            Kind.FILLED -> Triple(color(R.color.accent), color(R.color.on_accent), null)
            Kind.TONAL -> Triple(color(R.color.s3), color(R.color.fg), null)
            Kind.OUTLINED -> Triple(Color.TRANSPARENT, color(R.color.fg), color(R.color.line_strong))
            Kind.TEXT -> Triple(Color.TRANSPARENT, color(R.color.accent_text), null)
            Kind.DANGER -> Triple(Color.TRANSPARENT, color(R.color.bad), mix(color(R.color.bad), color(R.color.line_strong), 0.4f))
        }
        backgroundTintList = csl(fill)
        setTextColor(fg)
        rippleColor = csl(if (kind == Kind.FILLED) Themes.withAlpha(color(R.color.on_accent), 0x29) else color(R.color.ripple))
        if (stroke != null) {
            strokeColor = csl(stroke)
            strokeWidth = dp(1)
        } else {
            strokeWidth = 0
        }
        if (icon != null) {
            this.icon = ctx.getDrawable(icon)
            iconTint = csl(fg)
            iconSize = dp(18)
            iconPadding = dp(8)
            iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
        }
        setOnClickListener { onClick() }
    }

    /** A 40dp round icon button, like the app bar's. */
    fun iconButton(res: Int, label: String, tint: Int = color(R.color.soft), onClick: () -> Unit): FrameLayout = FrameLayout(ctx).apply {
        addView(icon(res, 22, tint), FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
        contentDescription = label
        background = RippleDrawable(csl(color(R.color.ripple)), null, oval(Color.WHITE))
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
    }

    /** A filter or choice chip; the chosen one is filled with a tick. */
    fun chip(label: String, on: Boolean, tick: Boolean = true, onClick: () -> Unit): Chip = Chip(ctx).apply {
        text = label
        typeface = font(500)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        isCheckable = false
        chipMinHeight = dp(32).toFloat()
        shapeAppearanceModel = shapeAppearanceModel.withCornerSize(dp(8).toFloat())
        chipBackgroundColor = csl(if (on) color(R.color.s3) else Color.TRANSPARENT)
        chipStrokeWidth = dp(1).toFloat()
        chipStrokeColor = csl(if (on) color(R.color.s3) else color(R.color.line_strong))
        setTextColor(if (on) color(R.color.fg) else color(R.color.soft))
        rippleColor = csl(color(R.color.ripple))
        if (on && tick) {
            chipIcon = ctx.getDrawable(R.drawable.ic_k_check)
            chipIconTint = csl(color(R.color.fg))
            chipIconSize = dp(16).toFloat()
            isChipIconVisible = true
        } else {
            isChipIconVisible = false
        }
        if (on) stateDescription = "Selected"
        setOnClickListener { onClick() }
    }

    /** A Material switch in the accent color. */
    fun switch(on: Boolean, label: String, changed: (Boolean) -> Unit): MaterialSwitch = MaterialSwitch(ctx).apply {
        isChecked = on
        contentDescription = label
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(states, intArrayOf(color(R.color.on_accent), color(R.color.muted)))
        trackTintList = ColorStateList(states, intArrayOf(color(R.color.accent), color(R.color.s3)))
        trackDecorationTintList = ColorStateList(states, intArrayOf(color(R.color.accent), color(R.color.line_strong)))
        setOnCheckedChangeListener { _, value -> changed(value) }
    }

    // ---------------------------------------------------------------- layout

    fun vertical(gapDp: Int = 0): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        if (gapDp > 0) {
            showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
            dividerDrawable = GradientDrawable().apply { setSize(1, dp(gapDp)); setColor(Color.TRANSPARENT) }
        }
    }

    fun horizontal(gapDp: Int = 0): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        if (gapDp > 0) {
            showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
            dividerDrawable = GradientDrawable().apply { setSize(dp(gapDp), 1); setColor(Color.TRANSPARENT) }
        }
    }

    /** Layout params for a child of a LinearLayout. */
    fun lp(width: Int = MATCH, height: Int = WRAP, weight: Float = 0f, top: Int = 0, bottom: Int = 0,
           start: Int = 0, end: Int = 0, gravity: Int = -1): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(width, height, weight).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
            marginStart = dp(start)
            marginEnd = dp(end)
            if (gravity != -1) this.gravity = gravity
        }

    /** Empty space; with a [weight] it pushes what follows to the bottom of a full-height column. */
    fun space(heightDp: Int = 0, weight: Float = 0f): View = View(ctx).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(heightDp), weight)
        background = ColorDrawable(Color.TRANSPARENT)
    }

    companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

        /** [amount] of [tone] over [base], like CSS color-mix. */
        fun mix(tone: Int, base: Int, amount: Float): Int {
            val a = amount.coerceIn(0f, 1f)
            fun ch(t: Int, b: Int) = (t * a + b * (1 - a)).toInt().coerceIn(0, 255)
            return Color.argb(ch(Color.alpha(tone), Color.alpha(base)).coerceAtLeast(Color.alpha(base)),
                ch(Color.red(tone), Color.red(base)), ch(Color.green(tone), Color.green(base)), ch(Color.blue(tone), Color.blue(base)))
        }
    }
}
