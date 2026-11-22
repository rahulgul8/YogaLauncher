package `in`.tuwi.yogaphone.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import `in`.tuwi.yogaphone.data.AppModel
import `in`.tuwi.yogaphone.logic.SearchableApp
import `in`.tuwi.yogaphone.logic.rankAppSearch
import `in`.tuwi.yogaphone.ui.theme.YogaIcons
import `in`.tuwi.yogaphone.ui.theme.YogaTextButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Position of the full-screen app drawer. [progress] is 1 when closed (off the bottom of the screen)
 * and 0 when open. Dragging writes it directly, so the drawer stays under the finger; releasing
 * settles it with a critically damped spring that carries the finger's velocity.
 */
@Stable
class DrawerController internal constructor(private val scope: CoroutineScope) {
    var progress by mutableFloatStateOf(1f)
        private set
    /** True once an open animation has finished. */
    var settledOpen by mutableStateOf(false)
        private set
    /** Goes up each time the drawer starts settling open, so the search field takes focus and the keyboard rises with it. */
    var keyboardRequests by mutableIntStateOf(0)
        private set
    internal var heightPx = 1f
    private var job: Job? = null

    val isClosed: Boolean get() = progress >= 1f

    fun dragBy(deltaPx: Float) {
        job?.cancel()
        settledOpen = false
        progress = (progress + deltaPx / heightPx).coerceIn(0f, 1f)
    }

    fun release(velocityPxPerSecond: Float) {
        val fractionPerSecond = velocityPxPerSecond / heightPx
        val open = when {
            fractionPerSecond < -0.6f -> true
            fractionPerSecond > 0.6f -> false
            else -> progress < 0.55f
        }
        settle(if (open) 0f else 1f, fractionPerSecond)
    }

    fun open() = settle(0f, 0f)
    fun close() = settle(1f, 0f)
    fun snapClosed() { job?.cancel(); settledOpen = false; progress = 1f }

    private fun settle(target: Float, velocity: Float) {
        job?.cancel()
        if (target != 0f) settledOpen = false else keyboardRequests++
        job = scope.launch {
            animate(progress, target, velocity, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)) { value, _ ->
                progress = value
            }
            settledOpen = target == 0f
        }
    }
}

