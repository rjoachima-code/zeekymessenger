package com.example.zeekymessenger

data class SmsMessage(
    val id: Long,
    var body: String,
    val date: Long,
    val isSent: Boolean,
    val mediaUri: String? = null,
    val mimeType: String? = null,
    var deliveryStatus: Int = STATUS_NONE,
    val isSticker: Boolean = false,
    var isUndoable: Boolean = false,
    var isEdited: Boolean = false,
    var isRead: Boolean = false,
    var isIM: Boolean = false,
    var isEncrypted: Boolean = false,
    var audioUri: String? = null
) {
    companion object {
        const val STATUS_NONE = 0
        const val STATUS_PENDING = 1
        const val STATUS_DELIVERED = 2
        const val STATUS_FAILED = 3
    }
}
