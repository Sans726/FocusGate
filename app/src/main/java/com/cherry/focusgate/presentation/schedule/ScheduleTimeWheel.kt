package com.cherry.focusgate.presentation.schedule

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.presentation.profile.profileAccentV61
import com.cherry.focusgate.presentation.profile.profileGlassV61
import java.util.Locale

/** Two native, snapping number wheels. Taps and flings never open an IME. */
@Composable
internal fun ScheduleTimeWheel(
    label: String,
    minuteOfDay: Int,
    onTimeChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current
    val accent = profileAccentV61(fg)
    Column(modifier) {
        Text(label, color = fg.textMuted, style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(168.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(profileGlassV61(fg, 0.65f))
            .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(22.dp))) {
            Box(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 5.dp)
                .height(48.dp).clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.12f))
                .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(12.dp)))
            key(fg.isLight) {
                AndroidView(
                    factory = { context ->
                        val theme = if (fg.isLight) android.R.style.Theme_Material_Light_NoActionBar
                            else android.R.style.Theme_Material_NoActionBar
                        ClockWheelView(ContextThemeWrapper(context, theme), label)
                    },
                    update = { it.bind(minuteOfDay, fg.text.toArgb(), onTimeChange) },
                    modifier = Modifier.align(Alignment.Center).widthIn(max = 180.dp)
                        .fillMaxSize().padding(horizontal = 4.dp)
                )
            }
        }
    }
}

private class ClockWheelView(context: Context, label: String) : LinearLayout(context) {
    private val hours = ClockNumberWheel(context).apply {
        minValue = 0
        maxValue = 23
        contentDescription = "$label: horas"
    }
    private val minutes = ClockNumberWheel(context).apply {
        minValue = 0
        maxValue = 59
        contentDescription = "$label: minutos"
    }
    private val separator = TextView(context).apply {
        text = ":"
        textSize = 28f
        gravity = Gravity.CENTER
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private var changingProgrammatically = false
    private var onTimeChange: (Int) -> Unit = {}

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(hours, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        addView(separator, LayoutParams((14 * resources.displayMetrics.density).toInt(), LayoutParams.MATCH_PARENT))
        addView(minutes, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        listOf(hours, minutes).forEach { wheel ->
            wheel.wrapSelectorWheel = true
            wheel.setFormatter { String.format(Locale.ROOT, "%02d", it) }
            wheel.setOnValueChangedListener { _, _, _ ->
                if (!changingProgrammatically) onTimeChange(hours.value * 60 + minutes.value)
            }
        }
    }

    fun bind(minuteOfDay: Int, color: Int, onChange: (Int) -> Unit) {
        onTimeChange = onChange
        changingProgrammatically = true
        val normalized = minuteOfDay.coerceIn(0, 1440) % 1440
        if (hours.value != normalized / 60) hours.value = normalized / 60
        if (minutes.value != normalized % 60) minutes.value = normalized % 60
        changingProgrammatically = false
        separator.setTextColor(color)
        listOf(hours, minutes).forEach { wheel ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                wheel.textColor = color
                wheel.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 28f, resources.displayMetrics)
                wheel.selectionDividerHeight = 0
            }
            for (index in 0 until wheel.childCount) {
                (wheel.getChildAt(index) as? EditText)?.apply {
                    setTextColor(color)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
                    inputType = InputType.TYPE_NULL
                    showSoftInputOnFocus = false
                    isFocusable = false
                    isCursorVisible = false
                    isLongClickable = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }
            }
        }
    }
}

private class ClockNumberWheel(context: Context) : NumberPicker(context) {
    private var labelledProvider: AccessibilityNodeProvider? = null
    init {
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
    }

    // NumberPicker constructs virtual nodes without carrying the View's label.
    // Keep the native increment/decrement actions and label each wheel explicitly.
    override fun getAccessibilityNodeProvider(): AccessibilityNodeProvider? {
        val delegate = super.getAccessibilityNodeProvider() ?: return null
        return labelledProvider ?: object : AccessibilityNodeProvider() {
            override fun createAccessibilityNodeInfo(virtualViewId: Int): AccessibilityNodeInfo? {
                val info = delegate.createAccessibilityNodeInfo(virtualViewId) ?: return null
                if (virtualViewId == View.NO_ID) info.contentDescription = this@ClockNumberWheel.contentDescription
                if (info.className == EditText::class.java.name) {
                    info.className = TextView::class.java.name
                    info.isEditable = false
                    info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_TEXT)
                    info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_PASTE)
                    info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CUT)
                }
                return info
            }

            override fun performAction(virtualViewId: Int, action: Int, arguments: Bundle?): Boolean =
                delegate.performAction(virtualViewId, action, arguments)

            override fun findFocus(focus: Int): AccessibilityNodeInfo? = delegate.findFocus(focus)

            override fun findAccessibilityNodeInfosByText(text: String, virtualViewId: Int): MutableList<AccessibilityNodeInfo>? =
                delegate.findAccessibilityNodeInfosByText(text, virtualViewId)
        }.also { labelledProvider = it }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) parent?.requestDisallowInterceptTouchEvent(true)
        val handled = super.dispatchTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            parent?.requestDisallowInterceptTouchEvent(false)
        }
        return handled
    }
}
