package com.cinema.absolutecinema

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView

class CardAdapter(private val items: List<WebsiteItem>) :
    RecyclerView.Adapter<CardAdapter.CardViewHolder>() {

    class CardViewHolder(val view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CardViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.card_item, parent, false)
        return CardViewHolder(view)
    }

    // THIS IS THE FUNCTION WE ARE FIXING
    override fun onBindViewHolder(holder: CardViewHolder, position: Int) {
        val item = items[position % items.size]

        val imageView = holder.view.findViewById<ImageView>(R.id.cardImageView)
        imageView.setImageResource(item.iconResId)

        // The focus/scaling code is the same
        holder.view.setOnFocusChangeListener { v, hasFocus ->
            if (hasFocus) {
                v.animate().scaleX(1.15f).scaleY(1.15f).setDuration(200).start()
            } else {
                v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(200).start()
            }
        }

        // --- NEW CLICK ANIMATION LOGIC ---
        holder.view.setOnClickListener { view ->
            // Animate the card shrinking down
            view.animate()
                .scaleX(1.05f) // Shrink to a slightly smaller scale than focused
                .scaleY(1.05f)
                .setDuration(150)
                .withEndAction {
                    // When the shrink animation ends...
                    // Animate it back up to the focused scale
                    view.animate().scaleX(1.15f).scaleY(1.15f).setDuration(150).start()

                    // AND launch the new activity
                    val context = view.context
                    val intent = Intent(context, WebViewActivity::class.java).apply {
                        putExtra("EXTRA_URL", item.url)
                    }
                    context.startActivity(intent)
                }.start()
        }
    }

    override fun getItemCount() = Int.MAX_VALUE
}