package com.rork.soundbar.data

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant

/**
 * Carries one shake-for-feedback note to the house backend, which saves it
 * before emailing it on. The reader's words travel with the page they were
 * standing on, the house (bar or kitchen), and the app version — nothing
 * else about them.
 */
object FeedbackSender {

    private val http by lazy { HttpClient() }

    /**
     * Sends the note under its draft [id], so a retry after a hiccup reaches
     * the same saved copy instead of storing a second one. True only when
     * the backend confirms the email went out.
     */
    suspend fun send(
        id: String,
        message: String,
        replyEmail: String,
        page: String,
        conceptLabel: String,
        appVersion: String
    ): Boolean {
        val body = buildJsonObject {
            put("id", id)
            put("message", message.trim())
            put("replyEmail", replyEmail.trim())
            put("page", page)
            put("concept", conceptLabel)
            put("appVersion", appVersion)
            put("sentAt", Instant.now().toString())
        }.toString()
        return try {
            val response = http.post("${AuthConfig.FUNCTIONS_URL}/feedback") {
                contentType(ContentType.Application.Json)
                header("Content-Type", "application/json")
                setBody(body)
            }
            response.status.value in 200..299
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }
}
