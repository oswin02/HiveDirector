package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

/** "Today" of the fake repositories. */
val TODAY: LocalDate = LocalDate.parse("2026-10-31")

/** The device that writes the records of the fake repositories. */
val TEST_DEVICE: UUID = UUID(0, 1)

/** When the fake repositories record a change. */
val CHANGED_AT: Instant = Instant.parse("2026-10-31T12:00:00Z")

fun testMeta(id: UUID = UUID.randomUUID()): RecordMeta =
    RecordMeta.create(id, Instant.parse("2026-10-31T10:00:00Z"), TEST_DEVICE)

fun apiary(name: String, locationText: String? = null, contactId: UUID? = null): Apiary =
    Apiary(meta = testMeta(), name = name, locationText = locationText, contactId = contactId)

fun contact(name: String, phone: String = "0471 123456", notes: String? = null): de.oswaldpitscheider.hivedirector.core.model.Contact =
    de.oswaldpitscheider.hivedirector.core.model.Contact(meta = testMeta(), name = name, phone = phone, notes = notes)

fun stockItem(
    name: String,
    kind: de.oswaldpitscheider.hivedirector.core.model.StockKind = de.oswaldpitscheider.hivedirector.core.model.StockKind.JARS,
    unit: de.oswaldpitscheider.hivedirector.core.model.StockUnit = de.oswaldpitscheider.hivedirector.core.model.StockUnit.PIECE,
    minimumMilli: Int? = null,
    place: String? = null,
    active: Boolean = true,
): de.oswaldpitscheider.hivedirector.core.model.StockItem =
    de.oswaldpitscheider.hivedirector.core.model.StockItem(testMeta(), name, kind, unit, minimumMilli, place, active)

fun stockBooking(
    item: de.oswaldpitscheider.hivedirector.core.model.StockItem,
    quantityMilli: Int,
    date: String = "2026-10-01",
    reason: de.oswaldpitscheider.hivedirector.core.model.StockReason = de.oswaldpitscheider.hivedirector.core.model.StockReason.PURCHASE,
): de.oswaldpitscheider.hivedirector.core.model.StockBooking =
    de.oswaldpitscheider.hivedirector.core.model.StockBooking(testMeta(), item.meta.id, LocalDate.parse(date), quantityMilli, reason)

fun booking(
    category: de.oswaldpitscheider.hivedirector.core.model.BookingCategory,
    cents: Int,
    date: String = "2026-10-15",
    description: String? = null,
    vatPermille: Int? = null,
): de.oswaldpitscheider.hivedirector.core.model.Booking = de.oswaldpitscheider.hivedirector.core.model.Booking(
    testMeta(), category.type, LocalDate.parse(date), category, amountCents = cents, vatPermille = vatPermille, description = description,
)

fun product(name: String, jarGrams: Int? = 500, consumerPriceCents: Int = 800, retailerPriceCents: Int? = null, honeyType: String? = null, active: Boolean = true) =
    de.oswaldpitscheider.hivedirector.core.model.Product(testMeta(), name, honeyType, jarGrams, consumerPriceCents, retailerPriceCents, active)

fun customer(name: String, retailer: Boolean = false, active: Boolean = true) =
    de.oswaldpitscheider.hivedirector.core.model.Customer(testMeta(), name, retailer, active = active)

/** A sale of [date] with one line of [jars] jars of [product] from [batchId] at [priceCents]. */
fun sale(
    product: de.oswaldpitscheider.hivedirector.core.model.Product,
    batchId: UUID,
    jars: Int,
    priceCents: Int,
    date: String = "2026-10-15",
    customerId: UUID? = null,
): de.oswaldpitscheider.hivedirector.core.model.repository.SaleWithLines {
    val sale = de.oswaldpitscheider.hivedirector.core.model.Sale(testMeta(), LocalDate.parse(date), customerId)
    return de.oswaldpitscheider.hivedirector.core.model.repository.SaleWithLines(
        sale,
        listOf(de.oswaldpitscheider.hivedirector.core.model.SaleLine(testMeta(), sale.meta.id, product.meta.id, batchId, product.jarGrams, jars, null, priceCents)),
    )
}

