package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarDots
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/**
 * CA-08: a grid of the weeks of [month], Monday first, with [today] marked and [selected] highlighted. A day shows up to
 * three dots from [dots] and a "+" when there are more kinds; days of the neighbouring months are dimmed.
 */
@Composable
fun MonthGrid(
    weeks: List<List<LocalDate>>,
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate?,
    dots: (LocalDate) -> CalendarDots,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val description = DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { day ->
                Text(
                    day.getDisplayName(TextStyle.SHORT, locale),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        weeks.forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                week.forEach { date ->
                    DayCell(
                        date = date,
                        inMonth = YearMonth.from(date) == month,
                        isToday = date == today,
                        isSelected = date == selected,
                        dots = dots(date),
                        label = description.format(date),
                        onClick = { onSelect(date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    dots: CalendarDots,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val fill = if (isSelected) scheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent
    val border = if (isToday) Modifier.border(BorderStroke(2.dp, scheme.primary), shape) else Modifier
    val text = when {
        isSelected -> scheme.onPrimaryContainer
        inMonth -> scheme.onSurface
        else -> scheme.onSurfaceVariant.copy(alpha = 0.5f)
    }
    Column(
        modifier
            .height(52.dp)
            .padding(vertical = 2.dp)
            .background(fill, shape)
            .then(border)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label; selected = isSelected },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(date.dayOfMonth.toString(), color = text, style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.height(10.dp).padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            dots.kinds.forEach { Box(Modifier.size(6.dp).background(it.colour(), CircleShape)) }
            if (dots.more) Text("+", style = MaterialTheme.typography.labelSmall, color = text)
        }
    }
}
