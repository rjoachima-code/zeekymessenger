package com.example.zeekymessenger.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.Choreographer
import java.util.*

class ParticleEffectView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val particles = mutableListOf<Particle>()
    private val random = Random()
    private val paint = Paint()

    data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var alpha: Int,
        val color: Int,
        val size: Float
    )

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            updateParticles()
            invalidate()
            if (particles.isNotEmpty()) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    fun triggerBurst(centerX: Float, centerY: Float, type: EffectType) {
        val count = 50
        val colors = when (type) {
            EffectType.CONFETTI -> intArrayOf(Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, Color.MAGENTA)
            EffectType.FIREWORKS -> intArrayOf(Color.YELLOW, Color.WHITE, Color.CYAN)
        }

        for (i in 0 until count) {
            val angle = random.nextDouble() * 2 * Math.PI
            val speed = random.nextFloat() * 15 + 5
            particles.add(
                Particle(
                    centerX,
                    centerY,
                    (Math.cos(angle) * speed).toFloat(),
                    (Math.sin(angle) * speed).toFloat(),
                    255,
                    colors[random.nextInt(colors.size)],
                    random.nextFloat() * 10 + 5
                )
            )
        }
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun updateParticles() {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.x += p.vx
            p.y += p.vy
            p.vy += 0.5f // Gravity
            p.alpha -= 5
            if (p.alpha <= 0) {
                iterator.remove()
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        for (p in particles) {
            paint.color = p.color
            paint.alpha = p.alpha
            canvas.drawCircle(p.x, p.y, p.size, paint)
        }
    }

    enum class EffectType {
        CONFETTI, FIREWORKS
    }
}
