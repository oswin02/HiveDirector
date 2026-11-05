package de.oswaldpitscheider.hivedirector.feature.templates

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionTemplateInput
import de.oswaldpitscheider.hivedirector.feature.templates.batch.BatchTemplateScreen
import de.oswaldpitscheider.hivedirector.feature.templates.edit.TemplateEditScreen
import de.oswaldpitscheider.hivedirector.feature.templates.list.TemplateListScreen
import java.util.UUID

/** TP-01: the templates, opened from "More". */
data object TemplatesRoute : NavKey

/** Template edit; a null [id] creates a new template. */
data class TemplateEditRoute(val id: UUID?) : NavKey

/** TP-20: one record of a template for each of [colonyIds]. */
data class BatchTemplateRoute(val colonyIds: List<UUID>) : NavKey

/**
 * Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). [inspectionFields] shows the values of
 * an inspection, which belong to another feature. [scanWithTemplate] opens the scanner of `:feature:scanner` (TP-21).
 */
fun EntryProviderScope<NavKey>.templatesEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    inspectionFields: @Composable (values: InspectionTemplateInput, onChange: (InspectionTemplateInput) -> Unit) -> Unit,
    scanWithTemplate: () -> Unit,
) {
    entry<TemplatesRoute> { TemplateListScreen(onOpen = { navigate(TemplateEditRoute(it)) }, onScan = scanWithTemplate, onBack = back) }
    entry<BatchTemplateRoute> { route -> BatchTemplateScreen(route.colonyIds, onClose = back) }
    entry<TemplateEditRoute> { route -> TemplateEditScreen(id = route.id, onClose = back, inspectionFields = inspectionFields) }
}
