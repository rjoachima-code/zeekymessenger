package com.example.zeekymessenger

import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.imageview.ShapeableImageView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class InboxAdapter(
    private var threads: List<SmsThread>,
    private val onLongClick: (Long) -> Unit
) : RecyclerView.Adapter<InboxAdapter.ViewHolder>() {

    private var lastPosition = -1

    fun updateList(newThreads: List<SmsThread>) {
        threads = newThreads
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imageAvatar: ShapeableImageView = view.findViewById(R.id.imageAvatar)
        val textSender: TextView = view.findViewById(R.id.textSender)
        val textSnippet: TextView = view.findViewById(R.id.textSnippet)
        val textDate: TextView = view.findViewById(R.id.textDate)
        val activeStatusDot: View = view.findViewById(R.id.activeStatusDot)
        val unreadGlowOrb: View = view.findViewById(R.id.unreadGlowOrb)
        val imageZeekyBadge: ShapeableImageView = view.findViewById(R.id.imageZeekyBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sms_thread, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val thread = threads[position]
        holder.textSender.text = thread.contactName ?: thread.address
        holder.textSnippet.text = thread.body
        holder.textDate.text = formatDate(thread.date)

        if (thread.photoUri != null) {
            holder.imageAvatar.setImageURI(Uri.parse(thread.photoUri))
            holder.imageAvatar.setPadding(0, 0, 0, 0)
        } else {
            holder.imageAvatar.setImageResource(android.R.drawable.ic_menu_gallery)
            holder.imageAvatar.setPadding(24, 24, 24, 24)
        }
        
        holder.imageZeekyBadge.visibility = if (thread.isZeekyEnabled) View.VISIBLE else View.GONE
        holder.activeStatusDot.visibility = if (thread.isZeekyEnabled) View.VISIBLE else View.GONE
        holder.unreadGlowOrb.visibility = if (!thread.isRead) View.VISIBLE else View.GONE
        
        if (!thread.isRead) {
            holder.textSnippet.setTextColor(0xFF111827.toInt())
            holder.textSnippet.textStyle = android.graphics.Typeface.BOLD
        } else {
            holder.textSnippet.setTextColor(0xFF6B7280.toInt())
            holder.textSnippet.textStyle = android.graphics.Typeface.NORMAL
        }

        holder.itemView.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            val intent = Intent(it.context, ConversationActivity::class.java).apply {
                putExtra("thread_id", thread.threadId)
                putExtra("address", thread.contactName ?: thread.address)
                putExtra("phone_number", thread.address)
                putExtra("is_zeeky", thread.isZeekyEnabled)
            }
            it.context.startActivity(intent)
        }

        holder.itemView.setOnLongClickListener {
            onLongClick(thread.threadId)
            true
        }

        setAnimation(holder.itemView, position)
    }

    private fun setAnimation(viewToAnimate: View, position: Int) {
        if (position > lastPosition) {
            viewToAnimate.alpha = 0f
            viewToAnimate.scaleX = 0.9f
            viewToAnimate.scaleY = 0.9f

            val alphaAnim = SpringAnimation(viewToAnimate, DynamicAnimation.ALPHA, 1f).apply {
                spring.stiffness = SpringForce.STIFFNESS_LOW
                spring.dampingRatio = SpringForce.DAMPING_RATIO_NO_BOUNCY
            }

            val scaleXAnim = SpringAnimation(viewToAnimate, DynamicAnimation.SCALE_X, 1f).apply {
                spring.stiffness = SpringForce.STIFFNESS_LOW
                spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
            }
            val scaleYAnim = SpringAnimation(viewToAnimate, DynamicAnimation.SCALE_Y, 1f).apply {
                spring.stiffness = SpringForce.STIFFNESS_LOW
                spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
            }

            alphaAnim.start()
            scaleXAnim.start()
            scaleYAnim.start()
            
            lastPosition = position
        }
    }

    override fun getItemCount() = threads.size

    private fun formatDate(timestamp: Long): String {
        val date = Date(timestamp)
        val format = SimpleDateFormat("MMM d", Locale.getDefault())
        return format.format(date)
    }
    
    private var TextView.textStyle: Int
        get() = typeface.style
        set(value) { setTypeface(typeface, value) }
}
