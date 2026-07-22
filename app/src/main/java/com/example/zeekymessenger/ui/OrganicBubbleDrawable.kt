package com.example.zeekymessenger.ui

import android.graphics.*
import android.graphics.drawable.Drawable

class OrganicBubbleDrawable(
    private val isSent: Boolean,
    private val bubbleColor: Int,
    private val tailColor: Int,
    private val gradientColors: IntArray? = null
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    override fun draw(canvas: Canvas) {
        val r = bounds
        val cornerRadius = 60f
        
        path.reset()
        
        val rect = RectF(r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat())
        
        val radii = if (isSent) {
            // Rounded everywhere except bottom-right
            floatArrayOf(
                cornerRadius, cornerRadius, // Top-left
                cornerRadius, cornerRadius, // Top-right
                0f, 0f,                     // Bottom-right (SHARP)
                cornerRadius, cornerRadius  // Bottom-left
            )
        } else {
            // Rounded everywhere except bottom-left
            floatArrayOf(
                cornerRadius, cornerRadius, // Top-left
                cornerRadius, cornerRadius, // Top-right
                cornerRadius, cornerRadius, // Bottom-right
                0f, 0f                      // Bottom-left (SHARP)
            )
        }

        path.addRoundRect(rect, radii, Path.Direction.CW)

        if (gradientColors != null && gradientColors.size >= 2) {
            paint.shader = LinearGradient(
                r.left.toFloat(), r.top.toFloat(),
                r.right.toFloat(), r.bottom.toFloat(),
                gradientColors, null, Shader.TileMode.CLAMP
            )
        } else {
            paint.shader = null
            paint.color = bubbleColor
        }
        
        canvas.drawPath(path, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
