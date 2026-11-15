package de.oswaldpitscheider.hivedirector.feature.harvest.book

import de.oswaldpitscheider.hivedirector.core.model.calculation.QualityBookInput
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestAnalysisRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestCleaningRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestFillingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestLiquefactionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** HQ-11: reads everything the operation book is made from, as it is now. */
internal class QualityBookInputs @Inject constructor(
    private val harvest: HarvestRepository,
    private val extractions: HarvestExtractionRepository,
    private val removals: HarvestRemovalRepository,
    private val analyses: HarvestAnalysisRepository,
    private val fillings: HarvestFillingRepository,
    private val liquefactions: HarvestLiquefactionRepository,
    private val cleanings: HarvestCleaningRepository,
    private val treatments: TreatmentRepository,
    private val colonies: ColonyRepository,
    private val hives: HiveRepository,
    private val apiaries: ApiaryRepository,
) {
    suspend fun load(): QualityBookInput = QualityBookInput(
        batches = harvest.observeBatches().first(),
        extractions = extractions.observeAll().first(),
        entries = harvest.observeAllEntries().first(),
        removals = removals.observeAll().first(),
        analyses = analyses.observeAll().first(),
        fillings = fillings.observeAll().first(),
        liquefactions = liquefactions.observeAll().first(),
        cleanings = cleanings.observeAll().first(),
        treatments = treatments.observeAll().first(),
        colonies = colonies.observeAll().first(),
        placements = colonies.observeAllPlacements().first(),
        stays = hives.observeAllStays().first(),
        apiaries = apiaries.observeAll().first(),
    )
}
