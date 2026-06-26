package com.alguiendeaqui.app

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.alguiendeaqui.app.databinding.FragmentNotificationsBinding

class NotificationFragment : Fragment() {

    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        requireContext().getSharedPreferences("notifications", Context.MODE_PRIVATE)
            .let { prefs ->
                prefs.edit()
                    .putInt("last_seen_score", prefs.getInt("latest_score", 0))
            }
            .putBoolean("has_new_notifications", false)
            .apply()

        binding.txtNotifications.text =
            "Buzón\n\nAquí aparecerán respuestas, votos y movimiento en tus publicaciones."
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
