package com.gustavofraga.tapcontact

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.nfc.NfcAdapter
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 9, 9)
    private val panel = Color.rgb(25, 25, 25)
    private val red = Color.rgb(227, 38, 54)
    private val muted = Color.rgb(165, 165, 165)
    private val prefs by lazy { getSharedPreferences("profile", Context.MODE_PRIVATE) }
    private var contactName = ""
    private var contactPhone = ""
    private lateinit var nameView: TextView
    private lateinit var phoneView: TextView
    private lateinit var nfcView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        contactName = prefs.getString("name", "").orEmpty()
        contactPhone = prefs.getString("phone", "").orEmpty()
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        refreshNfc()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(34), dp(22), dp(24))
        }
        scroll.addView(root)

        root.addView(label("●  TapContact", 30f, Color.WHITE, true), match())
        root.addView(label("SEU CONTATO A UM TOQUE DE DISTÂNCIA", 11f, muted).apply {
            gravity = Gravity.CENTER
            letterSpacing = .08f
        }, margins(top = 8, bottom = 28))

        val nfcCard = card().apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(26), dp(18), dp(26))
        }
        nfcCard.addView(label("◉", 54f, red, true).apply { gravity = Gravity.CENTER })
        nfcCard.addView(label("Pronto para conectar", 21f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
        }, margins(top = 8))
        nfcView = label("Verificando NFC…", 14f, muted).apply { gravity = Gravity.CENTER }
        nfcCard.addView(nfcView, margins(top = 9))
        nfcCard.addView(label(
            "Configure seu cartão uma vez. O compartilhamento por aproximação será ativado nas próximas versões.",
            13f, muted
        ).apply { gravity = Gravity.CENTER }, margins(top = 14))
        root.addView(nfcCard, match())

        root.addView(label("MEU CARTÃO", 12f, red, true), margins(top = 28, bottom = 10))
        val profileCard = card().apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        nameView = label("", 20f, Color.WHITE, true)
        phoneView = label("", 15f, muted)
        profileCard.addView(nameView)
        profileCard.addView(phoneView, margins(top = 7))
        root.addView(profileCard, match())

        val edit = Button(this).apply {
            text = "EDITAR MEU CONTATO"
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.WHITE)
            background = rounded(red, 14)
            setOnClickListener { editContact() }
        }
        root.addView(edit, margins(top = 16).apply { height = dp(54) })
        root.addView(label(
            "O NFC precisa estar disponível e ligado no aparelho. Esta versão ainda não transmite contatos.",
            12f, muted
        ), margins(top = 16))

        root.addView(label("Desenvolvido por Gustavo Fraga", 12f, muted).apply {
            gravity = Gravity.CENTER
        }, margins(top = 34))
        setContentView(scroll)
        refreshProfile()
    }

    private fun editContact() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val name = EditText(this).apply {
            hint = "Seu nome"
            setSingleLine(true)
            setText(contactName)
        }
        val phone = EditText(this).apply {
            hint = "Telefone com DDD"
            inputType = InputType.TYPE_CLASS_PHONE
            setText(contactPhone)
        }
        form.addView(name)
        form.addView(phone)
        AlertDialog.Builder(this)
            .setTitle("Meu contato")
            .setView(form)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar") { _, _ ->
                contactName = name.text.toString().trim()
                contactPhone = phone.text.toString().trim()
                prefs.edit().putString("name", contactName)
                    .putString("phone", contactPhone).apply()
                refreshProfile()
            }
            .show()
    }

    private fun refreshProfile() {
        if (!::nameView.isInitialized) return
        nameView.text = contactName.ifBlank { "Seu nome ainda não foi definido" }
        phoneView.text = contactPhone.ifBlank { "Adicione seu número de telefone" }
    }

    private fun refreshNfc() {
        if (!::nfcView.isInitialized) return
        val adapter = NfcAdapter.getDefaultAdapter(this)
        nfcView.text = when {
            adapter == null -> "Este aparelho não possui NFC."
            !adapter.isEnabled -> "NFC encontrado, mas está desligado."
            else -> "NFC disponível neste aparelho."
        }
    }

    private fun card() = LinearLayout(this).apply {
        background = rounded(panel, 20)
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun match() = LinearLayout.LayoutParams(-1, -2)
    private fun margins(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        }
}
