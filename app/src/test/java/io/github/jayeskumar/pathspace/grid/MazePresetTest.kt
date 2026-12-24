package io.github.jayeskumar.pathspace.grid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MazePresetTest {
    private val sides = listOf(9, 13, 17)

    @Test
    fun everyPresetIsSolvableWithOpenEndpoints() {
        for (preset in MazePreset.entries) {
            for (side in sides) {
                for (seed in 0L until 25L) {
                    val grid = preset.generate(side, seed)
                    val label = "$preset side=$side seed=$seed"
                    assertEquals(label, side, grid.width)
                    assertEquals(label, side, grid.height)
                    assertFalse(label, grid.isWall(grid.start))
                    assertFalse(label, grid.isWall(grid.goal))
                    assertTrue(label, grid.isSolvable())
                }
            }
        }
    }

    @Test
    fun theSameSeedBuildsTheSameBoard() {
        for (preset in MazePreset.entries) {
            assertEquals(preset.toString(), describe(preset.generate(13, 42L)), describe(preset.generate(13, 42L)))
        }
    }

    @Test
    fun differentSeedsBuildDifferentBoards() {
        for (preset in listOf(MazePreset.SCATTERED, MazePreset.MAZE, MazePreset.MUD)) {
            assertNotEquals(preset.toString(), describe(preset.generate(13, 1L)), describe(preset.generate(13, 2L)))
        }
    }

    @Test
    fun mazeHasASolidBorder() {
        val side = 13
        val grid = MazePreset.MAZE.generate(side, 7L)
        for (i in 0 until side) {
            assertTrue(grid.isWall(grid.index(i, 0)))
            assertTrue(grid.isWall(grid.index(i, side - 1)))
            assertTrue(grid.isWall(grid.index(0, i)))
            assertTrue(grid.isWall(grid.index(side - 1, i)))
        }
    }

    @Test
    fun onlyMudFieldsHaveMud() {
        for (seed in 0L until 10L) {
            assertTrue(MazePreset.MUD.generate(13, seed).mudCount > 0)
            assertEquals(0, MazePreset.OPEN.generate(13, seed).mudCount)
            assertEquals(0, MazePreset.MAZE.generate(13, seed).mudCount)
            assertEquals(0, MazePreset.SCATTERED.generate(13, seed).mudCount)
        }
    }

    @Test
    fun openFloorHasNoWalls() {
        assertEquals(0, MazePreset.OPEN.generate(9, 0L).wallCount)
    }

    @Test(expected = IllegalArgumentException::class)
    fun evenSidesAreRejected() {
        MazePreset.MAZE.generate(12, 0L)
    }

    private fun describe(grid: Grid): String =
        (0 until grid.size).joinToString("") { cell ->
            when {
                grid.isWall(cell) -> "#"
                grid.isMud(cell) -> "~"
                else -> "."
            }
        }
}
