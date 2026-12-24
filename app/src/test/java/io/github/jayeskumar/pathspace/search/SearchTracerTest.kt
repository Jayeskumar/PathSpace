package io.github.jayeskumar.pathspace.search

import io.github.jayeskumar.pathspace.grid.Grid
import io.github.jayeskumar.pathspace.grid.MazePreset
import io.github.jayeskumar.pathspace.gridOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTracerTest {
    private val boards: List<Grid> =
        buildList {
            for (preset in MazePreset.entries) {
                for (seed in 0L until 8L) add(preset.generate(13, seed))
            }
            add(gridOf("S~~~G", "....."))
        }

    @Test
    fun everyAlgorithmFindsAValidRoute() {
        for (grid in boards) {
            for (algorithm in SearchAlgorithm.entries) {
                val found = foundStep(algorithm, grid)
                val path = found.cells
                assertEquals(grid.start, path.first())
                assertEquals(grid.goal, path.last())
                path.zipWithNext().forEach { (a, b) -> assertEquals("$algorithm moves one tile", 1, grid.manhattan(a, b)) }
                path.forEach { assertTrue("$algorithm avoids walls", !grid.isWall(it)) }
                assertEquals("$algorithm reports the route's cost", path.drop(1).sumOf { grid.costOf(it) }, found.cost)
            }
        }
    }

    @Test
    fun breadthFirstFindsTheFewestSteps() {
        for (grid in boards) {
            assertEquals(fewestSteps(grid), foundStep(SearchAlgorithm.BFS, grid).cells.size - 1)
        }
    }

    @Test
    fun dijkstraAndAStarFindTheCheapestRoute() {
        for (grid in boards) {
            val cheapest = cheapestCost(grid)
            assertEquals(cheapest, foundStep(SearchAlgorithm.DIJKSTRA, grid).cost)
            assertEquals(cheapest, foundStep(SearchAlgorithm.A_STAR, grid).cost)
        }
    }

    @Test
    fun aStarNeverExpandsMoreThanDijkstra() {
        for (grid in boards) {
            assertTrue(expansions(SearchAlgorithm.A_STAR, grid) <= expansions(SearchAlgorithm.DIJKSTRA, grid))
        }
        val open = MazePreset.OPEN.generate(13, 0L)
        assertTrue(expansions(SearchAlgorithm.A_STAR, open) < expansions(SearchAlgorithm.DIJKSTRA, open))
    }

    @Test
    fun dijkstraGoesAroundMudWhileBreadthFirstWadesThrough() {
        val grid = gridOf(
            "S~~~G",
            ".....",
        )
        val bfs = foundStep(SearchAlgorithm.BFS, grid)
        assertEquals(4, bfs.cells.size - 1)
        assertEquals(16, bfs.cost)

        val dijkstra = foundStep(SearchAlgorithm.DIJKSTRA, grid)
        assertEquals(6, dijkstra.cells.size - 1)
        assertEquals(6, dijkstra.cost)
    }

    @Test
    fun aWalledOffGoalEndsWithNoPath() {
        val grid = gridOf(
            "S..#.",
            "...#.",
            "...#G",
        )
        for (algorithm in SearchAlgorithm.entries) {
            val steps = algorithm.trace(grid)
            assertEquals(algorithm.toString(), SearchStep.NoPath, steps.last())
            assertTrue(steps.none { it is SearchStep.Found })
        }
    }

    @Test
    fun everyTileIsExpandedAtMostOnceAndTheGoalLast() {
        for (grid in boards) {
            for (algorithm in SearchAlgorithm.entries) {
                val expanded = algorithm.trace(grid).filterIsInstance<SearchStep.Expand>().map { it.cell }
                assertEquals(algorithm.toString(), expanded.size, expanded.toSet().size)
                assertEquals(algorithm.toString(), grid.goal, expanded.last())
            }
        }
    }

    @Test
    fun theStartIsDiscoveredFirst() {
        for (algorithm in SearchAlgorithm.entries) {
            val grid = boards.first()
            assertEquals(SearchStep.Discover(grid.start, -1, 0), algorithm.trace(grid).first())
        }
    }

    private fun foundStep(algorithm: SearchAlgorithm, grid: Grid): SearchStep.Found {
        val last = algorithm.trace(grid).last()
        assertTrue("$algorithm should reach the goal", last is SearchStep.Found)
        return last as SearchStep.Found
    }

    private fun expansions(algorithm: SearchAlgorithm, grid: Grid): Int =
        algorithm.trace(grid).count { it is SearchStep.Expand }

    /** Independent check: plain breadth-first distances. */
    private fun fewestSteps(grid: Grid): Int {
        val distance = IntArray(grid.size) { -1 }
        val queue = ArrayDeque<Int>()
        distance[grid.start] = 0
        queue.addLast(grid.start)
        while (queue.isNotEmpty()) {
            val cell = queue.removeFirst()
            for (next in grid.neighbors(cell)) {
                if (distance[next] < 0) {
                    distance[next] = distance[cell] + 1
                    queue.addLast(next)
                }
            }
        }
        return distance[grid.goal]
    }

    /** Independent check: relax every edge until nothing improves (Bellman-Ford). */
    private fun cheapestCost(grid: Grid): Int {
        val unreached = Int.MAX_VALUE
        val cost = IntArray(grid.size) { unreached }
        cost[grid.start] = 0
        var changed = true
        while (changed) {
            changed = false
            for (cell in 0 until grid.size) {
                if (cost[cell] == unreached) continue
                for (next in grid.neighbors(cell)) {
                    val candidate = cost[cell] + grid.costOf(next)
                    if (candidate < cost[next]) {
                        cost[next] = candidate
                        changed = true
                    }
                }
            }
        }
        return cost[grid.goal]
    }
}
