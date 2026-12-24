package io.github.jayeskumar.pathspace.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.core.math.Color4
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text
import io.github.jayeskumar.pathspace.grid.Grid
import io.github.jayeskumar.pathspace.grid.MazePreset
import io.github.jayeskumar.pathspace.search.Outcome
import io.github.jayeskumar.pathspace.search.SearchAlgorithm
import io.github.jayeskumar.pathspace.search.SearchFrame
import io.github.jayeskumar.pathspace.search.TileRole

/** Everything the panel shows. Held by [HomeStage]; the panel itself is stateless. */
data class PanelState(
    val algorithm: SearchAlgorithm,
    val preset: MazePreset,
    val side: Int,
    val stepsPerSecond: Float,
    val playing: Boolean,
    val grid: Grid,
    val frame: SearchFrame,
    val selected: Int,
)

/** User intents raised by the panel. */
class PanelActions(
    val selectAlgorithm: (SearchAlgorithm) -> Unit,
    val selectPreset: (MazePreset) -> Unit,
    val selectSide: (Int) -> Unit,
    val setSpeed: (Float) -> Unit,
    val togglePlay: () -> Unit,
    val step: () -> Unit,
    val finish: () -> Unit,
    val newBoard: () -> Unit,
    val restart: () -> Unit,
)

val SIDE_CHOICES = listOf(9, 13, TileField.MAX_SIDE)

const val MIN_SPEED = 1f
const val MAX_SPEED = 60f

private val PanelText = Color(0xF2FFFFFF)
private val PanelSubtle = Color(0xB3FFFFFF)

@Composable
fun ControlPanel(state: PanelState, actions: PanelActions) {
    val frame = state.frame
    Column(
        modifier =
            Modifier.width(640.dp)
                .background(Color(0xD9161A24), RoundedCornerShape(28.dp))
                .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("PathSpace", color = PanelText, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(
            "Pathfinding you can walk around. Tap a tile to add or remove a wall.",
            color = PanelSubtle,
            fontSize = 15.sp,
        )

        SectionLabel("Algorithm")
        ChoiceRows(SearchAlgorithm.entries, perRow = 3, isSelected = { it == state.algorithm }, label = { it.displayName }) {
            actions.selectAlgorithm(it)
        }

        SectionLabel("Board")
        ChoiceRows(MazePreset.entries, perRow = 2, isSelected = { it == state.preset }, label = { it.displayName }) {
            actions.selectPreset(it)
        }
        ChoiceRows(SIDE_CHOICES, perRow = 3, isSelected = { it == state.side }, label = { "$it × $it" }) {
            actions.selectSide(it)
        }

        SectionLabel("Search")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val playLabel =
                when {
                    frame.isFinished -> "Replay"
                    state.playing -> "Pause"
                    else -> "Play"
                }
            Button(onClick = { if (frame.isFinished) actions.restart() else actions.togglePlay() }) {
                Text(playLabel)
            }
            Button(onClick = actions.step, enabled = !frame.isFinished && !state.playing) { Text("Step") }
            Button(onClick = actions.finish, enabled = !frame.isFinished) { Text("Finish") }
            Button(onClick = actions.newBoard) { Text("New board") }
        }
        Text("Speed: ${state.stepsPerSecond.toInt()} steps per second", color = PanelSubtle, fontSize = 15.sp)
        Slider(
            value = state.stepsPerSecond,
            onValueChange = actions.setSpeed,
            valueRange = MIN_SPEED..MAX_SPEED,
            modifier = Modifier.fillMaxWidth(),
        )

        ProgressBar(frame.progress)
        Text(
            "Step ${frame.stepIndex} of ${frame.totalSteps}   ·   ${frame.expanded} tiles expanded   ·   " +
                "frontier ${frame.frontier} (peak ${frame.peakFrontier})",
            color = PanelText,
            fontSize = 15.sp,
        )
        Text(outcomeText(frame), color = PanelText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)

        AlgorithmCard(state.algorithm)
        Legend()

        val cell = state.selected
        val grid = state.grid
        if (cell in 0 until grid.size && cell < frame.roles.size) {
            Text(
                "Tile ${grid.xOf(cell) + 1}, ${grid.yOf(cell) + 1}: ${groundName(grid, cell)}, " +
                    roleName(frame.roles[cell]),
                color = PanelText,
                fontSize = 16.sp,
            )
        }
    }
}

private fun outcomeText(frame: SearchFrame): String =
    when (frame.outcome) {
        Outcome.SEARCHING -> if (frame.stepIndex == 0) "Ready to search" else "Searching…"
        Outcome.FOUND -> "Route found: ${frame.pathSteps} steps, cost ${frame.pathCost}"
        Outcome.NO_PATH -> "No route: the goal is walled off"
    }

private fun groundName(grid: Grid, cell: Int): String =
    when {
        cell == grid.start -> "the start"
        cell == grid.goal -> "the goal, costs ${grid.costOf(cell)} to enter"
        grid.isWall(cell) -> "wall"
        grid.isMud(cell) -> "mud, costs ${grid.costOf(cell)} to enter"
        else -> "floor, costs ${grid.costOf(cell)} to enter"
    }

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), color = PanelSubtle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun <T> ChoiceRows(
    items: List<T>,
    perRow: Int,
    isSelected: (T) -> Boolean,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    val chosen = isSelected(item)
                    Button(onClick = { onSelect(item) }, enabled = !chosen) {
                        Text(if (chosen) "✓ ${label(item)}" else label(item))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressBar(progress: Float) {
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .height(8.dp)
                .background(Color(0x33FFFFFF), RoundedCornerShape(4.dp))
    ) {
        Box(
            modifier =
                Modifier.fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(8.dp)
                    .background(Color(0xFF4FD18A), RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun AlgorithmCard(algorithm: SearchAlgorithm) {
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .background(Color(0x1AFFFFFF), RoundedCornerShape(16.dp))
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(algorithm.displayName, color = PanelText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(algorithm.summary, color = PanelSubtle, fontSize = 14.sp)
        Text(
            "Frontier: ${algorithm.frontierKind}   ·   ${if (algorithm.weighsMud) "Weighs mud" else "Ignores mud"}   ·   " +
                "Guarantee: ${algorithm.guarantee}",
            color = PanelText,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun Legend() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TileRole.entries.chunked(5).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                row.forEach { role ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).background(TileField.colorFor(role).toComposeColor(), CircleShape))
                        Text(roleName(role), color = PanelSubtle, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

private fun roleName(role: TileRole): String =
    when (role) {
        TileRole.FLOOR -> "floor"
        TileRole.MUD -> "mud"
        TileRole.WALL -> "wall"
        TileRole.FRONTIER -> "on the frontier"
        TileRole.VISITED -> "expanded"
        TileRole.CURRENT -> "expanding now"
        TileRole.PATH -> "on the route"
        TileRole.START -> "start"
        TileRole.GOAL -> "goal"
    }

private fun Color4.toComposeColor(): Color = Color(red, green, blue, alpha)
