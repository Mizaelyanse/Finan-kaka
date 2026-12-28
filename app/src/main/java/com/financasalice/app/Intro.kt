package com.financasalice.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Intro da primeira entrada (6 s): a personagem aparece, o capacete cai e encaixa, saltam moedas e o nome entra
 * letra por letra. Usa o relógio da tela, não as animações do sistema: roda igual com a economia de bateria ligada.
 */
object Intro {
    const val TOTAL_MS = 6_000L
    const val ENCAIXE_MS = 1_550L
    const val TEXTO_1 = "Criado por"
    const val TEXTO_2 = "Kaka cheiro de bunda"

    /** 0 antes de [de], 1 depois de [ate]. */
    fun parte(t: Long, de: Long, ate: Long): Float = ((t - de).toFloat() / (ate - de)).coerceIn(0f, 1f)

    /** Chega passando um pouco do ponto e volta. */
    fun mola(x: Float): Float = if (x <= 0f) 0f else if (x >= 1f) 1f else 1f + 2.7f * (x - 1f).pow(3) + 1.7f * (x - 1f).pow(2)

    /** Tremida que vai parando depois do encaixe, de -1 a 1. */
    fun tremida(t: Long): Float = if (t < ENCAIXE_MS) 0f else ((t - ENCAIXE_MS) / 1000f).let { s -> (sin(s * 34f) * exp(-s * 6f)) }
}

@Composable
fun IntroKaka(terminou: () -> Unit) {
    var t by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val inicio = withFrameMillis { it }
        while (t < Intro.TOTAL_MS) withFrameMillis { t = it - inicio }
        terminou()
    }
    val surge = Intro.mola(Intro.parte(t, 100, 800))
    val queda = Intro.parte(t, 950, Intro.ENCAIXE_MS).pow(2) // cai acelerando
    val treme = Intro.tremida(t)
    // Tamanho fixo: com letra grande no celular, o nome não caberia numa linha
    val densidade = LocalDensity.current
    fun tamanho(dp: Int) = with(densidade) { dp.dp.toSp() }
    val saida = 1f - Intro.parte(t, 5_600, Intro.TOTAL_MS)
    Box(
        Modifier.fillMaxSize().background(Color.White).graphicsLayer { alpha = if (saida < 1f) saida else Intro.parte(t, 0, 250) }
            .background(Brush.verticalGradient(listOf(Color(0xFF173A2A), Color(0xFF2F6A4B)))),
        contentAlignment = Alignment.Center,
    ) {
        Moedas(t)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(270.dp).graphicsLayer { scaleX = surge * (1f + treme * 0.05f); scaleY = surge * (1f - treme * 0.07f); transformOrigin = TransformOrigin(0.5f, 0.9f) }) {
                Image(painterResource(R.drawable.intro_base), contentDescription = "Logo Finanças Digital", modifier = Modifier.fillMaxSize())
                if (queda > 0f) Image(
                    painterResource(R.drawable.intro_capacete), contentDescription = null,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        translationY = -(1f - queda) * 620.dp.toPx()
                        rotationZ = (1f - queda) * -28f + treme * 5f
                        transformOrigin = TransformOrigin(0.5f, 0.45f)
                    },
                )
            }
            Spacer(Modifier.height(34.dp))
            Text(
                Intro.TEXTO_1, color = Color(0xFFBFE3CE), fontSize = tamanho(18),
                modifier = Modifier.graphicsLayer { val x = Intro.parte(t, 2_300, 2_700); alpha = x; translationY = (1f - x) * 14.dp.toPx() },
            )
            Spacer(Modifier.height(6.dp))
            // Letra por letra (para o leitor de tela, uma frase só)
            Row(Modifier.clearAndSetSemantics { contentDescription = Intro.TEXTO_2 }, horizontalArrangement = Arrangement.Center) {
                Intro.TEXTO_2.forEachIndexed { i, c ->
                    val x = Intro.parte(t, 2_800 + i * 75L, 3_150 + i * 75L)
                    Text(
                        if (c == ' ') "\u00A0" else c.toString(), color = Color.White, fontSize = tamanho(27), fontWeight = FontWeight.Bold, letterSpacing = 0.sp, maxLines = 1,
                        modifier = Modifier.graphicsLayer { val m = Intro.mola(x); alpha = x; scaleX = 0.3f + 0.7f * m; scaleY = 0.3f + 0.7f * m; translationY = (1f - m) * 26.dp.toPx() },
                    )
                }
            }
        }
    }
}

/** Moedas que saltam quando o capacete encaixa e caem para fora da tela. */
@Composable
private fun Moedas(t: Long) {
    if (t < Intro.ENCAIXE_MS) return
    val s = (t - Intro.ENCAIXE_MS) / 1000f
    Canvas(Modifier.fillMaxSize()) {
        val centro = Offset(size.width / 2, size.height / 2 - 130.dp.toPx())
        repeat(18) { i ->
            val ang = PI.toFloat() * (1.08f + 0.84f * i / 17f) // leque para cima
            val forca = (430 + (i * 97) % 260).dp.toPx()
            val p = Offset(centro.x + cos(ang) * forca * s, centro.y + sin(ang) * forca * s + 620.dp.toPx() * s * s)
            if (p.y > size.height + 40.dp.toPx()) return@repeat
            val r = (8 + i % 4 * 2).dp.toPx()
            rotate(s * (200 + i * 40), p) {
                // Girando: a moeda estreita e alarga
                val largura = r * (0.35f + 0.65f * kotlin.math.abs(cos(s * 7f + i)))
                drawOval(Color(0xFFD99A1C), Offset(p.x - largura, p.y - r), androidx.compose.ui.geometry.Size(largura * 2, r * 2))
                drawOval(Color(0xFFFFD25A), Offset(p.x - largura * 0.72f, p.y - r * 0.72f), androidx.compose.ui.geometry.Size(largura * 1.44f, r * 1.44f))
            }
        }
    }
}
