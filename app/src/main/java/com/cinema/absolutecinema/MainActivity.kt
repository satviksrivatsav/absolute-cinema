package com.cinema.absolutecinema

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import androidx.leanback.widget.HorizontalGridView

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val cardsRecyclerView = findViewById<HorizontalGridView>(R.id.cardsRecyclerView)

        val websiteList = listOf(
            WebsiteItem(
                url = "https://xprime.tv",
                imageUrl = "",
                iconResId = R.drawable.xprime
            ),
            WebsiteItem(
                url = "https://www.fmovies.gd/home",
                imageUrl = "",
                iconResId = R.drawable.fmoviesplus
            ),
            WebsiteItem(
                url = "https://www.cineby.app",
                imageUrl = "",
                iconResId = R.drawable.cineby
            ),
            WebsiteItem(
                url = "https://flixer.su",
                imageUrl = "",
                iconResId = R.drawable.flixer
            ),
            WebsiteItem(
                url = "https://watch.spencerdevs.xyz",
                imageUrl = "",
                iconResId = R.drawable.spenflix
            )
        )

        val adapter = CardAdapter(websiteList)
        cardsRecyclerView.adapter = adapter

        // --- START IN THE MIDDLE OF THE "INFINITE" LIST ---
        // 1. Calculate the middle of our virtual list
        var startPosition = Int.MAX_VALUE / 2

        // 2. Adjust the start position so it's a clean multiple of our actual list size.
        //    This ensures we start exactly at the beginning of a "loop", preventing a visual jump.
        val remainder = startPosition % websiteList.size
        startPosition -= remainder

        // 3. Set the starting position.
        cardsRecyclerView.scrollToPosition(startPosition)
    }
}