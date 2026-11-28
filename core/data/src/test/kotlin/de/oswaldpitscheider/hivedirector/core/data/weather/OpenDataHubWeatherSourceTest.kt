package de.oswaldpitscheider.hivedirector.core.data.weather

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import de.oswaldpitscheider.hivedirector.core.model.weather.StationMeasurements
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherResult
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStation
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList

// The Open Data Hub answers checked on 2026-11-28; no test asks the real server.
class OpenDataHubWeatherSourceTest {
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val seen = CopyOnWriteArrayList<Triple<String, String?, Map<String, List<String>>>>()
    private var status = 200
    private var body = "{}"
    private val source get() = OpenDataHubWeatherSource("http://127.0.0.1:${server.address.port}", 2_000)

    init {
        server.createContext("/") { exchange ->
            seen += Triple(exchange.requestURI.rawPath, exchange.requestURI.rawQuery, exchange.requestHeaders.toMap())
            val bytes = body.toByteArray()
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
    }

    @After
    fun stop() = server.stop(0)

    private val stationsBody = """
        {"offset":0,"limit":-1,"data":{"MeteoStation":{"stations":{
          "00390SF":{"scode":"00390SF","sname":"Curon Belpiano","sorigin":"SIAG","sactive":true,
            "scoordinate":{"srid":4326,"x":10.4979,"y":46.8064},
            "smetadata":{"name_de":"Graun Schöneben","name_en":"Graun Schöneben","name_it":"Curon Belpiano"}},
          "X1":{"scode":"X1","sname":"Other","sorigin":"OTHER","sactive":true,"scoordinate":{"x":11.0,"y":46.0},"smetadata":{}},
          "OFF":{"scode":"OFF","sname":"Off","sorigin":"SIAG","sactive":false,"scoordinate":{"x":11.0,"y":46.0},"smetadata":{}},
          "NOPOS":{"scode":"NOPOS","sname":"No position","sorigin":"SIAG","sactive":true,"smetadata":{}},
          "BARE":{"scode":"BARE","sname":"Bare name","sorigin":"SIAG","sactive":true,"scoordinate":{"x":11.5,"y":46.5}}
        }}}}
    """.trimIndent()

    @Test
    fun `GD-07 the list holds the active stations of the province that measure the air temperature, with names and position`() = runBlocking {
        body = stationsBody

        val result = source.stations()

        val stations = (result as WeatherResult.Success).value
        assertEquals(
            listOf(
                WeatherStation("00390SF", "Graun Schöneben", "Curon Belpiano", "Graun Schöneben", 46.8064, 10.4979),
                WeatherStation("BARE", "Bare name", "Bare name", "Bare name", 46.5, 11.5),
            ),
            stations,
        )
        assertTrue(seen.single().first.endsWith("/v2/tree/MeteoStation/air-temperature/latest"))
        assertTrue(seen.single().second!!.contains("limit=-1"))
    }

    @Test
    fun `GD-19 a request holds only a plain user agent, the website as referer, the station code and the dates`() = runBlocking {
        body = """{"offset":0,"limit":-1,"data":[]}"""

        source.measurements("00390SF", LocalDate.parse("2026-11-20"), LocalDate.parse("2026-11-24"))

        val (path, query, headers) = seen.single()
        // 20 November 00:00 in Rome (UTC+1) to 25 November 00:00, as UTC instants.
        assertEquals(
            "/v2/flat/MeteoStation/air-temperature/2026-11-19T23:00:00.000+0000/2026-11-24T23:00:00.000+0000",
            path,
        )
        val parts = query!!.split("&").toSet()
        assertEquals(
            setOf("limit=-1", "where=scode.eq.%22" .let { "$it" } + "00390SF%22", "select=mvalue,mperiod,mvalidtime"),
            parts.map { it.replace("%2C", ",") }.toSet(),
        )
        assertEquals(listOf("HiveDirector"), headers.entries.first { it.key.equals("User-Agent", true) }.value)
        assertEquals(listOf("https://hivedirector.app"), headers.entries.first { it.key.equals("Referer", true) }.value)
        assertTrue(headers.keys.none { it.equals("Cookie", true) || it.equals("Authorization", true) })
    }

    @Test
    fun `GD-10 summer time counts in Rome time, a day of 25 hours is no problem`() = runBlocking {
        body = """{"offset":0,"limit":-1,"data":[]}"""

        source.measurements("A", LocalDate.parse("2026-10-21"), LocalDate.parse("2026-10-25"))

        assertTrue(seen.single().first.endsWith("/2026-10-20T22:00:00.000+0000/2026-10-25T23:00:00.000+0000"))
    }

    @Test
    fun `GD-04 the measurements are read with their time in UTC and their period`() = runBlocking {
        body = """
            {"offset":0,"limit":-1,"data":[
              {"_timestamp":"2026-11-20 00:00:00.000+0000","mperiod":600,"mvalidtime":"2026-11-20 00:00:00.000+0000","mvalue":-2.8},
              {"mperiod":600,"mvalidtime":"2026-11-20 00:10:00.000+0000","mvalue":-2.9},
              {"mperiod":600,"mvalidtime":"2026-11-20 00:20:00.000+0000","mvalue":null},
              {"mperiod":600,"mvalidtime":"broken","mvalue":1.0},
              {"mperiod":600,"mvalue":1.0}
            ]}
        """.trimIndent()

        val result = source.measurements("A", LocalDate.parse("2026-11-20"), LocalDate.parse("2026-11-20"))

        val value = (result as WeatherResult.Success<StationMeasurements>).value
        assertEquals(600, value.periodSeconds)
        assertEquals(
            listOf(java.time.Instant.parse("2026-11-20T00:00:00Z") to -2.8, java.time.Instant.parse("2026-11-20T00:10:00Z") to -2.9),
            value.measurements.map { it.time to it.celsius },
        )
    }

    @Test
    fun `GD-04 no measurements at all give an empty list`() = runBlocking {
        body = """{"offset":0,"limit":-1,"data":[]}"""

        val result = source.measurements("A", LocalDate.parse("2026-11-20"), LocalDate.parse("2026-11-20"))

        assertEquals(0, (result as WeatherResult.Success).value.measurements.size)
    }

    @Test
    fun `GD-12 HTTP 429 is a refusal`() = runBlocking {
        status = 429

        val result = source.measurements("A", LocalDate.parse("2026-11-20"), LocalDate.parse("2026-11-20"))

        assertEquals(WeatherResult.Refused("answered HTTP 429"), result)
    }

    @Test
    fun `GD-12 the answer that the date range limit is exceeded is a refusal`() = runBlocking {
        body = """{"policy":"Anonymous","message":"You have exceeded the date range limit of 5 days"}"""

        val result = source.measurements("A", LocalDate.parse("2026-11-20"), LocalDate.parse("2026-11-20"))

        assertEquals(WeatherResult.Refused("date range limit exceeded"), result)
    }

    @Test
    fun `GD-12 another HTTP status or an unreadable answer is a failure`() = runBlocking {
        status = 500
        assertEquals(WeatherResult.Failed("answered HTTP 500"), source.stations())
        status = 200
        body = "<html>not json</html>"
        assertTrue(source.measurements("A", LocalDate.parse("2026-11-20"), LocalDate.parse("2026-11-20")) is WeatherResult.Failed)
        assertTrue(source.stations() is WeatherResult.Failed)
    }

    @Test
    fun `GD-12 a server that cannot be reached is no connection`() = runBlocking {
        val unreachable = OpenDataHubWeatherSource("http://127.0.0.1:1", 500)

        assertTrue(unreachable.stations() is WeatherResult.NoConnection)
        assertTrue(unreachable.measurements("A", LocalDate.parse("2026-11-20"), LocalDate.parse("2026-11-20")) is WeatherResult.NoConnection)
    }

    @Test
    fun `GD-10 a range of more than 100 days is not asked for`() = runBlocking {
        val result = source.measurements("A", LocalDate.parse("2026-01-01"), LocalDate.parse("2026-04-11"))

        assertTrue(result is WeatherResult.Failed)
        assertTrue(seen.isEmpty())
    }
}
