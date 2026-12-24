package com.proestate.app.core.util

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: String, val cause: Throwable? = null) : AppResult<Nothing>
    data object Loading : AppResult<Nothing>

    val isSuccess: Boolean get() = this is Success
    val isError: Boolean get() = this is Error
    val isLoading: Boolean get() = this is Loading

    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }
}

/** Executes the given action if the result is a Success. */
inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> = when (this) {
    is AppResult.Success -> { action(data); this }
    else -> this
}

/** Executes the given action if the result is an Error. */
inline fun <T> AppResult<T>.onFailure(action: (AppResult.Error) -> Unit): AppResult<T> = when (this) {
    is AppResult.Error -> { action(this); this }
    else -> this
}

/** Executes the given action if the result is Loading. */
inline fun <T> AppResult<T>.onLoading(action: () -> Unit): AppResult<T> = when (this) {
    is AppResult.Loading -> { action(); this }
    else -> this
}