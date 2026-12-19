package com.linkscoop.android.download

import androidx.annotation.StringRes
import com.linkscoop.android.R
import com.linkscoop.android.database.objects.CommandTemplate
import com.linkscoop.android.download.Task.TypeInfo
import com.linkscoop.android.download.Task.ViewState
import com.linkscoop.android.util.DownloadUtil
import com.linkscoop.android.util.Format
import com.linkscoop.android.util.VideoInfo
import com.linkscoop.android.util.toHttpsUrl
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

private val TypeInfo.id: String
    get() =
        when (this) {
            is TypeInfo.CustomCommand -> "${template.id}_${template.name}"
            is TypeInfo.Playlist -> "$index"
            TypeInfo.URL -> ""
        }

private fun makeId(
    url: String,
    type: TypeInfo,
    preferences: DownloadUtil.DownloadPreferences,
): String = "${url}_${type.id}_${preferences.hashCode()}"

internal val queueDisplayOrder: Comparator<Task.DownloadState> =
    compareByDescending<Task.DownloadState> { it is Task.DownloadState.Completed }
        .thenByDescending { (it as? Task.DownloadState.Completed)?.completedAt }
        .thenBy { it }

@Serializable
data class Task(
    val url: String,
    val type: TypeInfo = TypeInfo.URL,
    val preferences: DownloadUtil.DownloadPreferences,
    val id: String = makeId(url, type, preferences),
) : Comparable<Task> {

    val timeCreated: Long = System.currentTimeMillis()

    override fun compareTo(other: Task): Int {
        return timeCreated.compareTo(other.timeCreated)
    }

    @Serializable
    sealed interface TypeInfo {

        @Serializable data class Playlist(val index: Int = 0) : TypeInfo

        @Serializable data class CustomCommand(val template: CommandTemplate) : TypeInfo

        @Serializable data object URL : TypeInfo
    }

    @Serializable
    data class State(
        val downloadState: DownloadState,
        val videoInfo: VideoInfo?,
        val viewState: ViewState,
    )

    @Serializable
    sealed interface DownloadState : Comparable<DownloadState> {

        interface Cancelable {
            val job: Job
            val taskId: String
            val action: RestartableAction
        }

        interface Restartable {
            val action: RestartableAction
        }

        @Serializable data object Idle : DownloadState

        @Serializable
        data class FetchingInfo(
            @Transient override val job: Job = Job(),
            override val taskId: String,
        ) : DownloadState, Cancelable {
            override val action: RestartableAction = RestartableAction.FetchInfo
        }

        @Serializable data object ReadyWithInfo : DownloadState

        @Serializable
        data class Running(
            @Transient override val job: Job = Job(),
            override val taskId: String,
            val progress: Float = PROGRESS_INDETERMINATE,
            val progressText: String = "",
            @Transient val transfer: TransferProgress = TransferProgress(),
        ) : DownloadState, Cancelable {
            override val action: RestartableAction = RestartableAction.Download

            @get:StringRes
            internal val statusLabel: Int
                get() =
                    transfer.stage?.label
                        ?: if (transfer.fileName != null || progress >= 0f) {
                            R.string.status_downloading
                        } else {
                            R.string.status_preparing_download
                        }

            internal fun withProgress(percentage: Float, output: String): Running {
                val updatedTransfer = transfer.withOutput(output)
                val progress =
                    when {
                        updatedTransfer.stage != null -> PROGRESS_INDETERMINATE
                        updatedTransfer.fraction != null -> updatedTransfer.fraction
                        updatedTransfer.fileName != null || percentage < 0f ->
                            PROGRESS_INDETERMINATE
                        else -> (percentage / 100f).coerceIn(0f, 1f)
                    }
                return copy(progress = progress, progressText = output, transfer = updatedTransfer)
            }
        }

        @Serializable
        data class Canceled(override val action: RestartableAction, val progress: Float? = null) :
            DownloadState, Restartable

        @Serializable
        data class Error(
            @Transient val throwable: Throwable = Throwable(),
            override val action: RestartableAction,
        ) : DownloadState, Restartable

        @Serializable
        data class Completed(val filePath: String?, val completedAt: Long = 0L) : DownloadState

        override fun compareTo(other: DownloadState): Int {
            return ordinal - other.ordinal
        }

        private val ordinal: Int
            get() =
                when (this) {
                    is Canceled -> 4
                    is Error -> 5
                    is Completed -> 6
                    Idle -> 3
                    is FetchingInfo -> 2
                    ReadyWithInfo -> 1
                    is Running -> 0
                }
    }

    @Serializable
    sealed interface RestartableAction {
        @Serializable data object FetchInfo : RestartableAction

        @Serializable data object Download : RestartableAction
    }

    @Serializable
    data class ViewState(
        val url: String = "https://www.example.com",
        val title: String = "",
        val uploader: String = "",
        val extractorKey: String = "",
        val duration: Int = 0,
        val fileSizeApprox: Double = .0,
        val thumbnailUrl: String? = null,
        val videoFormats: List<Format>? = null,
        val audioOnlyFormats: List<Format>? = null,
    ) {
        companion object {
            fun fromVideoInfo(info: VideoInfo): ViewState {
                val formats =
                    info.requestedFormats
                        ?: info.requestedDownloads?.map { it.toFormat() }
                        ?: emptyList()

                val videoFormats = formats.filter { it.containsVideo() }
                val audioOnlyFormats = formats.filter { it.isAudioOnly() }

                return ViewState(
                    url = info.originalUrl.toString(),
                    title = info.title,
                    uploader = info.uploader ?: info.channel ?: info.uploaderId.toString(),
                    extractorKey = info.extractorKey,
                    duration = info.duration?.roundToInt() ?: 0,
                    thumbnailUrl = info.thumbnail.toHttpsUrl(),
                    fileSizeApprox = info.fileSize ?: info.fileSizeApprox ?: .0,
                    videoFormats = videoFormats,
                    audioOnlyFormats = audioOnlyFormats,
                )
            }
        }
    }

    companion object {
        private const val PROGRESS_INDETERMINATE = -1f
    }
}
