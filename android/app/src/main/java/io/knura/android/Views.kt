package io.knura.android

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.view.animation.DecelerateInterpolator
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** The Knura mark as the dashboards draw it: two orange rounded squares around a solid core. */
class LogoMark(context: Context, private val accent: Int, private val core: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        val u = minOf(width, height) / 32f
        canvas.translate((width - 32 * u) / 2, (height - 32 * u) / 2)
        paint.style = Paint.Style.STROKE
        paint.color = accent
        paint.strokeWidth = 2.2f * u
        box.set(2 * u, 2 * u, 30 * u, 30 * u)
        canvas.drawRoundRect(box, 8 * u, 8 * u, paint)
        paint.strokeWidth = 2f * u
        box.set(8.5f * u, 8.5f * u, 23.5f * u, 23.5f * u)
        canvas.drawRoundRect(box, 4.5f * u, 4.5f * u, paint)
        paint.style = Paint.Style.FILL
        paint.color = core
        box.set(12.75f * u, 12.75f * u, 19.25f * u, 19.25f * u)
        canvas.drawRoundRect(box, 1.8f * u, 1.8f * u, paint)
    }
}

/**
 * Taps per day as small bars, oldest first. Today's bar is drawn dashed, since the day isn't over.
 * With [labels], dates like 11/24 sit under every fourth bar (every bar for a week).
 */
class BarsView(context: Context, private val bar: Int, private val muted: Int, private val labels: Boolean = false) : View(context) {
    private var values = IntArray(0)
    private var lastDay: LocalDate = LocalDate.now()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private val density = context.resources.displayMetrics.density
    private val dash = DashPathEffect(floatArrayOf(2 * density, 2 * density), 0f)
    private val dates = DateTimeFormatter.ofPattern("M/d")

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 10 * context.resources.displayMetrics.scaledDensity
    }

    fun setValues(days: IntArray, today: LocalDate = LocalDate.now()) {
        values = days
        lastDay = today
        contentDescription = null
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val n = values.size
        if (n == 0) return
        val max = (values.maxOrNull() ?: 0).coerceAtLeast(1)
        val labelH = if (labels) 16 * density else 0f
        val chartH = height - labelH
        val bw = width / n.toFloat()
        val gap = maxOf(2 * density, bw * 0.25f)
        val r = 2 * density
        for (i in 0 until n) {
            val x = i * bw + gap / 2
            val h = maxOf(2 * density, (chartH - 4 * density) * values[i] / max)
            val y = chartH - h
            if (i == n - 1) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = density
                paint.pathEffect = dash
                paint.color = muted
                box.set(x + density / 2, y + density / 2, x + bw - gap - density / 2, chartH - density / 2)
            } else {
                paint.style = Paint.Style.FILL
                paint.pathEffect = null
                paint.color = bar
                box.set(x, y, x + bw - gap, chartH)
            }
            canvas.drawRoundRect(box, r, r, paint)
            if (labels && (n - 1 - i) % (if (n > 7) 4 else 1) == 0) {
                paint.style = Paint.Style.FILL
                paint.pathEffect = null
                paint.color = muted
                canvas.drawText(dates.format(lastDay.minusDays((n - 1 - i).toLong())), x + (bw - gap) / 2, height - 3 * density, paint)
            }
        }
    }
}

/**
 * The hold-a-tag picture: rings spreading out from a round core while the phone waits for a tag.
 * [found] stops the rings and outlines the core in orange.
 */
class PulseRing(context: Context, private val accent: Int, private val core: Int, private val coreLine: Int) : View(context) {
    var found = false
        set(value) {
            field = value
            invalidate()
        }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var t = 0f
    private var animator: ValueAnimator? = null

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!ValueAnimator.areAnimatorsEnabled()) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2000
            repeatCount = ValueAnimator.INFINITE
            interpolator = DecelerateInterpolator()
            addUpdateListener { t = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) / 2f
        val density = resources.displayMetrics.density
        if (!found && animator != null) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2 * density
            for (k in 0 until 3) {
                val p = (t + k / 3f) % 1f
                paint.color = Themes.withAlpha(accent, (230 * (1 - p)).toInt())
                canvas.drawCircle(cx, cy, r * (0.45f + 0.55f * p) - density, paint)
            }
        }
        val coreR = r * 0.48f
        paint.style = Paint.Style.FILL
        paint.color = core
        canvas.drawCircle(cx, cy, coreR, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density * (if (found) 2 else 1)
        paint.color = if (found) accent else coreLine
        canvas.drawCircle(cx, cy, coreR, paint)
    }
}

/** The dashboards' tag icons, by the names the servers keep (see knurd's dashboard and Knura Cloud). */
object TagIcons {
    private val ICONS = mapOf(
        "door" to R.drawable.ic_k_door, "garage" to R.drawable.ic_k_garage, "office" to R.drawable.ic_k_office,
        "pantry" to R.drawable.ic_k_pantry, "lamp" to R.drawable.ic_k_lamp, "car" to R.drawable.ic_k_car,
        "bed" to R.drawable.ic_k_bed, "gate" to R.drawable.ic_k_gate, "mail" to R.drawable.ic_k_mail,
        "lock" to R.drawable.ic_k_lock, "coffee" to R.drawable.ic_k_coffee, "house" to R.drawable.ic_k_house,
        "bolt" to R.drawable.ic_k_bolt, "phone" to R.drawable.ic_k_phone, "key" to R.drawable.ic_k_key,
        "kitchen" to R.drawable.ic_k_kitchen, "sofa" to R.drawable.ic_k_sofa, "box" to R.drawable.ic_k_box,
    )

    /** The drawable for [name], or the plain tag icon for none or one this app doesn't know yet. */
    fun of(name: String?): Int = ICONS[name] ?: R.drawable.ic_k_tag
}