fun hive(
    number: String,
    name: String? = null,
    status: HiveStatus = HiveStatus.ACTIVE,
    apiaryId: UUID? = null,
    type: HiveType? = null,
    ownTypeId: UUID? = null,
): Hive = Hive(meta = testMeta(), number = HiveNumber(number), name = name, status = status, apiaryId = apiaryId, type = type, ownTypeId = ownTypeId)

/** A stay of [hive] at [apiary] (WA-11); open while [to] is null. */
fun stay(hive: Hive, apiary: Apiary, from: String, to: String? = null): HiveStay =
    HiveStay(testMeta(), hive.meta.id, apiary.meta.id, LocalDate.parse(from), to?.let(LocalDate::parse))

fun colony(name: String, status: ColonyStatus = ColonyStatus.ACTIVE): Colony =
    Colony(meta = testMeta(), name = name, status = status)

/** QN-01: a queen with a year or a stud-book number. */
fun queen(year: Int? = 2025, number: String? = null, status: QueenStatus = QueenStatus.ACTIVE, motherId: UUID? = null): Queen =
    Queen(meta = testMeta(), studbookNumber = number, year = year, status = status, motherId = motherId)

/** QN-10: [queen] heading [colony] from [from] until [to]. */
fun queenAssignment(queen: Queen, colony: Colony, from: String, to: String? = null): QueenAssignment =
    QueenAssignment(testMeta(), colony.meta.id, queen.meta.id, LocalDate.parse(from), to?.let(LocalDate::parse))

/** BT-09: a needle test of [colony] on [date]. */
fun needleTest(colony: Colony, date: String, tested: Int = 100, cleared: Int = 80): NeedleTest =
    NeedleTest(testMeta(), colony.meta.id, LocalDate.parse(date), tested, cleared)

/** BT-10: a powdered sugar test of [colony] on [date]; weights in tenths of a gram. */
fun sugarTest(colony: Colony, date: String, gross: Int = 1524, empty: Int = 830, mites: Int = 5): SugarTest =
    SugarTest(testMeta(), colony.meta.id, LocalDate.parse(date), gross, empty, mites)

/** BT-08: a removal of [colony] on [date] of [kg] weighed kilograms. */
fun removal(colony: Colony, date: String, kg: Int): HarvestRemoval =
    HarvestRemoval(testMeta(), colony.meta.id, LocalDate.parse(date), amount = Grams(kg * 1000), amountEntered = true)

/** BT-06: the assessment of [colony] for [year]; bee streets at the in- and out-wintering. */
fun assessment(colony: Colony, year: Int, winteringIn: Int? = null, winteringOut: Int? = null): BreedingAssessment =
    BreedingAssessment(testMeta(), colony.meta.id, year, winteringIn = winteringIn, winteringOut = winteringOut)

/** KO-01: a full Körung result of [queen] on [date] with the counted individuals of the workers. */
fun koerungResult(queen: Queen, date: String, counts: Map<KoerungCount, Int> = mapOf(KoerungCount.HAIR_SHORT to 35, KoerungCount.HAIR_MEDIUM to 15)): KoerungResult =
    KoerungResult(testMeta(), queen.meta.id, LocalDate.parse(date), KoerungKind.FULL, workers = 50, counts = counts)

/** BT-01: an inspection of [colony] on [date] with gentleness and calmness in half points (2 to 8). */
fun inspectionWithTraits(colony: Colony, date: String, gentleness: Int? = null, calmness: Int? = null, swarmTendency: Int? = null): Inspection =
    inspection(colony, date).copy(gentleness = gentleness?.let(::TraitScore), calmness = calmness?.let(::TraitScore), swarmTendency = swarmTendency?.let(::TraitScore))

/** KO-05: a Körung report of [result], a PDF whose hash is [hashLetter] repeated. */
fun koerungReport(result: KoerungResult, hashLetter: String): Attachment =
    Attachment(
        meta = testMeta(), inspectionId = null, purchaseId = null, kind = AttachmentKind.KOERUNG_PAPER, hash = hashLetter.repeat(64),
        mimeType = Attachment.MIME_PDF, sizeBytes = 10, fileName = null, position = 0, koerungId = result.meta.id,
    )

