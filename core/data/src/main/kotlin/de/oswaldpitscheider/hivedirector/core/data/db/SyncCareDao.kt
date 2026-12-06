package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Query
import androidx.room.Upsert
import java.time.Instant

/** The sync queries of the tables of one subject area; Care (ADR 0119). */
interface SyncCareDao {
    @Query("SELECT * FROM inspection")
    suspend fun allInspections(): List<InspectionEntity>

    @Upsert
    suspend fun upsertInspections(rows: List<InspectionEntity>)

    @Query("DELETE FROM inspection WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeInspections(before: Instant)

    @Query("SELECT * FROM treatment")
    suspend fun allTreatments(): List<TreatmentEntity>

    @Upsert
    suspend fun upsertTreatments(rows: List<TreatmentEntity>)

    @Query("DELETE FROM treatment WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTreatments(before: Instant)

    @Query("SELECT * FROM task")
    suspend fun allTasks(): List<TaskEntity>

    @Upsert
    suspend fun upsertTasks(rows: List<TaskEntity>)

    @Query("DELETE FROM task WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTasks(before: Instant)

    @Query("SELECT * FROM attachment")
    suspend fun allAttachments(): List<AttachmentEntity>

    @Upsert
    suspend fun upsertAttachments(rows: List<AttachmentEntity>)

    @Query("DELETE FROM attachment WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeAttachments(before: Instant)

    @Query("SELECT * FROM medicine_purchase")
    suspend fun allMedicinePurchases(): List<MedicinePurchaseEntity>

    @Upsert
    suspend fun upsertMedicinePurchases(rows: List<MedicinePurchaseEntity>)

    @Query("DELETE FROM medicine_purchase WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeMedicinePurchases(before: Instant)

    @Query("SELECT * FROM template")
    suspend fun allTemplates(): List<TemplateEntity>

    @Upsert
    suspend fun upsertTemplates(rows: List<TemplateEntity>)

    @Query("DELETE FROM template WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTemplates(before: Instant)

    @Query("SELECT * FROM needle_test")
    suspend fun allNeedleTests(): List<NeedleTestEntity>

    @Upsert
    suspend fun upsertNeedleTests(rows: List<NeedleTestEntity>)

    @Query("DELETE FROM needle_test WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeNeedleTests(before: Instant)

    @Query("SELECT * FROM sugar_test")
    suspend fun allSugarTests(): List<SugarTestEntity>

    @Upsert
    suspend fun upsertSugarTests(rows: List<SugarTestEntity>)

    @Query("DELETE FROM sugar_test WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeSugarTests(before: Instant)

    @Query("SELECT * FROM comb_change")
    suspend fun allCombChanges(): List<CombChangeEntity>

    @Upsert
    suspend fun upsertCombChanges(rows: List<CombChangeEntity>)

    @Query("DELETE FROM comb_change WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeCombChanges(before: Instant)

    @Query("SELECT * FROM feeding")
    suspend fun allFeedings(): List<FeedingEntity>

    @Upsert
    suspend fun upsertFeedings(rows: List<FeedingEntity>)

    @Query("DELETE FROM feeding WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeFeedings(before: Instant)

    @Query("SELECT * FROM calendar_event")
    suspend fun allCalendarEvents(): List<CalendarEventEntity>

    @Upsert
    suspend fun upsertCalendarEvents(rows: List<CalendarEventEntity>)

    @Query("DELETE FROM calendar_event WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeCalendarEvents(before: Instant)
}
