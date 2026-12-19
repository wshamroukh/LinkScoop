package com.linkscoop.android.ui.page.settings.format

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArtTrack
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.SpatialAudioOff
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.linkscoop.android.R
import com.linkscoop.android.ui.common.booleanState
import com.linkscoop.android.ui.common.intState
import com.linkscoop.android.ui.component.BackButton
import com.linkscoop.android.ui.component.ConfirmButton
import com.linkscoop.android.ui.component.DismissButton
import com.linkscoop.android.ui.component.PreferenceInfo
import com.linkscoop.android.ui.component.PreferenceItem
import com.linkscoop.android.ui.component.PreferenceSubtitle
import com.linkscoop.android.ui.component.PreferenceSwitch
import com.linkscoop.android.ui.component.PreferenceSwitchWithDivider
import com.linkscoop.android.ui.page.downloadv2.configure.DownloadPresetEditor
import com.linkscoop.android.util.AUDIO_CONVERSION_FORMAT
import com.linkscoop.android.util.AUDIO_CONVERT
import com.linkscoop.android.util.CROP_ARTWORK
import com.linkscoop.android.util.CUSTOM_COMMAND
import com.linkscoop.android.util.DownloadType
import com.linkscoop.android.util.DownloadUtil
import com.linkscoop.android.util.DownloadUtil.toFormatSorter
import com.linkscoop.android.util.EMBED_AUDIO_ARTWORK
import com.linkscoop.android.util.EMBED_METADATA
import com.linkscoop.android.util.EMBED_SUBTITLE
import com.linkscoop.android.util.FORMAT_SORTING
import com.linkscoop.android.util.MERGE_MULTI_AUDIO_STREAM
import com.linkscoop.android.util.MERGE_OUTPUT_MKV
import com.linkscoop.android.util.PreferenceStrings
import com.linkscoop.android.util.PreferenceUtil
import com.linkscoop.android.util.PreferenceUtil.getBoolean
import com.linkscoop.android.util.PreferenceUtil.getString
import com.linkscoop.android.util.PreferenceUtil.updateBoolean
import com.linkscoop.android.util.PreferenceUtil.updateInt
import com.linkscoop.android.util.PreferenceUtil.updateString
import com.linkscoop.android.util.SORTING_FIELDS
import com.linkscoop.android.util.SUBTITLE
import com.linkscoop.android.util.VIDEO_CLIP
import com.linkscoop.android.util.VIDEO_FORMAT
import com.linkscoop.android.util.VIDEO_QUALITY

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadFormatPreferences(onNavigateBack: () -> Unit, navigateToSubtitlePage: () -> Unit) {
    val scrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
            rememberTopAppBarState(),
            canScroll = { true },
        )

    var isArtworkCroppingEnabled by remember { mutableStateOf(CROP_ARTWORK.getBoolean()) }
    val downloadSubtitle by SUBTITLE.booleanState
    val embedSubtitle by EMBED_SUBTITLE.booleanState
    var remuxToMkv by MERGE_OUTPUT_MKV.booleanState
    var embedMetadata by EMBED_METADATA.booleanState
    var embedAudioArtwork by EMBED_AUDIO_ARTWORK.booleanState

    var showAudioPresetDialog by remember { mutableStateOf(false) }
    var presets by remember {
        mutableStateOf(DownloadUtil.DownloadPreferences.createFromPreferences())
    }
    var showAudioConvertDialog by remember { mutableStateOf(false) }
    var showVideoQualityDialog by remember { mutableStateOf(false) }
    var showVideoFormatDialog by remember { mutableStateOf(false) }
    var showFormatSorterDialog by remember { mutableStateOf(false) }
    var showVideoClipDialog by remember { mutableStateOf(false) }

    var videoFormat by VIDEO_FORMAT.intState
    var videoQuality by VIDEO_QUALITY.intState
    var convertFormat by AUDIO_CONVERSION_FORMAT.intState
    var sortingFields by
        remember(showFormatSorterDialog) { mutableStateOf(SORTING_FIELDS.getString()) }
    var convertAudio by AUDIO_CONVERT.booleanState
    var isFormatSortingEnabled by FORMAT_SORTING.booleanState
    var isVideoClipEnabled by VIDEO_CLIP.booleanState
    var mergeAudioStream by MERGE_MULTI_AUDIO_STREAM.booleanState
    var showMergeAudioDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(modifier = Modifier, text = stringResource(id = R.string.format)) },
                navigationIcon = { BackButton { onNavigateBack() } },
                scrollBehavior = scrollBehavior,
            )
        },
        content = {
            val isCustomCommandEnabled by remember { mutableStateOf(CUSTOM_COMMAND.getBoolean()) }
            LazyColumn(contentPadding = it) {
                if (isCustomCommandEnabled)
                    item {
                        PreferenceInfo(
                            text = stringResource(id = R.string.custom_command_enabled_hint)
                        )
                    }
                item { PreferenceSubtitle(text = stringResource(id = R.string.audio)) }
                item {
                    PreferenceItem(
                        title = stringResource(R.string.audio_download_preset),
                        description = PreferenceStrings.getAudioPresetText(presets),
                        icon = Icons.Outlined.AudioFile,
                    ) {
                        showAudioPresetDialog = true
                    }
                }
                item {
                    PreferenceSwitchWithDivider(
                        title = stringResource(R.string.convert_audio_format),
                        description = PreferenceStrings.getAudioConvertDesc(convertFormat),
                        icon = Icons.Outlined.Sync,
                        enabled = !isCustomCommandEnabled,
                        onClick = { showAudioConvertDialog = true },
                        isChecked = convertAudio,
                        onChecked = {
                            convertAudio = !convertAudio
                            AUDIO_CONVERT.updateBoolean(convertAudio)
                            presets = DownloadUtil.DownloadPreferences.createFromPreferences()
                        },
                    )
                }
                item {
                    PreferenceSwitch(
                        title = stringResource(id = R.string.embed_metadata),
                        description = stringResource(R.string.embed_audio_tags_desc),
                        enabled = !isCustomCommandEnabled,
                        isChecked = embedMetadata,
                        icon = Icons.Outlined.ArtTrack,
                        onClick = {
                            embedMetadata = !embedMetadata
                            EMBED_METADATA.updateBoolean(embedMetadata)
                        },
                    )
                }
                item {
                    PreferenceSwitch(
                        title = stringResource(R.string.embed_audio_artwork),
                        description = stringResource(R.string.embed_audio_artwork_desc),
                        enabled = !isCustomCommandEnabled,
                        isChecked = embedAudioArtwork,
                        icon = Icons.Outlined.ArtTrack,
                        onClick = {
                            embedAudioArtwork = !embedAudioArtwork
                            EMBED_AUDIO_ARTWORK.updateBoolean(embedAudioArtwork)
                        },
                    )
                }
                item {
                    PreferenceSwitch(
                        title = stringResource(R.string.crop_artwork),
                        description = stringResource(R.string.crop_artwork_desc),
                        icon = Icons.Outlined.Crop,
                        enabled = embedAudioArtwork && !isCustomCommandEnabled,
                        isChecked = isArtworkCroppingEnabled,
                    ) {
                        isArtworkCroppingEnabled = !isArtworkCroppingEnabled
                        PreferenceUtil.updateValue(CROP_ARTWORK, isArtworkCroppingEnabled)
                    }
                }
                item { PreferenceSubtitle(text = stringResource(id = R.string.video)) }
                item {
                    PreferenceItem(
                        title = stringResource(R.string.video_format_preference),
                        description = PreferenceStrings.getVideoFormatLabel(videoFormat),
                        icon = Icons.Outlined.VideoFile,
                        enabled = !isCustomCommandEnabled && !isFormatSortingEnabled,
                    ) {
                        showVideoFormatDialog = true
                    }
                }
                item {
                    PreferenceItem(
                        title = stringResource(id = R.string.video_quality),
                        description = PreferenceStrings.getVideoResolutionDesc(videoQuality),
                        icon = Icons.Outlined.HighQuality,
                        enabled = !isCustomCommandEnabled && !isFormatSortingEnabled,
                    ) {
                        showVideoQualityDialog = true
                    }
                } /*                item {
                      var embedThumbnail by EMBED_THUMBNAIL.booleanState

                      PreferenceSwitch(
                          title = stringResource(id = R.string.embed_thumbnail),
                          description = stringResource(id = R.string.embed_thumbnail_desc),
                          icon = Icons.Outlined.Photo,
                          isChecked = embedThumbnail,
                          enabled = !isCustomCommandEnabled
                      ) {
                          embedThumbnail = !embedThumbnail
                          EMBED_THUMBNAIL.updateBoolean(embedThumbnail)
                      }
                  }*/

                item {
                    PreferenceSwitch(
                        title = stringResource(id = R.string.remux_container_mkv),
                        description = stringResource(id = R.string.remux_container_mkv_desc),
                        isChecked = (downloadSubtitle && embedSubtitle) || remuxToMkv,
                        icon = Icons.Outlined.Movie,
                        enabled = !(downloadSubtitle && embedSubtitle) && !isCustomCommandEnabled,
                        onClick = {
                            remuxToMkv = !remuxToMkv
                            MERGE_OUTPUT_MKV.updateBoolean(remuxToMkv)
                        },
                    )
                }
                if (downloadSubtitle && embedSubtitle) {
                    item {
                        PreferenceInfo(text = stringResource(id = R.string.embed_subtitles_mkv_msg))
                    }
                }

                item { PreferenceSubtitle(text = stringResource(id = R.string.advanced_settings)) }
                item {
                    PreferenceItem(
                        title = stringResource(id = R.string.subtitle),
                        icon = Icons.Outlined.Subtitles,
                        enabled = !isCustomCommandEnabled,
                        description = stringResource(id = R.string.subtitle_desc),
                    ) {
                        navigateToSubtitlePage()
                    }
                }
                item {
                    PreferenceSwitchWithDivider(
                        title = stringResource(id = R.string.format_sorting),
                        icon = Icons.Outlined.Sort,
                        description = stringResource(id = R.string.format_sorting_desc),
                        enabled = !isCustomCommandEnabled,
                        isChecked = isFormatSortingEnabled,
                        onChecked = {
                            isFormatSortingEnabled = !isFormatSortingEnabled
                            FORMAT_SORTING.updateBoolean(isFormatSortingEnabled)
                        },
                        onClick = { showFormatSorterDialog = true },
                    )
                }
                item {
                    PreferenceSwitch(
                        title = stringResource(id = R.string.clip_video),
                        description = stringResource(id = R.string.clip_video_desc),
                        icon = Icons.Outlined.ContentCut,
                        isChecked = isVideoClipEnabled,
                        enabled = !isCustomCommandEnabled,
                    ) {
                        if (!isVideoClipEnabled) showVideoClipDialog = true
                        else {
                            isVideoClipEnabled = false
                            VIDEO_CLIP.updateBoolean(false)
                        }
                    }
                }
                item {
                    PreferenceSwitch(
                        title = stringResource(id = R.string.merge_audiostream),
                        description = stringResource(id = R.string.merge_audiostream_desc),
                        isChecked = mergeAudioStream,
                        icon = Icons.Outlined.SpatialAudioOff,
                        onClick = {
                            if (mergeAudioStream) {
                                mergeAudioStream = false
                                MERGE_MULTI_AUDIO_STREAM.updateBoolean(false)
                            } else {
                                showMergeAudioDialog = true
                            }
                        },
                        enabled = !isCustomCommandEnabled,
                    )
                }
            }
        },
    )
    if (showAudioPresetDialog) {
        DownloadPresetEditor(
            type = DownloadType.Audio,
            preferences = presets,
            onDismissRequest = { showAudioPresetDialog = false },
            onPreferencesUpdate = {
                presets = it
                convertFormat = it.audioConvertFormat
                convertAudio = it.convertAudio
            },
        )
    }
    if (showAudioConvertDialog) {
        AudioConversionDialog(
            onDismissRequest = { showAudioConvertDialog = false },
            audioFormat = convertFormat,
            onConfirm = {
                convertFormat = it
                AUDIO_CONVERSION_FORMAT.updateInt(it)
                presets = DownloadUtil.DownloadPreferences.createFromPreferences()
            },
        )
    }
    if (showVideoQualityDialog) {
        VideoQualityDialog(
            videoQuality = videoQuality,
            onDismissRequest = { showVideoQualityDialog = false },
        ) {
            videoQuality = it
            VIDEO_QUALITY.updateInt(it)
        }
    }
    if (showVideoFormatDialog) {
        VideoFormatDialog(
            videoFormatPreference = videoFormat,
            onDismissRequest = { showVideoFormatDialog = false },
        ) {
            PreferenceUtil.encodeInt(VIDEO_FORMAT, it)
            videoFormat = it
        }
    }
    if (showFormatSorterDialog) {
        FormatSortingDialog(
            fields = sortingFields,
            onImport = {
                sortingFields =
                    DownloadUtil.DownloadPreferences.createFromPreferences().toFormatSorter()
            },
            onDismissRequest = { showFormatSorterDialog = false },
            showSwitch = false,
            onConfirm = {
                sortingFields = it
                SORTING_FIELDS.updateString(sortingFields)
            },
        )
    }
    if (showVideoClipDialog) {
        AlertDialog(
            onDismissRequest = { showVideoClipDialog = false },
            icon = { Icon(Icons.Outlined.ContentCut, null) },
            confirmButton = {
                ConfirmButton {
                    isVideoClipEnabled = true
                    VIDEO_CLIP.updateBoolean(true)
                    showVideoClipDialog = false
                }
            },
            dismissButton = { DismissButton { showVideoClipDialog = false } },
            text = { Text(stringResource(id = R.string.clip_video_dialog_msg)) },
            title = {
                Text(
                    stringResource(id = R.string.enable_experimental_feature),
                    textAlign = TextAlign.Center,
                )
            },
        )
    }
    if (showMergeAudioDialog) {
        AlertDialog(
            onDismissRequest = { showMergeAudioDialog = false },
            icon = { Icon(Icons.Outlined.SpatialAudioOff, null) },
            confirmButton = {
                ConfirmButton {
                    mergeAudioStream = true
                    MERGE_MULTI_AUDIO_STREAM.updateBoolean(true)
                    showMergeAudioDialog = false
                }
            },
            dismissButton = { DismissButton { showMergeAudioDialog = false } },
            text = { Text(stringResource(id = R.string.merge_audiostream_desc)) },
            title = {
                Text(
                    stringResource(id = R.string.enable_experimental_feature),
                    textAlign = TextAlign.Center,
                )
            },
        )
    }
}
