package com.alguiendeaqui.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SearchView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.alguiendeaqui.app.databinding.FragmentHomeBinding

class HomeFragment : Fragment(), RefreshableScreen {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var adapter: PostAdapter
    private val allPosts = mutableListOf<PostModel>()
    private var query = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        dbHelper = DatabaseHelper(requireContext())
        adapter = PostAdapter(emptyList(), dbHelper, onReactionChanged = {
            refreshContent()
        }, onThreadStateChanged = { expanded ->
            binding.dimOverlay.visibility = View.GONE
            binding.recyclerPosts.animate()
                .alpha(if (expanded) 0.9f else 1f)
                .setDuration(160)
                .start()
        })

        binding.recyclerPosts.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerPosts.adapter = adapter
        binding.dimOverlay.visibility = View.GONE
        tintSearchView(binding.searchCareer)

        binding.searchCareer.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = true

            override fun onQueryTextChange(newText: String?): Boolean {
                query = newText.orEmpty()
                applyFilter()
                return true
            }
        })

        refreshContent()
    }

    override fun onResume() {
        super.onResume()
        if (::dbHelper.isInitialized) refreshContent()
    }

    override fun refreshContent() {
        dbHelper.deleteOldPosts()
        allPosts.clear()
        allPosts.addAll(dbHelper.getAllPosts())
        binding.txtActivityPhrase.text = activityPhrase()
        applyFilter()
    }

    private fun applyFilter() {
        val filtered = if (query.isBlank()) {
            allPosts
        } else {
            allPosts.filter { post ->
                post.content.contains(query, ignoreCase = true) ||
                    post.careerTag.contains(query, ignoreCase = true) ||
                    categoryLabel(post.category).contains(query, ignoreCase = true)
            }
        }
        adapter.submitPosts(filtered)
        binding.txtEmptyState.text = if (query.isBlank()) {
            "Hoy nadie quiso quemar a nadie... todavia."
        } else {
            "No hay secretos con esa pista."
        }
        binding.txtEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun activityPhrase(): String {
        val totalReactions = allPosts.sumOf {
            it.fireCount + it.loveCount + it.laughCount + it.brokenCount + it.shockCount
        }
        val latest = allPosts.maxByOrNull { it.timestamp }
        return when {
            totalReactions >= 3 -> "$totalReactions personas reaccionaron hace un momento."
            latest != null && System.currentTimeMillis() - latest.timestamp < 20 * 60 * 1000L ->
                "Alguien acaba de confesar algo..."
            allPosts.any { it.fireCount + it.shockCount >= 5 } -> "Hoy la gente anda muy intensa."
            allPosts.size >= 5 -> "Demasiados secretos por aqui."
            else -> "Demasiados secretos por aqui."
        }
    }

    private fun tintSearchView(view: View) {
        if (view is TextView) {
            view.setTextColor(ContextCompat.getColor(requireContext(), R.color.app_white))
            view.setHintTextColor(ContextCompat.getColor(requireContext(), R.color.app_secondary))
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                tintSearchView(view.getChildAt(index))
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
