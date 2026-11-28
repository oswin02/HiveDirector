package de.oswaldpitscheider.hivedirector.core.model

import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

class NearbyApiaryFinderTest {
    private val here = 46.7152 to 11.6562

    private fun apiary(name: String, lat: Double?, lon: Double?) = Apiary(testMeta(), name, latitude = lat, longitude = lon)

    private fun finder(result: PositionResult, vararg apiaries: Apiary): NearbyApiaryFinder {
        val repository = object : ApiaryRepository {
            override fun observeAll(): Flow<List<Apiary>> = flowOf(apiaries.toList())
            override fun observe(id: UUID): Flow<Apiary?> = error("not used")
            override suspend fun create(input: ApiaryInput): WriteResult<Apiary> = error("not used")
            override suspend fun update(id: UUID, input: ApiaryInput): WriteResult<Apiary> = error("not used")
            override suspend fun delete(id: UUID): WriteResult<Unit> = error("not used")
        }
        val position = object : PositionProvider {
            override suspend fun current(): PositionResult = result
        }
        return NearbyApiaryFinder(repository, position)
    }

    private fun found() = PositionResult.Found(here.first, here.second, precise = true)

    // 0.001 degrees of latitude are about 111 m.
    private fun north(metres: Int) = here.first + metres / 111_195.0

    @Test
    fun `AL-15 the apiary within 500 metres is chosen`() = runTest {
        val near = apiary("Meadow", north(100), here.second)
        val result = finder(found(), near, apiary("Far", north(5_000), here.second)).find()
        assertEquals(NearbyResult.Found(near.meta.id, "Meadow"), result)
    }

    @Test
    fun `AL-15 of several apiaries within 500 metres the nearest is chosen`() = runTest {
        val nearest = apiary("Nearest", north(80), here.second)
        val result = finder(found(), apiary("Second", north(300), here.second), nearest).find()
        assertEquals(NearbyResult.Found(nearest.meta.id, "Nearest"), result)
    }

    @Test
    fun `AL-15 apiaries without coordinates are ignored`() = runTest {
        val result = finder(found(), apiary("No position", null, null)).find()
        assertEquals(NearbyResult.NoneNearby, result)
    }

    @Test
    fun `AL-16 an apiary 600 metres away is not nearby`() = runTest {
        assertEquals(NearbyResult.NoneNearby, finder(found(), apiary("Away", north(600), here.second)).find())
    }

    @Test
    fun `AL-16 the position problems are passed on`() = runTest {
        val apiary = apiary("Meadow", north(10), here.second)
        assertEquals(NearbyResult.NoPermission, finder(PositionResult.NoPermission, apiary).find())
        assertEquals(NearbyResult.LocationOff, finder(PositionResult.LocationOff, apiary).find())
        assertEquals(NearbyResult.TimedOut, finder(PositionResult.TimedOut, apiary).find())
    }
}
