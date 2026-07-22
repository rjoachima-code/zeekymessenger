package com.example.zeekymessenger.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.example.zeekymessenger.R
import com.google.android.material.button.MaterialButton

class TooltipOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private var targetRect = RectF()
    private var onNextClick: (() -> Unit)? = null
    
    private val tooltipCard: View
    private val titleText: TextView
    private val bodyText: TextView
    private val nextButton: MaterialButton

    init {
        setWillNotDraw(false)
        setLayerType(LAYER_TYPE_HARDWARE, null)
        setBackgroundColor(Color.parseColor("#CC000000"))
        
        LayoutInflater.from(context).inflate(R.layout.view_tooltip, this, true)
        tooltipCard = findViewById(R.id.tooltipCard)
        titleText = findViewById(R.id.tooltipTitle)
        bodyText = findViewById(R.id.tooltipBody)
        nextButton = findViewById(R.id.tooltipNextButton)
        
        nextButton.setOnClickListener { onNextClick?.invoke() }
    }

    fun show(target: View, title: String, body: String, isLast: Boolean, onNext: () -> Unit) {
        visibility = VISIBLE
        this.onNextClick = onNext
        
        titleText.text = title
        bodyText.text = body
        nextButton.text = if (isLast) context.getString(R.string.tooltip_finish) else context.getString(R.string.tooltip_next)

        val location = IntArray(2)
        target.getLocationOnScreen(location)
        targetRect.set(
            location[0].toFloat(),
            location[1].toFloat(),
            (location[0] + target.width).toFloat(),
            (location[1] + target.height).toFloat()
        )
        
        // Position the card near the target
        val screenHeight = resources.displayMetrics.heightPixels
        if (location[1] > screenHeight / 2) {
            // Target is in bottom half, show tooltip above
            tooltipCard.y = (location[1] - tooltipCard.height - 100).toFloat()
        } else {
            // Target is in top half, show tooltip below
            tooltipCard.y = (location[1] + target.height + 100).toFloat()
        }
        
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(targetRect, maskPaint)
    }
}
