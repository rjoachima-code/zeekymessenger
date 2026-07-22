package com.example.zeekymessenger

import android.graphics.Typeface
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.zeekymessenger.db.ChatSettings
import com.example.zeekymessenger.ui.OrganicBubbleDrawable
import com.google.android.material.button.MaterialButton
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MessageAdapter(
    private val onUndoClick: (Int) -> Unit,
    private val onLongClick: (Int) -> Unit,
    private val onVoicePlayClick: (Int) -> Unit
) : ListAdapter<SmsMessage, MessageAdapter.ViewHolder>(MessageDiffCallback()) {

    private var chatSettings: ChatSettings? = null

    fun updateSettings(settings: ChatSettings) {
        chatSettings = settings
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val container: LinearLayout = view.findViewById(R.id.messageContainer)
        val bubbleLayout: LinearLayout = view.findViewById(R.id.bubbleLayout)
        val textBody: TextView = view.findViewById(R.id.textMessageBody)
        val textDate: TextView = view.findViewById(R.id.textMessageDate)
        val imageMedia: ShapeableImageView = view.findViewById(R.id.imageMessageMedia)
        val imageStatus: ImageView = view.findViewById(R.id.imageStatus)
        val textEdited: TextView = view.findViewById(R.id.textEdited)
        val buttonUndo: MaterialButton = view.findViewById(R.id.buttonUndo)
        
        val layoutVoiceNote: LinearLayout = view.findViewById(R.id.layoutVoiceNote)
        val buttonPlayVoice: ImageButton = view.findViewById(R.id.buttonPlayVoice)
        val voiceProgress: LinearProgressIndicator = view.findViewById(R.id.voiceProgress)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_message, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val message = getItem(position)
        holder.textBody.text = message.body
        holder.textDate.text = formatDate(message.date)
        holder.textEdited.visibility = if (message.isEdited) View.VISIBLE else View.GONE
        
        holder.buttonUndo.visibility = if (message.isUndoable) View.VISIBLE else View.GONE
        holder.buttonUndo.setOnClickListener { onUndoClick(position) }

        val context = holder.itemView.context
        
        val fontStyle = chatSettings?.fontFamily ?: context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE).getString("font", "modern")
        when (fontStyle) {
            "serif" -> holder.textBody.typeface = Typeface.SERIF
            "classic" -> holder.textBody.typeface = Typeface.MONOSPACE
            else -> holder.textBody.typeface = Typeface.SANS_SERIF
        }

        // Voice Note Rendering
        if (message.audioUri != null) {
            holder.layoutVoiceNote.visibility = View.VISIBLE
            holder.textBody.visibility = View.GONE
            holder.buttonPlayVoice.setOnClickListener { onVoicePlayClick(position) }
        } else {
            holder.layoutVoiceNote.visibility = View.GONE
            holder.textBody.visibility = if (message.isSticker) View.GONE else View.VISIBLE
        }

        if (message.isSticker) {
            holder.imageMedia.visibility = View.VISIBLE
            holder.imageMedia.load(message.mediaUri)
            holder.bubbleLayout.background = null
            holder.imageMedia.setPadding(0, 0, 0, 0)
        } else {
            if (message.mediaUri != null) {
                holder.imageMedia.visibility = View.VISIBLE
                holder.imageMedia.load(message.mediaUri)
            } else {
                holder.imageMedia.visibility = View.GONE
            }

            if (message.isSent) {
                holder.container.gravity = Gravity.END
                val bubbleColor = chatSettings?.bubbleColorSent ?: 0xFF3B82F6.toInt()
                
                holder.bubbleLayout.background = OrganicBubbleDrawable(
                    isSent = true,
                    bubbleColor = bubbleColor,
                    tailColor = bubbleColor
                )
                holder.textBody.setTextColor(ContextCompat.getColor(context, R.color.white))
                
                holder.imageStatus.visibility = View.VISIBLE
                when (message.deliveryStatus) {
                    SmsMessage.STATUS_DELIVERED -> {
                        holder.imageStatus.setImageResource(android.R.drawable.checkbox_on_background)
                        holder.imageStatus.alpha = 1.0f
                    }
                    else -> {
                        holder.imageStatus.setImageResource(android.R.drawable.checkbox_off_background)
                        holder.imageStatus.alpha = 0.5f
                    }
                }
            } else {
                holder.container.gravity = Gravity.START
                val bubbleColor = chatSettings?.bubbleColorReceived ?: 0xFFE5E7EB.toInt()
                
                holder.bubbleLayout.background = OrganicBubbleDrawable(
                    isSent = false,
                    bubbleColor = bubbleColor,
                    tailColor = bubbleColor
                )
                holder.textBody.setTextColor(0xFF111827.toInt())
                
                if (message.isRead && message.isIM) {
                    holder.textDate.text = context.getString(R.string.read_receipt, formatDate(message.date))
                }
                holder.imageStatus.visibility = View.GONE
            }
        }

        holder.itemView.setOnLongClickListener {
            onLongClick(position)
            true
        }
    }

    private fun formatDate(timestamp: Long): String {
        val date = Date(timestamp)
        val format = SimpleDateFormat("h:mm a", Locale.getDefault())
        return format.format(date)
    }

    class MessageDiffCallback : DiffUtil.ItemCallback<SmsMessage>() {
        override fun areItemsTheSame(oldItem: SmsMessage, newItem: SmsMessage): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: SmsMessage, newItem: SmsMessage): Boolean {
            return oldItem == newItem
        }
    }
}
