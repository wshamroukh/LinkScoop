package com.linkscoop.android.ui.page.downloadv2

import android.content.Intent
import android.content.res.Configuration
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linkscoop.android.R
import com.linkscoop.android.download.DownloaderV2
import com.linkscoop.android.download.Task
import com.linkscoop.android.download.Task.DownloadState.Canceled
import com.linkscoop.android.download.Task.DownloadState.Completed
import com.linkscoop.android.download.Task.DownloadState.Error
import com.linkscoop.android.download.Task.DownloadState.FetchingInfo
import com.linkscoop.android.download.Task.DownloadState.Idle
import com.linkscoop.android.download.Task.DownloadState.ReadyWithInfo
import com.linkscoop.android.download.Task.DownloadState.Running
import com.linkscoop.android.download.queueDisplayOrder
import com.linkscoop.android.ui.common.HapticFeedback.slightHapticFeedback
import com.linkscoop.android.ui.common.LocalDarkTheme
import com.linkscoop.android.ui.common.LocalFixedColorRoles
import com.linkscoop.android.ui.component.LinkScoopModalBottomSheet
import com.linkscoop.android.ui.component.SelectionGroupDefaults
import com.linkscoop.android.ui.component.SelectionGroupItem
import com.linkscoop.android.ui.component.SelectionGroupRow
import com.linkscoop.android.ui.page.downloadv2.configure.Config
import com.linkscoop.android.ui.page.downloadv2.configure.DownloadDialog
import com.linkscoop.android.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.linkscoop.android.ui.page.downloadv2.configure.DownloadDialogViewModel.Action
import com.linkscoop.android.ui.page.downloadv2.configure.FormatPage
import com.linkscoop.android.ui.page.downloadv2.configure.PlaylistSelectionPage
import com.linkscoop.android.ui.page.downloadv2.configure.PreferencesMock
import com.linkscoop.android.ui.theme.LinkScoopTheme
import com.linkscoop.android.util.DownloadUtil
import com.linkscoop.android.util.FileUtil
import com.linkscoop.android.util.getErrorReport
import com.linkscoop.android.util.makeToast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private const val TAG = "DownloadPageV2"

enum class Filter {
    All,
    Downloading,
    Canceled,
    Finished;

    @Composable
    @ReadOnlyComposable
    fun label(): String =
        when (this) {
            All -> stringResource(R.string.all)
            Downloading -> stringResource(R.string.status_downloading)
            Canceled -> stringResource(R.string.status_canceled)
            Finished -> stringResource(R.string.status_completed)
        }

    fun matches(state: Task.DownloadState): Boolean {
        return when (this) {
            Downloading -> {
                when (state) {
                    is FetchingInfo,
                    Idle,
                    ReadyWithInfo,
                    is Running -> true
                    else -> false
                }
            }
            Canceled -> {
                state is Error || state is Task.DownloadState.Canceled
            }
            Finished -> {
                state is Completed
            }
            All -> true
        }
    }
}

private data class QueueLayout(val tasks: List<Task>, val videoCount: Int, val hasTasks: Boolean)

sealed interface UiAction {
    data class OpenFile(val filePath: String?) : UiAction

    data class ShareFile(val filePath: String?) : UiAction

    data class OpenThumbnailURL(val url: String) : UiAction

    data object CopyVideoURL : UiAction

    data class OpenVideoURL(val url: String) : UiAction

    data object Cancel : UiAction

    data object Delete : UiAction

    data object Resume : UiAction

