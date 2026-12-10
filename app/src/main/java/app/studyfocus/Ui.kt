package app.studyfocus

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import kotlin.math.cos
import kotlin.math.sin

/** The palette: ivory paper, deep ink, brass, a little sage and oxblood. */
object Pal {
    val PAPER = 0xFFF4EEE2.toInt()
    val CARD = 0xFFFBF8F1.toInt()
    val BORDER = 0xFFE3D9C4.toInt()
    val BORDER_DARK = 0xFFC9BC9C.toInt()
    val INK = 0xFF1E2A3A.toInt()
    val SOFT = 0xFF6A7283.toInt()
    val BRASS = 0xFFA9832F.toInt()
    val BRASS_LIGHT = 0xFFD4B26A.toInt()
    val SAGE = 0xFF3F6B57.toInt()
    val OXBLOOD = 0xFF8C2F39.toInt()
    val TRACK = 0xFFE7DEC9.toInt()
    val TICK = 0xFFB9AD92.toInt()
    val NIGHT = 0xFF111A27.toInt()
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

fun Context.box(fill: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0): GradientDrawable {
    val g = GradientDrawable()
    g.shape = GradientDrawable.RECTANGLE
    g.cornerRadius = dp(radiusDp).toFloat()
    g.setColor(fill)
    if (strokeDp > 0) g.setStroke(dp(strokeDp), strokeColor)
    return g
}

fun Context.label(
    text: String,
    sizeSp: Float,
    color: Int,
    serif: Boolean = false,
    bold: Boolean = false,
    italic: Boolean = false,
    spacing: Float = 0f
): TextView {
    val t = TextView(this)
    t.text = text
    t.textSize = sizeSp
    t.setTextColor(color)
    val family = if (serif) Typeface.SERIF else Typeface.SANS_SERIF
    val style = when {
        bold && italic -> Typeface.BOLD_ITALIC
        bold -> Typeface.BOLD
        italic -> Typeface.ITALIC
        else -> Typeface.NORMAL
    }
    t.typeface = Typeface.create(family, style)
    if (spacing != 0f) t.letterSpacing = spacing
    return t
}

/** A rounded button. Filled = solid [color] with [onColor] text; otherwise an outline. */
fun Context.pill(
    text: String,
    filled: Boolean,
    color: Int = Pal.INK,
    onColor: Int = Pal.CARD,
    onClick: () -> Unit
): TextView {
    val t = label(text, 15f, if (filled) onColor else color, bold = true, spacing = 0.03f)
    t.gravity = Gravity.CENTER
    t.setPadding(dp(18), dp(13), dp(18), dp(13))
    val base = if (filled) box(color, 28) else box(Color.TRANSPARENT, 28, color, 1)
    t.background = RippleDrawable(ColorStateList.valueOf(0x30000000), base, null)
    t.isClickable = true
    t.setOnClickListener { onClick() }
    return t
}

/** A watch-face style ring: ticks, a thin hairline, and a brass arc that shrinks with the session. */
class RingView(context: Context) : View(context) {

    var progress: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    private val d = resources.displayMetrics.density
    private val track = Paint(Paint.ANTI_ALIAS_FLAG)
    private val arc = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tick = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hair = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotOuter = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotInner = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    init {
        track.style = Paint.Style.STROKE
        track.strokeWidth = 7 * d
        track.color = Pal.TRACK

        arc.style = Paint.Style.STROKE
        arc.strokeWidth = 7 * d
        arc.strokeCap = Paint.Cap.ROUND
        arc.color = Pal.BRASS

        tick.style = Paint.Style.STROKE
        tick.strokeCap = Paint.Cap.ROUND
        tick.color = Pal.TICK

        hair.style = Paint.Style.STROKE
        hair.strokeWidth = 1 * d
        hair.color = Pal.BORDER_DARK

        dotOuter.style = Paint.Style.FILL
        dotOuter.color = Pal.BRASS
        dotInner.style = Paint.Style.FILL
        dotInner.color = Pal.CARD
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val outer = minOf(width, height) / 2f - 9 * d
        rect.set(cx - outer, cy - outer, cx + outer, cy + outer)

        canvas.drawCircle(cx, cy, outer, track)
        if (progress > 0f) canvas.drawArc(rect, -90f, 360f * progress, false, arc)

        if (progress > 0f && progress < 1f) {
            val a = Math.toRadians((-90.0 + 360.0 * progress))
            val x = cx + outer * cos(a).toFloat()
            val y = cy + outer * sin(a).toFloat()
            canvas.drawCircle(x, y, 7 * d, dotOuter)
            canvas.drawCircle(x, y, 2.5f * d, dotInner)
        }

        val r1 = outer - 20 * d
        for (i in 0 until 60) {
            val big = i % 5 == 0
            val len = if (big) 9 * d else 4 * d
            tick.strokeWidth = if (big) 2 * d else 1 * d
            val a = Math.toRadians(i * 6.0 - 90.0)
            val ca = cos(a).toFloat()
            val sa = sin(a).toFloat()
            canvas.drawLine(cx + r1 * ca, cy + r1 * sa, cx + (r1 - len) * ca, cy + (r1 - len) * sa, tick)
        }
        canvas.drawCircle(cx, cy, r1 - 18 * d, hair)
    }
}

/* ---------- shared builders ---------- */

fun Context.lp(top: Int = 0): LinearLayout.LayoutParams {
    val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    p.topMargin = dp(top)
    return p
}

fun Context.wrapLp(): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)