/** CF-09: how [colony] was formed on [date]; the mother colony is optional. */
fun colonyFormation(
    colony: Colony,
    kind: FormationKind,
    date: String,
    mother: Colony? = null,
    brood: Int? = null,
    food: Int? = null,
    source: String? = null,
    notes: String? = null,
): ColonyFormation =
    ColonyFormation(testMeta(), colony.meta.id, kind, LocalDate.parse(date), mother?.meta?.id, brood, food, QueenGiven.NONE, null, source, notes)

fun placement(colony: Colony, hive: Hive, from: String, to: String? = null): ColonyPlacement =
    ColonyPlacement(
        meta = testMeta(),
        colonyId = colony.meta.id,
        hiveId = hive.meta.id,
        from = LocalDate.parse(from),
        to = to?.let(LocalDate::parse),
    )

/** CB-02: combs and boxes given and taken at [colony] on [date]. */
fun combChange(colony: Colony, date: String, changes: CombChanges, droneBroodCut: Boolean = false): CombChange =
    CombChange(meta = testMeta(), colonyId = colony.meta.id, date = LocalDate.parse(date), changes = changes, droneBroodCut = droneBroodCut)

fun inspection(colony: Colony, date: String, strength: Int? = null): Inspection =
    Inspection(
        meta = testMeta(),
        colonyId = colony.meta.id,
        date = LocalDate.parse(date),
        strength = strength?.let(::Scale1to5),
    )

fun treatment(colony: Colony, date: String, withdrawalDays: Int, endDate: String? = null, product: String = "Oxalsäure"): Treatment =
    Treatment(
        meta = testMeta(),
        colonyId = colony.meta.id,
        date = LocalDate.parse(date),
        endDate = endDate?.let(LocalDate::parse),
        product = product,
        withdrawalDays = withdrawalDays,
    )

fun task(title: String, due: String, colony: Colony? = null, doneAt: Instant? = null): Task =
    Task(meta = testMeta(), colonyId = colony?.meta?.id, dueDate = LocalDate.parse(due), title = title, doneAt = doneAt)

fun batch(code: String, date: String): HarvestBatch = HarvestBatch(meta = testMeta(), code = code, date = LocalDate.parse(date))

fun entry(batch: HarvestBatch, grams: Int, colony: Colony? = null): HarvestEntry =
    HarvestEntry(meta = testMeta(), batchId = batch.meta.id, colonyId = colony?.meta?.id, amount = Grams(grams))

/** A clock at 10:00 UTC on [TODAY]. */
val TEST_CLOCK: Clock = Clock { TODAY.atTime(10, 0).toInstant(ZoneOffset.UTC) }

val TEST_ZONE: TimeZoneProvider = TimeZoneProvider { ZoneOffset.UTC }

fun vehicle(name: String, active: Boolean = true): de.oswaldpitscheider.hivedirector.core.model.Vehicle =
    de.oswaldpitscheider.hivedirector.core.model.Vehicle(meta = testMeta(), name = name, active = active)

/** The stock of [batch] as the calculation would give it. */
fun batchStock(
    batch: de.oswaldpitscheider.hivedirector.core.model.HarvestBatch,
    looseGrams: Long = 0,
    jars: Map<Int, Int> = emptyMap(),
    unknownSizeJars: Int = 0,
    lastChange: java.time.Instant = batch.meta.updatedAt,
) = de.oswaldpitscheider.hivedirector.core.model.calculation.BatchStock(batch, looseGrams, jars, unknownSizeJars, lastChange)

fun feeding(colony: Colony, date: String, feed: FeedKind, amountMilli: Int? = null, product: String? = null): Feeding =
    Feeding(
        meta = testMeta(), colonyId = colony.meta.id, date = LocalDate.parse(date), feed = feed, unit = feed.unitOr(null),
        product = product, amountMilli = amountMilli,
    )

fun calendarEvent(
    title: String,
    start: String,
    end: String? = null,
    time: String? = null,
    apiaryId: java.util.UUID? = null,
    colonyId: java.util.UUID? = null,
): de.oswaldpitscheider.hivedirector.core.model.CalendarEvent =
    de.oswaldpitscheider.hivedirector.core.model.CalendarEvent(
        meta = testMeta(), title = title, startDate = LocalDate.parse(start), endDate = end?.let(LocalDate::parse),
        startTime = time?.let(java.time.LocalTime::parse), apiaryId = apiaryId, colonyId = colonyId,
    )
