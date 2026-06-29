package com.alguiendeaqui.app

import android.animation.ObjectAnimator
import android.graphics.drawable.GradientDrawable
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.toColorInt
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

        b.btnReport.setOnClickListener {
            showReportMenu(holder.itemView.context, holder.bindingAdapterPosition)
        }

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
        notifyDataSetChanged()
    }

    private fun bindReactions(holder: PostViewHolder, post: PostModel) {
        val b = holder.binding
        bindReaction(b.txtFire, "🔥 ${post.fireCount}", post.fireReacted) { handleReactionClick(post, holder, "fire") }
        bindReaction(b.txtLove, "❤️ ${post.loveCount}", post.loveReacted) { handleReactionClick(post, holder, "love") }
        bindReaction(b.txtLaugh, "😂 ${post.laughCount}", post.laughReacted) { handleReactionClick(post, holder, "laugh") }
        bindReaction(b.txtBroken, "💔 ${post.brokenCount}", post.brokenReacted) { handleReactionClick(post, holder, "broken") }
        bindReaction(b.txtShock, "🤫 ${post.shockCount}", post.shockReacted) { handleReactionClick(post, holder, "shock") }
    }

    private fun handleReactionClick(post: PostModel, holder: PostViewHolder, type: String) {
        val wasReacted = when (type) {
            "fire" -> post.fireReacted
            "love" -> post.loveReacted
            "laugh" -> post.laughReacted
            "broken" -> post.brokenReacted
            "shock" -> post.shockReacted
            else -> false
        }

        if (post.fireReacted) { post.fireCount = (post.fireCount - 1).coerceAtLeast(0); post.fireReacted = false }
        if (post.loveReacted) { post.loveCount = (post.loveCount - 1).coerceAtLeast(0); post.loveReacted = false }
        if (post.laughReacted) { post.laughCount = (post.laughCount - 1).coerceAtLeast(0); post.laughReacted = false }
        if (post.brokenReacted) { post.brokenCount = (post.brokenCount - 1).coerceAtLeast(0); post.brokenReacted = false }
        if (post.shockReacted) { post.shockCount = (post.shockCount - 1).coerceAtLeast(0); post.shockReacted = false }

        if (!wasReacted) {
            when (type) {
                "fire" -> { post.fireCount++; post.fireReacted = true }
                "love" -> { post.loveCount++; post.loveReacted = true }
                "laugh" -> { post.laughCount++; post.laughReacted = true }
                "broken" -> { post.brokenCount++; post.brokenReacted = true }
                "shock" -> { post.shockCount++; post.shockReacted = true }
            }
        }
        persist(post, holder.bindingAdapterPosition, holder.binding.root)
    }

    private fun showReportMenu(context: android.content.Context, position: Int) {
        val options = arrayOf("🚫 Odio", "📱 Acoso", "🔞 Inapropiado", "⚠️ Spam")
        AlertDialog.Builder(context)
            .setTitle("Reportar secreto")
            .setItems(options) { _, which -> confirmReport(context, position, options[which]) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmReport(context: android.content.Context, position: Int, reason: String) {
        val prefs = context.getSharedPreferences("user_prefs", android.content.Context.MODE_PRIVATE)
        val role = prefs.getString("user_role", "user")
        val isAdmin = role == "admin"

        val title = if (isAdmin) "🛠 MODERACIÓN: ¿Borrar?" else "¿Ocultar publicación?"
        val btn = if (isAdmin) "BORRAR PARA TODOS" else "Reportar y Ocultar"

        AlertDialog.Builder(context)
            .setTitle(title)
            .setMessage("Motivo: $reason")
            .setPositiveButton(btn) { _, _ ->
                if (position != RecyclerView.NO_POSITION && position < posts.size) {
                    posts.removeAt(position)
                    notifyItemRemoved(position)
                    Toast.makeText(context, "Acción realizada con éxito.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cerrar", null)
            .show()
    }

    private fun persist(post: PostModel, position: Int, view: View) {
        dbHelper.updatePostState(post)
        if (position != RecyclerView.NO_POSITION) notifyItemChanged(position)
        animatePop(view)
        onReactionChanged?.invoke()
    }

    private fun bindVerdictVotes(holder: PostViewHolder, post: PostModel) {
        val b = holder.binding
        b.btnVoteV.text = "V · Me consta ${post.votesV}"
        b.btnVoteF.text = "F · Puro humo ${post.votesF}"
        b.btnVoteV.alpha = if (post.votedV) 1f else 0.82f
        b.btnVoteF.alpha = if (post.votedF) 1f else 0.82f
        b.btnVoteV.setOnClickListener {
            if (!post.votedV && !post.votedF) {
                post.votesV++; post.votedV = true
                persist(post, holder.bindingAdapterPosition, b.btnVoteV)
            }
        }
        b.btnVoteF.setOnClickListener {
            if (!post.votedV && !post.votedF) {
                post.votesF++; post.votedF = true
                persist(post, holder.bindingAdapterPosition, b.btnVoteF)
            }
        }
    }

    private fun bindThread(holder: PostViewHolder, post: PostModel) {
        val b = holder.binding
        val expanded = expandedPostId == post.id
        b.threadContainer.visibility = if (expanded) View.VISIBLE else View.GONE
        if (expanded) {
            if (b.recyclerComments.layoutManager == null) b.recyclerComments.layoutManager = LinearLayoutManager(b.root.context)
            b.recyclerComments.adapter = SimpleCommentAdapter(dbHelper.getCommentsForPost(post.id))
        }
        b.editReply.setOnEditorActionListener { textView, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEND || (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP)) {
                val reply = textView.text.toString().trim()
                if (reply.isNotEmpty()) {
                    dbHelper.insertComment(post.id, reply)
                    textView.text = null
                    b.recyclerComments.adapter = SimpleCommentAdapter(dbHelper.getCommentsForPost(post.id))
                    onReactionChanged?.invoke()
                }
                true
            } else false
        }
    }

    private fun bindPoll(holder: PostViewHolder, post: PostModel, neonColor: Int) {
        val b = holder.binding
        b.pollGroup.visibility = if (post.isPoll) View.VISIBLE else View.GONE
        if (!post.isPoll) return
        val total = (post.pollVotesA + post.pollVotesB).coerceAtLeast(1)
        b.pollOptionA.text = "${post.pollOptionA} · ${post.pollVotesA * 100 / total}%"
        b.pollOptionB.text = "${post.pollOptionB} · ${post.pollVotesB * 100 / total}%"
        animatePollProgress(b.pollProgressA, post.pollVotesA * 100 / total, neonColor)
        animatePollProgress(b.pollProgressB, post.pollVotesB * 100 / total, neonColor)
        b.pollOptionA.setOnClickListener { if (!post.pollVoted) { post.pollVotesA++; post.pollVoted = true; persist(post, holder.bindingAdapterPosition, b.pollOptionA) } }
        b.pollOptionB.setOnClickListener { if (!post.pollVoted) { post.pollVotesB++; post.pollVoted = true; persist(post, holder.bindingAdapterPosition, b.pollOptionB) } }
    }

    private fun animatePollProgress(pb: ProgressBar, target: Int, color: Int) {
        pb.progressDrawable = pb.progressDrawable.mutate().apply { setTint(color); alpha = 92 }
        ObjectAnimator.ofInt(pb, "progress", pb.progress, target).apply { duration = 240 }.start()
    }

    private fun bindReaction(view: TextView, label: String, reacted: Boolean, onClick: () -> Unit) {
        view.text = label
        view.setBackgroundResource(if (reacted) R.drawable.reaction_chip_active else R.drawable.reaction_chip)
        view.setOnClickListener { onClick() }
    }

    private fun animatePop(view: View) {
        ObjectAnimator.ofFloat(view, "scaleX", 1f, 1.05f, 1f).apply { duration = 160 }.start()
        ObjectAnimator.ofFloat(view, "scaleY", 1f, 1.05f, 1f).apply { duration = 160 }.start()
    }

    private fun bindHeat(holder: PostViewHolder, post: PostModel) {
        val score = post.fireCount + post.loveCount + post.laughCount + post.brokenCount + post.shockCount
        val label = when {
            score >= 25 -> "🔥 ardiendo"
            post.shockCount >= 8 -> "👀 todos están viendo esto"
            post.brokenCount >= 5 -> "💀 demasiado personal"
            score >= 12 -> "⚡ se está moviendo"
            else -> null
        }
        holder.binding.txtHeat.visibility = if (label == null) View.GONE else View.VISIBLE
        holder.binding.txtHeat.text = label.orEmpty()
    }

    private fun applyCategoryStroke(view: View, color: Int) {
        val bg = view.background?.mutate() as? GradientDrawable ?: return
        bg.setStroke((1.5f * view.context.resources.displayMetrics.density).toInt(), color)
    }

    private fun categoryColor(cat: String?): Int {
        return when (canonicalCategory(cat)) {
            CATEGORY_CONFESION -> "#F05272".toColorInt()
            CATEGORY_RANDOM -> "#FFCC00".toColorInt()
            CATEGORY_VI_ALGO -> "#7DD3FC".toColorInt()
            CATEGORY_INDIRECTAS -> "#E879F9".toColorInt()
            CATEGORY_FUNABLES -> "#C084FC".toColorInt()
            CATEGORY_TEORIAS -> "#A7F3D0".toColorInt()
            else -> "#FF8A65".toColorInt()
        }
    }

    private fun formatTimeLeft(t: Long): String {
        val rem = max(0L, t + (48 * 60 * 60 * 1000L) - System.currentTimeMillis())
        val h = rem / (1000 * 60 * 60)
        return if (h > 24) "Desaparece en ${h / 24}d ${h % 24}h" else "Desaparece en ${h}h ${(rem % (1000 * 60 * 60)) / (1000 * 60)}m"
    }
}

private class SimpleCommentAdapter(private val comments: List<String>) : RecyclerView.Adapter<SimpleCommentAdapter.CommentViewHolder>() {
    class CommentViewHolder(val textView: TextView) : RecyclerView.ViewHolder(textView)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommentViewHolder {
        val tv = TextView(parent.context).apply { setTextColor("#8E8E93".toColorInt()); textSize = 13f; setPadding(0, 6, 0, 6) }
        return CommentViewHolder(tv)
    }
    override fun onBindViewHolder(h: CommentViewHolder, p: Int) {
        val text = comments[p]
        h.textView.text = if (text.startsWith("Alguien respondió:")) text else "Alguien respondió: $text"
    }
    override fun getItemCount(): Int = comments.size
}