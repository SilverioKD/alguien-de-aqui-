package com.alguiendeaqui.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.alguiendeaqui.app.databinding.FragmentTrendsBinding

class TrendsFragment : Fragment(), RefreshableScreen {

    private var _binding: FragmentTrendsBinding? = null
    private val binding get() = _binding!!
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var adapter: PostAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTrendsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        dbHelper = DatabaseHelper(requireContext())
        adapter = PostAdapter(emptyList(), dbHelper)
        binding.recyclerTrends.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerTrends.adapter = adapter
        refreshContent()
    }

    override fun refreshContent() {
        dbHelper.deleteOldPosts()
        adapter.submitPosts(
            dbHelper.getAllPosts().sortedByDescending {
                it.fireCount + it.loveCount + it.laughCount + it.brokenCount + it.shockCount + it.votesV + it.votesF
            }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