    data class CopyErrorReport(val throwable: Throwable) : UiAction
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadPageV2(
    modifier: Modifier = Modifier,
    dialogViewModel: DownloadDialogViewModel,
    onOpenCommandTasks: () -> Unit,
    downloader: DownloaderV2 = koinInject(),
) {
    val view = LocalView.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current

    DownloadPageImplV2(
        modifier = modifier,
        taskDownloadStateMap = downloader.getTaskStateMap(),
        onOpenCommandTasks = onOpenCommandTasks,
        downloadCallback = {
            view.slightHapticFeedback()
            dialogViewModel.postAction(Action.ShowSheet())
        },
    ) { task, action ->
        view.slightHapticFeedback()
        when (action) {
            UiAction.Cancel -> downloader.cancel(task)
            UiAction.Delete -> downloader.remove(task)
            UiAction.Resume -> downloader.restart(task)
            is UiAction.CopyErrorReport -> {
                clipboardManager.setText(
                    AnnotatedString(getErrorReport(action.throwable, task.url))
                )
                context.makeToast(R.string.error_copied)
            }
            UiAction.CopyVideoURL -> {
                clipboardManager.setText(AnnotatedString(task.url))
                context.makeToast(R.string.link_copied)
            }
            is UiAction.OpenFile -> {
                action.filePath?.let {
                    FileUtil.openFile(path = it) { context.makeToast(R.string.file_unavailable) }
                }
            }
            is UiAction.OpenThumbnailURL -> {
                uriHandler.openUri(action.url)
            }
            is UiAction.OpenVideoURL -> {
                uriHandler.openUri(action.url)
            }
            is UiAction.ShareFile -> {
                val shareTitle = context.getString(R.string.share)
                FileUtil.createIntentForSharingFile(action.filePath)?.let {
                    context.startActivity(Intent.createChooser(it, shareTitle))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadSheets(dialogViewModel: DownloadDialogViewModel) {
    val sheetValue by dialogViewModel.sheetValueFlow.collectAsStateWithLifecycle()
    val state by dialogViewModel.sheetStateFlow.collectAsStateWithLifecycle()

    val selectionState = dialogViewModel.selectionStateFlow.collectAsStateWithLifecycle().value

    var showDialog by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(sheetValue) {
        if (sheetValue == DownloadDialogViewModel.SheetValue.Expanded) {
            showDialog = true
        } else if (showDialog) {
            sheetState.hide()
            showDialog = false
        }
    }

    if (showDialog) {
        val config = remember { Config() }
        var preferences by remember {
            mutableStateOf(DownloadUtil.DownloadPreferences.createFromPreferences())
        }
        DownloadDialog(
            state = state,
            sheetState = sheetState,
            config = config,
            preferences = preferences,
            onPreferencesUpdate = { preferences = it },
            onActionPost = { dialogViewModel.postAction(it) },
        )
    }
    when (selectionState) {
        is DownloadDialogViewModel.SelectionState.FormatSelection ->
            FormatPage(
                state = selectionState,
                onDismissRequest = { dialogViewModel.postAction(Action.Reset) },
            )

        is DownloadDialogViewModel.SelectionState.PlaylistSelection -> {
            PlaylistSelectionPage(
                state = selectionState,
                onDismissRequest = { dialogViewModel.postAction(Action.Reset) },
            )
        }

        DownloadDialogViewModel.SelectionState.Idle -> {}
    }
}

@Composable
private operator fun PaddingValues.plus(other: PaddingValues): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        top = calculateTopPadding() + other.calculateTopPadding(),
        bottom = calculateBottomPadding() + other.calculateBottomPadding(),
        start =
            calculateStartPadding(layoutDirection) + other.calculateStartPadding(layoutDirection),
        end = calculateEndPadding(layoutDirection) + other.calculateEndPadding(layoutDirection),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadPageImplV2(
    modifier: Modifier = Modifier,
    taskDownloadStateMap: SnapshotStateMap<Task, Task.State>,
    downloadCallback: () -> Unit = {},
    onOpenCommandTasks: (() -> Unit)? = null,
    onActionPost: (Task, UiAction) -> Unit,
) {
    var activeFilter by rememberSaveable { mutableStateOf(Filter.All) }
    val queueLayout by
        remember(activeFilter, taskDownloadStateMap) {
            derivedStateOf(structuralEqualityPolicy()) {
                val visible =
                    taskDownloadStateMap.entries.filter {
                        activeFilter.matches(it.value.downloadState)
                    }
                QueueLayout(
                    tasks =
                        visible
                            .sortedWith { first, second ->
                                queueDisplayOrder.compare(
                                    first.value.downloadState,
                                    second.value.downloadState,
                                )
                            }
                            .map { it.key },
                    videoCount = visible.count { !it.value.viewState.videoFormats.isNullOrEmpty() },
                    hasTasks = taskDownloadStateMap.isNotEmpty(),
                )
            }
        }
    val scope = rememberCoroutineScope()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var selectedTask by remember { mutableStateOf<Task?>(null) }
    val view = LocalView.current

    fun showActionSheet(task: Task) {
        view.slightHapticFeedback()
        scope.launch {
            selectedTask = task
            delay(50)
            sheetState.show()
        }
    }

    LaunchedEffect(selectedTask, taskDownloadStateMap.size) {
        if (!taskDownloadStateMap.contains(selectedTask)) {
            selectedTask = null
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        containerColor = MaterialTheme.colorScheme.surface,
    ) { windowInsetsPadding ->
        val lazyListState = rememberLazyGridState()
        var isGridView by rememberSaveable { mutableStateOf(true) }

        LazyVerticalGrid(
            state = lazyListState,
            columns = GridCells.Adaptive(240.dp),
            contentPadding =
                windowInsetsPadding +
                    PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                DownloadStartCard(
                    onClick = downloadCallback,
                    onOpenCommandTasks = onOpenCommandTasks,
                )
            }
            if (queueLayout.hasTasks) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SelectionGroupRow(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        Filter.entries.forEach { filter ->
                            SelectionGroupItem(
                                colors =
                                    SelectionGroupDefaults.colors(
                                        activeContainerColor =
                                            LocalFixedColorRoles.current.tertiaryFixed,
                                        activeContentColor =
                                            LocalFixedColorRoles.current.onTertiaryFixed,
                                    ),
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                            ) {
                                Text(filter.label())
                            }
                        }
                    }
                }
            }
            if (queueLayout.tasks.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    DownloadQueuePlaceholder(isFiltered = queueLayout.hasTasks)
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SubHeader(
                        videoCount = queueLayout.videoCount,
                        audioCount = queueLayout.tasks.size - queueLayout.videoCount,
                        isGridView = isGridView,
                        onToggleView = { isGridView = !isGridView },
                    )
                }
                items(
                    items = queueLayout.tasks,
                    key = { it.id },
                    span = { GridItemSpan(if (isGridView) 1 else maxLineSpan) },
                ) { task ->
                    val taskState by
                        remember(taskDownloadStateMap, task) {
                            derivedStateOf(structuralEqualityPolicy()) {
                                taskDownloadStateMap[task]
                            }
                        }
                    val state = taskState ?: return@items
                    val running = state.downloadState as? Running
                    if (running != null) {
                        ActiveDownloadCard(
                            task = task,
                            state = state,
                            running = running,
                            onCancel = { onActionPost(task, UiAction.Cancel) },
                            onShowActions = { showActionSheet(task) },
                        )
                    } else if (isGridView) {
                        VideoCardV2(
                            viewState = state.viewState,
                            actionButton = {
                                ActionButton(downloadState = state.downloadState) {
                                    onActionPost(task, it)
                                }
                            },
                            stateIndicator = {
                                CardStateIndicator(downloadState = state.downloadState)
                            },
                            onButtonClick = { showActionSheet(task) },
                        )
                    } else {
                        VideoListItem(
                            viewState = state.viewState,
                            stateIndicator = {
                                ListItemStateText(downloadState = state.downloadState)
                            },
                            onButtonClick = { showActionSheet(task) },
                        )
                    }
                }
            }
        }
    }
    if (selectedTask != null) {
        val task = selectedTask!!
        val (downloadState, _, viewState) = taskDownloadStateMap[task] ?: return
        LinkScoopModalBottomSheet(
            sheetState = sheetState,
            contentPadding = PaddingValues(),
            onDismissRequest = {
                scope.launch { sheetState.hide() }.invokeOnCompletion { selectedTask = null }
            },
        ) {
            SheetContent(
                task = task,
                downloadState = downloadState,
                viewState = viewState,
                onDismissRequest = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion { selectedTask = null }
                },
                onActionPost = onActionPost,
            )
        }
    }
}

@Composable
private fun DownloadStartCard(onClick: () -> Unit, onOpenCommandTasks: (() -> Unit)?) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.download_queue),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                stringResource(R.string.download_start_hint),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onClick, modifier = Modifier.padding(top = 4.dp)) {
                Icon(Icons.Outlined.AddLink, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.new_task))
            }
            if (onOpenCommandTasks != null) {
                TextButton(onClick = onOpenCommandTasks) {
                    Text(stringResource(R.string.command_tasks))
                }
            }
        }
    }
}

