package com.alguiendeaqui.app

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class NotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val posts = DatabaseHelper(applicationContext).getAllPosts()
        val currentScore = posts.sumOf { post ->
            post.fireCount +
                post.loveCount +
                post.laughCount +
                post.brokenCount +
                post.shockCount +
                post.votesV +
                post.votesF +
                post.pollVotesA +
                post.pollVotesB
        }
        val prefs = applicationContext.getSharedPreferences("notifications", Context.MODE_PRIVATE)
        val lastSeenScore = prefs.getInt("last_seen_score", currentScore)
        prefs.edit()
            .putBoolean("has_new_notifications", currentScore > lastSeenScore)
            .putInt("latest_score", currentScore)
            .apply()
        return Result.success()
    }
}
