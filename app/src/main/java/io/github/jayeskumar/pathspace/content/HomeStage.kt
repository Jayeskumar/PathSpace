package io.github.jayeskumar.pathspace.content

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import io.github.jayeskumar.pathspace.grid.MazePreset
import io.github.jayeskumar.pathspace.search.SearchAlgorithm
import io.github.jayeskumar.pathspace.search.SearchPlayback
import kotlinx.coroutines.delay

private const val CONTROL_PANEL_ID = "pathspace_control_panel"

/** Where the board and the control panel sit in the stage, in metres; the board is at table height. */
private val BOARD_POSITION = Vector3(-0.2f, 0.85f, -1.2f)
private val PANEL_POSITION = Vector3(0.75f, 1.2f, -1.05f)

private const val DEFAULT_SIDE = 13

/**
 * The PathSpace stage: a maze laid out on a table in front of you that a search algorithm explores
 * tile by tile, and a floating control panel to pick the algorithm and the board, and to play,
 * pause and step the search. Tapping a tile adds or removes a wall.
 */
@Composable
fun HomeStage() {
    val context = LocalContext.current

    var algorithm by remember { mutableStateOf(SearchAlgorithm.A_STAR) }
    var preset by remember { mutableStateOf(MazePreset.MAZE) }
    var side by remember { mutableIntStateOf(DEFAULT_SIDE) }
    var seed by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Rebuilt explicitly by the actions below (not keyed), so the tap handler always edits the current board.
    var grid by remember { mutableStateOf(preset.generate(side, seed)) }
    var run by remember { mutableIntStateOf(0) } // bumped to replay the same search
    var stepsPerSecond by remember { mutableFloatStateOf(12f) }
    var playing by remember { mutableStateOf(false) }
    var selected by remember { mutableIntStateOf(-1) }

    // A fresh playback whenever the algorithm, the board or the replay counter changes.
    val playback = remember(algorithm, grid, run) { SearchPlayback(algorithm, grid) }
    var frame by remember(playback) { mutableStateOf(playback.frame()) }

    val tileField = remember { TileField() }
    DisposableEffect(tileField) { onDispose { tileField.dispose() } }

    // Playback clock: one step per tick while playing.
    LaunchedEffect(playback, playing, stepsPerSecond) {
        while (playing && !playback.isFinished) {
            delay((1000f / stepsPerSecond).toLong().coerceAtLeast(16L))
            playback.stepForward()
            frame = playback.frame()
        }
        if (playback.isFinished) playing = false
    }

    val actions =
        PanelActions(
            selectAlgorithm = {
                playing = false
                algorithm = it
            },
            selectPreset = {
                playing = false
                selected = -1
                preset = it
                grid = it.generate(side, seed)
            },
            selectSide = {
                playing = false
                selected = -1
                side = it
                grid = preset.generate(it, seed)
            },
            setSpeed = { stepsPerSecond = it.coerceIn(MIN_SPEED, MAX_SPEED) },
            togglePlay = { playing = !playing },
            step = {
                playing = false
                playback.stepForward()
                frame = playback.frame()
            },
            finish = {
                playing = false
                playback.finish()
                frame = playback.frame()
            },
            newBoard = {
                playing = false
                selected = -1
                seed += 1
                grid = preset.generate(side, seed)
            },
            restart = {
                run += 1
                playing = true
            },
        )

    SpatialView(
        modifier =
            Modifier.fillMaxSize().pointerInput(tileField) {
                detectSpatialTapGesture(context = context, targetedToEntity = TargetEntity.any()) { tap ->
                    val cell = tap.targetEntity?.let(tileField::indexOf) ?: -1
                    if (cell in 0 until grid.size) {
                        selected = cell
                        if (cell != grid.start && cell != grid.goal) {
                            playing = false
                            grid = grid.withWallToggled(cell)
                        }
                    }
                }
            },
        update = { _, _ -> tileField.render(playback.grid, frame) },
        attachments = {
            AttachmentPanel(id = CONTROL_PANEL_ID) {
                PicoTheme {
                    ControlPanel(
                        state =
                            PanelState(
                                algorithm = algorithm,
                                preset = preset,
                                side = side,
                                stepsPerSecond = stepsPerSecond,
                                playing = playing,
                                grid = playback.grid,
                                frame = frame,
                                selected = selected,
                            ),
                        actions = actions,
                    )
                }
            }
        },
    ) { content, attachments ->
        tileField.root.components[TransformComponent::class.java]?.setPosition(BOARD_POSITION)
        content.addEntity(tileField.root)
        attachments.entity(CONTROL_PANEL_ID)?.apply {
            components[TransformComponent::class.java]?.setPosition(PANEL_POSITION)
            content.addEntity(this)
        }
    }
}
