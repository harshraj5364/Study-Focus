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
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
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

/** The calm full-screen card shown over a blocked app. */
class BlockView(
    context: Context,
    appName: String,
    until: String,
    private val onHome: () -> Unit
) : FrameLayout(context) {

    init {
        setBackgroundColor(Pal.NIGHT)
        isClickable = true
        isFocusable = true
        isFocusableInTouchMode = true

        val col = LinearLayout(context)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.setPadding(context.dp(32), 0, context.dp(32), 0)

        val mark = ImageView(context)
        mark.setImageResource(R.drawable.ic_launcher_foreground)
        mark.setColorFilter(Pal.BRASS_LIGHT)
        col.addView(mark, LinearLayout.LayoutParams(context.dp(150), context.dp(150)))

        val caps = context.label("STUDY MODE IS ON", 12f, Pal.BRASS_LIGHT, bold = true, spacing = 0.28f)
        caps.gravity = Gravity.CENTER
        col.addView(caps, gap(context, 8))

        val title = context.label("$appName can wait.", 32f, Pal.CARD, serif = true, bold = true)
        title.gravity = Gravity.CENTER
        col.addView(title, gap(context, 12))

        val quote = context.label(
            QUOTES[(System.currentTimeMillis() % QUOTES.size).toInt()],
            17f, 0xFFB7BFCC.toInt(), serif = true, italic = true
        )
        quote.gravity = Gravity.CENTER
        col.addView(quote, gap(context, 14))

        if (until.isNotEmpty()) {
            val when_ = context.label("Study mode $until.", 14f, Pal.BRASS_LIGHT)
            when_.gravity = Gravity.CENTER
            col.addView(when_, gap(context, 18))
        }

        val btn = context.pill("Return home", true, Pal.BRASS_LIGHT, Pal.NIGHT) { onHome() }
        col.addView(btn, LinearLayout.LayoutParams(context.dp(230), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = context.dp(30)
        })

        addView(col, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ))
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestFocus()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_UP) onHome()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun gap(c: Context, topDp: Int): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.topMargin = c.dp(topDp)
        return p
    }

    companion object {
        private val QUOTES = listOf(
            "Small hours of focus build large lives.",
            "The work you postpone is the work that waits.",
            "Attention is the quiet kind of courage.",
            "Finish this, then wander freely.",
            "Let the feed wait. Your future will not."
        )
    }
}
