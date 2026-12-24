package io.github.jayeskumar.pathspace.search

/** One thing a search did, in the order it did it. */
sealed interface SearchStep {
    /** [cell] joined the frontier (or got a better route) via [from], at total cost [cost]. */
    data class Discover(val cell: Int, val from: Int, val cost: Int) : SearchStep

    /** [cell] was taken off the frontier and its neighbours examined. */
    data class Expand(val cell: Int) : SearchStep

    /** The goal was reached. [cells] runs from the start to the goal; [cost] is its total cost. */
    data class Found(val cells: List<Int>, val cost: Int) : SearchStep

    /** The frontier ran dry before the goal was reached. */
    data object NoPath : SearchStep
}
