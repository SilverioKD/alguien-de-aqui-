package com.alguiendeaqui.app

data class PostModel(
    val id: Int = 0,
    val content: String,
    val category: String = CATEGORY_CHISME,
    val careerTag: String = "",

    var fireCount: Int,
    var loveCount: Int,
    var laughCount: Int,
    var brokenCount: Int,
    var shockCount: Int,
    var votesV: Int = 0,
    var votesF: Int = 0,
    var votedV: Boolean = false,
    var votedF: Boolean = false,

    val timestamp: Long = System.currentTimeMillis(),

    val isPoll: Boolean = false,
    val pollOptionA: String = "Sí",
    val pollOptionB: String = "No",
    var pollVotesA: Int = 0,
    var pollVotesB: Int = 0,
    var pollVoted: Boolean = false,

    var fireReacted: Boolean = false,
    var loveReacted: Boolean = false,
    var laughReacted: Boolean = false,
    var brokenReacted: Boolean = false,
    var shockReacted: Boolean = false
)
