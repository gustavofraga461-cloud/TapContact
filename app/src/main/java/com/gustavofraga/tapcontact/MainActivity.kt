package com.gustavofraga.tapcontact

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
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
    private var receiveDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        contactName = prefs.getString("name", "").orEmpty()
        contactPhone = prefs.getString("phone", "").orEmpty()
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        startAutomaticReader()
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
        brandCol.addView(label("TapContact", 27f, white, true))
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
            "Este aparelho procura cartões TapContact automaticamente enquanto o app está aberto. Para enviar, deixe o app instalado, com NFC ligado e tela desbloqueada.",
            13f, muted
        ).apply { gravity = Gravity.CENTER }, margins(top = 12))
        root.addView(hero, margins(top = 22))

        root.addView(label("MEU CARTÃO DIGITAL", 12f, red, true), margins(top = 24, bottom = 10))
        val profileCard = card().apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val avatar = TextView(this).apply {
            text = initials(contactName)
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(red, Color.rgb(100, 0, 20))
            ).apply { shape = GradientDrawable.OVAL }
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

        val note = card().apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
        }
        note.addView(label("PRONTO PARA APROXIMAR", 12f, red, true))
        note.addView(label(
             "Sem botão de receber: com NFC ligado e o TapContact aberto, este celular procura automaticamente outro TapContact. O aparelho que envia pode ficar com o app fechado, desde que esteja desbloqueado e com NFC ligado.",
            13f, muted
        ), margins(top = 7))
        root.addView(note, margins(top = 18))

        root.addView(label("Desenvolvido por Gustavo Fraga", 12f, muted).apply {
            gravity = Gravity.CENTER
        }, margins(top = 28))
        setContentView(scroll)
        refreshProfile()
    }

    private fun startAutomaticReader() {
        val adapter = nfcAdapter ?: return
        if (!adapter.isEnabled) return
        try {
            adapter.enableReaderMode(
                this, this,
                NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK or
                    NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS,
                null
            )
            nfcView.text = "NFC ativo • Aproximação automática ligada"
        } catch (e: Exception) {
            nfcView.text = "Não foi possível ativar a leitura NFC."
        }
    }

    private fun disableReader() {
        try { nfcAdapter?.disableReaderMode(this) } catch (_: Exception) {}
    }

    override fun onTagDiscovered(tag: Tag) {
        val iso = IsoDep.get(tag) ?: return
        runOnUiThread { showReceiveProgress() }
        try {
            iso.connect()
            iso.timeout = 5000
            val aid = byteArrayOf(0xF0.toByte(), 0x01, 0x02, 0x03, 0x04, 0x05, 0x06)
            val select = byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, aid.size.toByte()) + aid
            val selectResponse = iso.transceive(select)
            if (!endsOk(selectResponse)) throw IllegalStateException("Este aparelho não está com um cartão TapContact disponível.")
            val out = java.io.ByteArrayOutputStream()
            var offset = 0
            while (offset < 4096) {
                val command = byteArrayOf(
                    0x80.toByte(), 0xCA.toByte(),
                    ((offset shr 8) and 0xFF).toByte(),
                    (offset and 0xFF).toByte(), 0x00
                )
                val response = iso.transceive(command)
                if (!endsOk(response)) throw IllegalStateException("Não foi possível concluir a transferência.")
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
            runOnUiThread {
                hideReceiveProgress()
                showReceivedContact(name, phone)
            }
        } catch (e: Exception) {
            runOnUiThread {
                hideReceiveProgress()
                showMessage(e.localizedMessage ?: "Falha na comunicação NFC.")
            }
        } finally {
            try { iso.close() } catch (_: Exception) {}
            runOnUiThread { refreshNfc() }
        }
    }

    private fun showReceiveProgress() {
        if (isFinishing) return
        if (receiveDialog?.isShowing == true) return
        receiveDialog = progressDialog(
            "Recebendo contato",
            "Conexão NFC detectada. Estamos lendo o cartão…"
        )
        receiveDialog?.show()
    }

    private fun hideReceiveProgress() {
        try { receiveDialog?.dismiss() } catch (_: Exception) {}
        receiveDialog = null
    }

    private fun progressDialog(title: String, message: String): Dialog {
        val dialog = Dialog(this)
        val box = card().apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(26), dp(24), dp(24))
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val symbol = label("◉", 46f, red, true).apply { gravity = Gravity.CENTER }
        box.addView(symbol)
        box.addView(label(title, 20f, white, true).apply {
            gravity = Gravity.CENTER
        }, margins(top = 10))
        val bar = ProgressBar(this).apply {
            isIndeterminate = true
            indeterminateTintList = android.content.res.ColorStateList.valueOf(red)
        }
        box.addView(bar, LinearLayout.LayoutParams(dp(48), dp(48)).apply {
            gravity = Gravity.CENTER
            topMargin = dp(18)
        })
        box.addView(label(message, 14f, muted).apply {
            gravity = Gravity.CENTER
        }, margins(top = 14))
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(box)
        dialog.setCancelable(false)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88f).toInt(),
            -2
        )
        return dialog
    }

    private fun showReceivedContact(name: String, phone: String) {
        val dialog = Dialog(this)
        val content = card().apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(20))
        }
        content.addView(label("✓", 42f, red, true).apply { gravity = Gravity.CENTER })
        content.addView(label("Contato recebido!", 22f, white, true).apply {
            gravity = Gravity.CENTER
        }, margins(top = 8))
        content.addView(label("O cartão chegou com sucesso ao TapContact.", 13f, muted).apply {
            gravity = Gravity.CENTER
        }, margins(top = 5, bottom = 18))

        val contact = card().apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val avatar = TextView(this).apply {
            text = initials(name)
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR, intArrayOf(red, Color.rgb(100, 0, 20))
            ).apply { shape = GradientDrawable.OVAL }
        }
        row.addView(avatar, LinearLayout.LayoutParams(dp(52), dp(52)))
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        info.addView(label(name, 17f, white, true))
        info.addView(label(phone, 14f, muted), margins(top = 4))
        row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        contact.addView(row)
        content.addView(contact)

        val save = actionButton("SALVAR NA AGENDA", red, white) {
            dialog.dismiss()
            val intent = Intent(Intent.ACTION_INSERT).apply {
                type = ContactsContract.Contacts.CONTENT_TYPE
                putExtra(ContactsContract.Intents.Insert.NAME, name)
                putExtra(ContactsContract.Intents.Insert.PHONE, phone)
                putExtra(ContactsContract.Intents.Insert.PHONE_TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
            }
            startActivity(intent)
        }
        content.addView(save, margins(top = 18).apply { height = dp(52) })
        val close = actionButton("FECHAR", Color.rgb(43, 35, 40), white) {
            dialog.dismiss()
        }
        content.addView(close, margins(top = 9).apply { height = dp(48) })

        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(content)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.9f).toInt(), -2)
        dialog.show()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.9f).toInt(), -2)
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

    private fun initials(value: String): String =
        value.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            .take(2).map { it.first().uppercaseChar() }.joinToString("").ifBlank { "TC" }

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
            else -> "NFC ativo • Aproximação automática ligada"
        }
    }

    private fun showMessage(message: String) {
        AlertDialog.Builder(this).setTitle("TapContact").setMessage(message)
            .setPositiveButton("OK", null).show()
    }

    private fun card() = LinearLayout(this).apply {
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(34, 23, 29), panel)
        ).apply {
            cornerRadius = dp(22).toFloat()
            setStroke(dp(1), Color.rgb(75, 35, 48))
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
