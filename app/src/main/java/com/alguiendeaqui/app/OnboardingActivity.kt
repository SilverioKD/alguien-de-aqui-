package com.alguiendeaqui.app

import android.content.Intent
import android.os.Bundle
import android.text.Html
import android.view.LayoutInflater
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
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

        val termsHtml = "Acepto los <font color='#7DD3FC'><b>Términos</b></font> y la <font color='#7DD3FC'><b>Privacidad</b></font>."
        binding.txtViewTerms.text = Html.fromHtml(termsHtml, Html.FROM_HTML_MODE_LEGACY)

        generateAlias()

        binding.btnGenerateAlias.setOnClickListener { generateAlias() }
        binding.txtViewTerms.setOnClickListener { showTermsDialog() }

        binding.btnEnter.setOnClickListener {
            val pass = binding.editPassword.text.toString()

            if (pass.isEmpty()) {
                Toast.makeText(this, "Escribe una contraseña", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (binding.checkTerms.isChecked) {
                IdentityManager.saveIdentity(this, candidateAlias)
                val role = if (pass == "1234") "admin" else "user"
                getSharedPreferences("user_prefs", MODE_PRIVATE).edit().apply {
                    putString("user_pass", pass)
                    putString("user_role", role)
                    apply()
                }
                Toast.makeText(this, "Bienvenido, eres $role", Toast.LENGTH_SHORT).show()
                openHome()
            } else {
                Toast.makeText(this, "Acepta los términos", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun generateAlias() {
        candidateAlias = IdentityManager.generateCandidate()
        binding.txtAlias.text = candidateAlias
    }

    private fun showTermsDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_terms, null)
        val contentTextView = dialogView.findViewById<TextView>(R.id.txtTermsContent)
        val acceptButton = dialogView.findViewById<Button>(R.id.btnAcceptTerms)

        if (contentTextView == null || acceptButton == null) return

        // TUS NORMAS COMPLETAS
        contentTextView.text = "Bienvenido a alguien de aquí.\n\n" +
                "1. Esta es una red social anónima.\n\n" +
                "2. Responsabilidad Exclusiva del Usuario:\n" +
                "• Contenido generado por el usuario: Cada individuo es el único y absoluto responsable del contenido, comentarios, chismes, imágenes, enlaces o cualquier otra información que publique, comparta o transmita a través de la aplicación.\n" +
                "• Consecuencias legales: El usuario asume toda la responsabilidad civil, penal o administrativa que pueda derivarse de sus publicaciones, liberando a la aplicación de cualquier reclamo por difamación, calumnia, falsedad o violación a la privacidad de terceros.\n\n" +
                "3. Deslinde de Responsabilidad de los Administradores:\n" +
                "• Sin respaldo de opiniones: Los administradores, desarrolladores y creadores de ALGUIEN DE AQUI no se hacen responsables, bajo ninguna circunstancia, por las opiniones, afirmaciones o veracidad del contenido publicado por los usuarios.\n" +
                "• Naturaleza de intermediario: La aplicación actúa únicamente como un medio técnico de entretenimiento y transmisión de datos (foro público), y no suscribe, edita ni valida de forma previa el contenido de los usuarios.\n" +
                "• Fallas o disponibilidad: No garantizamos que el servicio sea ininterrumpido ni nos hacemos responsables por la pérdida de datos o mal funcionamiento del sistema.\n\n" +
                "4. Normas de Convivencia y Contenido Prohibido:\n" +
                "Aunque los usuarios son responsables de lo que publican, para mantener una comunidad segura, queda estrictamente prohibido compartir:\n" +
                "• Información confidencial o datos personales sensibles de terceros (números telefónicos, direcciones reales, datos bancarios, etc.).\n" +
                "• Material pornográfico, explícito o que vulnere la integridad de menores de edad.\n" +
                "• Contenido que infrinja derechos de autor o propiedad intelectual.\n\n" +
                "5. Moderación y Reportes:\n" +
                "• Botón de reporte: La aplicación pondrá a disposición de la comunidad herramientas para reportar contenido inapropiado o que vulnere estas normas.\n" +
                "• Facultad de eliminación: Los administradores se reservan el derecho unilateral de eliminar cualquier publicación, suspender o banear definitivamente cuentas de usuarios que violen de forma reiterada estos términos, sin necesidad de previo aviso ni derecho a compensación.\n\n" +
                "Al usar la app, aceptas que tu actividad es responsabilidad tuya."

        val builder = AlertDialog.Builder(this)
        builder.setView(dialogView)
        val dialog = builder.create()

        // Fondo oscuro semi-transparente para resaltar el texto del diálogo
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setDimAmount(0.85f) // Oscurece más el fondo de la app para que el diálogo brille

        acceptButton.setOnClickListener {
            binding.checkTerms.isChecked = true
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun openHome() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}