@Composable
private fun DownloadQueuePlaceholder(isFiltered: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Inbox, contentDescription = null, modifier = Modifier.size(32.dp))
            Text(
                text =
                    stringResource(
                        if (isFiltered) R.string.no_matching_downloads
                        else R.string.you_ll_find_your_downloads_here
                    ),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SubHeader(
    modifier: Modifier = Modifier,
    containerColor: Color =
        MaterialTheme.colorScheme.run {
            if (LocalDarkTheme.current.isDarkTheme()) surfaceContainer else surfaceContainerLowest
        },
    videoCount: Int = 0,
    audioCount: Int = 0,
    isGridView: Boolean = true,
    onToggleView: () -> Unit,
) {
    val text = buildString {
        if (videoCount > 0) {
            append(pluralStringResource(R.plurals.video_count, videoCount).format(videoCount))
            if (audioCount > 0) {
                append(", ")
            }
        }
        if (audioCount > 0) {
            append(pluralStringResource(R.plurals.audio_count, audioCount).format(audioCount))
        }
    }

    Row(
        modifier = modifier.padding(top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(4.dp))
        }

        Spacer(modifier = Modifier.weight(1f))

        FilledIconButton(
            onClick = onToggleView,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = containerColor),
        ) {
            Icon(
                imageVector =
                    if (isGridView) Icons.AutoMirrored.Outlined.List else Icons.Outlined.GridView,
                contentDescription =
                    stringResource(
                        if (isGridView) R.string.show_list_view else R.string.show_grid_view
                    ),
            )
        }
    }
}

