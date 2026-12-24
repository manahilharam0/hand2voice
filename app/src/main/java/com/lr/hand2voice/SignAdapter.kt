package com.lr.hand2voice

import android.content.Context
import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class SignItem(
    val urduName: String,
    val romanName: String,
    val assetFileName: String
)

class SignAdapter(
    private val context: Context,
    private var items: List<SignItem>,
    private val onClick: (SignItem) -> Unit
) : RecyclerView.Adapter<SignAdapter.SignViewHolder>() {

    inner class SignViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val image: ImageView     = view.findViewById(R.id.signImage)
        val urduName: TextView   = view.findViewById(R.id.signUrduName)
        val romanName: TextView  = view.findViewById(R.id.signRomanName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SignViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.item_sign_card, parent, false)
        return SignViewHolder(view)
    }

    override fun onBindViewHolder(holder: SignViewHolder, position: Int) {
        val item = items[position]
        holder.urduName.text  = item.urduName
        holder.romanName.text = item.romanName.uppercase()

        // Assets se image load karo
        try {
            val stream = context.assets.open("dictionary/${item.assetFileName}.png")
            val bitmap = BitmapFactory.decodeStream(stream)
            holder.image.setImageBitmap(bitmap)
            stream.close()
        } catch (e: Exception) {
            holder.image.setImageResource(R.drawable.hand_logo)
        }

        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount() = items.size

    fun updateList(newItems: List<SignItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}