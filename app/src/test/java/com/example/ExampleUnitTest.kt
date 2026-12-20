package com.example

import com.example.game.engine.Aabb
import com.example.game.engine.Math3D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun raycast_detects_soldier_headshot_and_body_hit() {
        val outHeadshot = BooleanArray(1)
        val bodyHit = Math3D.intersectRaySoldier(
            0f, 0.9f, 10f,
            0f, 0f, -1f,
            0f, 0f, 0f,
            0.55f, 1.85f, 50f,
            outHeadshot
        )
        assertTrue(bodyHit > 0f)
        assertTrue(!outHeadshot[0])

        val headHit = Math3D.intersectRaySoldier(
            0f, 1.65f, 10f,
            0f, 0f, -1f,
            0f, 0f, 0f,
            0.55f, 1.85f, 50f,
            outHeadshot
        )
        assertTrue(headHit > 0f)
        assertTrue(outHeadshot[0])
    }

    @Test
    fun raycast_detects_obstacle_collision() {
        val wall = Aabb(-2f, 0f, -2f, 2f, 3f, 2f)
        val dist = Math3D.intersectRayAabb(0f, 1f, 10f, 0f, 0f, -1f, wall, 50f)
        assertEquals(8f, dist, 0.01f)
    }
}
