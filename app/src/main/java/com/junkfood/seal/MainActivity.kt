package com.junkfood.seal

import android.content.ClipDescription
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import com.junkfood.seal.App.Companion.context
import com.junkfood.seal.ui.common.LocalDarkTheme
import com.junkfood.seal.ui.common.SettingsProvider
import com.junkfood.seal.ui.page.AppEntry
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.junkfood.seal.ui.theme.SealTheme
import com.junkfood.seal.util.CLIPBOARD_DOWNLOAD_PROMPT
import com.junkfood.seal.util.PreferenceUtil
import com.junkfood.seal.util.PreferenceUtil.getBoolean
import com.junkfood.seal.util.matchUrlFromSharedText
import com.junkfood.seal.util.setLanguage
import kotlinx.coroutines.runBlocking
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.compose.KoinContext

class MainActivity : AppCompatActivity() {
    private val dialogViewModel: DownloadDialogViewModel by viewModel()
    private var clipboardCheckPending = false

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT < 33) {
            runBlocking { setLanguage(PreferenceUtil.getLocaleFromPreference()) }
        }
        enableEdgeToEdge()

        context = this.baseContext
        if (savedInstanceState == null) {
            openSharedLink(intent)
        }
        setContent {
            KoinContext {
                val windowSizeClass = calculateWindowSizeClass(this)
                SettingsProvider(windowWidthSizeClass = windowSizeClass.widthSizeClass) {
                    SealTheme(
                        darkTheme = LocalDarkTheme.current.isDarkTheme(),
                        isHighContrastModeEnabled = LocalDarkTheme.current.isHighContrastModeEnabled,
                    ) {
                        AppEntry(dialogViewModel = dialogViewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openSharedLink(intent)
    }

    override fun onResume() {
        super.onResume()
        clipboardCheckPending = dialogViewModel.canOfferClipboardDownload
        checkClipboardWhenFocused()
    }

    override fun onPause() {
        clipboardCheckPending = false
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) dialogViewModel.dismissClipboardReview()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) checkClipboardWhenFocused()
    }

    private fun checkClipboardWhenFocused() {
        // Android may resume the activity before granting it clipboard access.
        if (!clipboardCheckPending || !hasWindowFocus()) return
        clipboardCheckPending = false
        if (!CLIPBOARD_DOWNLOAD_PROMPT.getBoolean() || !dialogViewModel.canOfferClipboardDownload) {
            return
        }

        val clip = App.clipboard.primaryClip
        val description = clip?.description
        val isReadableText =
            description != null &&
                description.hasMimeType("text/*") &&
                description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) != true
        val timestamp =
            if (Build.VERSION.SDK_INT >= 26) description?.timestamp?.takeIf { it > 0L } else null
        val text =
            if (isReadableText && clip != null && clip.itemCount > 0) clip.getItemAt(0).text
            else null
        dialogViewModel.offerClipboardDownload(timestamp, text)
    }

    private fun openSharedLink(intent: Intent) {
        intent.getSharedURL()?.let { url ->
            val urls = if (url.isBlank()) null else listOf(url)
            dialogViewModel.postAction(DownloadDialogViewModel.Action.ShowSheet(urls))
        }
    }

    private fun Intent.getSharedURL(): String? {
        val intent = this

        return when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.dataString
            }

            Intent.ACTION_SEND -> {
                intent.getStringExtra(Intent.EXTRA_TEXT)?.let { sharedContent ->
                    intent.removeExtra(Intent.EXTRA_TEXT)
                    matchUrlFromSharedText(sharedContent).also { matchedUrl ->
                        if (sharedUrlCached != matchedUrl) {
                            sharedUrlCached = matchedUrl
                        }
                    }
                }
            }

            else -> {
                null
            }
        }
    }

    companion object {
        private const val TAG = "MainActivity"
        private var sharedUrlCached = ""
    }
}
