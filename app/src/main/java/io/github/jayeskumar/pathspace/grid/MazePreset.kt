package io.github.jayeskumar.pathspace.grid

import kotlin.math.abs
import kotlin.random.Random

/**
 * Ready-made boards to search. Every preset starts near the far left corner and ends near the near
 * right corner, is always solvable, and is the same every time for the same seed.
 */
enum class MazePreset(val displayName: String) {
    OPEN("Open floor"),
    SCATTERED("Scattered walls"),
    MAZE("Maze"),
    MUD("Mud fields");

    /** Builds a [side] x [side] board. [side] must be odd and at least 5. */
    fun generate(side: Int, seed: Long): Grid {
        require(side >= MIN_SIDE && side % 2 == 1) { "Side must be odd and at least $MIN_SIDE" }
        val random = Random(seed)
        return when (this) {
            OPEN -> Grid.open(side, side, startOf(side), goalOf(side))
            SCATTERED -> solvable { scattered(side, random) }
            MAZE -> maze(side, random)
            MUD -> solvable { mudFields(side, random) }
        }
    }

    companion object {
        const val MIN_SIDE = 5
    }
}

private const val SCATTERED_DENSITY = 0.3
private const val MUD_WALL_DENSITY = 0.12
private const val LOOP_CHANCE = 0.12
private const val MAX_ATTEMPTS = 40

private fun cell(side: Int, x: Int, y: Int): Int = y * side + x

private fun startOf(side: Int): Int = cell(side, 1, 1)

private fun goalOf(side: Int): Int = cell(side, side - 2, side - 2)

private fun floorCosts(side: Int): IntArray = IntArray(side * side) { Grid.FLOOR_COST }

/** Random boards can wall off the goal: retry, and as a last resort carve a corridor. */
private fun solvable(attempt: () -> Grid): Grid {
    var grid = attempt()
    for (i in 1 until MAX_ATTEMPTS) {
        if (grid.isSolvable()) return grid
        grid = attempt()
    }
    return if (grid.isSolvable()) grid else carveCorridor(grid)
}

private fun scattered(side: Int, random: Random): Grid =
    Grid(
        side,
        side,
        BooleanArray(side * side) { random.nextDouble() < SCATTERED_DENSITY },
        floorCosts(side),
        startOf(side),
        goalOf(side),
    )

/**
 * A maze carved by a randomised depth-first walk over the odd tiles, with a few inner walls
 * knocked out afterwards so there is more than one route and the algorithms disagree.
 */
private fun maze(side: Int, random: Random): Grid {
    val walls = BooleanArray(side * side) { true }
    val start = startOf(side)
    val stack = ArrayDeque<Int>()
    walls[start] = false
    stack.addLast(start)
    val directions = listOf(0 to -2, 2 to 0, 0 to 2, -2 to 0)

    while (stack.isNotEmpty()) {
        val current = stack.last()
        val x = current % side
        val y = current / side
        val options =
            directions.mapNotNull { (dx, dy) ->
                val nx = x + dx
                val ny = y + dy
                if (nx in 1..side - 2 && ny in 1..side - 2 && walls[cell(side, nx, ny)]) {
                    cell(side, nx, ny) to cell(side, x + dx / 2, y + dy / 2)
                } else {
                    null
                }
            }
        if (options.isEmpty()) {
            stack.removeLast()
            continue
        }
        val (next, between) = options[random.nextInt(options.size)]
        walls[between] = false
        walls[next] = false
        stack.addLast(next)
    }

    for (y in 1..side - 2) {
        for (x in 1..side - 2) {
            val i = cell(side, x, y)
            if (!walls[i]) continue
            val joinsLeftRight = !walls[i - 1] && !walls[i + 1]
            val joinsUpDown = !walls[i - side] && !walls[i + side]
            if ((joinsLeftRight xor joinsUpDown) && random.nextDouble() < LOOP_CHANCE) walls[i] = false
        }
    }
    return Grid(side, side, walls, floorCosts(side), start, goalOf(side))
}

/** A few walls plus diamond-shaped patches of mud that cost [Grid.MUD_COST] to cross. */
private fun mudFields(side: Int, random: Random): Grid {
    val walls = BooleanArray(side * side) { random.nextDouble() < MUD_WALL_DENSITY }
    val costs = floorCosts(side)
    repeat(3 + side / 4) {
        val cx = random.nextInt(side)
        val cy = random.nextInt(side)
        val radius = 1 + random.nextInt(maxOf(2, side / 5))
        for (y in 0 until side) {
            for (x in 0 until side) {
                if (abs(x - cx) + abs(y - cy) <= radius) {
                    costs[cell(side, x, y)] = Grid.MUD_COST
                    walls[cell(side, x, y)] = false
                }
            }
        }
    }
    return Grid(side, side, walls, costs, startOf(side), goalOf(side))
}

/** Opens the start's row and the goal's column, which always joins the two. */
private fun carveCorridor(grid: Grid): Grid {
    val walls = BooleanArray(grid.size) { grid.isWall(it) }
    val costs = IntArray(grid.size) { grid.costOf(it) }
    val sx = grid.xOf(grid.start)
    val sy = grid.yOf(grid.start)
    val gx = grid.xOf(grid.goal)
    val gy = grid.yOf(grid.goal)
    for (x in minOf(sx, gx)..maxOf(sx, gx)) walls[grid.index(x, sy)] = false
    for (y in minOf(sy, gy)..maxOf(sy, gy)) walls[grid.index(gx, y)] = false
    return Grid(grid.width, grid.height, walls, costs, grid.start, grid.goal)
}
