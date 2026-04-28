package com.example.quizz_app.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.quizz_app.R

data class ExamListItem(
    val id: String,
    val title: String,
    val subtitle: String? = null
)

class ExamItemAdapter(
    private val onClick: (ExamListItem) -> Unit
) : RecyclerView.Adapter<ExamItemAdapter.ExamItemViewHolder>() {

    private val items = mutableListOf<ExamListItem>()

    fun submitList(newItems: List<ExamListItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExamItemViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_category_card, parent, false)
        return ExamItemViewHolder(view, onClick)
    }

    override fun onBindViewHolder(holder: ExamItemViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ExamItemViewHolder(
        itemView: View,
        private val onClick: (ExamListItem) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val cardRoot: View? = itemView.findViewById(R.id.cardRoot)
        private val icon = itemView.findViewById<ImageView>(R.id.ivCategoryIcon)
        private val title = itemView.findViewById<TextView>(R.id.tvCategoryTitle)
        private val subtitle = itemView.findViewById<TextView>(R.id.tvCategorySubtitle)

        fun bind(item: ExamListItem) {
            icon.setImageResource(iconForItem(item.id))
            title.text = item.title
            subtitle.text = item.subtitle ?: "Tap to continue"
            val clickListener = View.OnClickListener { onClick(item) }
            itemView.setOnClickListener(clickListener)
            cardRoot?.setOnClickListener(clickListener)
            title.setOnClickListener(clickListener)
            subtitle.setOnClickListener(clickListener)
        }

        private fun iconForItem(id: String): Int {
            val key = id.lowercase()
            return when {
                key.contains("upsc") || key.contains("polity") -> R.drawable.ic_exam_upsc
                key.contains("ssc") || key.contains("cgl") || key.contains("chsl") -> R.drawable.ic_exam_ssc
                key.contains("bank") || key.contains("ibps") || key.contains("sbi") -> R.drawable.ic_exam_banking
                key.contains("rail") || key.contains("rrb") || key.contains("ntpc") -> R.drawable.ic_exam_railways
                key.contains("state") || key.contains("uppsc") || key.contains("bpsc") || key.contains("mppsc") || key.contains("tnpsc") || key.contains("rpsc") -> R.drawable.ic_exam_state
                key.contains("defence") || key.contains("nda") || key.contains("cds") || key.contains("afcat") || key.contains("agniveer") -> R.drawable.ic_exam_defence
                key.contains("teach") || key.contains("ctet") || key.contains("kvs") || key.contains("nvs") -> R.drawable.ic_exam_teaching
                key.contains("insur") || key.contains("lic") || key.contains("niacl") -> R.drawable.ic_exam_insurance
                key.contains("epfo") || key.contains("labour") || key.contains("social_security") -> R.drawable.ic_exam_epfo
                key.contains("capf") || key.contains("security") -> R.drawable.ic_exam_capf
                key.contains("police") || key.contains("constable") || key.contains("si_") || key.contains("law") -> R.drawable.ic_exam_police
                key.contains("rbi") || key.contains("finance") || key.contains("sebi") || key.contains("nabard") -> R.drawable.ic_exam_rbi
                key.contains("gate") || key.contains("technical") || key.contains("isro") || key.contains("drdo") || key.contains("je_") -> R.drawable.ic_exam_technical
                else -> R.drawable.ic_dialog_exam
            }
        }
    }
}
