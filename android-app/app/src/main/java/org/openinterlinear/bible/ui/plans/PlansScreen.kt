package org.openinterlinear.bible.ui.plans

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.openinterlinear.bible.AppContainer
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Book
import org.openinterlinear.bible.data.PlanState
import org.openinterlinear.bible.data.Position
import org.openinterlinear.bible.data.ReadingPlan
import org.openinterlinear.bible.data.behind
import org.openinterlinear.bible.data.readingLabel
import org.openinterlinear.bible.data.today
import org.openinterlinear.bible.notify.Reminders
import org.openinterlinear.bible.ui.BackTopBar
import org.openinterlinear.bible.ui.uiLanguage

@Composable
fun PlansScreen(container: AppContainer, onBack: () -> Unit, onOpenChapter: (book: Int, chapter: Int) -> Unit) {
    val lang = uiLanguage()
    val state by container.user.plan.collectAsStateWithLifecycle()
    val books by produceState(emptyList<Book>(), lang) { value = container.repository.books(lang) }
    val plan = ReadingPlan.byId(state.planId)

    Scaffold(topBar = { BackTopBar(stringResource(R.string.plans_title), onBack) }) { padding ->
        if (plan == null || state.start == null) {
            ChoosePlan(Modifier.padding(padding)) { container.user.startPlan(it.id) }
        } else {
            ActivePlan(Modifier.padding(padding), container, plan, state, books, onOpenChapter)
        }
    }
}

@Composable
private fun ChoosePlan(modifier: Modifier, onStart: (ReadingPlan) -> Unit) {
    LazyColumn(modifier) {
        item {
            Text(
                stringResource(R.string.plans_intro),
                Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(ReadingPlan.entries) { plan ->
            OutlinedCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(plan.title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(plan.about), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(R.string.plan_size, plan.chapters, plan.days),
                        Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = { onStart(plan) }, Modifier.padding(top = 8.dp)) { Text(stringResource(R.string.plan_start)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivePlan(
    modifier: Modifier,
    container: AppContainer,
    plan: ReadingPlan,
    state: PlanState,
    books: List<Book>,
    onOpenChapter: (Int, Int) -> Unit,
) {
    val today = (state.today() ?: 1).coerceAtMost(plan.days)
    val listState = rememberLazyListState()
    var confirmStop by rememberSaveable { mutableStateOf(false) }

    LazyColumn(modifier, state = listState) {
        item {
            Card(
                Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(plan.title), style = MaterialTheme.typography.titleLarge)
                    val done = state.done.count { it <= plan.days }
                    LinearProgressIndicator(
                        progress = { done / plan.days.toFloat() },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    )
                    Text(stringResource(R.string.plan_progress, done, plan.days), style = MaterialTheme.typography.bodyMedium)
                    val behind = state.behind(plan)
                    if (done == plan.days) {
                        Text(stringResource(R.string.plan_finished), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleSmall)
                    } else if (behind > 0) {
                        Text(
                            stringResource(R.string.plan_behind, behind),
                            Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    stringResource(R.string.plan_today, today),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                val chapters = plan.schedule[today - 1]
                Text(readingLabel(chapters, books), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleLarge)
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (p in chapters) {
                        AssistChip(onClick = { onOpenChapter(p.book, p.chapter) }, label = { Text(chapterName(p, books)) })
                    }
                }
                val isDone = today in state.done
                FilledTonalButton(onClick = { container.user.setDayDone(today, !isDone) }, Modifier.padding(top = 8.dp)) {
                    Text(stringResource(if (isDone) R.string.plan_mark_unread else R.string.plan_mark_read))
                }
            }
        }
        item { ReminderRow(container, state) }
        item {
            Text(
                stringResource(R.string.plan_all_days),
                Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        items((1..plan.days).toList(), key = { it }) { day ->
            val checked = day in state.done
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        val first = plan.schedule[day - 1].first()
                        onOpenChapter(first.book, first.chapter)
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = checked, onCheckedChange = { container.user.setDayDone(day, it) })
                Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    Text(
                        stringResource(R.string.plan_day, day) + if (day == today) " · " + stringResource(R.string.plan_today_short) else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (day == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(readingLabel(plan.schedule[day - 1], books), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        item {
            HorizontalDivider(Modifier.padding(top = 16.dp))
            TextButton(onClick = { confirmStop = true }, Modifier.padding(16.dp)) { Text(stringResource(R.string.plan_stop)) }
        }
    }

    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text(stringResource(R.string.plan_stop)) },
            text = { Text(stringResource(R.string.plan_stop_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmStop = false
                    container.user.stopPlan()
                }) { Text(stringResource(R.string.plan_stop)) }
            },
            dismissButton = { TextButton(onClick = { confirmStop = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private fun chapterName(p: Position, books: List<Book>) = "${books.getOrNull(p.book - 1)?.name ?: ""} ${p.chapter}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderRow(container: AppContainer, state: PlanState) {
    val context = LocalContext.current
    var pickTime by rememberSaveable { mutableStateOf(false) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) container.user.setReminder(true)
    }
    val time = LocalTime.of(state.reminderAt / 60, state.reminderAt % 60)
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.reminder_daily), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.reminder_at, time),
                    Modifier.clickable(role = Role.Button) { pickTime = true }.padding(vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Switch(
                checked = state.reminder,
                onCheckedChange = { on ->
                    if (on && Build.VERSION.SDK_INT >= 33 && !Reminders.allowed(context)) {
                        askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        container.user.setReminder(on)
                    }
                },
            )
        }
        Text(
            stringResource(R.string.reminder_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (pickTime) {
        val picker = rememberTimePickerState(state.reminderAt / 60, state.reminderAt % 60)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            confirmButton = {
                TextButton(onClick = {
                    pickTime = false
                    container.user.setReminder(state.reminder, picker.hour * 60 + picker.minute)
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text(stringResource(R.string.cancel)) } },
            text = { TimePicker(picker) },
        )
    }
}
