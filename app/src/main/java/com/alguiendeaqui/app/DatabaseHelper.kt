package com.alguiendeaqui.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "PostsDB", null, 5) {

    override fun onCreate(db: SQLiteDatabase) {
        createPostsTable(db)
        createCommentsTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 4) {
            addColumnIfMissing(db, "posts", "careerTag", "TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "posts", "votesV", "INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "posts", "votesF", "INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "posts", "votedV", "INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "posts", "votedF", "INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "posts", "isPoll", "INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "posts", "pollOptionA", "TEXT NOT NULL DEFAULT 'Sí'")
            addColumnIfMissing(db, "posts", "pollOptionB", "TEXT NOT NULL DEFAULT 'No'")
            addColumnIfMissing(db, "posts", "pollVotesA", "INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "posts", "pollVotesB", "INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "posts", "pollVoted", "INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 5) {
            createCommentsTable(db)
        }
    }

    fun insertPost(post: PostModel): Long {
        val db = writableDatabase
        val id = db.insert("posts", null, post.toValues())
        db.close()
        return id
    }

    fun getAllPosts(): MutableList<PostModel> {
        val postList = mutableListOf<PostModel>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM posts ORDER BY timestamp DESC", null)

        if (cursor.moveToFirst()) {
            do {
                postList.add(
                    PostModel(
                        id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                        content = cursor.getString(cursor.getColumnIndexOrThrow("content")),
                        category = canonicalCategory(cursor.getString(cursor.getColumnIndexOrThrow("category"))),
                        careerTag = cursor.getString(cursor.getColumnIndexOrThrow("careerTag")),
                        fireCount = cursor.getInt(cursor.getColumnIndexOrThrow("fireCount")),
                        loveCount = cursor.getInt(cursor.getColumnIndexOrThrow("loveCount")),
                        laughCount = cursor.getInt(cursor.getColumnIndexOrThrow("laughCount")),
                        brokenCount = cursor.getInt(cursor.getColumnIndexOrThrow("brokenCount")),
                        shockCount = cursor.getInt(cursor.getColumnIndexOrThrow("shockCount")),
                        votesV = cursor.getInt(cursor.getColumnIndexOrThrow("votesV")),
                        votesF = cursor.getInt(cursor.getColumnIndexOrThrow("votesF")),
                        votedV = cursor.getInt(cursor.getColumnIndexOrThrow("votedV")) == 1,
                        votedF = cursor.getInt(cursor.getColumnIndexOrThrow("votedF")) == 1,
                        timestamp = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp")),
                        isPoll = cursor.getInt(cursor.getColumnIndexOrThrow("isPoll")) == 1,
                        pollOptionA = cursor.getString(cursor.getColumnIndexOrThrow("pollOptionA")),
                        pollOptionB = cursor.getString(cursor.getColumnIndexOrThrow("pollOptionB")),
                        pollVotesA = cursor.getInt(cursor.getColumnIndexOrThrow("pollVotesA")),
                        pollVotesB = cursor.getInt(cursor.getColumnIndexOrThrow("pollVotesB")),
                        pollVoted = cursor.getInt(cursor.getColumnIndexOrThrow("pollVoted")) == 1,
                        fireReacted = cursor.getInt(cursor.getColumnIndexOrThrow("fireReacted")) == 1,
                        loveReacted = cursor.getInt(cursor.getColumnIndexOrThrow("loveReacted")) == 1,
                        laughReacted = cursor.getInt(cursor.getColumnIndexOrThrow("laughReacted")) == 1,
                        brokenReacted = cursor.getInt(cursor.getColumnIndexOrThrow("brokenReacted")) == 1,
                        shockReacted = cursor.getInt(cursor.getColumnIndexOrThrow("shockReacted")) == 1
                    )
                )
            } while (cursor.moveToNext())
        }

        cursor.close()
        db.close()
        return postList
    }

    fun updatePostState(post: PostModel) {
        val db = writableDatabase
        db.update("posts", post.toValues(), "id=?", arrayOf(post.id.toString()))
        db.close()
    }

    fun updateReactions(post: PostModel) = updatePostState(post)

    fun insertComment(postId: Int, text: String): Long {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return -1

        val db = writableDatabase
        val id = db.insert(
            "comments",
            null,
            ContentValues().apply {
                put("postId", postId)
                put("content", cleanText)
                put("timestamp", System.currentTimeMillis())
            }
        )
        db.close()
        return id
    }

    fun getCommentsForPost(postId: Int): List<String> {
        val comments = mutableListOf<String>()
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT content FROM comments WHERE postId = ? ORDER BY timestamp ASC",
            arrayOf(postId.toString())
        )
        while (cursor.moveToNext()) {
            comments.add(cursor.getString(cursor.getColumnIndexOrThrow("content")))
        }
        cursor.close()
        db.close()
        return comments
    }

    fun getTotalLocalActivityScore(): Int {
        val db = readableDatabase
        val postsScore = db.rawQuery(
            """
            SELECT COALESCE(SUM(
                fireCount + loveCount + laughCount + brokenCount + shockCount +
                votesV + votesF + pollVotesA + pollVotesB
            ), 0) AS score FROM posts
            """.trimIndent(),
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(cursor.getColumnIndexOrThrow("score")) else 0
        }
        val commentsScore = db.rawQuery("SELECT COUNT(*) AS total FROM comments", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(cursor.getColumnIndexOrThrow("total")) else 0
        }
        db.close()
        return postsScore + commentsScore
    }

    fun deleteOldPosts() {
        val db = writableDatabase
        val twoDays = 2 * 24 * 60 * 60 * 1000L
        val limit = System.currentTimeMillis() - twoDays
        db.delete("posts", "timestamp < ?", arrayOf(limit.toString()))
        db.execSQL("DELETE FROM comments WHERE postId NOT IN (SELECT id FROM posts)")
        db.close()
    }

    private fun createPostsTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS posts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                content TEXT NOT NULL,
                category TEXT NOT NULL,
                careerTag TEXT NOT NULL DEFAULT '',
                fireCount INTEGER NOT NULL DEFAULT 0,
                loveCount INTEGER NOT NULL DEFAULT 0,
                laughCount INTEGER NOT NULL DEFAULT 0,
                brokenCount INTEGER NOT NULL DEFAULT 0,
                shockCount INTEGER NOT NULL DEFAULT 0,
                votesV INTEGER NOT NULL DEFAULT 0,
                votesF INTEGER NOT NULL DEFAULT 0,
                votedV INTEGER NOT NULL DEFAULT 0,
                votedF INTEGER NOT NULL DEFAULT 0,
                isPoll INTEGER NOT NULL DEFAULT 0,
                pollOptionA TEXT NOT NULL DEFAULT 'Sí',
                pollOptionB TEXT NOT NULL DEFAULT 'No',
                pollVotesA INTEGER NOT NULL DEFAULT 0,
                pollVotesB INTEGER NOT NULL DEFAULT 0,
                pollVoted INTEGER NOT NULL DEFAULT 0,
                fireReacted INTEGER NOT NULL DEFAULT 0,
                loveReacted INTEGER NOT NULL DEFAULT 0,
                laughReacted INTEGER NOT NULL DEFAULT 0,
                brokenReacted INTEGER NOT NULL DEFAULT 0,
                shockReacted INTEGER NOT NULL DEFAULT 0,
                timestamp LONG NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createCommentsTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS comments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                postId INTEGER NOT NULL,
                content TEXT NOT NULL,
                timestamp LONG NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun PostModel.toValues(): ContentValues = ContentValues().apply {
        put("content", content)
        put("category", canonicalCategory(category))
        put("careerTag", careerTag)
        put("fireCount", fireCount)
        put("loveCount", loveCount)
        put("laughCount", laughCount)
        put("brokenCount", brokenCount)
        put("shockCount", shockCount)
        put("votesV", votesV)
        put("votesF", votesF)
        put("votedV", votedV.asInt())
        put("votedF", votedF.asInt())
        put("isPoll", isPoll.asInt())
        put("pollOptionA", pollOptionA)
        put("pollOptionB", pollOptionB)
        put("pollVotesA", pollVotesA)
        put("pollVotesB", pollVotesB)
        put("pollVoted", pollVoted.asInt())
        put("fireReacted", fireReacted.asInt())
        put("loveReacted", loveReacted.asInt())
        put("laughReacted", laughReacted.asInt())
        put("brokenReacted", brokenReacted.asInt())
        put("shockReacted", shockReacted.asInt())
        put("timestamp", timestamp)
    }

    private fun addColumnIfMissing(
        db: SQLiteDatabase,
        table: String,
        column: String,
        definition: String
    ) {
        val cursor = db.rawQuery("PRAGMA table_info($table)", null)
        var exists = false
        while (cursor.moveToNext()) {
            if (cursor.getString(cursor.getColumnIndexOrThrow("name")) == column) {
                exists = true
                break
            }
        }
        cursor.close()
        if (!exists) {
            db.execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
        }
    }

    private fun Boolean.asInt(): Int = if (this) 1 else 0
}
