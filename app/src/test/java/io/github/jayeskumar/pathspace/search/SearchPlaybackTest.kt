package io.github.jayeskumar.pathspace.search

import io.github.jayeskumar.pathspace.grid.MazePreset
import io.github.jayeskumar.pathspace.gridOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPlaybackTest {
    private val grid = MazePreset.MAZE.generate(13, 3L)

    @Test
    fun startsWithJustTheBoard() {
        val frame = SearchPlayback(SearchAlgorithm.BFS, grid).frame()
        assertEquals(0, frame.stepIndex)
        assertEquals(Outcome.SEARCHING, frame.outcome)
        assertEquals(0, frame.expanded)
        assertEquals(0, frame.frontier)
        assertEquals(TileRole.START, frame.roles[grid.start])
        assertEquals(TileRole.GOAL, frame.roles[grid.goal])
        val searchRoles = setOf(TileRole.FRONTIER, TileRole.VISITED, TileRole.CURRENT, TileRole.PATH)
        assertTrue(frame.roles.none { it in searchRoles })
    }

    @Test
    fun theFirstStepPutsTheStartOnTheFrontier() {
        val playback = SearchPlayback(SearchAlgorithm.A_STAR, grid)
        playback.stepForward()
        val frame = playback.frame()
        assertEquals(1, frame.frontier)
        assertEquals(1, frame.peakFrontier)
    }

    @Test
    fun finishingShowsTheRoute() {
        for (algorithm in SearchAlgorithm.entries) {
            val playback = SearchPlayback(algorithm, grid)
            playback.finish()
            val frame = playback.frame()
            val found = algorithm.trace(grid).last() as SearchStep.Found
            assertTrue(frame.isFinished)
            assertEquals(Outcome.FOUND, frame.outcome)
            assertEquals(found.cells.size - 1, frame.pathSteps)
            assertEquals(found.cost, frame.pathCost)
            // Start and goal keep their own colours, so the path tiles are the ones in between.
            assertEquals(found.cells.size - 2, frame.roles.count { it == TileRole.PATH })
            assertEquals(algorithm.trace(grid).count { it is SearchStep.Expand }, frame.expanded)
        }
    }

    @Test
    fun countersStayConsistentAtEveryStep() {
        val playback = SearchPlayback(SearchAlgorithm.DIJKSTRA, grid)
        while (!playback.isFinished) {
            playback.stepForward()
            val frame = playback.frame()
            assertTrue(frame.frontier >= 0)
            assertTrue(frame.peakFrontier >= frame.frontier)
            assertEquals(grid.wallCount, frame.roles.count { it == TileRole.WALL })
            assertTrue(frame.roles.count { it == TileRole.CURRENT } <= 1)
        }
    }

    @Test
    fun steppingPastTheEndDoesNothing() {
        val playback = SearchPlayback(SearchAlgorithm.GREEDY, grid)
        playback.finish()
        val before = playback.frame()
        playback.stepForward(5)
        assertEquals(before, playback.frame())
    }

    @Test
    fun aWalledOffGoalEndsWithNoPath() {
        val walled = gridOf(
            "S..#.",
            "...#.",
            "...#G",
        )
        val playback = SearchPlayback(SearchAlgorithm.BFS, walled)
        playback.finish()
        val frame = playback.frame()
        assertEquals(Outcome.NO_PATH, frame.outcome)
        assertEquals(-1, frame.pathSteps)
        assertFalse(frame.roles.any { it == TileRole.PATH })
    }
}
