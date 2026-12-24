# PathSpace

**Pathfinding you can walk around.** PathSpace is a PICO spatial app that lays a maze on a table in
your room and lets you watch a search algorithm explore it, one tile at a time.

Built with the PICO Spatial SDK 6.3.4 (Kotlin, Jetpack Compose), starting from the `pico-cli` stage
template.

## What it does

- Opens a mixed-reality stage with a board of 9 × 9, 13 × 13 or 17 × 17 tiles at table height.
- A floating control panel lets you pick:
  - an **algorithm**: Breadth-first, Depth-first, Dijkstra, A* or Greedy best-first search
  - a **board**: Open floor, Scattered walls, a Maze with a few loops, or Mud fields, where each mud
    tile costs 5 to cross instead of 1
  - the **board size**
- **Play, Pause, Step, Finish, New board**, and a speed slider from 1 to 60 steps per second.
- Tile colour and height show what the search knows: amber tiles rise as they join the frontier,
  expanded tiles turn blue, the tile being expanded right now is red, and the finished route lights up
  green between the violet start and the pink goal.
- Live counters for tiles expanded, the current and peak frontier size, and the route's steps and
  cost, so you can see why A* beats Dijkstra on open ground and why breadth-first search wades
  straight through mud.
- **Tap any tile to add or remove a wall**, then replay the search on your own layout. Walling off the
  goal shows every algorithm giving up.

## How it works

| Part | File | Role |
| --- | --- | --- |
| Grid | `grid/Grid.kt` | An immutable board of walls, floor and mud with neighbour, distance and reachability helpers. |
| Boards | `grid/MazePreset.kt` | Seeded generators for the four boards, each guaranteed solvable. The maze comes from a randomised depth-first walk. |
| Tracer | `search/SearchTracer.kt` | Runs the chosen search once and records every discover and expand step as a `SearchStep`. Dijkstra, A* and greedy share one priority-queue loop; ties break by insertion order, so every run repeats exactly. |
| Playback | `search/SearchPlayback.kt` | Replays the recorded steps one at a time and produces an immutable `SearchFrame` (per-tile role, counters, outcome). |
| 3D scene | `content/TileField.kt` | Creates the tile entities, mesh, collider and materials once and only touches a tile when its role changes. |
| UI | `content/ControlPanel.kt` | A stateless PICO Spatial UI panel, shown as an attachment panel in the stage. |
| Stage | `content/HomeStage.kt` | Holds the state, runs the playback clock, places the board and the panel in a `SpatialView`, and turns taps into wall edits. |

The grid and search logic have no Android dependencies and are covered by JVM unit tests: every
algorithm returns a valid route, breadth-first search matches an independent BFS step count,
Dijkstra and A* match an independent Bellman-Ford cost, A* never expands more tiles than Dijkstra,
and every board preset is solvable for many seeds.

## Build and run

Requirements: JDK 21, the Android SDK with platform 35, and the PICO Spatial SDK tooling
(`npm install -g @picoxr/pico-cli`, then `pico-cli doctor`).

```powershell
.\gradlew.bat testDebugUnitTest   # run the unit tests
.\gradlew.bat assembleDebug       # build app/build/outputs/apk/debug/app-debug.apk
```

Install the APK on a PICO headset or on the PICO Spatial Emulator with
`adb install app/build/outputs/apk/debug/app-debug.apk`.

## Roadmap

- Diagonal moves, with an octile distance for A*.
- Paint mud with a tap-and-hold, not just walls.
- Two searches side by side on the same board.
- Bidirectional search and jump point search.

## Licence

MIT. See [LICENSE](LICENSE).
