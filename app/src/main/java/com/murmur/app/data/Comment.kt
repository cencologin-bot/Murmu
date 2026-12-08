package com.murmur.app.data

import java.util.Date

/** Comentario publico. No contiene ninguna informacion de autoria. */
data class Comment(
    val id: String,
    val content: String,
    val createdAt: Date?,
    val status: String
)
