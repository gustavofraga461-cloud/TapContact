package com.gustavofraga.tapcontact

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.os.Bundle
import android.provider.ContactsContract
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import java.nio.charset.Charset

class MainActivity : Activity(), NfcAdapter.ReaderCallback {
    private val bg = Color.rgb(8, 8, 10)
    private val panel = Color.rgb(25, 22, 25)
    private val red = Color.rgb(235, 24, 53)
    private val muted = Color.rgb(175, 170, 178)
    private val white = Color.WHITE
    private val prefs by lazy { getSharedPreferences("profile", Context.MODE_PRIVATE) }
    private var contactName = ""
    private var contactPhone = ""
    private var nfcAdapter: NfcAdapter? = null
    private lateinit var nameView: TextView
    private lateinit var phoneView: TextView
    private lateinit var nfcView: TextView
    private lateinit var receiveButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        contactName = prefs.getString("name", "").orEmpty()
        contactPhone = prefs.getString("phone", "").orEmpty()
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        refreshNfc()
    }

    override fun onPause() {
        disableReader()
        super.onPause()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(bg); isFillViewport = true }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(26))
        }
        scroll.addView(root)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = ImageView(this).apply {
            setImageResource(com.gustavofraga.tapcontact.R.drawable.tapcontact_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(58), dp(58)))
        val brandCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val brand = label("TapContact", 27f, white, true)
        brandCol.addView(brand)
        brandCol.addView(label("SEU CONTATO A UM TOQUE", 10f, muted, true))
        header.addView(brandCol, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(label("●", 16f, red, true))
        root.addView(header, match())

        val hero = card().apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(24), dp(20), dp(22))
        }
        hero.addView(label("◉", 54f, red, true).apply { gravity = Gravity.CENTER })
        hero.addView(label("Aproxime e compartilhe", 22f, white, true).apply {
            gravity = Gravity.CENTER
        }, margins(top = 8))
        nfcView = label("Verificando NFC…", 14f, muted).apply { gravity = Gravity.CENTER }
        hero.addView(nfcView, margins(top = 8))
        hero.addView(label(
            "Seu cartão fica disponível para leitura NFC com a tela ligada e o aparelho desbloqueado.",
            13f, muted
        ).apply { gravity = Gravity.CENTER }, margins(top = 12))
        root.addView(hero, margins(top = 22))

        root.addView(label("MEU CARTÃO DIGITAL", 12f, red, true), margins(top = 24, bottom = 10))
        val profileCard = card().apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        val avatar = TextView(this).apply {
            text = "GF"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(red, Color.rgb(100, 0, 20))
            ).apply { shape = GradientDrawable.OVAL }
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(avatar, LinearLayout.LayoutParams(dp(62), dp(62)))
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        nameView = label("", 20f, white, true)
        phoneView = label("", 15f, muted)
        details.addView(nameView)
        details.addView(phoneView, margins(top = 5))
        top.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
        profileCard.addView(top)
        profileCard.addView(label("CARTÃO PESSOAL  •  NFC", 10f, red, true), margins(top = 16))
        root.addView(profileCard, match())

        val edit = actionButton("✎   EDITAR MEU CONTATO", red, white) { editContact() }
        root.addView(edit, margins(top = 14).apply { height = dp(54) })

        receiveButton = actionButton("◉   RECEBER CONTATO POR NFC", Color.rgb(42, 35, 40), white) {
            enableReader()
        }
        root.addView(receiveButton, margins(top = 10).apply { height = dp(54) })

        val note = card().apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
        }
        note.addView(label("COMO FUNCIONA", 12f, red, true))
        note.addView(label(
            "Para enviar: basta deixar este app instalado, NFC ligado e tela desbloqueada. Para receber, abra o TapContact e toque em “Receber contato” antes de aproximar.",
            13f, muted
        ), margins(top = 7))
        root.addView(note, margins(top = 18))

        root.addView(label("Desenvolvido por Gustavo Fraga", 12f, muted).apply {
            gravity = Gravity.CENTER
        }, margins(top = 28))
        setContentView(scroll)
        refreshProfile()
    }

    private fun enableReader() {
        val adapter = nfcAdapter
        if (adapter == null) {
            showMessage("Este aparelho não possui NFC.")
            return
        }
        if (!adapter.isEnabled) {
            showMessage("Ative o NFC nas configurações rápidas do Android e tente novamente.")
            return
        }
        try {
            adapter.enableReaderMode(
                this, this,
                NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
                null
            )
            nfcView.text = "Modo receber ativo. Aproxime o outro celular."
            receiveButton.text = "AGUARDANDO OUTRO CELULAR…"
        } catch (e: Exception) {
            showMessage("Não foi possível iniciar a leitura NFC: ${e.localizedMessage}")
        }
    }

    private fun disableReader() {
        try { nfcAdapter?.disableReaderMode(this) } catch (_: Exception) {}
    }

    override fun onTagDiscovered(tag: Tag) {
        val iso = IsoDep.get(tag) ?: run {
            runOnUiThread { showMessage("Dispositivo incompatível. Tente aproximar novamente.") }
            return
        }
        try {
            iso.connect()
            iso.timeout = 5000
            val aid = byteArrayOf(0xF0.toByte(), 0x01, 0x02, 0x03, 0x04, 0x05, 0x06)
            val select = byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, aid.size.toByte()) + aid
            val selectResponse = iso.transceive(select)
            if (!endsOk(selectResponse)) throw IllegalStateException("O outro aparelho não respondeu como TapContact.")
            val out = java.io.ByteArrayOutputStream()
            var offset = 0
            while (offset < 4096) {
                val command = byteArrayOf(
                    0x80.toByte(), 0xCA.toByte(),
                    ((offset shr 8) and 0xFF).toByte(),
                    (offset and 0xFF).toByte(), 0x00
                )
                val response = iso.transceive(command)
                if (!endsOk(response)) throw IllegalStateException("Não foi possível ler o cartão de contato.")
                val payload = response.copyOfRange(0, response.size - 2)
                if (payload.isEmpty()) break
                out.write(payload)
                offset += payload.size
                if (payload.size < 220) break
            }
            val vcard = String(out.toByteArray(), Charset.forName("UTF-8"))
            val name = Regex("(?im)^FN:(.*)$").find(vcard)?.groupValues?.get(1)?.trim().orEmpty()
            val phone = Regex("(?im)^TEL[^:]*:(.*)$").find(vcard)?.groupValues?.get(1)?.trim().orEmpty()
            if (name.isBlank() || phone.isBlank()) throw IllegalStateException("O cartão recebido está incompleto.")
            runOnUiThread { showReceivedContact(name, phone) }
        } catch (e: Exception) {
            runOnUiThread { showMessage(e.localizedMessage ?: "Falha na comunicação NFC.") }
        } finally {
            try { iso.close() } catch (_: Exception) {}
            runOnUiThread {
                disableReader()
                receiveButton.text = "◉   RECEBER CONTATO POR NFC"
                refreshNfc()
            }
        }
    }

    private fun showReceivedContact(name: String, phone: String) {
        AlertDialog.Builder(this)
            .setTitle("Contato recebido!")
            .setMessage("$name\n$phone")
            .setNegativeButton("Fechar", null)
            .setPositiveButton("Salvar na agenda") { _, _ ->
                val intent = Intent(Intent.ACTION_INSERT).apply {
                    type = ContactsContract.Contacts.CONTENT_TYPE
                    putExtra(ContactsContract.Intents.Insert.NAME, name)
                    putExtra(ContactsContract.Intents.Insert.PHONE, phone)
                    putExtra(ContactsContract.Intents.Insert.PHONE_TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                }
                startActivity(intent)
            }
            .show()
    }

    private fun endsOk(data: ByteArray) =
        data.size >= 2 && data[data.size - 2] == 0x90.toByte() && data.last() == 0x00.toByte()

    private fun editContact() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val name = EditText(this).apply { hint = "Seu nome"; setSingleLine(true); setText(contactName) }
        val phone = EditText(this).apply {
            hint = "Telefone com DDD"
            inputType = InputType.TYPE_CLASS_PHONE
            setText(contactPhone)
        }
        form.addView(name)
        form.addView(phone)
        AlertDialog.Builder(this).setTitle("Meu cartão TapContact").setView(form)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar") { _, _ ->
                contactName = name.text.toString().trim()
                contactPhone = phone.text.toString().trim()
                prefs.edit().putString("name", contactName).putString("phone", contactPhone).apply()
                refreshProfile()
            }.show()
    }

    private fun refreshProfile() {
        if (!::nameView.isInitialized) return
        nameView.text = contactName.ifBlank { "Seu nome ainda não foi definido" }
        phoneView.text = contactPhone.ifBlank { "Adicione seu telefone com DDD" }
    }

    private fun refreshNfc() {
        if (!::nfcView.isInitialized) return
        nfcView.text = when {
            nfcAdapter == null -> "Este aparelho não possui NFC."
            nfcAdapter?.isEnabled != true -> "NFC encontrado, mas está desligado."
            else -> "NFC ativo • Cartão pronto para ser lido"
        }
    }

    private fun showMessage(message: String) {
        AlertDialog.Builder(this).setTitle("TapContact").setMessage(message)
            .setPositiveButton("OK", null).show()
    }

    private fun card() = LinearLayout(this).apply {
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(31, 24, 29), panel)
        ).apply {
            cornerRadius = dp(22).toFloat()
            setStroke(dp(1), Color.rgb(65, 35, 45))
        }
    }

    private fun actionButton(textValue: String, color: Int, textColor: Int, click: () -> Unit) =
        Button(this).apply {
            text = textValue
            textSize = 13f
            isAllCaps = false
            setTextColor(textColor)
            background = GradientDrawable().apply {
                setColor(color)
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), if (color == red) red else Color.rgb(75, 55, 65))
            }
            setOnClickListener { click() }
        }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun match() = LinearLayout.LayoutParams(-1, -2)
    private fun margins(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        }
}
