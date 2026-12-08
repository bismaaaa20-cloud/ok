package com.bsblox

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

class MainActivity : Activity() {
    private lateinit var editor: EditText
    private lateinit var console: TextView
    private lateinit var consoleScroll: ScrollView
    private lateinit var executeButton: Button
    private val bg = Color.rgb(11, 14, 21)
    private val panel = Color.rgb(21, 27, 39)
    private val accent = Color.rgb(91, 151, 255)
    private val scriptsDir: File by lazy {
        File(filesDir, "scripts").apply { mkdirs() }
    }

    private external fun nativeExecute(source: String): String

    companion object {
        init {
            System.loadLibrary("bsblox")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(12))
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "bsblox"
            textSize = 27f
            setTextColor(Color.WHITE)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        }
        page.addView(title)

        val subtitle = TextView(this).apply {
            text = "LUАU STANDALONE LAB  •  DARK GLASS"
            textSize = 10f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(3), 0, dp(14))
        }
        page.addView(subtitle)

        val editorHeader = sectionTitle("SCRIPT EDITOR")
        page.addView(editorHeader)

        editor = EditText(this).apply {
            setText("-- bsblox Luau sandbox\nprint(\"Hello from bsblox!\")\n\nlocal total = 0\nfor i = 1, 5 do\n    total += i\nend\nprint(\"total =\", total)")
            setTextColor(Color.rgb(224, 232, 246))
            setHintTextColor(Color.GRAY)
            setHint("Write Luau code here...")
            textSize = 13f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.TOP or Gravity.START
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = glassDrawable(panel)
            minLines = 11
            isVerticalScrollBarEnabled = true
        }
        page.addView(editor, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(260)
        ))

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
        }
        executeButton = actionButton("EXECUTE", accent)
        executeButton.setOnClickListener { executeScript() }
        actionRow.addView(executeButton, weightedButtonParams())

        val saveButton = actionButton("SAVE", panel)
        saveButton.setOnClickListener { showSaveDialog() }
        actionRow.addView(saveButton, weightedButtonParams())

        val filesButton = actionButton("FILES", panel)
        filesButton.setOnClickListener { showFilesDialog() }
        actionRow.addView(filesButton, weightedButtonParams())

        val clearButton = actionButton("CLEAR", panel)
        clearButton.setOnClickListener { editor.setText("") }
        actionRow.addView(clearButton, weightedButtonParams())
        page.addView(actionRow)

        page.addView(sectionTitle("OUTPUT CONSOLE"))
        consoleScroll = ScrollView(this).apply {
            background = glassDrawable(panel)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        console = TextView(this).apply {
            text = "bsblox ready. Runtime: standalone Luau.\n"
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(178, 202, 235))
        }
        consoleScroll.addView(console)
        page.addView(consoleScroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(155)
        ))

        val footer = TextView(this).apply {
            text = "Standalone Luau only • No Roblox injection • No anti-cheat bypass"
            textSize = 9f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        }
        page.addView(footer)

        val outer = ScrollView(this).apply { addView(page) }
        setContentView(outer)
    }

    private fun executeScript() {
        val source = editor.text.toString()
        if (source.isBlank()) {
            toast("Editor kosong.")
            return
        }

        executeButton.isEnabled = false
        appendConsole("\n> Execute requested")
        Thread {
            val result = try {
                nativeExecute(source)
            } catch (error: Throwable) {
                "Runtime bridge error: " + (error.message ?: "unknown")
            }

            runOnUiThread {
                appendConsole(result)
                executeButton.isEnabled = true
            }
        }.start()
    }

    private fun showSaveDialog() {
        val nameInput = EditText(this).apply {
            hint = "script-name"
            setSingleLine(true)
        }
        AlertDialog.Builder(this)
            .setTitle("Save Luau script")
            .setView(nameInput)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                var name = nameInput.text.toString().trim()
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                if (name.isBlank()) name = "script"
                if (!name.endsWith(".luau") && !name.endsWith(".lua")) {
                    name += ".luau"
                }
                try {
                    File(scriptsDir, name).writeText(editor.text.toString())
                    appendConsole("[files] Saved " + name)
                    toast("Script disimpan.")
                } catch (error: Exception) {
                    toast("Gagal menyimpan: " + (error.message ?: "unknown"))
                }
            }
            .show()
    }

    private fun showFilesDialog() {
        val files = scriptsDir.listFiles()
            ?.filter { it.isFile && (it.extension == "luau" || it.extension == "lua") }
            ?.sortedBy { it.name }
            ?: emptyList()

        if (files.isEmpty()) {
            toast("Belum ada script tersimpan.")
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Script files")
            .setItems(files.map { it.name }.toTypedArray()) { _, index ->
                val file = files[index]
                try {
                    editor.setText(file.readText())
                    appendConsole("[files] Opened " + file.name)
                } catch (error: Exception) {
                    toast("Gagal membuka file.")
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun appendConsole(value: String) {
        console.append(value)
        consoleScroll.post { consoleScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun sectionTitle(value: String) = TextView(this).apply {
        text = value
        textSize = 10f
        setTextColor(accent)
        setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        setPadding(2, dp(5), 0, dp(7))
    }

    private fun actionButton(label: String, color: Int) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = glassDrawable(color)
        minHeight = dp(42)
        stateListAnimator = null
    }

    private fun weightedButtonParams() = LinearLayout.LayoutParams(
        0, dp(44), 1f
    ).apply {
        marginEnd = dp(5)
    }

    private fun glassDrawable(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), Color.rgb(49, 63, 86))
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