@Composable
fun rememberDrawerController(): DrawerController {
    val scope = rememberCoroutineScope()
    return remember { DrawerController(scope) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerLayer(
    controller: DrawerController,
    apps: List<AppModel>,
    recentSearches: List<String>,
    fontSize: Int,
    onAppClick: (AppModel, String) -> Unit,
    onAppLongClick: (AppModel) -> Unit,
    /** Called once the drawer is fully closed, so the caller can reset any pick/replace mode. */
    onClosed: () -> Unit,
    /** Shown instead of "Search apps" while choosing an app for some purpose. */
    pickingTitle: String? = null,
    autoOpenSingleMatch: Boolean = true,
    showIcons: Boolean = true,
    /** When present, the drawer stays open and marks apps selected by the caller. */
    isSelected: ((AppModel) -> Boolean)? = null,
    isPaused: (AppModel) -> Boolean = { false },
    /** Section title for each app when the drawer is grouped by category; null keeps one alphabetical list. */
    groupOf: ((AppModel) -> String)? = null,
    /** Apps the active profile tucks away; reachable with "All apps". */
    otherApps: List<AppModel> = emptyList(),
    /** Work-profile apps: a "Work" section at the end, and in search. Never offered while picking. */
    workApps: List<AppModel> = emptyList(),
    modifier: Modifier = Modifier,
) {
    var showPaused by remember { mutableStateOf(false) }
    var showOthers by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var previousQuery by remember { mutableStateOf("") }
    val autoOpenedQueries = remember { mutableSetOf<String>() }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val work = if (pickingTitle == null) workApps else emptyList()
    val searchable = (if (query.isNotBlank() || showOthers) apps + otherApps else apps) + (if (query.isNotBlank()) work else emptyList())
    val matches = remember(searchable, query) {
        rankAppSearch(searchable.map { SearchableApp(it.displayLabel, it) }, query)
    }
    val closed by remember { derivedStateOf { controller.isClosed } }

    LaunchedEffect(controller.keyboardRequests) {
        if (controller.keyboardRequests > 0) { runCatching { focusRequester.requestFocus() }; keyboard?.show() }
    }
    LaunchedEffect(query, matches.size, pickingTitle, autoOpenSingleMatch) {
        val previous = previousQuery
        previousQuery = query
        if (shouldAutoOpen(previous, query, matches.size, pickingTitle != null, autoOpenSingleMatch)) {
            delay(300)
            if (autoOpenedQueries.add(query)) {
                keyboard?.hide()
                matches.singleOrNull()?.let { onAppClick(it, query) }
            }
        }
    }
    LaunchedEffect(closed) {
        if (closed) {
            keyboard?.hide(); focusManager.clearFocus(force = true)
            query = ""; previousQuery = ""; autoOpenedQueries.clear(); showOthers = false; showPaused = false
            listState.scrollToItem(0)
            onClosed()
        }
    }
    BackHandler(enabled = !closed) { controller.close() }

    // Pull down past the top of the list to close; pushing back up re-opens before the list scrolls.
    val connection = remember(controller) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && controller.progress > 0f) {
                    controller.dragBy(available.y); return Offset(0f, available.y)
                }
                return Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    keyboard?.hide(); controller.dragBy(available.y); return Offset(0f, available.y)
                }
                return Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (controller.progress > 0f) { controller.release(available.y); return available }
                return Velocity.Zero
            }
        }
    }
    val headerDrag = rememberDraggableState { delta -> if (delta > 0f || controller.progress > 0f) controller.dragBy(delta) }

    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged { controller.heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .graphicsLayer {
                translationY = controller.progress * size.height
                alpha = if (controller.progress >= 1f) 0f else 1f
            }
            .background(MaterialTheme.colorScheme.background)
            .nestedScroll(connection),
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Column(
                Modifier.fillMaxWidth()
                    .draggable(headerDrag, Orientation.Vertical, onDragStopped = { controller.release(it) })
                    .padding(start = 28.dp, end = 16.dp, top = 12.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 18.dp).size(width = 36.dp, height = 4.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant, CircleShape))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(YogaIcons.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Box(Modifier.weight(1f)) {
                        val textStyle = MaterialTheme.typography.titleLarge.copy(
                            color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Normal)
                        if (query.isEmpty()) Text(pickingTitle ?: "Search apps", style = textStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = textStyle,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { matches.firstOrNull()?.let { onAppClick(it, query) } }),
                            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                        )
                    }
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                        Icon(YogaIcons.Close, contentDescription = "Clear search", tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp))
                    } else if (isSelected == null) Spacer(Modifier.size(48.dp))
                    if (isSelected != null) YogaTextButton("Done", controller::close)
                }
                HorizontalDivider(Modifier.padding(top = 10.dp, end = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                if (query.isBlank() && recentSearches.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        recentSearches.forEach { term ->
                            Surface(
                                onClick = { query = term },
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Text(term, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                            }
                        }
                    }
                }
            }
            // Built here, from one snapshot. The LazyColumn content can be re-run by a forced measure (scrollToItem
            // on close) before recomposition, and reading `query` inside it then mixed the new query with the old
            // matches: a work app from the search landed in the list and in the Work section, with the same key.
            val rows = drawerRows(
                query = query,
                matches = matches,
                picking = pickingTitle != null,
                isPaused = isPaused,
                groupOf = groupOf,
                work = work,
                otherCount = otherApps.size,
                showOthers = showOthers,
                showPaused = showPaused,
            )
            val rowQuery = query
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            ) {
                items(rows, key = DrawerRow::key) { row ->
                    when (row) {
                        is DrawerRow.Section -> SectionLabel(row.title)
                        is DrawerRow.App -> when (row.kind) {
                            DrawerRow.Kind.MAIN -> DrawerAppRow(
                                app = row.app,
                                fontSize = fontSize,
                                showIcons = showIcons,
                                highlighted = rowQuery.isNotBlank() && matches.firstOrNull() == row.app,
                                deemphasized = isPaused(row.app) || row.app.workPaused,
                                selected = isSelected?.invoke(row.app) == true,
                                onClick = { onAppClick(row.app, rowQuery) },
                                // Home, hide and category actions are per package, so they would change the personal app.
                                onLongClick = { if (pickingTitle == null && !row.app.isWork) onAppLongClick(row.app) },
                            )
                            DrawerRow.Kind.WORK -> DrawerAppRow(app = row.app, fontSize = fontSize, showIcons = showIcons,
                                highlighted = false, deemphasized = row.app.workPaused,
                                onClick = { onAppClick(row.app, rowQuery) }, onLongClick = {})
                            DrawerRow.Kind.PAUSED -> DrawerAppRow(app = row.app, fontSize = fontSize, showIcons = showIcons,
                                highlighted = false, deemphasized = true, selected = isSelected?.invoke(row.app) == true,
                                onClick = { onAppClick(row.app, rowQuery) }, onLongClick = { onAppLongClick(row.app) })
                        }
                        is DrawerRow.AllApps -> QuietAction("All apps · ${row.count} more") { showOthers = true }
                        is DrawerRow.PausedHeader -> QuietAction(
                            (if (row.open) "Hide" else "Show") + " ${row.count} paused during focus") { showPaused = !showPaused }
                        is DrawerRow.Empty -> Text(
                            "No app called “${row.query}”",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 32.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        title.uppercase(Locale.getDefault()),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 22.dp, bottom = 6.dp),
    )
}

@Composable
private fun QuietAction(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(start = 0.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(
    app: AppModel,
    fontSize: Int,
    showIcons: Boolean,
    highlighted: Boolean,
    deemphasized: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .background(if (highlighted) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                MaterialTheme.shapes.small)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (showIcons) {
            AppGlyph(app, Modifier.size(24.dp).alpha(if (deemphasized) 0.4f else 1f))
            Spacer(Modifier.width(16.dp))
        }
        Text(
            app.displayLabel,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal, letterSpacing = (-0.01).em),
            fontSize = (fontSize - 2).coerceAtLeast(16).sp,
            color = if (deemphasized) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (app.isWork) Text("Work", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (app.workPaused) 0.5f else 1f),
            modifier = Modifier.padding(start = 8.dp, end = if (selected || highlighted) 8.dp else 0.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .padding(horizontal = 8.dp, vertical = 2.dp))
        if (selected) Icon(YogaIcons.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp))
        else if (highlighted) Text("Go", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}

/** Work apps share package and activity names with personal ones, so their list keys need the profile. */
/**
 * Unique per row. The profile is part of it: the same app can sit in several profiles (work, a cloned "dual app",
 * Private Space), and a repeated key crashes the list when it is measured (Play vitals, version 8, Android 16).
 */
internal fun drawerKey(app: AppModel): String =
    (if (app.isWork) "work:" else "") + "${app.user.hashCode()}:${app.appPackage}:${app.activityClassName}"

/** One row of the drawer list. Keys are unique across the whole list, which LazyColumn requires. */
internal sealed class DrawerRow(val key: String) {
    enum class Kind { MAIN, WORK, PAUSED }
    class Section(val title: String, key: String = "section:$title") : DrawerRow(key)
    class App(val app: AppModel, val kind: Kind) : DrawerRow(drawerKey(app))
    class AllApps(val count: Int) : DrawerRow("all-apps")
    class PausedHeader(val count: Int, val open: Boolean) : DrawerRow("paused-header")
    class Empty(val query: String) : DrawerRow("empty")
}

/**
 * The drawer's rows, in order. An app shows at most once: the first place it lands wins (its category, then Work,
 * then paused). While focus is on, paused apps sit in a collapsed section unless the user searches for them.
 */
internal fun drawerRows(
    query: String,
    matches: List<AppModel>,
    picking: Boolean,
    isPaused: (AppModel) -> Boolean,
    groupOf: ((AppModel) -> String)?,
    work: List<AppModel>,
    otherCount: Int,
    showOthers: Boolean,
    showPaused: Boolean,
): List<DrawerRow> {
    val rows = mutableListOf<DrawerRow>()
    val seen = HashSet<String>()
    fun add(row: DrawerRow) { if (seen.add(row.key)) rows += row }
    fun addApps(apps: List<AppModel>, kind: DrawerRow.Kind) = apps.forEach { add(DrawerRow.App(it, kind)) }

    val grouped = query.isBlank() && !picking
    val visible = if (grouped) matches.filterNot(isPaused) else matches
    val paused = if (grouped) matches.filter(isPaused) else emptyList()
    val sections = if (grouped && groupOf != null) visible.groupBy(groupOf).toSortedMap().toList() else listOf("" to visible)
    sections.forEach { (title, apps) ->
        if (title.isNotEmpty()) add(DrawerRow.Section(title))
        addApps(apps, DrawerRow.Kind.MAIN)
    }
    if (query.isBlank() && work.isNotEmpty()) {
        val workRows = work.filter { drawerKey(it) !in seen }
        if (workRows.isNotEmpty()) {
            // Its own key: a category called "Work" would otherwise share it.
            add(DrawerRow.Section(if (work.all { it.workPaused }) "Work · paused" else "Work", key = "work-section"))
            addApps(workRows, DrawerRow.Kind.WORK)
        }
    }
    if (query.isBlank() && otherCount > 0 && !showOthers) add(DrawerRow.AllApps(otherCount))
    if (paused.isNotEmpty()) {
        add(DrawerRow.PausedHeader(paused.size, showPaused))
        if (showPaused) addApps(paused, DrawerRow.Kind.PAUSED)
    }
    if (matches.isEmpty()) add(DrawerRow.Empty(query))
    return rows
}

internal fun shouldAutoOpen(
    previousQuery: String,
    query: String,
    matchCount: Int,
    picking: Boolean,
    enabled: Boolean,
): Boolean = enabled && !picking && query.isNotBlank() && query.length > previousQuery.length && matchCount == 1

