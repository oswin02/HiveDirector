package de.oswaldpitscheider.hivedirector.core.data.map

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class OsmMapStyleTest {
    private val style = OsmMapStyle()
    private val json = Json.parseToJsonElement(style.styleJson).jsonObject

    @Test
    fun `AM-07 the style loads the tiles of the one server`() {
        val source = json.getValue("sources").jsonObject.values.single().jsonObject
        assertEquals(listOf(OsmTiles.TILE_URL), source.getValue("tiles").jsonArray.map { it.jsonPrimitive.content })
        assertEquals("tile.openstreetmap.org", style.serverId)
    }

    @Test
    fun `AM-10 a plain background lies under the tiles, so markers show without them`() {
        val layers = json.getValue("layers").jsonArray.map { it.jsonObject.getValue("type").jsonPrimitive.content }

        assertEquals(listOf("background", "raster"), layers)
    }

    @Test
    fun `AM-07 the address of the tile server stands in one place in the code`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }
        val places = listOf("app", "core", "feature").flatMap { File(root, it).walkTopDown().toList() }
            .filter { it.isFile && it.extension == "kt" && "/src/main/" in it.invariantSeparatorsPath }
            .filter { "tile.openstreetmap.org" in it.readText() }

        assertEquals(listOf("OsmTiles.kt"), places.map { it.name })
    }
}
