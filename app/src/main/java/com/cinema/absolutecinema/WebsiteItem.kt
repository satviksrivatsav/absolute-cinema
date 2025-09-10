package com.cinema.absolutecinema

import androidx.annotation.DrawableRes

data class WebsiteItem(
    val url: String,
    val imageUrl: String, // We'll still keep this for later
    @DrawableRes val iconResId: Int // This holds the ID of our drawable icon
)