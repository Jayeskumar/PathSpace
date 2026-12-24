package io.github.jayeskumar.pathspace.search

import io.github.jayeskumar.pathspace.grid.Grid
import java.util.PriorityQueue

/**
 * Runs one search over [grid] and records what it does as [SearchStep]s, so the board can replay
 * it at any speed. Every algorithm expands a tile at most once and stops as soon as it expands the
 * goal. Ties are broken by insertion order, so a search is fully repeatable.
 */
internal class SearchTracer(private val grid: Grid) {
    private val steps = mutableListOf<SearchStep>()
    private val cameFrom = IntArray(grid.size) { NONE }
    private val costSoFar = IntArray(grid.size) { UNREACHED }
    private val expanded = BooleanArray(grid.size)

    fun run(algorithm: SearchAlgorithm): List<SearchStep> {
        discover(grid.start, from = NONE, cost = 0)
        val found =
            when (algorithm) {
                SearchAlgorithm.BFS -> breadthFirst()
                SearchAlgorithm.DFS -> depthFirst()
                SearchAlgorithm.DIJKSTRA -> bestFirst(relax = true) { cell -> Priority(costSoFar[cell]) }
                SearchAlgorithm.A_STAR ->
                    bestFirst(relax = true) { cell ->
                        val distance = grid.manhattan(cell, grid.goal)
                        // Prefer the tile nearer the goal when two are equally promising.
                        Priority(costSoFar[cell] + distance, distance)
                    }
                SearchAlgorithm.GREEDY -> bestFirst(relax = false) { cell -> Priority(grid.manhattan(cell, grid.goal)) }
            }
        steps += if (found) SearchStep.Found(pathToGoal(), costSoFar[grid.goal]) else SearchStep.NoPath
        return steps
    }

    private fun breadthFirst(): Boolean {
        val queue = ArrayDeque<Int>()
        queue.addLast(grid.start)
        while (queue.isNotEmpty()) {
            val cell = queue.removeFirst()
            if (expand(cell)) return true
            for (next in grid.neighbors(cell)) {
                if (costSoFar[next] == UNREACHED) {
                    discover(next, cell, costSoFar[cell] + grid.costOf(next))
                    queue.addLast(next)
                }
            }
        }
        return false
    }

    private fun depthFirst(): Boolean {
        val stack = ArrayDeque<Int>()
        stack.addLast(grid.start)
        while (stack.isNotEmpty()) {
            val cell = stack.removeLast()
            if (expanded[cell]) continue
            if (expand(cell)) return true
            // Pushed in reverse, so the first neighbour (up) is the next one explored.
            for (next in grid.neighbors(cell).asReversed()) {
                if (!expanded[next]) {
                    discover(next, cell, costSoFar[cell] + grid.costOf(next))
                    stack.addLast(next)
                }
            }
        }
        return false
    }

    /**
     * Shared loop for Dijkstra, A* and greedy search: always expand the frontier tile with the
     * lowest [priority]. With [relax], a tile already on the frontier is updated when a cheaper
     * route to it turns up; without it, the first route found is kept.
     */
    private fun bestFirst(relax: Boolean, priority: (Int) -> Priority): Boolean {
        var order = 0L
        val frontier = PriorityQueue<Entry>()
        frontier.add(Entry(priority(grid.start), order++, grid.start))
        while (frontier.isNotEmpty()) {
            val cell = frontier.poll()!!.cell
            if (expanded[cell]) continue // a stale entry superseded by a cheaper route
            if (expand(cell)) return true
            for (next in grid.neighbors(cell)) {
                if (expanded[next]) continue
                val cost = costSoFar[cell] + grid.costOf(next)
                val better = if (relax) cost < costSoFar[next] else costSoFar[next] == UNREACHED
                if (better) {
                    discover(next, cell, cost)
                    frontier.add(Entry(priority(next), order++, next))
                }
            }
        }
        return false
    }

    private fun discover(cell: Int, from: Int, cost: Int) {
        cameFrom[cell] = from
        costSoFar[cell] = cost
        steps += SearchStep.Discover(cell, from, cost)
    }

    /** Records the expansion of [cell]; returns true if it is the goal. */
    private fun expand(cell: Int): Boolean {
        expanded[cell] = true
        steps += SearchStep.Expand(cell)
        return cell == grid.goal
    }

    private fun pathToGoal(): List<Int> {
        val path = ArrayList<Int>()
        var cell = grid.goal
        while (cell != NONE) {
            path += cell
            cell = cameFrom[cell]
        }
        path.reverse()
        return path
    }

    private data class Priority(val primary: Int, val secondary: Int = 0)

    private class Entry(val priority: Priority, val order: Long, val cell: Int) : Comparable<Entry> {
        override fun compareTo(other: Entry): Int =
            compareValuesBy(this, other, { it.priority.primary }, { it.priority.secondary }, { it.order })
    }

    private companion object {
        const val NONE = -1
        const val UNREACHED = Int.MAX_VALUE
    }
}
