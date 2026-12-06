package com.sensiff.rush

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    // Sensi Rush para Poco X7 Pro - valores iniciais
    private val valores = linkedMapOf(
        "Geral" to 100,
        "Red Dot" to 95,
        "Mira 2x" to 88,
        "Mira 4x" to 85,
        "Mira AWM" to 70,
        "Olhadinha" to 100
    )
    private val dpi = 780

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            setBackgroundColor(Color.parseColor("#121212"))
        }

        fun titulo(texto: String, tamanho: Float = 24f): TextView {
            return TextView(this).apply {
                text = texto
                textSize = tamanho
                setTextColor(Color.WHITE)
                setPadding(0, 16, 0, 8)
            }
        }

        fun subtitulo(texto: String): TextView {
            return TextView(this).apply {
                text = texto
                textSize = 15f
                setTextColor(Color.parseColor("#BBBBBB"))
                setPadding(0, 0, 0, 24)
            }
        }

        layout.addView(titulo("SENSI FF - RUSH"))
        layout.addView(subtitulo("Poco X7 Pro  •  Estilo agressivo\nArraste para ajustar e toque em copiar."))

        val labels = mutableMapOf<String, TextView>()

        for ((nome, inicial) in valores) {
            val label = TextView(this).apply {
                text = "$nome: $inicial"
                textSize = 18f
                setTextColor(Color.WHITE)
                setPadding(0, 20, 0, 8)
            }
            labels[nome] = label
            layout.addView(label)

            val seek = SeekBar(this).apply {
                max = 100
                progress = inicial
                setPadding(0, 0, 0, 8)
            }
            seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, v: Int, fromUser: Boolean) {
                    valores[nome] = v
                    label.text = "$nome: $v"
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
            layout.addView(seek)
        }

        layout.addView(titulo("DPI recomendado: $dpi", 18f))
        layout.addView(subtitulo("No Poco X7 Pro: Configuracoes > Sobre o telefone > toque 7x na Versao da MIUI > Opcoes do desenvolvedor > Menor largura. Comece em 780 e ajuste de 20 em 20 se ficar rapido ou lento demais."))

        val copiar = Button(this).apply {
            text = "COPIAR SENSI"
            textSize = 18f
            setPadding(0, 24, 0, 24)
        }
        copiar.setOnClickListener {
            val texto = buildString {
                appendLine("SENSI FF - RUSH - POCO X7 PRO")
                for ((nome, v) in valores) appendLine("$nome: $v")
                appendLine("DPI: $dpi")
            }
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("sensi", texto))
            Toast.makeText(this, "Sensi copiada! Cola no Free Fire.", Toast.LENGTH_LONG).show()
        }
        layout.addView(copiar)

        layout.addView(titulo("Como aplicar", 18f))
        layout.addView(subtitulo("1. Copie a sensi acima.\n2. Abra o Free Fire > Configuracoes > Sensibilidade.\n3. Coloque os valores iguais aos do app.\n4. Treine 2-3 partidas no modo treinamento antes de ranqueada.\n\nO app nao muda a sensi dentro do jogo sozinho."))

        layout.gravity = Gravity.CENTER_HORIZONTAL
        scroll.addView(layout)
        setContentView(scroll)
    }
}
