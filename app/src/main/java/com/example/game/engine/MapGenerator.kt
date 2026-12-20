package com.example.game.engine

import com.example.game.model.GameMap
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class BarrelSpawn(
    val x: Float,
    val z: Float
)

data class GeneratedMapScene(
    val map: GameMap,
    val arenaHalfSize: Float,
    val staticWorldMesh: Mesh,
    val skyDomeMesh: Mesh,
    val colliders: List<Aabb>,
    val coverPoints: List<Pair<Float, Float>>,
    val enemySpawns: List<Pair<Float, Float>>,
    val initialBarrels: List<BarrelSpawn>,
    val relayPosition: Pair<Float, Float>,
    val playerSpawn: Pair<Float, Float>
)

object MapGenerator {

    fun generate(map: GameMap): GeneratedMapScene {
        val halfSize = 46f
        val worldBuilder = MeshBuilder()
        val colliders = ArrayList<Aabb>()
        val coverPoints = ArrayList<Pair<Float, Float>>()
        val barrels = ArrayList<BarrelSpawn>()

        // 1. Detailed tiled ground with subtle tactical checker/grid variation + relief strips
        val tileStep = 4f
        val steps = ((halfSize * 2f) / tileStep).toInt()
        val g1 = map.groundRgb
        val g2 = map.groundAccentRgb
        val rng = Random(map.ordinal * 9173 + 42)

        for (ix in 0 until steps) {
            for (iz in 0 until steps) {
                val x0 = -halfSize + ix * tileStep
                val z0 = -halfSize + iz * tileStep
                val x1 = x0 + tileStep
                val z1 = z0 + tileStep
                val useAlt = (ix + iz) % 2 == 0
                val jitter = (rng.nextFloat() - 0.5f) * 0.035f
                val base = if (useAlt) g1 else g2
                val r = (base[0] + jitter).coerceIn(0f, 1f)
                val g = (base[1] + jitter).coerceIn(0f, 1f)
                val b = (base[2] + jitter).coerceIn(0f, 1f)
                worldBuilder.addQuad(x0, 0f, z1, x1, 0f, z1, x1, 0f, z0, x0, 0f, z0, 0f, 1f, 0f, r, g, b)
            }
        }

        // Extended outer horizon floor so edges never show void
        val outer = 160f
        worldBuilder.addQuad(-outer, -0.05f, outer, outer, -0.05f, outer, outer, -0.05f, -outer, -outer, -0.05f, -outer,
            0f, 1f, 0f, g2[0] * 0.78f, g2[1] * 0.78f, g2[2] * 0.78f)

        // Helper to add solid box obstacle + collider
        fun addSolidBlock(
            cx: Float, cy: Float, cz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float, g: Float, b: Float,
            isCover: Boolean = true
        ) {
            worldBuilder.addBox(cx, cy, cz, sx, sy, sz, r, g, b)
            colliders.add(
                Aabb(
                    cx - sx * 0.5f, cy - sy * 0.5f, cz - sz * 0.5f,
                    cx + sx * 0.5f, cy + sy * 0.5f, cz + sz * 0.5f
                )
            )
            if (isCover && sy in 0.8f..4.5f) {
                coverPoints.add(cx + sx * 0.5f + 1.4f to cz)
                coverPoints.add(cx - sx * 0.5f - 1.4f to cz)
            }
        }

        // Perimeter tactical walls/berms
        val wallColor = when (map) {
            GameMap.ABANDONED_CITY -> floatArrayOf(0.32f, 0.31f, 0.30f)
            GameMap.MILITARY_DESERT -> floatArrayOf(0.58f, 0.48f, 0.33f)
            GameMap.COMBAT_FOREST -> floatArrayOf(0.24f, 0.22f, 0.18f)
            GameMap.MILITARY_BASE -> floatArrayOf(0.26f, 0.29f, 0.33f)
            GameMap.MOUNTAIN_TERRAIN -> floatArrayOf(0.34f, 0.36f, 0.40f)
        }
        addSolidBlock(0f, 1.8f, -halfSize - 0.8f, halfSize * 2f + 2f, 3.6f, 1.6f, wallColor[0], wallColor[1], wallColor[2], false)
        addSolidBlock(0f, 1.8f, halfSize + 0.8f, halfSize * 2f + 2f, 3.6f, 1.6f, wallColor[0], wallColor[1], wallColor[2], false)
        addSolidBlock(-halfSize - 0.8f, 1.8f, 0f, 1.6f, 3.6f, halfSize * 2f + 2f, wallColor[0], wallColor[1], wallColor[2], false)
        addSolidBlock(halfSize + 0.8f, 1.8f, 0f, 1.6f, 3.6f, halfSize * 2f + 2f, wallColor[0], wallColor[1], wallColor[2], false)

        // 2. Map-specific 3D architecture & landmarks
        when (map) {
            GameMap.ABANDONED_CITY -> {
                // Asphalt main avenue strips
                worldBuilder.addQuad(-4.5f, 0.02f, halfSize, 4.5f, 0.02f, halfSize, 4.5f, 0.02f, -halfSize, -4.5f, 0.02f, -halfSize, 0f, 1f, 0f, 0.14f, 0.14f, 0.15f)
                worldBuilder.addQuad(-halfSize, 0.02f, 4.5f, halfSize, 0.02f, 4.5f, halfSize, 0.02f, -4.5f, -halfSize, 0.02f, -4.5f, 0f, 1f, 0f, 0.14f, 0.14f, 0.15f)
                // Ruined buildings at 4 quadrants
                addSolidBlock(-20f, 4.5f, -18f, 10f, 9f, 9f, 0.38f, 0.35f, 0.33f)
                addSolidBlock(-20f, 9.6f, -18f, 8.2f, 1.4f, 7.6f, 0.25f, 0.24f, 0.24f, false)
                addSolidBlock(21f, 5.2f, -20f, 9f, 10.4f, 10f, 0.35f, 0.34f, 0.36f)
                addSolidBlock(-22f, 4.0f, 20f, 11f, 8f, 8f, 0.36f, 0.32f, 0.30f)
                addSolidBlock(20f, 4.8f, 19f, 10f, 9.6f, 9f, 0.33f, 0.33f, 0.35f)

                // Burned vehicles & concrete Jersey barriers
                val barrierOffsets = listOf(
                    -8f to 10f, 8f to 10f, -9f to -8f, 9f to -8f,
                    0f to 16f, -15f to 0f, 15f to 0f, -10f to -24f, 10f to -24f
                )
                barrierOffsets.forEachIndexed { idx, (bx, bz) ->
                    if (idx % 3 == 0) {
                        // Burned military truck hull
                        addSolidBlock(bx, 0.8f, bz, 3.6f, 1.6f, 1.9f, 0.28f, 0.24f, 0.20f)
                        worldBuilder.addBox(bx - 0.8f, 1.9f, bz, 1.5f, 0.9f, 1.7f, 0.22f, 0.20f, 0.18f)
                    } else {
                        addSolidBlock(bx, 0.7f, bz, 3.4f, 1.4f, 0.9f, 0.45f, 0.44f, 0.42f)
                    }
                }
                // Street lamps (visual)
                listOf(-6f to 18f, 6f to -14f, -6f to -26f, 6f to 22f).forEach { (lx, lz) ->
                    worldBuilder.addCylinder(lx, 0f, lz, 0.14f, 5.2f, 6, 0.20f, 0.22f, 0.24f)
                    worldBuilder.addBox(lx, 5.2f, lz, 0.6f, 0.25f, 0.6f, 1.0f, 0.75f, 0.35f)
                }
            }
            GameMap.MILITARY_DESERT -> {
                // Fortified containers & sandbag bunkers
                addSolidBlock(-18f, 1.6f, -15f, 7.5f, 3.2f, 3.2f, 0.32f, 0.40f, 0.28f)
                addSolidBlock(19f, 1.6f, -16f, 3.2f, 3.2f, 7.5f, 0.64f, 0.48f, 0.24f)
                addSolidBlock(-19f, 1.6f, 17f, 3.4f, 3.2f, 7.2f, 0.56f, 0.42f, 0.24f)
                addSolidBlock(18f, 1.6f, 18f, 7.4f, 3.2f, 3.4f, 0.34f, 0.38f, 0.30f)

                // Sandbag cover arcs & desert dunes
                listOf(
                    -7f to 11f, 7f to 11f, 0f to 3f, -12f to -4f,
                    12f to -4f, -8f to -19f, 8f to -19f, 0f to 24f
                ).forEach { (sx, sz) ->
                    addSolidBlock(sx, 0.65f, sz, 4.2f, 1.3f, 1.2f, 0.70f, 0.58f, 0.36f)
                }
                // Radar dish tower at back
                addSolidBlock(0f, 3.0f, -34f, 5.5f, 6.0f, 5.5f, 0.58f, 0.52f, 0.40f, false)
                worldBuilder.addCone(0f, 6.0f, -34f, 2.5f, 1.8f, 10, 0.75f, 0.72f, 0.68f)
            }
            GameMap.COMBAT_FOREST -> {
                // Dense tactical pine trees (trunk collider + multi-tier cone canopy)
                val treeCoords = listOf(
                    -10f to 12f, 11f to 13f, -22f to 6f, 22f to 8f,
                    -16f to -8f, 16f to -7f, -26f to -20f, 25f to -19f,
                    -9f to -21f, 9f to -22f, -30f to 22f, 29f to 23f,
                    -15f to 28f, 15f to 27f, 0f to -14f, -34f to -4f, 34f to -3f
                )
                treeCoords.forEachIndexed { i, (tx, tz) ->
                    val h = 3.2f + (i % 3) * 0.7f
                    worldBuilder.addCylinder(tx, 0f, tz, 0.55f, h, 8, 0.34f, 0.22f, 0.14f)
                    colliders.add(Aabb(tx - 0.65f, 0f, tz - 0.65f, tx + 0.65f, h, tz + 0.65f))
                    worldBuilder.addCone(tx, h - 0.4f, tz, 2.4f, 3.2f, 9, 0.12f, 0.34f, 0.16f)
                    worldBuilder.addCone(tx, h + 1.4f, tz, 1.8f, 2.8f, 9, 0.16f, 0.42f, 0.19f)
                }
                // Mossy boulders & wooden watchtower
                listOf(-6f to 4f, 6f to 4f, -12f to -14f, 13f to -13f, 0f to 16f).forEach { (rx, rz) ->
                    addSolidBlock(rx, 0.85f, rz, 2.8f, 1.7f, 2.4f, 0.34f, 0.38f, 0.33f)
                }
                addSolidBlock(-24f, 3.2f, -2f, 4.4f, 6.4f, 4.4f, 0.38f, 0.26f, 0.16f)
            }
            GameMap.MILITARY_BASE -> {
                // Central Helipad marking
                worldBuilder.addCylinder(0f, 0.02f, 2f, 6.5f, 0.04f, 16, 0.22f, 0.25f, 0.28f)
                worldBuilder.addBox(-1.6f, 0.05f, 2f, 0.6f, 0.04f, 3.6f, 0.92f, 0.72f, 0.18f)
                worldBuilder.addBox(1.6f, 0.05f, 2f, 0.6f, 0.04f, 3.6f, 0.92f, 0.72f, 0.18f)
                worldBuilder.addBox(0f, 0.05f, 2f, 2.8f, 0.04f, 0.6f, 0.92f, 0.72f, 0.18f)

                // Hangars & Fuel Silos
                addSolidBlock(-24f, 4.0f, -18f, 12f, 8f, 14f, 0.28f, 0.32f, 0.36f)
                addSolidBlock(24f, 4.0f, -18f, 12f, 8f, 14f, 0.28f, 0.32f, 0.36f)
                // Cylindrical fuel silos
                listOf(-26f to 18f, -20f to 18f, 22f to 18f).forEach { (fx, fz) ->
                    worldBuilder.addCylinder(fx, 0f, fz, 2.2f, 5.4f, 12, 0.42f, 0.46f, 0.50f)
                    colliders.add(Aabb(fx - 2.2f, 0f, fz - 2.2f, fx + 2.2f, 5.4f, fz + 2.2f))
                }
                // Tactical blast barricades
                listOf(-9f to 13f, 9f to 13f, -10f to -9f, 10f to -9f, 0f to -20f).forEach { (bx, bz) ->
                    addSolidBlock(bx, 0.8f, bz, 4.6f, 1.6f, 1.1f, 0.36f, 0.40f, 0.44f)
                }
            }
            GameMap.MOUNTAIN_TERRAIN -> {
                // Alpine rocky plateaus & granite ridges
                addSolidBlock(-18f, 2.2f, -16f, 9f, 4.4f, 8f, 0.40f, 0.43f, 0.47f)
                addSolidBlock(19f, 2.6f, -17f, 10f, 5.2f, 8f, 0.37f, 0.40f, 0.45f)
                addSolidBlock(-20f, 1.8f, 18f, 8f, 3.6f, 7f, 0.42f, 0.44f, 0.48f)
                addSolidBlock(20f, 2.0f, 18f, 8f, 4.0f, 7f, 0.38f, 0.41f, 0.46f)
                // Snow-capped distant peaks outside arena
                listOf(-36f to -42f, 0f to -48f, 36f to -40f, -44f to 0f, 44f to 4f).forEach { (px, pz) ->
                    worldBuilder.addCone(px, 0f, pz, 12f, 18f, 7, 0.42f, 0.46f, 0.52f)
                    worldBuilder.addCone(px, 11f, pz, 4.8f, 7.2f, 7, 0.88f, 0.92f, 0.96f)
                }
                // Tactical granite cover rocks
                listOf(-8f to 10f, 8f to 10f, 0f to 0f, -11f to -7f, 11f to -7f, 0f to 22f).forEach { (rx, rz) ->
                    addSolidBlock(rx, 0.85f, rz, 3.4f, 1.7f, 2.2f, 0.46f, 0.49f, 0.53f)
                }
            }
        }

        // 3. Explosive barrels placed tactically around engagement zones
        barrels.addAll(
            listOf(
                BarrelSpawn(-5.5f, 7.5f),
                BarrelSpawn(6.5f, -5.0f),
                BarrelSpawn(-13f, -11f),
                BarrelSpawn(14f, 8f),
                BarrelSpawn(0f, -16f)
            )
        )

        // 4. Sky dome mesh (gradient hemisphere)
        val skyBuilder = MeshBuilder()
        val skyR = 155f
        val skySegs = 20
        val top = map.skyTopRgb
        val hor = map.skyHorizonRgb
        for (i in 0 until skySegs) {
            val a0 = (i * Math.PI * 2.0 / skySegs).toFloat()
            val a1 = ((i + 1) * Math.PI * 2.0 / skySegs).toFloat()
            val x0 = cos(a0) * skyR; val z0 = sin(a0) * skyR
            val x1 = cos(a1) * skyR; val z1 = sin(a1) * skyR
            // Mid ring
            val midR = skyR * 0.68f
            val midY = 58f
            val mx0 = cos(a0) * midR; val mz0 = sin(a0) * midR
            val mx1 = cos(a1) * midR; val mz1 = sin(a1) * midR
            val mr = (top[0] + hor[0]) * 0.5f
            val mg = (top[1] + hor[1]) * 0.5f
            val mb = (top[2] + hor[2]) * 0.5f

            skyBuilder.addQuad(
                x0, -4f, z0, x1, -4f, z1, mx1, midY, mz1, mx0, midY, mz0,
                0f, 1f, 0f, hor[0], hor[1], hor[2]
            )
            skyBuilder.addTriangle(
                mx0, midY, mz0, mx1, midY, mz1, 0f, 110f, 0f,
                0f, 1f, 0f, mr, mg, mb
            )
        }

        val enemySpawns = listOf(
            -16f to -28f,
            16f to -28f,
            0f to -32f,
            -28f to -10f,
            28f to -10f,
            -26f to 10f,
            26f to 10f
        )

        return GeneratedMapScene(
            map = map,
            arenaHalfSize = halfSize,
            staticWorldMesh = worldBuilder.build(),
            skyDomeMesh = skyBuilder.build(),
            colliders = colliders,
            coverPoints = coverPoints,
            enemySpawns = enemySpawns,
            initialBarrels = barrels,
            relayPosition = 0f to -24f,
            playerSpawn = 0f to 31f
        )
    }
}
