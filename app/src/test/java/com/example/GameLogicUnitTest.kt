package com.example

import com.example.game.ControlInput
import com.example.game.GameEngine
import com.example.game.GameMode
import com.example.game.LevelGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameLogicUnitTest {

    @Test
    fun allOneHundredLevelsGenerateValidWithTenDistinctBosses() {
        val bossKinds = mutableSetOf<String>()
        for (lvl in 1..100) {
            val level = LevelGenerator.generate(lvl)
            assertEquals(lvl, level.levelNumber)
            assertTrue("Level $lvl width invalid", level.width > 18f)
            assertEquals("Level $lvl must have 3 stars", 3, level.stars.size)
            assertTrue("Level $lvl must have platforms", level.platforms.size >= 4)

            if (lvl % 10 == 0) {
                assertTrue("Level $lvl must be boss level", level.isBossLevel)
                assertNotNull("Boss missing on level $lvl", level.boss)
                assertTrue("Boss HP must scale >= 6", level.boss!!.maxHp >= 6)
                assertFalse("Goal should start locked on boss level $lvl", level.goal.unlocked)
                bossKinds.add(level.boss!!.kind.name)
            } else {
                assertFalse("Level $lvl should not be boss level", level.isBossLevel)
                assertTrue("Standard level $lvl must have checkpoint", level.checkpoints.isNotEmpty())
                assertTrue("Goal must start unlocked on level $lvl", level.goal.unlocked)
            }
        }
        assertEquals("Must have 10 unique boss archetypes", 10, bossKinds.size)
    }

    @Test
    fun playerCanMoveJumpAndDoubleJump() {
        val engine = GameEngine()
        engine.loadLevel(1)
        val startX = engine.player.x
        // Settle player onto start floor
        repeat(20) {
            engine.step(0.016f, ControlInput(), 16f, 12f)
        }
        assertTrue("Player should land on floor", engine.player.grounded)

        // Move right & jump
        val groundedY = engine.player.y
        engine.step(0.016f, ControlInput(right = true, jumpHeld = true, jumpPressedEdge = true), 16f, 12f)
        repeat(10) {
            engine.step(0.016f, ControlInput(right = true, jumpHeld = true), 16f, 12f)
        }
        assertTrue("Player should move right", engine.player.x > startX + 0.5f)
        assertTrue("Player should jump upward", engine.player.y < groundedY - 1.0f)

        // Trigger double jump midair
        val midY = engine.player.y
        engine.step(0.016f, ControlInput(right = true, jumpHeld = false), 16f, 12f)
        engine.step(0.016f, ControlInput(right = true, jumpHeld = true, jumpPressedEdge = true), 16f, 12f)
        repeat(8) {
            engine.step(0.016f, ControlInput(right = true, jumpHeld = true), 16f, 12f)
        }
        assertTrue("Double jump should carry player higher", engine.player.y < midY - 0.5f)
    }


    @Test
    fun releasingJumpCutsUpwardVelocityOnlyOnce() {
        val engine = GameEngine()
        engine.loadLevel(1)
        repeat(30) {
            engine.step(0.016f, ControlInput(), 16f, 12f)
        }
        assertTrue("Player should be grounded before jump", engine.player.grounded)

        engine.step(
            0.016f,
            ControlInput(jumpHeld = true, jumpPressedEdge = true),
            16f,
            12f
        )
        repeat(5) {
            engine.step(0.016f, ControlInput(jumpHeld = true), 16f, 12f)
        }
        assertTrue("Held jump should still be rising", engine.player.vy < -5.0f)

        engine.step(0.016f, ControlInput(jumpHeld = false), 16f, 12f)
        assertTrue(
            "Releasing jump should shorten the jump without reversing it",
            engine.player.vy in -6.0f..0.0f
        )
    }

    @Test
    fun unlimitedLivesRespawnsInsteadOfGameOver() {
        val engine = GameEngine()
        engine.loadLevel(1)
        // Drop player far below the world pit
        engine.player.y = 40f
        engine.step(0.016f, ControlInput(), 16f, 12f)
        assertEquals("Game must keep playing with unlimited lives", GameMode.PLAYING, engine.mode)
        assertEquals("Respawn counter should increment", 1, engine.respawnsThisLevel)
        assertEquals(engine.player.checkpointX, engine.player.x, 0.05f)
    }

    @Test
    fun pauseAndResumeWorkCorrectly() {
        val engine = GameEngine()
        engine.loadLevel(1)
        engine.setPaused(true)
        assertEquals(GameMode.PAUSED, engine.mode)
        engine.setPaused(false)
        assertEquals(GameMode.PLAYING, engine.mode)
    }
}
