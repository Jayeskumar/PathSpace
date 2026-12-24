package io.github.jayeskumar.pathspace.grid

import kotlin.math.abs

/**
 * A rectangular board of tiles. Each tile is either a wall or open ground, and entering open
 * ground costs [FLOOR_COST] on floor and [MUD_COST] on mud. Tiles are addressed by one index,
 * `y * width + x`, with (0, 0) at the far left corner of the board.
 *
 * A grid is immutable: editing returns a new grid, which keeps Compose state and search playback
 * simple. The start and goal tiles are never walls.
 */
class Grid(
    val width: Int,
    val height: Int,
    walls: BooleanArray,
    costs: IntArray,
    val start: Int,
    val goal: Int,
) {
    val size: Int = width * height

    private val walls: BooleanArray = walls.copyOf()
    private val costs: IntArray = costs.copyOf()

    init {
        require(width > 0 && height > 0) { "A grid needs at least one tile" }
        require(walls.size == size && costs.size == size) { "Expected $size tiles" }
        require(start in 0 until size && goal in 0 until size && start != goal) {
            "Start and goal must be two different tiles on the board"
        }
        require(costs.all { it >= FLOOR_COST }) { "Tile costs must be at least $FLOOR_COST" }
        this.walls[start] = false
        this.walls[goal] = false
    }

    fun index(x: Int, y: Int): Int = y * width + x

    fun xOf(cell: Int): Int = cell % width

    fun yOf(cell: Int): Int = cell / width

    fun isWall(cell: Int): Boolean = walls[cell]

    fun isMud(cell: Int): Boolean = !walls[cell] && costs[cell] > FLOOR_COST

    /** What it costs to step onto [cell]. */
    fun costOf(cell: Int): Int = costs[cell]

    val wallCount: Int
        get() = walls.count { it }

    val mudCount: Int
        get() = (0 until size).count { isMud(it) }

    /** Open tiles next to [cell], always in the order up, right, down, left. */
    fun neighbors(cell: Int): List<Int> {
        val x = xOf(cell)
        val y = yOf(cell)
        val result = ArrayList<Int>(4)
        if (y > 0) addIfOpen(result, cell - width)
        if (x < width - 1) addIfOpen(result, cell + 1)
        if (y < height - 1) addIfOpen(result, cell + width)
        if (x > 0) addIfOpen(result, cell - 1)
        return result
    }

    private fun addIfOpen(into: MutableList<Int>, cell: Int) {
        if (!walls[cell]) into.add(cell)
    }

    /** Moves between two tiles if there were no walls: the estimate A* and greedy search use. */
    fun manhattan(a: Int, b: Int): Int = abs(xOf(a) - xOf(b)) + abs(yOf(a) - yOf(b))

    /** A copy with a wall added or removed at [cell]. The start and goal stay open. */
    fun withWallToggled(cell: Int): Grid {
        if (cell == start || cell == goal) return this
        val newWalls = walls.copyOf()
        newWalls[cell] = !newWalls[cell]
        return Grid(width, height, newWalls, costs, start, goal)
    }

    /** True if the goal can be reached from the start. */
    fun isSolvable(): Boolean {
        val seen = BooleanArray(size)
        val queue = ArrayDeque<Int>()
        seen[start] = true
        queue.addLast(start)
        while (queue.isNotEmpty()) {
            val cell = queue.removeFirst()
            if (cell == goal) return true
            for (next in neighbors(cell)) {
                if (!seen[next]) {
                    seen[next] = true
                    queue.addLast(next)
                }
            }
        }
        return false
    }

    companion object {
        const val FLOOR_COST = 1
        const val MUD_COST = 5

        /** A board with no walls and no mud. */
        fun open(width: Int, height: Int, start: Int, goal: Int): Grid =
            Grid(
                width,
                height,
                BooleanArray(width * height),
                IntArray(width * height) { FLOOR_COST },
                start,
                goal,
            )
    }
}
