package com.alguiendeaqui.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.alguiendeaqui.app.databinding.FragmentProfileBinding

class ProfileFragment : Fragment(), RefreshableScreen {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var dbHelper: DatabaseHelper

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        dbHelper = DatabaseHelper(requireContext())
        refreshContent()
    }

    override fun onResume() {
        super.onResume()
        if (::dbHelper.isInitialized) refreshContent()
    }

    override fun refreshContent() {
        val posts = dbHelper.getAllPosts()
        val alias = IdentityManager.displayAlias(requireContext(), posts.size)
        val reactionsGiven = posts.sumOf { post ->
            listOf(
                post.fireReacted,
                post.loveReacted,
                post.laughReacted,
                post.brokenReacted,
                post.shockReacted,
                post.votedV,
                post.votedF,
                post.pollVoted
            ).count { it }
        }
        val reactionsReceived = posts.sumOf {
            it.fireCount + it.loveCount + it.laughCount + it.brokenCount + it.shockCount + it.votesV + it.votesF
        }

        binding.txtAlias.text = alias
        binding.txtAliasInitial.text = alias.first().toString()
        binding.txtIdentityHint.text = "Reconocible sin ser identificable.\n${IdentityManager.rotationHint(requireContext())}"
        binding.txtPostsMade.text = "${posts.size}\npublicaciones"
        binding.txtReactionsGiven.text = "$reactionsGiven\ninteracciones"
        binding.txtStats.text = buildString {
            append("Reacciones acumuladas: $reactionsReceived\n")
            append("Publicación más intensa: ${posts.maxOfOrNull { it.fireCount + it.loveCount + it.laughCount + it.brokenCount + it.shockCount } ?: 0}\n")
            append("Mayoría V/F: ${posts.sumOf { it.votesV }} V · ${posts.sumOf { it.votesF }} F\n")
            append("Estado: invisible, pero presente.")
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
