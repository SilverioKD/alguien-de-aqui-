package com.alguiendeaqui.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.alguiendeaqui.app.databinding.ActivityOnboardingBinding

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private var candidateAlias: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (IdentityManager.hasIdentity(this)) {
            openHome()
            return
        }

        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        generateAlias()

        binding.btnGenerateAlias.setOnClickListener {
            generateAlias()
        }

        binding.btnEnter.setOnClickListener {
            IdentityManager.saveIdentity(this, candidateAlias)
            openHome()
        }
    }

    private fun generateAlias() {
        candidateAlias = IdentityManager.generateCandidate()
        binding.txtAlias.text = candidateAlias
    }

    private fun openHome() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
