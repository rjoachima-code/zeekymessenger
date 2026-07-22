package com.example.zeekymessenger

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.imageview.ShapeableImageView

class ActiveUserAdapter(
    private var users: List<SmsThread>,
    private val onClick: (SmsThread) -> Unit
) : RecyclerView.Adapter<ActiveUserAdapter.ViewHolder>() {

    fun updateList(newUsers: List<SmsThread>) {
        users = newUsers
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imageAvatar: ShapeableImageView = view.findViewById(R.id.imageActiveAvatar)
        val textName: TextView = view.findViewById(R.id.textActiveName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_active_user, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val user = users[position]
        holder.textName.text = user.contactName ?: user.address.take(5)
        
        if (user.photoUri != null) {
            holder.imageAvatar.setImageURI(Uri.parse(user.photoUri))
            holder.imageAvatar.setPadding(0, 0, 0, 0)
        } else {
            holder.imageAvatar.setImageResource(android.R.drawable.ic_menu_gallery)
            holder.imageAvatar.setPadding(16, 16, 16, 16)
        }

        holder.itemView.setOnClickListener { onClick(user) }
    }

    override fun getItemCount() = users.size
}
