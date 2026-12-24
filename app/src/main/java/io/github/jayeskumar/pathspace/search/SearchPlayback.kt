package io.github.jayeskumar.pathspace.search

import io.github.jayeskumar.pathspace.grid.Grid

/** What a tile shows at one moment of a search. */
enum class TileRole { FLOOR, MUD, WALL, FRONTIER, VISITED, CURRENT, PATH, START, GOAL }

/** Where the search stands. */
enum class Outcome { SEARCHING, FOUND, NO_PATH }

/** The board and the counters after [stepIndex] of [totalSteps] recorded steps. */
data class SearchFrame(
    val roles: List<TileRole>,
    val stepIndex: Int,
    val totalSteps: Int,
    val expanded: Int,
    val frontier: Int,
    val peakFrontier: Int,
    val outcome: Outcome,
    /** Moves in the route found, or -1 while there is none. */
    val pathSteps: Int,
    /** Total cost of the route found, or -1 while there is none. */
    val pathCost: Int,
) {
    val isFinished: Boolean
        get() = stepIndex >= totalSteps

    val progress: Float
        get() = if (totalSteps == 0) 1f else stepIndex.toFloat() / totalSteps
}

/**
 * Replays a recorded search on [grid] one step at a time. The search runs once, up front; to start
 * over, create a new playback.
 */
class SearchPlayback(val algorithm: SearchAlgorithm, val grid: Grid) {
    private val steps: List<SearchStep> = algorithm.trace(grid)
    private val state = Array(grid.size) { CellState.UNSEEN }
    private val onPath = BooleanArray(grid.size)
    private var current = NONE
    private var index = 0
    private var expanded = 0
    private var frontier = 0
    private var peakFrontier = 0
    private var outcome = Outcome.SEARCHING
    private var pathSteps = -1
    private var pathCost = -1

    val totalSteps: Int
        get() = steps.size

    val isFinished: Boolean
        get() = index >= steps.size

    fun stepForward(count: Int = 1) {
        repeat(count) {
            if (isFinished) return
            apply(steps[index++])
        }
    }

    fun finish() {
        while (!isFinished) apply(steps[index++])
    }

    fun frame(): SearchFrame =
        SearchFrame(
            roles = List(grid.size) { roleOf(it) },
            stepIndex = index,
            totalSteps = steps.size,
            expanded = expanded,
            frontier = frontier,
            peakFrontier = peakFrontier,
            outcome = outcome,
            pathSteps = pathSteps,
            pathCost = pathCost,
        )

    private fun apply(step: SearchStep) {
        when (step) {
            is SearchStep.Discover ->
                if (state[step.cell] == CellState.UNSEEN) {
                    state[step.cell] = CellState.FRONTIER
                    frontier++
                    if (frontier > peakFrontier) peakFrontier = frontier
                }
            is SearchStep.Expand -> {
                if (state[step.cell] == CellState.FRONTIER) frontier--
                state[step.cell] = CellState.VISITED
                expanded++
                current = step.cell
            }
            is SearchStep.Found -> {
                step.cells.forEach { onPath[it] = true }
                pathSteps = step.cells.size - 1
                pathCost = step.cost
                outcome = Outcome.FOUND
                current = NONE
            }
            SearchStep.NoPath -> {
                outcome = Outcome.NO_PATH
                current = NONE
            }
        }
    }

    private fun roleOf(cell: Int): TileRole =
        when {
            cell == grid.start -> TileRole.START
            cell == grid.goal -> TileRole.GOAL
            grid.isWall(cell) -> TileRole.WALL
            onPath[cell] -> TileRole.PATH
            cell == current -> TileRole.CURRENT
            state[cell] == CellState.VISITED -> TileRole.VISITED
            state[cell] == CellState.FRONTIER -> TileRole.FRONTIER
            grid.isMud(cell) -> TileRole.MUD
            else -> TileRole.FLOOR
        }

    private enum class CellState { UNSEEN, FRONTIER, VISITED }

    private companion object {
        const val NONE = -1
    }
}
