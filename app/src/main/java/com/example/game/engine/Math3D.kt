package com.example.game.engine

import android.opengl.Matrix
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Aabb(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float
) {
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerY: Float get() = (minY + maxY) * 0.5f
    val centerZ: Float get() = (minZ + maxZ) * 0.5f
    val halfX: Float get() = (maxX - minX) * 0.5f
    val halfY: Float get() = (maxY - minY) * 0.5f
    val halfZ: Float get() = (maxZ - minZ) * 0.5f

    fun containsXZ(x: Float, z: Float, margin: Float = 0f): Boolean =
        x >= minX - margin && x <= maxX + margin && z >= minZ - margin && z <= maxZ + margin
}

object Math3D {
    fun clamp(v: Float, minVal: Float, maxVal: Float): Float =
        max(minVal, min(maxVal, v))

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun distSqXZ(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = bx - ax
        val dz = bz - az
        return dx * dx + dz * dz
    }

    fun dist3D(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float): Float {
        val dx = bx - ax
        val dy = by - ay
        val dz = bz - az
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    /**
     * Ray-AABB slab intersection returning distance >= 0f or -1f if no hit.
     */
    fun intersectRayAabb(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        box: Aabb,
        maxDist: Float
    ): Float {
        var tMin = 0f
        var tMax = maxDist

        if (abs(dx) < 1e-6f) {
            if (ox < box.minX || ox > box.maxX) return -1f
        } else {
            val invD = 1f / dx
            var t1 = (box.minX - ox) * invD
            var t2 = (box.maxX - ox) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            if (tMin > tMax) return -1f
        }

        if (abs(dy) < 1e-6f) {
            if (oy < box.minY || oy > box.maxY) return -1f
        } else {
            val invD = 1f / dy
            var t1 = (box.minY - oy) * invD
            var t2 = (box.maxY - oy) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            if (tMin > tMax) return -1f
        }

        if (abs(dz) < 1e-6f) {
            if (oz < box.minZ || oz > box.maxZ) return -1f
        } else {
            val invD = 1f / dz
            var t1 = (box.minZ - oz) * invD
            var t2 = (box.maxZ - oz) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            if (tMin > tMax) return -1f
        }

        return tMin
    }

    /**
     * Ray-Cylinder / Capsule approximation for soldier hitboxes.
     * Returns hit distance or -1f, and writes whether hit was headshot into outHeadshot[0].
     */
    fun intersectRaySoldier(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        sx: Float, sy: Float, sz: Float,
        radius: Float,
        height: Float,
        maxDist: Float,
        outHeadshot: BooleanArray
    ): Float {
        // Quick AABB check around soldier
        val box = Aabb(
            sx - radius, sy, sz - radius,
            sx + radius, sy + height, sz + radius
        )
        val t = intersectRayAabb(ox, oy, oz, dx, dy, dz, box, maxDist)
        if (t < 0f) return -1f
        val hitY = oy + dy * t
        outHeadshot[0] = hitY >= sy + height * 0.72f
        return t
    }

    fun setTransform(
        outMatrix: FloatArray,
        x: Float, y: Float, z: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        scaleX: Float = 1f,
        scaleY: Float = 1f,
        scaleZ: Float = 1f
    ) {
        Matrix.setIdentityM(outMatrix, 0)
        Matrix.translateM(outMatrix, 0, x, y, z)
        if (rotYDeg != 0f) Matrix.rotateM(outMatrix, 0, rotYDeg, 0f, 1f, 0f)
        if (rotXDeg != 0f) Matrix.rotateM(outMatrix, 0, rotXDeg, 1f, 0f, 0f)
        if (scaleX != 1f || scaleY != 1f || scaleZ != 1f) {
            Matrix.scaleM(outMatrix, 0, scaleX, scaleY, scaleZ)
        }
    }

    fun yawToForwardX(yawRad: Float): Float = sin(yawRad)
    fun yawToForwardZ(yawRad: Float): Float = -cos(yawRad)
}
