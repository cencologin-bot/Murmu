package com.murmur.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CommentRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    /** Autenticacion anonima automatica: el usuario no realiza ningun registro. */
    suspend fun ensureSignedIn() {
        if (auth.currentUser == null) {
            auth.signInAnonymously().await()
        }
    }

    /** Emite la lista de comentarios visibles, mas recientes primero, y se actualiza en tiempo real. */
    fun observeComments(limit: Long): Flow<List<Comment>> = callbackFlow {
        val registration = db.collection(COMMENTS)
            .whereEqualTo(FIELD_STATUS, STATUS_VISIBLE)
            .orderBy(FIELD_CREATED_AT, Query.Direction.DESCENDING)
            .limit(limit)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    trySend(snapshot.documents.mapNotNull { it.toComment() })
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * Publica un comentario y registra la hora de publicacion del usuario en un
     * unico lote atomico. Las reglas de Firestore usan ese registro para aplicar
     * el limite de frecuencia en el servidor.
     */
    suspend fun publish(content: String) {
        ensureSignedIn()
        val uid = checkNotNull(auth.currentUser) { "Sin sesion anonima" }.uid

        val commentRef = db.collection(COMMENTS).document()
        val rateLimitRef = db.collection(RATE_LIMITS).document(uid)

        db.batch()
            .set(
                commentRef,
                mapOf(
                    FIELD_CONTENT to content,
                    FIELD_CREATED_AT to FieldValue.serverTimestamp(),
                    FIELD_STATUS to STATUS_VISIBLE
                )
            )
            .set(rateLimitRef, mapOf(FIELD_LAST_POST_AT to FieldValue.serverTimestamp()))
            .commit()
            .await()
    }

    private fun DocumentSnapshot.toComment(): Comment? {
        val text = getString(FIELD_CONTENT) ?: return null
        return Comment(
            id = id,
            content = text,
            createdAt = getDate(FIELD_CREATED_AT, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            status = getString(FIELD_STATUS) ?: STATUS_VISIBLE
        )
    }

    companion object {
        const val COMMENTS = "comments"
        const val RATE_LIMITS = "rateLimits"
        const val FIELD_CONTENT = "content"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_STATUS = "status"
        const val FIELD_LAST_POST_AT = "lastPostAt"
        const val STATUS_VISIBLE = "visible"
    }
}
