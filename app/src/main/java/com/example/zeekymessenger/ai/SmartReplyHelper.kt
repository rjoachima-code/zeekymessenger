package com.example.zeekymessenger.ai

import com.example.zeekymessenger.SmsMessage
import com.google.mlkit.nl.smartreply.SmartReply
import com.google.mlkit.nl.smartreply.TextMessage
import com.google.mlkit.nl.smartreply.SmartReplySuggestionResult

object SmartReplyHelper {

    fun generateReplies(
        messages: List<SmsMessage>,
        onSuccess: (List<String>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val chatHistory = messages.map { msg ->
            if (msg.isSent) {
                TextMessage.createForLocalUser(msg.body, msg.date)
            } else {
                TextMessage.createForRemoteUser(msg.body, msg.date, "remote_user")
            }
        }

        val smartReplyGenerator = SmartReply.getClient()
        smartReplyGenerator.suggestReplies(chatHistory)
            .addOnSuccessListener { result ->
                if (result.status == SmartReplySuggestionResult.STATUS_SUCCESS) {
                    val suggestions = result.suggestions.map { it.text }
                    onSuccess(suggestions)
                } else {
                    onSuccess(emptyList())
                }
            }
            .addOnFailureListener { e ->
                onError(e)
            }
    }
}
