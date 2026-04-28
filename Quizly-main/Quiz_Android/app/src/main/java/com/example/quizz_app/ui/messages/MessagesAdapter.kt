package com.example.quizz_app.ui.messages

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.quizz_app.R
import com.example.quizz_app.remote.InAppNotificationDto

class MessagesAdapter(
    private val onItemClick: (InAppNotificationDto) -> Unit
) : ListAdapter<InAppNotificationDto, MessagesAdapter.VH>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_message_row, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position), onItemClick)
    }

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.tvMessageTitle)
        private val body: TextView = itemView.findViewById(R.id.tvMessageBody)
        private val meta: TextView = itemView.findViewById(R.id.tvMessageMeta)

        fun bind(item: InAppNotificationDto, onClick: (InAppNotificationDto) -> Unit) {
            title.text = item.title
            body.text = item.body
            val unread = item.readAt.isNullOrBlank()
            title.alpha = if (unread) 1f else 0.75f
            val datePart = item.createdAt?.take(19)?.replace('T', ' ') ?: ""
            meta.text = "${item.messageType} · $datePart"
            itemView.setOnClickListener { onClick(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<InAppNotificationDto>() {
        override fun areItemsTheSame(a: InAppNotificationDto, b: InAppNotificationDto) = a.id == b.id
        override fun areContentsTheSame(a: InAppNotificationDto, b: InAppNotificationDto) = a == b
    }
}
