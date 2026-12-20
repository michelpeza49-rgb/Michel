package com.example.game.engine

import android.content.Context
import android.opengl.GLSurfaceView
import com.example.game.model.GraphicsQuality

class WarGLSurfaceView(
    context: Context,
    simulation: BattleSimulation,
    private val quality: GraphicsQuality
) : GLSurfaceView(context) {

    private val renderer: WarRenderer
    private var fixedSizeApplied = false

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        preserveEGLContextOnPause = true
        renderer = WarRenderer(simulation, quality)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!fixedSizeApplied && quality.resolutionScale < 0.99f && w > 0 && h > 0) {
            fixedSizeApplied = true
            val scaledW = (w * quality.resolutionScale).toInt().coerceAtLeast(320)
            val scaledH = (h * quality.resolutionScale).toInt().coerceAtLeast(240)
            post { holder.setFixedSize(scaledW, scaledH) }
        }
    }
}
