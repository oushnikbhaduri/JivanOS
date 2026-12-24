package com.oushnikbhaduri.jivanos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.domain.Frequency
import com.oushnikbhaduri.jivanos.domain.Recurrence
import com.oushnikbhaduri.jivanos.domain.shortName
import java.time.DayOfWeek
import java.time.LocalDate

private enum class RepeatChoice(val label: String) {
    NONE("Never"), DAILY("Every day"), WEEKLY("Weekly"), DAYS("Every few days"), MONTHLY("Monthly")
}

private val Recurrence?.choice: RepeatChoice
    get() = when {
        this == null -> RepeatChoice.NONE
        frequency == Frequency.WEEKLY -> RepeatChoice.WEEKLY
        frequency == Frequency.MONTHLY -> RepeatChoice.MONTHLY
        interval == 1 -> RepeatChoice.DAILY
        else -> RepeatChoice.DAYS
    }

@Composable
fun WeekdayChips(selected: Set<DayOfWeek>, onChange: (Set<DayOfWeek>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DayOfWeek.entries.forEach { day ->
            ChoiceChip(day.shortName(), day in selected) {
                onChange(if (day in selected) selected - day else selected + day)
            }
        }
    }
}

/** Edits a repeating rule. [start] is the day of the item itself. */
@Composable
fun RepeatFields(rule: Recurrence?, start: LocalDate, today: LocalDate, onChange: (Recurrence?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("Repeat")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RepeatChoice.entries.forEach { choice ->
                ChoiceChip(choice.label, choice == rule.choice) {
                    val base = rule?.copy(interval = 1, weekdays = emptySet(), monthWeek = null) ?: Recurrence(start, Frequency.DAILY)
                    onChange(
                        when (choice) {
                            RepeatChoice.NONE -> null
                            RepeatChoice.DAILY -> base.copy(frequency = Frequency.DAILY)
                            RepeatChoice.DAYS -> base.copy(frequency = Frequency.DAILY, interval = 2)
                            RepeatChoice.WEEKLY ->
                                base.copy(frequency = Frequency.WEEKLY, weekdays = setOf(start.dayOfWeek))
                            RepeatChoice.MONTHLY -> base.copy(frequency = Frequency.MONTHLY)
                        },
                    )
                }
            }
        }
        if (rule == null) return@Column
        if (rule.frequency == Frequency.WEEKLY) {
            // At least one day stays chosen.
            WeekdayChips(rule.weekdays) { days -> if (days.isNotEmpty()) onChange(rule.copy(weekdays = days)) }
            WholeNumber("Every how many weeks", rule.interval, 1..52) { onChange(rule.copy(interval = it)) }
        }
        if (rule.choice == RepeatChoice.DAYS) {
            WholeNumber("Every how many days", rule.interval, 2..365) { onChange(rule.copy(interval = it)) }
        }
        if (rule.frequency == Frequency.MONTHLY) {
            val week = (start.dayOfMonth - 1) / 7 + 1
            val isLast = start.dayOfMonth + 7 > start.lengthOfMonth()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOfNotNull(week.takeIf { it <= 4 }, Recurrence.LAST_WEEK.takeIf { isLast }).let { listOf(null) + it }
                    .forEach { choice ->
                        val option = rule.copy(start = start, monthWeek = choice)
                        ChoiceChip("On ${option.monthDayName()}", choice == rule.monthWeek) { onChange(option) }
                    }
            }
            WholeNumber("Every how many months", rule.interval, 1..24) { onChange(rule.copy(interval = it)) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip("No end", rule.until == null && rule.count == null) {
                onChange(rule.copy(until = null, count = null))
            }
            ChoiceChip("Until a day", rule.until != null) {
                onChange(rule.copy(until = start.plusMonths(1), count = null))
            }
            ChoiceChip("A number of times", rule.count != null) { onChange(rule.copy(until = null, count = 10)) }
        }
        if (rule.until != null) {
            DateField("Last day", rule.until, today) { onChange(rule.copy(until = maxOf(it, start))) }
        }
        if (rule.count != null) {
            WholeNumber("Number of times", rule.count, 1..9999) { onChange(rule.copy(count = it)) }
        }
    }
}
