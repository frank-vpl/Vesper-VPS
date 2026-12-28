package io.vesper.vps.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.text.InputType
import android.util.TypedValue
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.OverScroller
import io.vesper.vps.R
import io.vesper.vps.domain.TerminalPalette
import io.vesper.vps.ssh.TerminalBuffer
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/** A directly focused terminal, with no local echo or persisted input field. */
internal class TerminalSurface(context: Context, private val buffer: TerminalBuffer) : View(context) {
    var onKey: (String, Boolean, Boolean, Boolean) -> Unit = { _, _, _, _ -> }
    var onCommit: (String) -> Unit = {}
    var onReview: (String) -> Unit = {}
    var onSize: (Int, Int) -> Unit = { _, _ -> }
    var onFont: (Int) -> Unit = {}
    var onTap: () -> Unit = {}
    var onSelect: (String) -> Unit = {}
    var onFollow: (Boolean) -> Unit = {}
    private val metrics = resources.displayMetrics
    private val inset = 6f * metrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.MONOSPACE }
    private val rectPaint = Paint()
    private val run = StringBuilder(128)
    private var cw = 1f
    private var ch = 1f
    private var textBaseline = 0f
    private var palette = TerminalPalette.VESPER_DARK
    private var sizeSp = 0
    private var anchor = -1L
    private var pendingScroll = 0f
    private val scroller = OverScroller(context)
    private var flingY = 0
    private val resize = Runnable {
        if (width > 0 && height > 0 && sizeSp > 0) {
            val cols = ((width - inset * 2) / cw).toInt().coerceIn(2, 512)
            val rows = ((height - inset) / ch).toInt().coerceIn(1, 256)
            onSize(cols, rows)
        }
    }
    var connected = false
        private set

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        contentDescription = context.getString(R.string.terminal)
        if (Build.VERSION.SDK_INT >= 26) importantForAutofill = IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }

    fun configure(theme: TerminalPalette, sp: Int, active: Boolean) {
        val changed = sizeSp != sp || connected != active
        palette = theme
        connected = active
        if (sizeSp != sp) {
            sizeSp = sp
            paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp.toFloat(), metrics)
            cw = max(1f, paint.measureText("0"))
            val fm = paint.fontMetrics
            ch = ceil(max(paint.textSize * 1.28f, fm.descent - fm.ascent))
            textBaseline = (ch - fm.descent - fm.ascent) / 2f
        }
        if (changed) {
            removeCallbacks(resize)
            postDelayed(resize, if (pinch) 90L else 0L)
            if (!active && hasFocus()) { hideIme(); clearFocus() }
            if (active && !hasFocus()) requestFocus()
        }
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        removeCallbacks(resize)
        // Avoid reflowing or sending PTY resizes for every IME animation frame.
        postDelayed(resize, if (oldw == 0) 0L else 70L)
    }

    override fun onDetachedFromWindow() {
        if (hasFocus()) hideIme()
        removeCallbacks(resize)
        scroller.forceFinished(true)
        super.onDetachedFromWindow()
    }

    fun cursorLeft(column: Int) = inset + column * cw
    fun cursorTop(row: Int) = inset / 2f + row * ch

    fun showIme() {
        if (!connected) return
        requestFocus()
        post { if (isAttachedToWindow && connected) context.getSystemService(InputMethodManager::class.java)?.showSoftInput(this, 0) }
    }
    fun hideIme() {
        context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(windowToken, 0)
    }
    fun follow() {
        scroller.forceFinished(true)
        pendingScroll = 0f
        if (anchor >= 0) { anchor = -1L; onFollow(true); invalidate() }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bg = palette.background.toInt()
        val fg = palette.foreground.toInt()
        val accent = palette.accent.toInt()
        canvas.drawColor(bg)
        val screen = buffer.frame(anchor)
        val y0 = inset / 2f
        for (y in screen.lines.indices) {
            val top = y0 + y * ch
            if (top >= height) break
            val line = screen.lines[y]
            val cursor = if (connected && screen.cursorY == y) screen.cursorX else -1
            val end = max(line.length(), cursor + 1)
            var x = 0
            while (x < end) {
                val style = line.ink(x)
                val cell = line.glyph(x)
                val isCursor = x == cursor
                val left = inset + x * cw
                val normalFg = if (style.fg == 0) fg else style.fg
                val normalBg = if (style.bg == 0) bg else style.bg
                val fill = if (isCursor) accent else if (style.reverse) normalFg else normalBg
                paint.color = if (isCursor) bg else if (style.reverse) normalBg else normalFg
                paint.isFakeBoldText = style.bold
                paint.isUnderlineText = style.underline
                run.setLength(0)
                run.append(cell)
                x++
                // Batch ASCII with common attributes. Non-ASCII glyphs keep cell alignment.
                if (!isCursor && cell.length == 1 && cell[0].code < 128) {
                    while (x < end && x != cursor && line.ink(x) === style) {
                        val next = line.glyph(x)
                        if (next.length != 1 || next[0].code >= 128) break
                        run.append(next)
                        x++
                    }
                } else if (x < end && line.glyph(x).isEmpty()) x++
                if (fill != bg) {
                    rectPaint.color = fill
                    canvas.drawRect(left, top, inset + x * cw, top + ch, rectPaint)
                }
                if (run.isNotEmpty()) canvas.drawText(run, 0, run.length, left, top + textBaseline, paint)
            }
        }
        if (anchor >= 0 && screen.live > screen.oldest) {
            val total = screen.live - screen.oldest + screen.lines.size
            val thumb = max(16f * metrics.density, height.toFloat() * screen.lines.size / total)
            val top = (height - thumb) * (screen.first - screen.oldest) / (screen.live - screen.oldest)
            rectPaint.color = palette.muted.toInt()
            canvas.drawRect(width - 2f * metrics.density, top, width.toFloat(), top + thumb, rectPaint)
        }
    }

    private fun moveBy(distance: Float) {
        pendingScroll += distance
        if (abs(pendingScroll) < ch) return
        val rows = (pendingScroll / ch).toInt()
        pendingScroll -= rows * ch
        val frame = buffer.frame(anchor)
        val target = (frame.first + rows).coerceIn(frame.oldest, frame.live)
        val wasFollowing = anchor < 0
        anchor = if (target == frame.live) -1L else target
        if (wasFollowing != (anchor < 0)) onFollow(anchor < 0)
        postInvalidateOnAnimation()
    }
    private var pinch = false
    private var scaleSize = 0f
    private val scale = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            scaleSize = sizeSp.toFloat()
            pinch = true
            scroller.forceFinished(true)
            return true
        }
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scaleSize = (scaleSize * detector.scaleFactor).coerceIn(10f, 22f)
            if (scaleSize.roundToInt() != sizeSp) configure(palette, scaleSize.roundToInt(), connected)
            return true
        }
        override fun onScaleEnd(detector: ScaleGestureDetector) {
            onFont(sizeSp)
        }
    }).apply { isQuickScaleEnabled = false }

    private val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean {
            scroller.forceFinished(true)
            pendingScroll = 0f
            return true
        }
        override fun onSingleTapUp(e: MotionEvent) = performClick()
        override fun onLongPress(e: MotionEvent) {
            if (pinch) return
            val f = buffer.frame(anchor)
            val line = f.lines[((e.y - inset/2) / ch).toInt().coerceIn(f.lines.indices)].text()
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onSelect(line)
        }
        override fun onScroll(e1: MotionEvent?, e2: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
            moveBy(distanceY)
            return true
        }
        override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
            flingY = 0
            scroller.fling(0, 0, 0, -velocityY.roundToInt(), 0, 0, -1000000, 1000000)
            postInvalidateOnAnimation()
            return true
        }
    })
    override fun computeScroll() {
        if (scroller.computeScrollOffset()) {
            moveBy((scroller.currY - flingY).toFloat())
            flingY = scroller.currY
            postInvalidateOnAnimation()
        }
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) pinch = false
        scale.onTouchEvent(event)
        if (!pinch) gestures.onTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) pinch = false
        return true
    }
    override fun performClick(): Boolean {
        super.performClick()
        if (connected) onTap()
        return true
    }
    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        val f = buffer.frame(anchor)
        info.text = f.lines.joinToString("\n") { it.text() }.trimEnd()
        info.isScrollable = f.oldest < f.live
        if (f.first > f.oldest) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
        if (f.first < f.live) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
    }
    override fun performAccessibilityAction(action: Int, arguments: android.os.Bundle?): Boolean {
        when (action) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> moveBy(height * .8f)
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> moveBy(-height * .8f)
            else -> return super.performAccessibilityAction(action, arguments)
        }
        return true
    }

    override fun onCheckIsTextEditor() = true
    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        if (!connected) return null
        outAttrs.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        outAttrs.imeOptions = EditorInfo.IME_ACTION_NONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI or
            EditorInfo.IME_FLAG_NO_FULLSCREEN
        if (Build.VERSION.SDK_INT >= 26) outAttrs.imeOptions = outAttrs.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        outAttrs.initialSelStart = 0
        outAttrs.initialSelEnd = 0
        return object : BaseInputConnection(this, true) {
            // Hold unfinished composition locally. Only the final committed text goes to SSH.
            private var pending = ""
            override fun setComposingText(text: CharSequence?, newCursorPosition: Int): Boolean {
                pending = text?.toString().orEmpty()
                return true
            }
            override fun finishComposingText(): Boolean {
                if (pending.isNotEmpty()) commitText(pending, 1)
                return true
            }
            override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
                pending = ""
                if (!connected || !isAttachedToWindow) return false
                val value = text?.toString().orEmpty()
                when {
                    value == "\n" || value == "\r" -> onKey("Enter", false, false, false)
                    value == "\t" -> onKey("Tab", false, false, false)
                    value.any { it.isISOControl() } -> onReview(value)
                    value.isNotEmpty() -> onCommit(value)
                }
                return true
            }
            override fun performEditorAction(actionCode: Int): Boolean {
                finishComposingText()
                if (connected) onKey("Enter", false, false, false)
                return true
            }
            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                if (!connected) return false
                val composing = minOf(pending.length, beforeLength.coerceAtLeast(0))
                pending = pending.dropLast(composing)
                repeat((beforeLength - composing).coerceIn(0, 128)) { onKey("Backspace", false, false, false) }
                repeat(afterLength.coerceIn(0, 128)) { onKey("Del", false, false, false) }
                return true
            }
            override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean =
                deleteSurroundingText(beforeLength, afterLength)
            override fun sendKeyEvent(event: KeyEvent): Boolean {
                if (!connected) return false
                return event.action == KeyEvent.ACTION_UP || onKeyDown(event.keyCode, event)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (!connected || KeyEvent.isModifierKey(keyCode)) return super.onKeyDown(keyCode, event)
        val label = when (keyCode) {
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> "Enter"
            KeyEvent.KEYCODE_DEL -> "Backspace"
            KeyEvent.KEYCODE_FORWARD_DEL -> "Del"
            KeyEvent.KEYCODE_INSERT -> "Ins"
            KeyEvent.KEYCODE_MOVE_HOME -> "Home"
            KeyEvent.KEYCODE_MOVE_END -> "End"
            KeyEvent.KEYCODE_PAGE_UP -> "PgUp"
            KeyEvent.KEYCODE_PAGE_DOWN -> "PgDn"
            KeyEvent.KEYCODE_ESCAPE -> "Esc"
            KeyEvent.KEYCODE_TAB -> "Tab"
            KeyEvent.KEYCODE_DPAD_UP -> "↑"
            KeyEvent.KEYCODE_DPAD_DOWN -> "↓"
            KeyEvent.KEYCODE_DPAD_LEFT -> "←"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "→"
            in KeyEvent.KEYCODE_F1..KeyEvent.KEYCODE_F12 -> "F" + (keyCode - KeyEvent.KEYCODE_F1 + 1)
            else -> null
        }
        if (label != null) onKey(label, event.isCtrlPressed, event.isAltPressed, event.isShiftPressed)
        else {
            val unicode = event.getUnicodeChar(event.metaState and
                (KeyEvent.META_CTRL_MASK or KeyEvent.META_ALT_MASK).inv())
            if (unicode !in 32..0x10ffff) return super.onKeyDown(keyCode, event)
            onKey(String(Character.toChars(unicode)), event.isCtrlPressed, event.isAltPressed, false)
        }
        return true
    }
}