fun Context.caps(text: String): TextView = label(text, 11f, Pal.BRASS, bold = true, spacing = 0.22f)

fun Context.card(): LinearLayout {
    val c = LinearLayout(this)
    c.orientation = LinearLayout.VERTICAL
    c.background = box(Pal.CARD, 18, Pal.BORDER, 1)
    c.setPadding(dp(18), dp(18), dp(18), dp(18))
    return c
}

fun Context.divider(): LinearLayout {
    val r = LinearLayout(this)
    r.orientation = LinearLayout.HORIZONTAL
    r.gravity = Gravity.CENTER_VERTICAL
    val a = View(this)
    a.setBackgroundColor(Pal.BORDER_DARK)
    val b = View(this)
    b.setBackgroundColor(Pal.BORDER_DARK)
    val mid = label("\u25C6", 10f, Pal.BRASS)
    mid.setPadding(dp(10), 0, dp(10), 0)
    r.addView(a, LinearLayout.LayoutParams(0, dp(1), 1f))
    r.addView(mid, wrapLp())
    r.addView(b, LinearLayout.LayoutParams(0, dp(1), 1f))
    return r
}

fun Context.newSwitch(onChange: (Boolean) -> Unit): Switch {
    val s = Switch(this)
    val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
    s.thumbTintList = ColorStateList(states, intArrayOf(Pal.CARD, 0xFFA79B80.toInt()))
    s.trackTintList = ColorStateList(states, intArrayOf(Pal.SAGE, 0xFFDDD3BC.toInt()))
    s.setOnCheckedChangeListener { _, checked -> onChange(checked) }
    return s
}

/** A title and a small line on the left, a control (switch or button) on the right. */
fun Context.controlRow(title: String, sub: String, control: View, titleSp: Float = 17f): LinearLayout {
    val r = LinearLayout(this)
    r.orientation = LinearLayout.HORIZONTAL
    r.gravity = Gravity.CENTER_VERTICAL
    val left = LinearLayout(this)
    left.orientation = LinearLayout.VERTICAL
    left.addView(label(title, titleSp, Pal.INK, serif = true, bold = true), lp())
    if (sub.isNotEmpty()) left.addView(label(sub, 13f, Pal.SOFT), lp(2))
    r.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    val p = wrapLp()
    p.leftMargin = dp(12)
    r.addView(control, p)
    return r
}

fun Context.switchRow(title: String, sub: String, sw: Switch): LinearLayout = controlRow(title, sub, sw)

/** A styled text box. [secret] makes a number-only hidden PIN field. */
fun Context.field(hint: String, number: Boolean = false, secret: Boolean = false): EditText {
    val e = EditText(this)
    e.hint = hint
    e.setSingleLine(true)
    e.inputType = when {
        secret -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        number -> InputType.TYPE_CLASS_NUMBER
        else -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
    }
    e.typeface = Typeface.SERIF
    e.setHintTextColor(0xFFA39A87.toInt())
    e.setTextColor(Pal.INK)
    e.textSize = 16f
    e.background = box(Pal.CARD, 14, Pal.BORDER_DARK, 1)
    e.setPadding(dp(16), dp(13), dp(16), dp(13))
    return e
}

/** A thin horizontal meter. */
class MeterView(context: Context) : View(context) {
    var fraction: Float = 0f
        set(v) {
            field = v.coerceIn(0f, 1f)
            invalidate()
        }
    var hot: Boolean = false
        set(v) {
            field = v
            invalidate()
        }

    private val back = Paint(Paint.ANTI_ALIAS_FLAG)
    private val front = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    init {
        back.color = Pal.TRACK
        front.color = Pal.BRASS
    }

    override fun onDraw(canvas: Canvas) {
        val h = height.toFloat()
        val r = h / 2f
        rect.set(0f, 0f, width.toFloat(), h)
        canvas.drawRoundRect(rect, r, r, back)
        if (fraction > 0f) {
            front.color = if (hot) Pal.OXBLOOD else Pal.BRASS
            rect.set(0f, 0f, maxOf(h, width * fraction), h)
            canvas.drawRoundRect(rect, r, r, front)
        }
    }
}

/** Seven small bars, oldest first, with a weekday under each. Today is brass. */
class BarsView(context: Context) : View(context) {
    private var values = LongArray(0)
    private var names = Array(0) { "" }
    private val d = resources.displayMetrics.density
    private val bar = Paint(Paint.ANTI_ALIAS_FLAG)
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    init {
        txt.textAlign = Paint.Align.CENTER
        txt.textSize = 11 * d
        txt.color = Pal.SOFT
    }

    fun set(v: LongArray, n: Array<String>) {
        values = v
        names = n
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val n = values.size
        if (n == 0) return
        var max = 1L
        for (x in values) if (x > max) max = x
        val slot = width.toFloat() / n
        val bw = slot * 0.46f
        val labelH = 20 * d
        val top = 6 * d
        val base = height - labelH
        for (i in 0 until n) {
            val cx = slot * i + slot / 2f
            val full = base - top
            val hgt = if (values[i] <= 0L) 3 * d else maxOf(3 * d, full * values[i].toFloat() / max.toFloat())
            bar.color = when {
                i == n - 1 -> Pal.BRASS
                values[i] <= 0L -> Pal.TRACK
                else -> Pal.BRASS_LIGHT
            }
            rect.set(cx - bw / 2f, base - hgt, cx + bw / 2f, base)
            canvas.drawRoundRect(rect, 4 * d, 4 * d, bar)
            canvas.drawText(names[i], cx, height - 4 * d, txt)
        }
    }
}
