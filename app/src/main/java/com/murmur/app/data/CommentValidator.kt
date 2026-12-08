package com.murmur.app.data

/** Validacion local del contenido. Las reglas de Firestore repiten estas comprobaciones en el servidor. */
object CommentValidator {

    sealed interface Result {
        data class Valid(val content: String) : Result
        data object Empty : Result
    }

    fun validate(raw: String, maxLength: Int): Result {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return Result.Empty
        return Result.Valid(trimmed.take(maxLength))
    }
}
