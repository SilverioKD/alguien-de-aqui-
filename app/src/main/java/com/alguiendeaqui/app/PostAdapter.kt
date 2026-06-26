package com.alguiendeaqui.app

import android.animation.ObjectAnimator
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.alguiendeaqui.app.databinding.ItemPostBinding
import kotlin.math.max

class PostAdapter(
    initialPosts: List<PostModel>,
    private val dbHelper: DatabaseHelper,
    private val onReactionChanged: (() -> Unit)? = null,
    private val onThreadStateChanged: ((Boolean) -> Unit)? = null
) : RecyclerView.Adapter<PostAdapter.PostViewHolder>() {

    private val posts = initialPosts.toMutableList()
    private var expandedPostId: Int? = null

    class PostViewHolder(val binding: ItemPostBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val binding = ItemPostBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PostViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        val post = posts[position]
        val b = holder.binding
        val neonColor = categoryColor(post.category)

        b.txtAnon.text = "alguien · ${categoryLabel(post.category)}"
        b.txtTime.text = formatTimeLeft(post.timestamp)
        b.postCard.alpha = if (post.votesF >= post.votesV + 3 && post.votesF >= 4) 0.5f else 1f
        applyCategoryStroke(b.postCard, neonColor)
        bindHeat(holder, post)

        b.txtPost.text = if (post.isPoll) "Encuesta · ${post.content}" else post.content
        b.txtPost.visibility = View.VISIBLE
        bindPoll(holder, post, neonColor)
        bindReactions(holder, post)
        bindVerdictVotes(holder, post)
        bindThread(holder, post)

        b.postCard.setOnClickListener {
            animatePop(b.postCard)
            expandedPostId = if (expandedPostId == post.id) null else post.id
            onThreadStateChanged?.invoke(expandedPostId != null)
            notifyDataSetChanged()
        }
    }

    override fun getItemCount(): Int = posts.size

    fun submitPosts(newPosts: List<PostModel>) {
        posts.clear()
        posts.addAll(newPosts)
        if (expandedPostId != null && posts.none { it.id == expandedPostId }) {
            expandedPostId = null
            onThreadStateChanged?.invoke(false)
        }
        notifyDataSetChanged()
    }

    fun collapseThread() {
        expandedPostId = null
        onThreadStateChanged?.invoke(false)
        notifyDataSetChanged()
    }

    private fun bindReactions(holder: PostViewHolder, post: PostModel) {
        val b = holder.binding
        bindReaction(b.txtFire, "\uD83D\uDD25 ${post.fireCount}", post.fireReacted) {
            if (!post.fireReacted) {
                post.fireCount++
                post.fireReacted = true
                persist(post, holder.absoluteAdapterPosition, b.txtFire)
            }
        }
        bindReaction(b.txtLove, "\u2764\uFE0F ${post.loveCount}", post.loveReacted) {
            if (!post.loveReacted) {
                post.loveCount++
                post.loveReacted = true
                persist(post, holder.absoluteAdapterPosition, b.txtLove)
            }
        }
        bindReaction(b.txtLaugh, "\uD83D\uDE02 ${post.laughCount}", post.laughReacted) {
            if (!post.laughReacted) {
                post.laughCount++
                post.laughReacted = true
                persist(post, holder.absoluteAdapterPosition, b.txtLaugh)
            }
        }
        bindReaction(b.txtBroken, "\uD83D\uDC94 ${post.brokenCount}", post.brokenReacted) {
            if (!post.brokenReacted) {
                post.brokenCount++
                post.brokenReacted = true
                persist(post, holder.absoluteAdapterPosition, b.txtBroken)
            }
        }
        bindReaction(b.txtShock, "\uD83E\uDD2B ${post.shockCount}", post.shockReacted) {
            if (!post.shockReacted) {
                post.shockCount++
                post.shockReacted = true
                persist(post, holder.absoluteAdapterPosition, b.txtShock)
            }
        }
    }

    private fun bindVerdictVotes(holder: PostViewHolder, post: PostModel) {
        val b = holder.binding
        b.btnVoteV.text = "V · Me consta ${post.votesV}"
        b.btnVoteF.text = "F · Puro humo ${post.votesF}"
        b.btnVoteV.alpha = if (post.votedV) 1f else 0.82f
        b.btnVoteF.alpha = if (post.votedF) 1f else 0.82f
        b.btnVoteV.setOnClickListener {
            if (!post.votedV && !post.votedF) {
                post.votesV++
                post.votedV = true
                persist(post, holder.absoluteAdapterPosition, b.btnVoteV)
            }
        }
        b.btnVoteF.setOnClickListener {
            if (!post.votedV && !post.votedF) {
                post.votesF++
                post.votedF = true
                persist(post, holder.absoluteAdapterPosition, b.btnVoteF)
            }
        }
    }

    private fun bindThread(holder: PostViewHolder, post: PostModel) {
        val b = holder.binding
        val expanded = expandedPostId == post.id
        b.threadContainer.visibility = if (expanded) View.VISIBLE else View.GONE
        b.threadContainer.translationY = if (expanded) 0f else -12f
        b.threadContainer.alpha = if (expanded) 1f else 0f
        if (expanded) {
            b.threadContainer.alpha = 0f
            b.threadContainer.animate().translationY(0f).alpha(1f).setDuration(180).start()
        }

        if (b.recyclerComments.layoutManager == null) {
            b.recyclerComments.layoutManager = LinearLayoutManager(b.root.context)
        }
        b.recyclerComments.adapter = SimpleCommentAdapter(commentsFor(post.id))

        b.editReply.imeOptions = EditorInfo.IME_ACTION_SEND
        b.editReply.setSingleLine(true)
        b.editReply.setOnEditorActionListener { textView, actionId, event ->
            val isEnter = event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP
            val shouldSend = actionId == EditorInfo.IME_ACTION_SEND || isEnter
            if (shouldSend) {
                val reply = textView.text.toString().trim()
                if (reply.isNotEmpty()) {
                    dbHelper.insertComment(post.id, reply)
                    textView.text = null
                    b.recyclerComments.adapter = SimpleCommentAdapter(commentsFor(post.id))
                    animatePop(b.threadContainer)
                    onReactionChanged?.invoke()
                }
                true
            } else {
                false
            }
        }
    }

    private fun commentsFor(postId: Int): List<String> {
        val comments = dbHelper.getCommentsForPost(postId)
        return if (comments.isEmpty()) {
            listOf("Todavía nadie se atrevió a responder.")
        } else {
            comments.map { "Alguien respondió: $it" }
        }
    }

    private fun bindPoll(holder: PostViewHolder, post: PostModel, neonColor: Int) {
        val b = holder.binding
        b.pollGroup.visibility = if (post.isPoll) View.VISIBLE else View.GONE
        if (!post.isPoll) return

        val total = (post.pollVotesA + post.pollVotesB).coerceAtLeast(1)
        val percentA = post.pollVotesA * 100 / total
        val percentB = post.pollVotesB * 100 / total
        b.pollOptionA.text = "${post.pollOptionA} · $percentA%"
        b.pollOptionB.text = "${post.pollOptionB} · $percentB%"
        b.pollOptionA.setTextColor(if (post.pollVotesA >= post.pollVotesB && post.pollVoted) neonColor else Color.WHITE)
        b.pollOptionB.setTextColor(if (post.pollVotesB > post.pollVotesA && post.pollVoted) neonColor else Color.WHITE)
        animatePollProgress(b.pollProgressA, percentA, neonColor)
        animatePollProgress(b.pollProgressB, percentB, neonColor)

        b.pollOptionA.setOnClickListener {
            if (!post.pollVoted) {
                post.pollVotesA++
                post.pollVoted = true
                persist(post, holder.absoluteAdapterPosition, b.pollOptionA)
            }
        }
        b.pollOptionB.setOnClickListener {
            if (!post.pollVoted) {
                post.pollVotesB++
                post.pollVoted = true
                persist(post, holder.absoluteAdapterPosition, b.pollOptionB)
            }
        }
    }

    private fun animatePollProgress(progressBar: ProgressBar, target: Int, neonColor: Int) {
        progressBar.progressDrawable = progressBar.progressDrawable.mutate().apply {
            setTint(neonColor)
            alpha = 92
        }
        ObjectAnimator.ofInt(progressBar, "progress", progressBar.progress, target).apply {
            duration = 240
            start()
        }
    }

    private fun bindReaction(view: TextView, label: String, reacted: Boolean, onClick: () -> Unit) {
        view.text = label
        view.setBackgroundResource(if (reacted) R.drawable.reaction_chip_active else R.drawable.reaction_chip)
        view.setOnClickListener { onClick() }
    }

    private fun persist(post: PostModel, position: Int, view: View) {
        dbHelper.updatePostState(post)
        if (position != RecyclerView.NO_POSITION) notifyItemChanged(position)
        animatePop(view)
        onReactionChanged?.invoke()
    }

    private fun animatePop(view: View) {
        ObjectAnimator.ofFloat(view, "scaleX", 1f, 1.05f, 1f).apply { duration = 160 }.start()
        ObjectAnimator.ofFloat(view, "scaleY", 1f, 1.05f, 1f).apply { duration = 160 }.start()
    }

    private fun bindHeat(holder: PostViewHolder, post: PostModel) {
        val score = post.fireCount + post.loveCount + post.laughCount + post.brokenCount + post.shockCount
        val label = when {
            score >= 25 -> "\uD83D\uDD25 ardiendo"
            post.shockCount >= 8 -> "\uD83D\uDC40 todos están viendo esto"
            post.brokenCount >= 5 -> "\uD83D\uDC80 demasiado personal"
            score >= 12 -> "\u26A1 se está moviendo"
            else -> null
        }
        holder.binding.txtHeat.visibility = if (label == null) View.GONE else View.VISIBLE
        holder.binding.txtHeat.text = label.orEmpty()
        holder.binding.postRoot.elevation = if (label == null) 0f else 10f
    }

    private fun applyCategoryStroke(view: View, neonColor: Int) {
        val backgroundDrawable = view.background?.mutate() as? GradientDrawable ?: return
        val density = view.context.resources.displayMetrics.density
        backgroundDrawable.setStroke((1.5f * density).toInt(), neonColor)
    }

    private fun categoryColor(category: String?): Int {
        return when (canonicalCategory(category)) {
            CATEGORY_CONFESION -> Color.parseColor("#F05272")
            CATEGORY_RANDOM -> Color.parseColor("#FFCC00")
            CATEGORY_VI_ALGO -> Color.parseColor("#7DD3FC")
            CATEGORY_INDIRECTAS -> Color.parseColor("#E879F9")
            CATEGORY_FUNABLES -> Color.parseColor("#C084FC")
            CATEGORY_TEORIAS -> Color.parseColor("#A7F3D0")
            else -> Color.parseColor("#FF8A65")
        }
    }

    private fun formatTimeLeft(timestamp: Long): String {
        val lifetime = 48 * 60 * 60 * 1000L
        val remaining = max(0L, timestamp + lifetime - System.currentTimeMillis())
        val hours = remaining / (1000 * 60 * 60)
        val days = hours / 24
        val finalHours = hours % 24
        return if (days > 0) {
            "Desaparece en ${days}d ${finalHours}h"
        } else {
            val minutes = (remaining % (1000 * 60 * 60)) / (1000 * 60)
            "Desaparece en ${hours}h ${minutes}m"
        }
    }
}

private class SimpleCommentAdapter(private val comments: List<String>) :
    RecyclerView.Adapter<SimpleCommentAdapter.CommentViewHolder>() {

    class CommentViewHolder(val textView: TextView) : RecyclerView.ViewHolder(textView)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommentViewHolder {
        val textView = TextView(parent.context).apply {
            setTextColor(Color.parseColor("#8E8E93"))
            textSize = 13f
            setPadding(0, 6, 0, 6)
        }
        return CommentViewHolder(textView)
    }

    override fun onBindViewHolder(holder: CommentViewHolder, position: Int) {
        holder.textView.text = comments[position]
    }

    override fun getItemCount(): Int = comments.size
}
