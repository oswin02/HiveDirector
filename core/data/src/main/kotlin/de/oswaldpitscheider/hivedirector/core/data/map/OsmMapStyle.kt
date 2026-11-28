package de.oswaldpitscheider.hivedirector.core.data.map

import de.oswaldpitscheider.hivedirector.core.model.map.MapStyle
import java.net.URI
import javax.inject.Inject

/** A raster style with the tiles of [OsmTiles] on a plain background, which stays when no tile arrives (AM-10). */
class OsmMapStyle @Inject constructor() : MapStyle {
    override val serverId: String = URI(OsmTiles.TILE_URL.substringBefore("{")).host

    override val styleJson: String = """
        {"version":8,
         "sources":{"tiles":{"type":"raster","tiles":["${OsmTiles.TILE_URL}"],"tileSize":256,"maxzoom":19}},
         "layers":[
           {"id":"background","type":"background","paint":{"background-color":"#e8e4da"}},
           {"id":"tiles","type":"raster","source":"tiles"}
         ]}
    """.trimIndent()
}
