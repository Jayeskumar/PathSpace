package io.github.jayeskumar.pathspace

import io.github.jayeskumar.pathspace.grid.Grid

/**
 * Builds a grid from rows of text: `S` start, `G` goal, `#` wall, `~` mud, `.` floor.
 */
fun gridOf(vararg rows: String): Grid {
    val height = rows.size
    val width = rows.first().length
    require(rows.all { it.length == width }) { "Rows must have equal length" }
    val walls = BooleanArray(width * height)
    val costs = IntArray(width * height) { Grid.FLOOR_COST }
    var start = -1
    var goal = -1
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, tile ->
            val i = y * width + x
            when (tile) {
                '#' -> walls[i] = true
                '~' -> costs[i] = Grid.MUD_COST
                'S' -> start = i
                'G' -> goal = i
                '.' -> Unit
                else -> error("Unknown tile '$tile'")
            }
        }
    }
    return Grid(width, height, walls, costs, start, goal)
}
