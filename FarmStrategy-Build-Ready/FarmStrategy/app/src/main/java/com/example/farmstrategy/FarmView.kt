package com.example.farmstrategy

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

class FarmView(context: Context, private val state: Game) : View(context) {

    var onTapTile: ((Int) -> Unit)? = null
    var onTapPen: ((Int) -> Unit)? = null

    private var gridBottom = 0f
    private var cellW = 0f
    private var cellH = 0f
    private var penTop = 0f
    private var penW = 0f
    private var penH = 0f

    private val plowedPaint = fill(Color.rgb(112, 72, 40))
    private val grassPaint = fill(Color.rgb(98, 170, 70))
    private val penGrassPaint = fill(Color.rgb(150, 200, 110))
    private val barBack = fill(Color.argb(150, 0, 0, 0))
    private val barGreen = fill(Color.rgb(90, 220, 90))
    private val barYellow = fill(Color.rgb(255, 200, 60))
    private val gridLine = stroke(Color.argb(80, 0, 0, 0), 2f)
    private val fence = stroke(Color.rgb(139, 94, 60), 8f)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).also {
        it.textAlign = Paint.Align.CENTER
        it.color = Color.WHITE
    }

    private fun fill(color: Int): Paint = Paint().also {
        it.color = color
        it.style = Paint.Style.FILL
    }

    private fun stroke(color: Int, width: Float): Paint = Paint().also {
        it.color = color
        it.style = Paint.Style.STROKE
        it.strokeWidth = width
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        gridBottom = h * 0.66f
        cellW = w / COLS.toFloat()
        cellH = gridBottom / ROWS
        penTop = gridBottom
        penW = w / 3f
        penH = (h - gridBottom) / 2f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(60, 40, 25))
        drawFields(canvas)
        drawPens(canvas)
    }

    private fun drawFields(canvas: Canvas) {
        for (i in state.tiles.indices) {
            val t = state.tiles[i]
            val l = (i % COLS) * cellW
            val top = (i / COLS) * cellH
            val r = l + cellW
            val b = top + cellH

            canvas.drawRect(l, top, r, b, if (t.plowed) plowedPaint else grassPaint)
            canvas.drawRect(l, top, r, b, gridLine)

            val cx = l + cellW / 2f
            val cy = top + cellH / 2f
            val crop = t.crop
            if (crop != null) {
                val progress = (t.growth.toFloat() / crop.growMs).coerceIn(0f, 1f)
                val ready = t.isReady()
                drawEmoji(canvas, if (ready) crop.icon else "🌱", cx, cy, cellH * (0.3f + 0.4f * progress))
                if (!ready) {
                    canvas.drawRect(l + 8, b - 12, r - 8, b - 6, barBack)
                    canvas.drawRect(l + 8, b - 12, l + 8 + (cellW - 16) * progress, b - 6, barGreen)
                }
                if (t.thirst > WATER_OK) drawEmoji(canvas, "💧", r - 16, top + 18, cellH * 0.22f)
                if (t.pest) drawEmoji(canvas, "🐛", l + 16, top + 18, cellH * 0.22f)
            }
        }
    }

    private fun drawPens(canvas: Canvas) {
        canvas.drawRect(0f, penTop, width.toFloat(), height.toFloat(), penGrassPaint)
        for (p in 0 until PEN_COUNT) {
            val l = (p % 3) * penW
            val top = penTop + (p / 3) * penH
            val r = l + penW
            val b = top + penH
            canvas.drawRoundRect(RectF(l + 10, top + 10, r - 10, b - 10), 24f, 24f, fence)

            val cx = l + penW / 2f
            val cy = top + penH / 2f
            val a = state.pens[p]
            if (a == null) {
                drawEmoji(canvas, "➕", cx, cy, penH * 0.25f)
            } else {
                drawEmoji(canvas, a.type.icon, cx, cy - penH * 0.08f, penH * 0.4f)

                val food = a.food / 100f
                canvas.drawRect(l + 24, b - 36, r - 24, b - 26, barBack)
                canvas.drawRect(l + 24, b - 36, l + 24 + (penW - 48) * food, b - 26, barYellow)

                if (a.stock > 0) {
                    drawEmoji(canvas, "${a.type.productIcon}×${a.stock}", r - 40, top + 40, penH * 0.18f)
                }
                if (a.food <= 0f) {
                    drawEmoji(canvas, "❗", l + 40, top + 40, penH * 0.18f)
                }
            }
        }
    }

    private fun drawEmoji(canvas: Canvas, s: String, cx: Float, cy: Float, size: Float) {
        textPaint.textSize = size
        val y = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(s, cx, y, textPaint)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_UP) {
            if (e.y < gridBottom) {
                val col = (e.x / cellW).toInt().coerceIn(0, COLS - 1)
                val row = (e.y / cellH).toInt().coerceIn(0, ROWS - 1)
                onTapTile?.invoke(row * COLS + col)
            } else {
                val col = (e.x / penW).toInt().coerceIn(0, 2)
                val row = ((e.y - penTop) / penH).toInt().coerceIn(0, 1)
                onTapPen?.invoke(row * 3 + col)
            }
            performClick()
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}