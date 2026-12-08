package com.murmur.app.ui

import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.murmur.app.BuildConfig
import com.murmur.app.R
import com.murmur.app.data.Comment
import com.murmur.app.data.CommentRepository
import com.murmur.app.data.CommentValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

data class UiMessage(
    @StringRes val textRes: Int,
    val isError: Boolean,
    val canRetry: Boolean = false
)

data class WallUiState(
    val comments: List<Comment> = emptyList(),
    val draft: String = "",
    val isLoading: Boolean = true,
    val isPublishing: Boolean = false,
    val message: UiMessage? = null
) {
    val canPublish: Boolean get() = draft.isNotBlank() && !isPublishing
}

class MainViewModel(
    private val repository: CommentRepository = CommentRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(WallUiState())
    val state: StateFlow<WallUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var lastPublishAtMs: Long? = null

    init {
        startObserving()
    }

    fun retry() = startObserving()

    fun onDraftChange(text: String) {
        _state.update { it.copy(draft = text.take(BuildConfig.MAX_COMMENT_LENGTH)) }
    }

    fun onMessageShown() {
        _state.update { it.copy(message = null) }
    }

    fun publish() {
        val current = _state.value
        if (current.isPublishing) return

        val content = when (val result = CommentValidator.validate(current.draft, BuildConfig.MAX_COMMENT_LENGTH)) {
            is CommentValidator.Result.Valid -> result.content
            CommentValidator.Result.Empty -> {
                showMessage(R.string.err_empty, isError = true)
                return
            }
        }

        val last = lastPublishAtMs
        if (last != null &&
            SystemClock.elapsedRealtime() - last < BuildConfig.POST_COOLDOWN_SECONDS * 1000L
        ) {
            showMessage(R.string.err_cooldown, isError = true)
            return
        }

        _state.update { it.copy(isPublishing = true) }
        viewModelScope.launch {
            try {
                withTimeout(PUBLISH_TIMEOUT_MS) { repository.publish(content) }
                lastPublishAtMs = SystemClock.elapsedRealtime()
                _state.update { it.copy(draft = "", isPublishing = false) }
                showMessage(R.string.msg_published, isError = false)
            } catch (e: TimeoutCancellationException) {
                _state.update { it.copy(isPublishing = false) }
                showMessage(R.string.err_publish_timeout, isError = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isPublishing = false) }
                val isRateLimited = e is FirebaseFirestoreException &&
                    e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                showMessage(
                    if (isRateLimited) R.string.err_cooldown else R.string.err_publish,
                    isError = true
                )
            }
        }
    }

    private fun startObserving() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                repository.ensureSignedIn()
                repository.observeComments(MAX_COMMENTS_LOADED).collect { list ->
                    _state.update { it.copy(comments = list, isLoading = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false) }
                showMessage(R.string.err_load, isError = true, canRetry = true)
            }
        }
    }

    private fun showMessage(@StringRes res: Int, isError: Boolean, canRetry: Boolean = false) {
        _state.update { it.copy(message = UiMessage(res, isError, canRetry)) }
    }

    private companion object {
        const val MAX_COMMENTS_LOADED = 100L
        const val PUBLISH_TIMEOUT_MS = 15_000L
    }
}
