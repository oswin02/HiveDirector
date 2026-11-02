package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.runtime.Composable
import java.util.UUID

/**
 * WA-02: picks the person of a record. [options] start with null, shown as [none]; the others are the people
 * offered (active ones and the record's own).
 */
@Composable
fun PersonField(label: String, none: String, options: List<Pair<UUID?, String>>, selected: UUID?, onSelect: (UUID?) -> Unit) {
    PickerField(label, options.map { (id, name) -> id to (if (id == null) none else name) }, selected, onSelect)
}
