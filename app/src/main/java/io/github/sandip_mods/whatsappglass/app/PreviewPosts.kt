package io.github.sandip_mods.whatsappglass.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.sandip_mods.whatsappglass.R

/**
 * Sample post photos and avatars for the live capsule preview, loaded from
 * real high-resolution photography in `res/drawable-nodpi/`.
 */
internal object PreviewPosts {

    data class Post(
        val author: String,
        val subtitle: String,
        val caption: String,
        val media: Bitmap?,
        val avatar: Bitmap?,
        val isVideo: Boolean = false,
    )

    @Volatile
    var posts: List<Post> = emptyList()
        private set

    fun load(context: Context) {
        val res = context.resources
        val trip = BitmapFactory.decodeResource(res, R.drawable.feed_photo_trip)
        val beach = BitmapFactory.decodeResource(res, R.drawable.feed_video_beach)
        val cafe = BitmapFactory.decodeResource(res, R.drawable.feed_video_cafe)
        val a1 = BitmapFactory.decodeResource(res, R.drawable.feed_avatar_1)
        val a2 = BitmapFactory.decodeResource(res, R.drawable.feed_avatar_2)
        val a3 = BitmapFactory.decodeResource(res, R.drawable.feed_avatar_3)
        val a4 = BitmapFactory.decodeResource(res, R.drawable.feed_avatar_4)

        posts = listOf(
            Post("Aarav Mehta", "Chats · 10:42 AM", "Sunset golden hour drive over coastal cliffs", trip, a1, isVideo = false),
            Post("Maya Lin", "Updates · Video", "Ocean swell & tide break along the cove", beach, a2, isVideo = true),
            Post("Rohan Kapoor", "Updates · Video", "Morning pour-over & espresso extraction", cafe, a3, isVideo = true),
            Post("Travel Group", "Communities · 4 new", "Weekend mountain trail itinerary pinned", trip, a4, isVideo = false),
        )
    }
}
