package io.github.jayeskumar.pathspace.content

import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3
import io.github.jayeskumar.pathspace.grid.Grid
import io.github.jayeskumar.pathspace.search.SearchFrame
import io.github.jayeskumar.pathspace.search.TileRole

/**
 * The board: one 3D tile per grid cell, laid flat on a dark plinth. A tile's colour and height
 * show what the search knows about it, so the frontier visibly rises out of the floor as it
 * spreads and the finished route stands out in green.
 *
 * Tile entities, the mesh, the collision shape and the materials are created once, for the largest
 * board, and reused; tiles a smaller board does not need are detached from [root]. A tile is only
 * touched when its role or the board size changes. Call every method on the main thread.
 */
class TileField {
    /** Parent of every tile. Its transform places the whole board in the stage. */
    val root: Entity = Entity()

    // Unit cube: each tile's footprint and height come from its scale.
    private val tileMesh = MeshResource.createBox(Vector3(1f, 1f, 1f), 0.04f)
    private val tileShape = ShapeResource.createBox(Vector3(1f, 1f, 1f))

    private val roleMaterials: Map<TileRole, PhysicallyBasedMaterial> =
        TileRole.entries.associateWith { role ->
            pbr(colorFor(role), roughness = if (role == TileRole.MUD) 0.95f else 0.4f)
        }

    private val tiles: List<Entity> =
        List(MAX_TILES) {
            Entity().apply {
                components.set(ModelComponent(tileMesh, roleMaterials.getValue(TileRole.FLOOR)))
                // Hover highlight plus a collider, so a tile reacts to gaze/ray and can be tapped.
                components.set(HoverEffectComponent())
                components.set(InteractableComponent())
                components.set(CollisionComponent(listOf(tileShape), PhysicsMaterialResource()))
            }
        }
    private val attached = BooleanArray(MAX_TILES)
    private val shownRoles = arrayOfNulls<TileRole>(MAX_TILES)
    private var shownWidth = -1
    private var shownHeight = -1

    private val plinth: Entity =
        Entity().apply {
            components.set(
                ModelComponent(
                    MeshResource.createBox(Vector3(1f, PLINTH_HEIGHT, 1f), 0.01f),
                    pbr(Color4(0.12f, 0.14f, 0.19f, 1f), roughness = 0.8f),
                )
            )
        }

    init {
        root.addChild(plinth)
    }

    /** Returns the cell index for a tapped entity, or -1 if it is not one of the tiles. */
    fun indexOf(entity: Entity): Int = tiles.indexOfFirst { it.id == entity.id }

    /** Draws [frame], which must come from a playback of [grid]. */
    fun render(grid: Grid, frame: SearchFrame) {
        if (frame.roles.size != grid.size || grid.size > MAX_TILES) return
        val pitch = BOARD_SIZE / maxOf(grid.width, grid.height)
        val resized = grid.width != shownWidth || grid.height != shownHeight

        for (i in 0 until MAX_TILES) {
            val tile = tiles[i]
            if (i >= grid.size) {
                if (attached[i]) {
                    root.removeChild(tile)
                    attached[i] = false
                    shownRoles[i] = null
                }
                continue
            }
            if (!attached[i]) {
                root.addChild(tile)
                attached[i] = true
            }
            val role = frame.roles[i]
            if (!resized && shownRoles[i] == role) continue

            val height = heightFor(role)
            tile.components[TransformComponent::class.java]!!
                .setPosition(Vector3(offset(grid.xOf(i), grid.width, pitch), height / 2f, offset(grid.yOf(i), grid.height, pitch)))
                .setScaleVector(Vector3(pitch * TILE_FILL, height, pitch * TILE_FILL))
            if (shownRoles[i] != role) {
                tile.components.set(ModelComponent(tileMesh, roleMaterials.getValue(role)))
                shownRoles[i] = role
            }
        }

        if (resized) {
            plinth.components[TransformComponent::class.java]!!
                .setPosition(Vector3(0f, -PLINTH_HEIGHT / 2f, 0f))
                .setScaleVector(Vector3(grid.width * pitch + PLINTH_MARGIN, 1f, grid.height * pitch + PLINTH_MARGIN))
            shownWidth = grid.width
            shownHeight = grid.height
        }
    }

    /** Destroys every entity this field created. Call when the stage content leaves composition. */
    fun dispose() {
        tiles.forEach { it.destroy() }
        plinth.destroy()
        root.destroy()
    }

    companion object {
        const val MAX_SIDE = 17
        const val MAX_TILES = MAX_SIDE * MAX_SIDE
        const val BOARD_SIZE = 0.85f
        const val TILE_FILL = 0.9f
        const val PLINTH_HEIGHT = 0.02f
        const val PLINTH_MARGIN = 0.04f

        /** Position along one axis of tile [i] out of [count], centred on the board. */
        fun offset(i: Int, count: Int, pitch: Float): Float = (i - (count - 1) / 2f) * pitch

        fun heightFor(role: TileRole): Float =
            when (role) {
                TileRole.FLOOR -> 0.01f
                TileRole.MUD -> 0.005f
                TileRole.WALL -> 0.07f
                TileRole.FRONTIER -> 0.022f
                TileRole.VISITED -> 0.015f
                TileRole.CURRENT -> 0.045f
                TileRole.PATH -> 0.03f
                TileRole.START, TileRole.GOAL -> 0.06f
            }

        fun colorFor(role: TileRole): Color4 =
            when (role) {
                TileRole.FLOOR -> Color4(0.8f, 0.83f, 0.88f, 1f)
                TileRole.MUD -> Color4(0.45f, 0.32f, 0.2f, 1f)
                TileRole.WALL -> Color4(0.22f, 0.25f, 0.32f, 1f)
                TileRole.FRONTIER -> Color4(1f, 0.76f, 0.2f, 1f)
                TileRole.VISITED -> Color4(0.36f, 0.55f, 0.95f, 1f)
                TileRole.CURRENT -> Color4(0.96f, 0.33f, 0.36f, 1f)
                TileRole.PATH -> Color4(0.3f, 0.82f, 0.52f, 1f)
                TileRole.START -> Color4(0.7f, 0.45f, 1f, 1f)
                TileRole.GOAL -> Color4(1f, 0.45f, 0.75f, 1f)
            }

        private fun pbr(color: Color4, roughness: Float): PhysicallyBasedMaterial =
            PhysicallyBasedMaterial.create().apply {
                setBaseColor(color)
                setRoughness(roughness)
                setMetallic(0.05f)
            }
    }
}
