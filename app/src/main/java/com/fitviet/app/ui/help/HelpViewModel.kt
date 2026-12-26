package com.fitviet.app.ui.help

import android.content.res.AssetManager
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Reads the help and changelog assets for one language ("vi" or "en"). */
fun interface HelpAssetSource {
    fun read(path: String): String

    companion object {
        fun of(assets: AssetManager) = HelpAssetSource { path -> assets.open(path).bufferedReader().use { it.readText() } }

        fun helpPath(language: String) = "help/help_$language.json"
        fun changelogPath(language: String) = "help/changelog_$language.json"
    }
}

data class HelpLibrary(val content: HelpContent, val changelog: Changelog) {
    val search = HelpSearch(content)
}

sealed interface HelpUiState {
    data object Loading : HelpUiState
    data object Failed : HelpUiState
    data class Ready(val library: HelpLibrary, val query: String, val hits: List<HelpHit>) : HelpUiState
}

/**
 * W3-E — one ViewModel for the help center, an article and the changelog (each screen gets its own
 * instance; the assets are small and parsed off the main thread). The language comes from the screen
 * (`R.string.help_content_language`), so an in-app language switch, which keeps ViewModels across the
 * activity re-creation, reloads the matching file.
 */
class HelpViewModel(private val source: HelpAssetSource) : ViewModel() {
    private val library = MutableStateFlow<Result<HelpLibrary>?>(null)
    private val query = MutableStateFlow("")
    private var language: String? = null
    private var loadJob: Job? = null

    val uiState: StateFlow<HelpUiState> = combine(library, query) { lib, q ->
        when {
            lib == null -> HelpUiState.Loading
            lib.isFailure -> HelpUiState.Failed
            else -> {
                val ready = lib.getOrThrow()
                HelpUiState.Ready(ready, q, if (q.isBlank()) emptyList() else ready.search.search(q))
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HelpUiState.Loading)

    fun setLanguage(lang: String) {
        if (lang == language && library.value?.isSuccess == true) return
        language = lang
        load()
    }

    fun retry() = load()

    fun setQuery(value: String) {
        query.value = value.take(MAX_QUERY)
    }

    private fun load() {
        val lang = language ?: return
        loadJob?.cancel()
        library.value = null
        loadJob = viewModelScope.launch {
            library.value = try {
                Result.success(withContext(Dispatchers.IO) { loadLibrary(source, lang) })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Help", "Could not read help assets for $lang", e)
                Result.failure(e)
            }
        }
    }

    class Factory(private val source: HelpAssetSource) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HelpViewModel(source) as T
    }

    companion object {
        private const val MAX_QUERY = 80

        fun loadLibrary(source: HelpAssetSource, language: String) = HelpLibrary(
            content = HelpContentParser.parse(source.read(HelpAssetSource.helpPath(language))),
            changelog = Changelog.parse(source.read(HelpAssetSource.changelogPath(language))),
        )
    }
}

val HelpUiState.queryOrEmpty: String get() = (this as? HelpUiState.Ready)?.query.orEmpty()