internal class DownloadPageV2Test {
    private val mockDownloader =
        object : DownloaderV2 {
            private val map = mutableStateMapOf<Task, Task.State>()

            init {
                val viewState =
                    Task.ViewState(title = "Sample title", uploader = "dummy video uploader")
                val list =
                    listOf(
                        Task.State(Idle, null, viewState),
                        Task.State(Canceled(Task.RestartableAction.Download), null, viewState),
                        Task.State(Completed(null), null, viewState),
                    )
                map.run {
                    repeat(9) {
                        put(Task(url = "$it", preferences = PreferencesMock), list[it % 3])
                    }
                }
                val scope = CoroutineScope(SupervisorJob())

                scope.launch(Dispatchers.Default) {
                    while (true) {
                        delay(1000)
                        val newEntries =
                            map.toMap().map { (task, state) ->
                                val newDownloadState =
                                    when (state.downloadState) {
                                        is Canceled -> Idle
                                        is Completed -> Idle
                                        is Error -> Idle
                                        is FetchingInfo -> ReadyWithInfo
                                        Idle -> FetchingInfo(Job(), task.id)
                                        ReadyWithInfo -> Running(Job(), task.id)
                                        is Running -> {
                                            val preState: Running = state.downloadState
                                            if (preState.progress >= 1f) Completed(null)
                                            else preState.copy(progress = preState.progress + 0.1f)
                                        }
                                    }
                                task to state.copy(downloadState = newDownloadState)
                            }
                        Snapshot.withMutableSnapshot {
                            newEntries.forEach { (task, state) ->
                                delay(100)
                                map[task] = state
                            }
                        }
                    }
                }
            }

            override fun getTaskStateMap(): SnapshotStateMap<Task, Task.State> {
                return map
            }

            override fun cancel(task: Task): Boolean {
                return false
            }

            override fun restart(task: Task) {}

            override fun enqueue(task: Task) {}

            override fun enqueue(task: Task, state: Task.State) {}

            override fun remove(task: Task): Boolean {
                return true
            }
        }

    @Composable
    @Preview(name = "Light", uiMode = Configuration.UI_MODE_NIGHT_NO)
    @Preview(name = "Tablet", device = "spec:width=600dp,height=800dp,dpi=240")
    private fun Preview() {

        val downloader: DownloaderV2 = mockDownloader
        LinkScoopTheme {
            Column() {
                DownloadPageImplV2(
                    taskDownloadStateMap = downloader.getTaskStateMap(),
                    onActionPost = { task, state -> },
                )
            }
        }
    }
}
