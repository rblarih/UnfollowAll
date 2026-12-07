package com.example.unfollowall

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("unfollow", MODE_PRIVATE) }
    private val selected = linkedSetOf<String>()
    private lateinit var status: TextView
    private lateinit var count: TextView
    private lateinit var list: LinearLayout
    private val REQUEST_FOLLOWERS = 42
    private val REQUEST_FOLLOWING = 43

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selected.addAll(prefs.getStringSet("targets", emptySet()) ?: emptySet())
        buildUi()
        render()
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 28, 28, 28)
            setBackgroundColor(0xFF171521.toInt())
        }
        scroll.addView(root)
        setContentView(scroll)

        root.addView(TextView(this).apply {
            text = "Unfollow All"
            textSize = 28f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Encontre quem não segue você de volta."
            textSize = 15f
            setTextColor(0xFFCBC7D8.toInt())
            setPadding(0, 8, 0, 20)
        })
        root.addView(button("Importar arquivo de seguidores") { chooseFile(REQUEST_FOLLOWERS) })
        root.addView(button("Importar arquivo de seguindo") { chooseFile(REQUEST_FOLLOWING) })
        root.addView(button("Selecionar todos") {
            selected.clear()
            selected.addAll(prefs.getStringSet("all_targets", emptySet()) ?: emptySet())
            saveAndRender()
        })
        root.addView(button("Limpar seleção") {
            selected.clear()
            saveAndRender()
        })
        root.addView(button("Ativar acessibilidade") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        root.addView(button("Abrir Instagram") {
            val launch = packageManager.getLaunchIntentForPackage("com.instagram.android")
            if (launch != null) startActivity(launch)
            else Toast.makeText(this, "Instagram não encontrado.", Toast.LENGTH_LONG).show()
        })
        root.addView(button("Iniciar automação (máx. 10 por sessão)") {
            if (selected.isEmpty()) {
                Toast.makeText(this, "Importe e selecione contas primeiro.", Toast.LENGTH_LONG).show()
            } else {
                UnfollowAccessibilityService.start(this, selected.toList())
                Toast.makeText(this, "Automação armada. Abra a lista 'Seguindo' no Instagram.", Toast.LENGTH_LONG).show()
            }
        })
        status = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFFFFD58A.toInt())
            setPadding(0, 14, 0, 8)
        }
        root.addView(status)
        count = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 8, 0, 12)
        }
        root.addView(count)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list)
        root.addView(TextView(this).apply {
            text = "Importante: a interface do Instagram muda com frequência. Confira cada ação. O app não contorna limites do Instagram e interrompe após 10 ações por sessão."
            textSize = 12f
            setTextColor(0xFFAAA5B8.toInt())
            setPadding(0, 24, 0, 20)
        })
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun chooseFile(requestCode: Int) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, requestCode)
    }

    @Deprecated("Deprecated in Android API, kept for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if ((requestCode != REQUEST_FOLLOWERS && requestCode != REQUEST_FOLLOWING) || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val raw = contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input)).readText()
            } ?: ""
            val usernames = InstagramExportParser.parseList(raw)
            if (usernames.isEmpty()) {
                status.text = "Não encontrei usuários nesse arquivo. Confira se é um JSON da exportação do Instagram."
                return
            }
            val key = if (requestCode == REQUEST_FOLLOWERS) "followers_import" else "following_import"
            prefs.edit().putStringSet(key, usernames).apply()
            val followers = prefs.getStringSet("followers_import", emptySet()) ?: emptySet()
            val following = prefs.getStringSet("following_import", emptySet()) ?: emptySet()
            if (followers.isNotEmpty() && following.isNotEmpty()) {
                val notFollowingBack = following - followers
                prefs.edit()
                    .putStringSet("all_targets", notFollowingBack)
                    .putStringSet("targets", notFollowingBack)
                    .apply()
                selected.clear()
                selected.addAll(notFollowingBack)
                status.text = "Comparação concluída. Confira a lista antes de iniciar."
            } else {
                status.text = "Arquivo importado. Agora importe o outro arquivo para comparar as listas."
            }
            render()
        } catch (e: Exception) {
            status.text = "Falha ao ler o arquivo: ${e.message ?: "formato não reconhecido"}"
        }
    }

    private fun saveAndRender() {
        prefs.edit().putStringSet("targets", selected).apply()
        render()
    }

    private fun render() {
        if (!::list.isInitialized) return
        count.text = "${selected.size} contas selecionadas"
        list.removeAllViews()
        val all = prefs.getStringSet("all_targets", emptySet()) ?: emptySet()
        status.text = if (all.isEmpty()) "Nenhuma exportação importada ainda." else "${all.size} contas identificadas que não seguem você de volta."
        all.sorted().forEach { username ->
            val row = CheckBox(this).apply {
                text = "@$username"
                textSize = 14f
                setTextColor(0xFFFFFFFF.toInt())
                isChecked = selected.contains(username)
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selected.add(username) else selected.remove(username)
                    prefs.edit().putStringSet("targets", selected).apply()
                    count.text = "${selected.size} contas selecionadas"
                }
            }
            list.addView(row)
        }
    }
}
