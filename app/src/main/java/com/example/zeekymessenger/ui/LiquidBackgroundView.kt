package com.example.zeekymessenger.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.util.AttributeSet
import android.view.View
import android.view.Choreographer

class LiquidBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val shaderCode = """
        uniform float2 iResolution;
        uniform float iTime;

        float bubble(float2 uv, float2 pos, float radius, float feather) {
            float d = distance(uv, pos);
            return smoothstep(radius, radius - feather, d);
        }

        half4 main(float2 fragCoord) {
            float2 uv = fragCoord / iResolution.xy;
            
            // Movement logic
            float2 pos1 = float2(0.3 + 0.1 * sin(iTime * 0.5), 0.4 + 0.1 * cos(iTime * 0.7));
            float2 pos2 = float2(0.7 + 0.1 * cos(iTime * 0.4), 0.6 + 0.1 * sin(iTime * 0.6));
            
            // Base dark background
            float3 baseColor = float3(0.04, 0.04, 0.05); // #0A0A0C
            
            // Liquid blobs
            float b1 = bubble(uv, pos1, 0.6, 0.5);
            float b2 = bubble(uv, pos2, 0.5, 0.4);
            
            float3 color1 = float3(0.2, 0.0, 0.5); // Indigo
            float3 color2 = float3(0.0, 0.3, 0.4); // Cyan/Teal
            
            float3 finalColor = baseColor;
            finalColor = mix(finalColor, color1, b1 * 0.3);
            finalColor = mix(finalColor, color2, b2 * 0.3);
            
            return half4(finalColor, 1.0);
        }
    """.trimIndent()

    private val runtimeShader = RuntimeShader(shaderCode)
    private val shaderPaint = Paint().apply {
        shader = runtimeShader
    }

    private var startTime = System.currentTimeMillis()

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            val elapsedTime = (System.currentTimeMillis() - startTime) / 1000f
            runtimeShader.setFloatUniform("iTime", elapsedTime)
            invalidate()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        runtimeShader.setFloatUniform("iResolution", w.toFloat(), h.toFloat())
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shaderPaint)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }
}
