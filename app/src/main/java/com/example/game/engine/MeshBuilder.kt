package com.example.game.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Vertex layout: [x, y, z, nx, ny, nz, r, g, b] = 9 floats = 36 bytes
 */
class Mesh(vertices: FloatArray) {
    val vertexCount: Int = vertices.size / 9
    private val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    fun draw(shader: WorldShaderProgram) {
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(shader.aPosLoc)
        GLES20.glVertexAttribPointer(shader.aPosLoc, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(shader.aNormalLoc)
        GLES20.glVertexAttribPointer(shader.aNormalLoc, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(shader.aColorLoc)
        GLES20.glVertexAttribPointer(shader.aColorLoc, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    companion object {
        private const val STRIDE_BYTES = 9 * 4
    }
}

class MeshBuilder {
    private val data = ArrayList<Float>(4096)

    fun addTriangle(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        data.add(x1); data.add(y1); data.add(z1); data.add(nx); data.add(ny); data.add(nz); data.add(r); data.add(g); data.add(b)
        data.add(x2); data.add(y2); data.add(z2); data.add(nx); data.add(ny); data.add(nz); data.add(r); data.add(g); data.add(b)
        data.add(x3); data.add(y3); data.add(z3); data.add(nx); data.add(ny); data.add(nz); data.add(r); data.add(g); data.add(b)
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        addTriangle(x1, y1, z1, x2, y2, z2, x3, y3, z3, nx, ny, nz, r, g, b)
        addTriangle(x1, y1, z1, x3, y3, z3, x4, y4, z4, nx, ny, nz, r, g, b)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        topShade: Float = 1.08f,
        sideShade: Float = 0.92f
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz

        val tr = (r * topShade).coerceAtMost(1f)
        val tg = (g * topShade).coerceAtMost(1f)
        val tb = (b * topShade).coerceAtMost(1f)
        val sr = r * sideShade
        val sg = g * sideShade
        val sb = b * sideShade

        // Front (+Z)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, r, g, b)
        // Back (-Z)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, sr, sg, sb)
        // Right (+X)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, sr, sg, sb)
        // Left (-X)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, sr, sg, sb)
        // Top (+Y)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, tr, tg, tb)
        // Bottom (-Y)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, sr * 0.8f, sg * 0.8f, sb * 0.8f)
    }

    fun addCylinder(
        cx: Float, bottomY: Float, cz: Float,
        radius: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float
    ) {
        val topY = bottomY + height
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val x0 = cx + cos(a0) * radius
            val z0 = cz + sin(a0) * radius
            val x1 = cx + cos(a1) * radius
            val z1 = cz + sin(a1) * radius
            val nx = cos((a0 + a1) * 0.5f)
            val nz = sin((a0 + a1) * 0.5f)
            addQuad(x0, bottomY, z0, x1, bottomY, z1, x1, topY, z1, x0, topY, z0, nx, 0f, nz, r, g, b)
            addTriangle(cx, topY, cz, x0, topY, z0, x1, topY, z1, 0f, 1f, 0f,
                (r * 1.08f).coerceAtMost(1f), (g * 1.08f).coerceAtMost(1f), (b * 1.08f).coerceAtMost(1f))
        }
    }

    fun addCone(
        cx: Float, bottomY: Float, cz: Float,
        radius: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float
    ) {
        val topY = bottomY + height
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val x0 = cx + cos(a0) * radius
            val z0 = cz + sin(a0) * radius
            val x1 = cx + cos(a1) * radius
            val z1 = cz + sin(a1) * radius
            val nx = cos((a0 + a1) * 0.5f)
            val nz = sin((a0 + a1) * 0.5f)
            addTriangle(x0, bottomY, z0, x1, bottomY, z1, cx, topY, cz, nx, 0.45f, nz, r, g, b)
        }
    }

    fun build(): Mesh = Mesh(data.toFloatArray())
}

/**
 * Holds reusable articulated 3D meshes for soldiers, weapons, pickups, and props.
 */
class SharedGameMeshes {
    val unitBox: Mesh = MeshBuilder().apply {
        addBox(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f)
    }.build()

    // Articulated soldier torso + tactical vest + backpack + shoulder pads
    val soldierTorso: Mesh = MeshBuilder().apply {
        // Core armored vest
        addBox(0f, 0.34f, 0f, 0.52f, 0.62f, 0.30f, 0.85f, 0.85f, 0.85f)
        // Chest armor plate
        addBox(0f, 0.38f, 0.14f, 0.42f, 0.42f, 0.08f, 0.65f, 0.65f, 0.65f)
        // Tactical belt & pouches
        addBox(0f, 0.06f, 0f, 0.54f, 0.12f, 0.33f, 0.38f, 0.38f, 0.38f)
        // Backpack
        addBox(0f, 0.37f, -0.21f, 0.36f, 0.44f, 0.16f, 0.55f, 0.55f, 0.55f)
        // Shoulder pads
        addBox(-0.30f, 0.54f, 0f, 0.14f, 0.18f, 0.24f, 0.72f, 0.72f, 0.72f)
        addBox(0.30f, 0.54f, 0f, 0.14f, 0.18f, 0.24f, 0.72f, 0.72f, 0.72f)
    }.build()

    // Articulated soldier head + tactical helmet + visor + comms mic
    val soldierHead: Mesh = MeshBuilder().apply {
        // Face / neck
        addBox(0f, 0.12f, 0f, 0.26f, 0.28f, 0.26f, 0.82f, 0.66f, 0.55f)
        // Tactical ballistic helmet
        addBox(0f, 0.26f, -0.01f, 0.33f, 0.20f, 0.34f, 0.32f, 0.35f, 0.38f)
        addBox(0f, 0.35f, -0.01f, 0.27f, 0.07f, 0.28f, 0.28f, 0.31f, 0.34f)
        // Glowing tactical visor
        addBox(0f, 0.19f, 0.14f, 0.26f, 0.08f, 0.05f, 1.0f, 1.0f, 1.0f)
        // Helmet comms antenna
        addBox(-0.18f, 0.34f, -0.06f, 0.03f, 0.22f, 0.03f, 0.22f, 0.22f, 0.22f)
    }.build()

    // Leg (hip down to boot)
    val soldierLeg: Mesh = MeshBuilder().apply {
        // Thigh
        addBox(0f, -0.20f, 0f, 0.18f, 0.40f, 0.20f, 0.78f, 0.78f, 0.78f)
        // Knee pad
        addBox(0f, -0.40f, 0.06f, 0.16f, 0.12f, 0.14f, 0.35f, 0.35f, 0.35f)
        // Shin + combat boot
        addBox(0f, -0.60f, 0f, 0.16f, 0.36f, 0.18f, 0.68f, 0.68f, 0.68f)
        addBox(0f, -0.78f, 0.04f, 0.18f, 0.12f, 0.28f, 0.20f, 0.20f, 0.20f)
    }.build()

    // Arm + tactical glove
    val soldierArm: Mesh = MeshBuilder().apply {
        addBox(0f, -0.22f, 0f, 0.14f, 0.48f, 0.14f, 0.78f, 0.78f, 0.78f)
        addBox(0f, -0.46f, 0f, 0.12f, 0.12f, 0.12f, 0.22f, 0.22f, 0.22f)
    }.build()

    // Detailed 3D Assault Rifle / Tactical Gun
    val rifleMesh: Mesh = MeshBuilder().apply {
        // Receiver body
        addBox(0f, 0f, 0.12f, 0.08f, 0.12f, 0.56f, 0.22f, 0.24f, 0.26f)
        // Stock
        addBox(0f, -0.02f, -0.22f, 0.07f, 0.14f, 0.22f, 0.16f, 0.16f, 0.18f)
        // Barrel
        addBox(0f, 0.02f, 0.52f, 0.04f, 0.04f, 0.36f, 0.14f, 0.14f, 0.16f)
        // Magazine
        addBox(0f, -0.14f, 0.18f, 0.06f, 0.18f, 0.09f, 0.28f, 0.28f, 0.30f)
        // Optic sight
        addBox(0f, 0.10f, 0.12f, 0.06f, 0.07f, 0.18f, 0.18f, 0.20f, 0.22f)
        // Accent rail
        addBox(0f, 0.07f, 0.32f, 0.05f, 0.03f, 0.22f, 0.90f, 0.65f, 0.20f)
    }.build()

    // Explosive Barrel
    val barrelMesh: Mesh = MeshBuilder().apply {
        addCylinder(0f, 0f, 0f, 0.48f, 1.32f, 12, 0.85f, 0.18f, 0.14f)
        addCylinder(0f, 0.55f, 0f, 0.50f, 0.16f, 12, 0.95f, 0.78f, 0.15f)
    }.build()

    // Pickup Medkit / Ammo Crate
    val pickupCrateMesh: Mesh = MeshBuilder().apply {
        addBox(0f, 0.24f, 0f, 0.54f, 0.42f, 0.54f, 0.90f, 0.90f, 0.90f)
        addBox(0f, 0.46f, 0f, 0.32f, 0.06f, 0.12f, 1.0f, 1.0f, 1.0f)
        addBox(0f, 0.46f, 0f, 0.12f, 0.06f, 0.32f, 1.0f, 1.0f, 1.0f)
    }.build()

    // Comms Relay / Objective Tower
    val relayTowerMesh: Mesh = MeshBuilder().apply {
        addBox(0f, 0.9f, 0f, 1.8f, 1.8f, 1.8f, 0.28f, 0.32f, 0.36f)
        addBox(0f, 2.3f, 0f, 1.1f, 1.2f, 1.1f, 0.36f, 0.40f, 0.45f)
        addCylinder(0f, 2.9f, 0f, 0.14f, 2.2f, 8, 0.55f, 0.58f, 0.62f)
        addBox(0f, 4.9f, 0f, 0.45f, 0.45f, 0.45f, 1.0f, 0.35f, 0.15f)
    }.build()

    // Shadow disc approximation (flat dark octagon)
    val shadowDisc: Mesh = MeshBuilder().apply {
        addCylinder(0f, 0f, 0f, 0.55f, 0.01f, 10, 0.05f, 0.05f, 0.06f)
    }.build()

    // Grenade sphere-box
    val grenadeMesh: Mesh = MeshBuilder().apply {
        addBox(0f, 0f, 0f, 0.24f, 0.30f, 0.24f, 0.24f, 0.34f, 0.20f)
        addBox(0f, 0.18f, 0f, 0.10f, 0.08f, 0.10f, 0.85f, 0.70f, 0.20f)
    }.build()
}
