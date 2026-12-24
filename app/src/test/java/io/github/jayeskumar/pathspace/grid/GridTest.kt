package io.github.jayeskumar.pathspace.grid

import io.github.jayeskumar.pathspace.gridOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GridTest {
    @Test
    fun neighboursSkipWallsAndEdgesInAFixedOrder() {
        val grid = gridOf(
            "S#.",
            "...",
            "..G",
        )
        assertEquals(listOf(3), grid.neighbors(0))
        // Centre tile: up is a wall, then right, down, left.
        assertEquals(listOf(5, 7, 3), grid.neighbors(4))
    }

    @Test
    fun togglingAWallReturnsANewGridAndLeavesTheOldOneAlone() {
        val grid = gridOf("S..", "...", "..G")
        val edited = grid.withWallToggled(4)
        assertTrue(edited.isWall(4))
        assertFalse(grid.isWall(4))
        assertFalse(edited.withWallToggled(4).isWall(4))
    }

    @Test
    fun startAndGoalCannotBecomeWalls() {
        val grid = gridOf("S..", "...", "..G")
        assertSame(grid, grid.withWallToggled(grid.start))
        assertSame(grid, grid.withWallToggled(grid.goal))

        val walls = BooleanArray(9) { true }
        val built = Grid(3, 3, walls, IntArray(9) { Grid.FLOOR_COST }, start = 0, goal = 8)
        assertFalse(built.isWall(0))
        assertFalse(built.isWall(8))
    }

    @Test
    fun mudCostsMoreAndIsNotAWall() {
        val grid = gridOf("S~G")
        assertTrue(grid.isMud(1))
        assertEquals(Grid.MUD_COST, grid.costOf(1))
        assertEquals(Grid.FLOOR_COST, grid.costOf(2))
        assertEquals(1, grid.mudCount)
    }

    @Test
    fun manhattanCountsMovesIgnoringWalls() {
        val grid = gridOf("S#.", "##.", "..G")
        assertEquals(4, grid.manhattan(grid.start, grid.goal))
    }

    @Test
    fun solvableOnlyWhenTheGoalCanBeReached() {
        assertTrue(gridOf("S#.", "...", "..G").isSolvable())
        assertFalse(gridOf("S.#", "..#", "##G").isSolvable())
    }
}
