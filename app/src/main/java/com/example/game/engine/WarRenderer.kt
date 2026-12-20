package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.GraphicsQuality
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class WarRenderer(
    private val simulation: BattleSimulation,
    private val quality: GraphicsQuality
) : GLSurfaceView.Renderer {

    private lateinit var worldShader: WorldShaderProgram
    private lateinit var particleShader: ParticleShaderProgram
    private lateinit var meshes: SharedGameMeshes

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val partMatrix = FloatArray(16)

    // Pre-allocated dynamic arrays for lights and particle quads (zero GC per frame)
    private val lightPosArray = FloatArray(12)
    private val lightColorArray = FloatArray(12)
    private val maxParticleVertices = 400 * 6 * 7 // up to 400 quads, 6 verts, 7 floats (x,y,z,r,g,b,a)
    private val particleFloats = FloatArray(maxParticleVertices)
    private val particleBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(maxParticleVertices * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    private var lastFrameNanos = System.nanoTime()
    private var fpsCounter = 0
    private var fpsTimerSec = 0f
    private var currentFps = 60
    private var surfaceAspect = 1.6f
    private var currentFov = 62f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        val fog = simulation.scene.map.fogColorRgb
        GLES20.glClearColor(fog[0], fog[1], fog[2], 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        worldShader = WorldShaderProgram()
        particleShader = ParticleShaderProgram()
        meshes = SharedGameMeshes()
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        surfaceAspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projectionMatrix, 0, currentFov, surfaceAspect, 0.25f, 240f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNanos = now

        fpsCounter++
        fpsTimerSec += dt
        if (fpsTimerSec >= 0.5f) {
            currentFps = (fpsCounter / fpsTimerSec).toInt().coerceIn(1, 120)
            fpsCounter = 0
            fpsTimerSec = 0f
        }

        simulation.step(dt, currentFps)

        // Smooth FOV zoom on ADS / sprint pullback
        val targetFov = when {
            simulation.inputAiming -> 43f
            simulation.inputSprinting -> 68f
            else -> 60f
        }
        if (abs(currentFov - targetFov) > 0.1f) {
            currentFov = Math3D.lerp(currentFov, targetFov, dt * 10f)
            Matrix.perspectiveM(projectionMatrix, 0, currentFov, surfaceAspect, 0.25f, 240f)
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val camPos = simulation.computeCameraPosition()
        val target = simulation.computeCameraLookTarget(camPos)
        Matrix.setLookAtM(
            viewMatrix, 0,
            camPos[0], camPos[1], camPos[2],
            target[0], target[1], target[2],
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        val map = simulation.scene.map
        GLES20.glUseProgram(worldShader.programId)

        // Upload lighting & fog uniforms
        GLES20.glUniform3fv(worldShader.uSunDirLoc, 1, map.sunDir, 0)
        GLES20.glUniform3fv(worldShader.uSunColorLoc, 1, map.sunColorRgb, 0)
        GLES20.glUniform3fv(worldShader.uSkyColorLoc, 1, map.skyTopRgb, 0)
        GLES20.glUniform3fv(worldShader.uGroundColorLoc, 1, map.groundAccentRgb, 0)
        GLES20.glUniform3fv(worldShader.uFogColorLoc, 1, map.fogColorRgb, 0)
        GLES20.glUniform1f(worldShader.uFogDensityLoc, map.fogDensity)
        GLES20.glUniform3fv(worldShader.uCameraPosLoc, 1, camPos, 0)

        // Upload dynamic point lights
        val lights = simulation.dynamicLights
        val lightCount = lights.size.coerceAtMost(quality.maxDynamicLights).coerceAtMost(4)
        for (i in 0 until lightCount) {
            val l = lights[i]
            val fade = (l.life * 4f).coerceIn(0.2f, 1.5f)
            lightPosArray[i * 3] = l.x
            lightPosArray[i * 3 + 1] = l.y
            lightPosArray[i * 3 + 2] = l.z
            lightColorArray[i * 3] = l.r * fade
            lightColorArray[i * 3 + 1] = l.g * fade
            lightColorArray[i * 3 + 2] = l.b * fade
        }
        GLES20.glUniform1i(worldShader.uActiveLightsLoc, lightCount)
        if (lightCount > 0) {
            GLES20.glUniform3fv(worldShader.uLightPosLoc, 4, lightPosArray, 0)
            GLES20.glUniform3fv(worldShader.uLightColorLoc, 4, lightColorArray, 0)
        }

        // 1. Draw sky dome centered around camera
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        Math3D.setTransform(modelMatrix, camPos[0], 0f, camPos[2])
        drawMesh(simulation.scene.skyDomeMesh, 1f, 1f, 1f, emissive = 0.72f)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // 2. Draw static 3D map world
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(simulation.scene.staticWorldMesh, 1f, 1f, 1f, emissive = 0f)

        // 3. Draw Objective Comms Relay Tower
        if (simulation.relayExists && !simulation.relayDestroyed) {
            val rx = simulation.scene.relayPosition.first
            val rz = simulation.scene.relayPosition.second
            Math3D.setTransform(modelMatrix, rx, 0f, rz)
            val pulse = (sin(System.currentTimeMillis() * 0.006).toFloat() * 0.5f + 0.5f) * 0.25f
            drawMesh(meshes.relayTowerMesh, 1f, 1f, 1f, emissive = pulse)
        }

        // 4. Draw explosive barrels
        for (b in simulation.barrels) {
            if (b.exploded) continue
            Math3D.setTransform(modelMatrix, b.x, 0f, b.z)
            drawMesh(meshes.barrelMesh, 1f, 1f, 1f, emissive = 0.05f)
        }

        // 5. Draw rotating supply pickups (Medkit / Ammo / Armor)
        for (p in simulation.pickups) {
            if (p.collected) continue
            val bobY = 0.15f + sin(p.spinAngle * 0.04f) * 0.12f
            Math3D.setTransform(modelMatrix, p.x, bobY, p.z, rotYDeg = p.spinAngle)
            when (p.kind) {
                PickupKind.HEALTH -> drawMesh(meshes.pickupCrateMesh, 0.2f, 0.95f, 0.45f, emissive = 0.35f)
                PickupKind.AMMO -> drawMesh(meshes.pickupCrateMesh, 0.98f, 0.76f, 0.18f, emissive = 0.35f)
                PickupKind.ARMOR -> drawMesh(meshes.pickupCrateMesh, 0.25f, 0.75f, 1.0f, emissive = 0.35f)
            }
        }

        // 6. Draw active grenades
        for (g in simulation.activeGrenades) {
            Math3D.setTransform(modelMatrix, g.x, g.y, g.z, rotYDeg = g.fuseSec * 360f)
            drawMesh(meshes.grenadeMesh, 1f, 1f, 1f, emissive = 0.15f)
        }

        // 7. Draw MICHEL (Player 3rd-person articulated soldier)
        val op = simulation.config.operator
        drawArticulatedSoldier(
            x = simulation.playerX,
            y = simulation.playerY,
            z = simulation.playerZ,
            yawRad = simulation.playerYawRad,
            walkPhase = simulation.playerWalkPhase,
            scale = 1.0f,
            primaryRgb = op.armorPrimaryRgb,
            secondaryRgb = op.armorSecondaryRgb,
            visorRgb = op.visorRgb,
            weaponRgb = simulation.config.primaryWeapon.accentRgb,
            recoilOffset = simulation.playerRecoilOffset,
            hitFlash = simulation.playerHitFlash,
            aimPitchDeg = if (simulation.inputAiming || simulation.inputFiring) {
                Math.toDegrees((-simulation.cameraPitchRad).toDouble()).toFloat()
            } else 0f
        )

        // 8. Draw AI Enemy & Allied Soldiers
        for (s in simulation.soldiers) {
            if (s.isDead) continue
            val primaryRgb: FloatArray
            val secondaryRgb: FloatArray
            val visorRgb: FloatArray
            when {
                !s.isEnemy -> {
                    primaryRgb = floatArrayOf(0.20f, 0.42f, 0.65f)
                    secondaryRgb = floatArrayOf(0.14f, 0.24f, 0.38f)
                    visorRgb = floatArrayOf(0.35f, 0.85f, 1.0f)
                }
                s.archetype == SoldierArchetype.COMMANDER_BOSS -> {
                    primaryRgb = floatArrayOf(0.55f, 0.12f, 0.12f)
                    secondaryRgb = floatArrayOf(0.22f, 0.16f, 0.12f)
                    visorRgb = floatArrayOf(1.0f, 0.78f, 0.12f)
                }
                s.archetype == SoldierArchetype.HEAVY -> {
                    primaryRgb = floatArrayOf(0.38f, 0.18f, 0.16f)
                    secondaryRgb = floatArrayOf(0.18f, 0.14f, 0.14f)
                    visorRgb = floatArrayOf(1.0f, 0.25f, 0.15f)
                }
                else -> {
                    primaryRgb = floatArrayOf(0.34f, 0.24f, 0.22f)
                    secondaryRgb = floatArrayOf(0.20f, 0.16f, 0.15f)
                    visorRgb = floatArrayOf(0.95f, 0.22f, 0.18f)
                }
            }
            drawArticulatedSoldier(
                x = s.x, y = s.y, z = s.z,
                yawRad = s.yawRad,
                walkPhase = s.walkPhase,
                scale = s.scale,
                primaryRgb = primaryRgb,
                secondaryRgb = secondaryRgb,
                visorRgb = visorRgb,
                weaponRgb = floatArrayOf(0.3f, 0.3f, 0.32f),
                recoilOffset = s.recoilKick,
                hitFlash = s.hitFlashSec * 3.5f,
                aimPitchDeg = 0f
            )
        }

        // 9. Draw 3D Billboarded Particles (Smoke, Fire, Muzzle Flash, Sparks) & Bullet Tracers
        drawParticles(camPos)
    }

    private fun drawMesh(mesh: Mesh, r: Float, g: Float, b: Float, emissive: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uModelMatrixLoc, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(worldShader.uColorTintLoc, r, g, b)
        GLES20.glUniform1f(worldShader.uEmissiveBoostLoc, emissive)
        mesh.draw(worldShader)
    }

    private fun drawArticulatedSoldier(
        x: Float, y: Float, z: Float,
        yawRad: Float,
        walkPhase: Float,
        scale: Float,
        primaryRgb: FloatArray,
        secondaryRgb: FloatArray,
        visorRgb: FloatArray,
        weaponRgb: FloatArray,
        recoilOffset: Float,
        hitFlash: Float,
        aimPitchDeg: Float
    ) {
        val yawDeg = Math.toDegrees((-yawRad).toDouble()).toFloat() + 180f
        val flash = hitFlash.coerceIn(0f, 0.8f)

        // Ground shadow disc
        if (quality.renderShadows) {
            Math3D.setTransform(modelMatrix, x, 0.02f, z, scaleX = scale, scaleY = 1f, scaleZ = scale)
            drawMesh(meshes.shadowDisc, 0.2f, 0.2f, 0.2f, emissive = 0f)
        }

        // Base hip root transform
        Matrix.setIdentityM(partMatrix, 0)
        Matrix.translateM(partMatrix, 0, x, y + 0.84f * scale, z)
        Matrix.rotateM(partMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(partMatrix, 0, scale, scale, scale)

        val legSwing = sin(walkPhase) * 28f

        // Left Leg
        System.arraycopy(partMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, -0.14f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, legSwing, 1f, 0f, 0f)
        drawMesh(meshes.soldierLeg, secondaryRgb[0], secondaryRgb[1], secondaryRgb[2], flash)

        // Right Leg
        System.arraycopy(partMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0.14f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, -legSwing, 1f, 0f, 0f)
        drawMesh(meshes.soldierLeg, secondaryRgb[0], secondaryRgb[1], secondaryRgb[2], flash)

        // Torso
        System.arraycopy(partMatrix, 0, modelMatrix, 0, 16)
        drawMesh(meshes.soldierTorso, primaryRgb[0], primaryRgb[1], primaryRgb[2], flash)

        // Head + Helmet
        System.arraycopy(partMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0f, 0.65f, 0f)
        drawMesh(meshes.soldierHead, visorRgb[0] * 0.5f + 0.5f, visorRgb[1] * 0.5f + 0.5f, visorRgb[2] * 0.5f + 0.5f, flash + 0.12f)

        // Left Support Arm
        System.arraycopy(partMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, -0.32f, 0.50f, 0.05f)
        Matrix.rotateM(modelMatrix, 0, -55f + aimPitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, 18f, 0f, 0f, 1f)
        drawMesh(meshes.soldierArm, primaryRgb[0], primaryRgb[1], primaryRgb[2], flash)

        // Right Firing Arm
        System.arraycopy(partMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0.30f, 0.50f, 0.05f)
        Matrix.rotateM(modelMatrix, 0, -68f + aimPitchDeg, 1f, 0f, 0f)
        drawMesh(meshes.soldierArm, primaryRgb[0], primaryRgb[1], primaryRgb[2], flash)

        // 3D Rifle held forward with recoil kick
        System.arraycopy(partMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0.24f, 0.40f, 0.28f - recoilOffset)
        Matrix.rotateM(modelMatrix, 0, aimPitchDeg, 1f, 0f, 0f)
        drawMesh(meshes.rifleMesh, 0.8f + weaponRgb[0] * 0.2f, 0.8f + weaponRgb[1] * 0.2f, 0.8f + weaponRgb[2] * 0.2f, flash)
    }

    private fun drawParticles(camPos: FloatArray) {
        val list = simulation.particles
        if (list.isEmpty()) return

        GLES20.glUseProgram(particleShader.programId)
        GLES20.glUniformMatrix4fv(particleShader.uMvpMatrixLoc, 1, false, vpMatrix, 0)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        var idx = 0
        val count = list.size.coerceAtMost(380)
        for (i in 0 until count) {
            val p = list[i]
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            val alpha = when (p.kind) {
                ParticleKind.SMOKE -> t * 0.55f
                ParticleKind.FIRE -> t * 0.92f
                ParticleKind.MUZZLE -> t
                ParticleKind.TRACER -> t * 0.95f
                ParticleKind.SPARK -> t
            }

            if (p.kind == ParticleKind.TRACER) {
                // Draw 3D ribbon quad from start to end
                val dx = p.endX - p.x
                val dy = p.endY - p.y
                val dz = p.endZ - p.z
                val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
                // Cross with up-ish vector for thickness
                var px = -dz / len
                var pz = dx / len
                val pLen = sqrt(px * px + pz * pz).coerceAtLeast(0.01f)
                px = (px / pLen) * 0.045f
                pz = (pz / pLen) * 0.045f

                idx = pushQuad(
                    idx,
                    p.x - px, p.y, p.z - pz,
                    p.x + px, p.y, p.z + pz,
                    p.endX + px, p.endY, p.endZ + pz,
                    p.endX - px, p.endY, p.endZ - pz,
                    p.r, p.g, p.b, alpha
                )
            } else {
                // Billboard quad facing camera
                val vx = camPos[0] - p.x
                val vz = camPos[2] - p.z
                val vLen = sqrt(vx * vx + vz * vz).coerceAtLeast(0.01f)
                val rx = (-vz / vLen) * p.size * 0.5f
                val rz = (vx / vLen) * p.size * 0.5f
                val hy = p.size * 0.5f

                idx = pushQuad(
                    idx,
                    p.x - rx, p.y - hy, p.z - rz,
                    p.x + rx, p.y - hy, p.z + rz,
                    p.x + rx, p.y + hy, p.z + rz,
                    p.x - rx, p.y + hy, p.z - rz,
                    p.r, p.g, p.b, alpha
                )
            }
        }

        val vertCount = idx / 7
        if (vertCount > 0) {
            particleBuffer.position(0)
            particleBuffer.put(particleFloats, 0, idx)
            particleBuffer.position(0)

            GLES20.glEnableVertexAttribArray(particleShader.aPosLoc)
            GLES20.glVertexAttribPointer(particleShader.aPosLoc, 3, GLES20.GL_FLOAT, false, 7 * 4, particleBuffer)

            particleBuffer.position(3)
            GLES20.glEnableVertexAttribArray(particleShader.aColorLoc)
            GLES20.glVertexAttribPointer(particleShader.aColorLoc, 4, GLES20.GL_FLOAT, false, 7 * 4, particleBuffer)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertCount)
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun pushQuad(
        startIdx: Int,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float, a: Float
    ): Int {
        if (startIdx + 42 >= maxParticleVertices) return startIdx
        var i = startIdx
        fun v(x: Float, y: Float, z: Float) {
            particleFloats[i++] = x; particleFloats[i++] = y; particleFloats[i++] = z
            particleFloats[i++] = r; particleFloats[i++] = g; particleFloats[i++] = b; particleFloats[i++] = a
        }
        v(x1, y1, z1); v(x2, y2, z2); v(x3, y3, z3)
        v(x1, y1, z1); v(x3, y3, z3); v(x4, y4, z4)
        return i
    }
}
