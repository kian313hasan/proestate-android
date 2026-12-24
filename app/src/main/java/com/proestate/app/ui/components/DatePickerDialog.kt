package com.proestate.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.CurrencyFormatter
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun DatePickerDialog(
    selectedDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    minDate: LocalDate = LocalDate.now().minusYears(10),
    maxDate: LocalDate = LocalDate.now().plusDays(1),
    title: String = stringResource(id = R.string.select_date)
) {
    val safeMaxDate = if (maxDate.isBefore(minDate)) minDate else maxDate
    val initialDate = selectedDate.coerceIn(minDate, safeMaxDate)
    var selectedYear by remember(initialDate, minDate, safeMaxDate) { mutableIntStateOf(initialDate.year) }
    var selectedMonth by remember(initialDate, minDate, safeMaxDate) { mutableIntStateOf(initialDate.monthValue) }
    var selectedDay by remember(initialDate, minDate, safeMaxDate) { mutableIntStateOf(initialDate.dayOfMonth) }
    var yearDropdownExpanded by remember { mutableStateOf(false) }
    var monthDropdownExpanded by remember { mutableStateOf(false) }
    var dayDropdownExpanded by remember { mutableStateOf(false) }

    val minYear = minDate.year
    val maxYear = safeMaxDate.year
    val safeYear = selectedYear.coerceIn(minYear, maxYear)

    val minMonth = if (safeYear == minDate.year) minDate.monthValue else 1
    val maxMonth = if (safeYear == safeMaxDate.year) safeMaxDate.monthValue else 12
    val safeMonth = selectedMonth.coerceIn(minMonth, maxMonth)

    val daysInMonth = YearMonth.of(safeYear, safeMonth).lengthOfMonth()
    val minDay = if (safeYear == minDate.year && safeMonth == minDate.monthValue) minDate.dayOfMonth else 1
    val maxDay = if (safeYear == safeMaxDate.year && safeMonth == safeMaxDate.monthValue) {
        minOf(safeMaxDate.dayOfMonth, daysInMonth)
    } else {
        daysInMonth
    }
    val safeDay = selectedDay.coerceIn(minDay, maxDay)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Year dropdown
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = stringResource(id = R.string.year), style = MaterialTheme.typography.labelMedium)
                        OutlinedButton(
                            onClick = { yearDropdownExpanded = true },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = CurrencyFormatter.formatInt(safeYear).filter(Char::isDigit),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = yearDropdownExpanded,
                            onDismissRequest = { yearDropdownExpanded = false }
                        ) {
                            (minYear..maxYear).forEach { year ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = CurrencyFormatter.formatInt(year).filter(Char::isDigit)
                                        )
                                    },
                                    onClick = {
                                        selectedYear = year
                                        val nextMinMonth = if (year == minDate.year) minDate.monthValue else 1
                                        val nextMaxMonth = if (year == safeMaxDate.year) safeMaxDate.monthValue else 12
                                        val clampedMonth = selectedMonth.coerceIn(nextMinMonth, nextMaxMonth)
                                        selectedMonth = clampedMonth
                                        val nextDaysInMonth = YearMonth.of(year, clampedMonth).lengthOfMonth()
                                        val nextMinDay = if (year == minDate.year && clampedMonth == minDate.monthValue) minDate.dayOfMonth else 1
                                        val nextMaxDay = if (year == safeMaxDate.year && clampedMonth == safeMaxDate.monthValue) {
                                            minOf(safeMaxDate.dayOfMonth, nextDaysInMonth)
                                        } else {
                                            nextDaysInMonth
                                        }
                                        selectedDay = selectedDay.coerceIn(nextMinDay, nextMaxDay)
                                        yearDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Month dropdown
                    Column(
                        modifier = Modifier.weight(1.25f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = stringResource(id = R.string.month), style = MaterialTheme.typography.labelMedium)
                        OutlinedButton(
                            onClick = { monthDropdownExpanded = true },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = monthName(safeMonth),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = monthDropdownExpanded,
                            onDismissRequest = { monthDropdownExpanded = false }
                        ) {
                            (minMonth..maxMonth).forEach { month ->
                                DropdownMenuItem(
                                    text = { Text(text = monthName(month)) },
                                    onClick = {
                                        selectedMonth = month
                                        val nextDaysInMonth = YearMonth.of(safeYear, month).lengthOfMonth()
                                        val nextMinDay = if (safeYear == minDate.year && month == minDate.monthValue) minDate.dayOfMonth else 1
                                        val nextMaxDay = if (safeYear == safeMaxDate.year && month == safeMaxDate.monthValue) {
                                            minOf(safeMaxDate.dayOfMonth, nextDaysInMonth)
                                        } else {
                                            nextDaysInMonth
                                        }
                                        selectedDay = selectedDay.coerceIn(nextMinDay, nextMaxDay)
                                        monthDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Day dropdown
                    Column(
                        modifier = Modifier.weight(0.9f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = stringResource(id = R.string.day), style = MaterialTheme.typography.labelMedium)
                        OutlinedButton(
                            onClick = { dayDropdownExpanded = true },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = CurrencyFormatter.formatInt(safeDay),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = dayDropdownExpanded,
                            onDismissRequest = { dayDropdownExpanded = false }
                        ) {
                            (minDay..maxDay).forEach { day ->
                                DropdownMenuItem(
                                    text = { Text(text = CurrencyFormatter.formatInt(day)) },
                                    onClick = {
                                        selectedDay = day
                                        dayDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val date = LocalDate.of(safeYear, safeMonth, safeDay)
                        .coerceIn(minDate, safeMaxDate)
                    onConfirm(date)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(text = stringResource(id = R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.cancel))
            }
        }
    )
}

@Composable
private fun monthName(month: Int): String = when (month) {
    1 -> stringResource(id = R.string.month_jan)
    2 -> stringResource(id = R.string.month_feb)
    3 -> stringResource(id = R.string.month_mar)
    4 -> stringResource(id = R.string.month_apr)
    5 -> stringResource(id = R.string.month_may)
    6 -> stringResource(id = R.string.month_jun)
    7 -> stringResource(id = R.string.month_jul)
    8 -> stringResource(id = R.string.month_aug)
    9 -> stringResource(id = R.string.month_sep)
    10 -> stringResource(id = R.string.month_oct)
    11 -> stringResource(id = R.string.month_nov)
    12 -> stringResource(id = R.string.month_dec)
    else -> CurrencyFormatter.formatInt(month)
}
