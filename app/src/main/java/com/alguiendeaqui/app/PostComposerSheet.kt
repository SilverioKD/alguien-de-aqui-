package com.alguiendeaqui.app

import android.app.Activity
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import com.alguiendeaqui.app.databinding.BottomSheetCreatePostBinding
import com.google.android.material.bottomsheet.BottomSheetDialog

object PostComposerSheet {

    fun show(activity: Activity, onPostReady: (PostModel) -> Unit) {
        val dialog = BottomSheetDialog(activity)
        val binding = BottomSheetCreatePostBinding.inflate(activity.layoutInflater)

        var selectedCategory = CATEGORY_CHISME
        val placeholders = listOf(
            "Suelta el chisme sin decir nombres...",
            "¿Qué pasó en los pasillos hoy?",
            "Hoy nadie quiso quemar a nadie... todavía.",
            "Algo esconden. Tú decides si lo cuentas.",
            "Una indirecta elegante también cuenta."
        )
        binding.editPost.hint = placeholders.random()

        fun updateCategoryUi() {
            val options = listOf(
                binding.catChisme to CATEGORY_CHISME,
                binding.catConfesion to CATEGORY_CONFESION,
                binding.catRandom to CATEGORY_RANDOM,
                binding.catViAlgo to CATEGORY_VI_ALGO,
                binding.catIndirectas to CATEGORY_INDIRECTAS,
                binding.catFunables to CATEGORY_FUNABLES,
                binding.catTeorias to CATEGORY_TEORIAS
            )
            options.forEach { (view, category) ->
                view.alpha = if (selectedCategory == category) 1f else 0.45f
            }
        }

        binding.editPost.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                binding.txtCounter.text = "${s?.length ?: 0}/180"
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        binding.checkPoll.setOnCheckedChangeListener { _, isChecked ->
            binding.pollOptionsGroup.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

        binding.catChisme.setOnClickListener {
            selectedCategory = CATEGORY_CHISME
            updateCategoryUi()
        }
        binding.catConfesion.setOnClickListener {
            selectedCategory = CATEGORY_CONFESION
            updateCategoryUi()
        }
        binding.catRandom.setOnClickListener {
            selectedCategory = CATEGORY_RANDOM
            updateCategoryUi()
        }
        binding.catViAlgo.setOnClickListener {
            selectedCategory = CATEGORY_VI_ALGO
            updateCategoryUi()
        }
        binding.catIndirectas.setOnClickListener {
            selectedCategory = CATEGORY_INDIRECTAS
            updateCategoryUi()
        }
        binding.catFunables.setOnClickListener {
            selectedCategory = CATEGORY_FUNABLES
            updateCategoryUi()
        }
        binding.catTeorias.setOnClickListener {
            selectedCategory = CATEGORY_TEORIAS
            updateCategoryUi()
        }

        binding.btnPublish.setOnClickListener {
            val content = binding.editPost.text.toString().trim()
            val isPoll = binding.checkPoll.isChecked
            val optionA = binding.editPollA.text.toString().trim().ifBlank { "Sí" }
            val optionB = binding.editPollB.text.toString().trim().ifBlank { "No" }

            if (content.length < 8) {
                binding.editPost.error = "Cuenta un poquito más."
                return@setOnClickListener
            }

            onPostReady(
                PostModel(
                    content = content,
                    category = selectedCategory,
                    careerTag = binding.editCareer.text.toString().trim(),
                    isPoll = isPoll,
                    pollOptionA = optionA,
                    pollOptionB = optionB,
                    fireCount = 0,
                    loveCount = 0,
                    laughCount = 0,
                    brokenCount = 0,
                    shockCount = 0
                )
            )
            dialog.dismiss()
        }

        updateCategoryUi()
        dialog.setContentView(binding.root)
        dialog.show()
    }
}
