package io.github.jayeskumar.pathspace.search

import io.github.jayeskumar.pathspace.grid.Grid

/** The searches PathSpace can run, with what the panel says about each. */
enum class SearchAlgorithm(
    val displayName: String,
    val frontierKind: String,
    val weighsMud: Boolean,
    val guarantee: String,
    val summary: String,
) {
    BFS(
        displayName = "Breadth-first",
        frontierKind = "Queue",
        weighsMud = false,
        guarantee = "Fewest steps",
        summary = "Spreads out in rings of equal step count. Finds the route with the fewest steps, " +
            "but walks straight through mud.",
    ),
    DFS(
        displayName = "Depth-first",
        frontierKind = "Stack",
        weighsMud = false,
        guarantee = "None",
        summary = "Follows one corridor until it hits a dead end, then backs up. Always finds a " +
            "route if there is one, rarely a short one.",
    ),
    DIJKSTRA(
        displayName = "Dijkstra",
        frontierKind = "Priority queue by cost so far",
        weighsMud = true,
        guarantee = "Cheapest route",
        summary = "Always expands the cheapest tile reached so far, so it finds the cheapest route " +
            "and goes around mud when that is cheaper.",
    ),
    A_STAR(
        displayName = "A*",
        frontierKind = "Priority queue by cost + distance",
        weighsMud = true,
        guarantee = "Cheapest route",
        summary = "Dijkstra plus a straight-line hint toward the goal. Same cheapest route, usually " +
            "far fewer tiles expanded.",
    ),
    GREEDY(
        displayName = "Greedy best-first",
        frontierKind = "Priority queue by distance",
        weighsMud = false,
        guarantee = "None",
        summary = "Always heads for the tile that looks closest to the goal. Quick on open ground, " +
            "easily led into dead ends.",
    );

    /** Runs the search on [grid] and returns every step it took. */
    fun trace(grid: Grid): List<SearchStep> = SearchTracer(grid).run(this)
}
