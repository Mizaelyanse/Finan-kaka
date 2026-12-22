package com.financasalice.app

import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

/** Quantas vezes o "Não gostei" foge antes de sumir. */
private const val FUGAS = 5

private val zoeiras = listOf(
    "Ops, escorregou!",
    "Tenta de novo, kkk",
    "Tá difícil, né?",
    "Quase! Mentira, nem perto.",
)

/** Boas-vindas da Alice: aparece junto com a abertura completa (primeira instalação / atualização do gatinho). */
@Composable
fun TelaBoasVindas(entrar: () -> Unit) {
    var area by remember { mutableStateOf(IntSize.Zero) }
    var botao by remember { mutableStateOf(IntSize.Zero) }
    var fugas by remember { mutableIntStateOf(0) }
    var alvo by remember { mutableStateOf(IntOffset.Zero) }
    val pos by animateIntOffsetAsState(alvo, label = "fuga")

    fun fugir() {
        fugas++
        if (area.width > 0) {
            val maxX = (area.width - botao.width).coerceAtLeast(1)
            val maxY = (area.height - botao.height).coerceAtLeast(1)
            alvo = IntOffset(Random.nextInt(maxX), Random.nextInt(maxY))
        }
    }

    Box(Modifier.fillMaxSize().background(Cores.Fundo).statusBarsPadding().navigationBarsPadding().onSizeChanged { area = it }) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Oi! Bem-vindos ao", color = Cores.TextoSuave, fontSize = 16.sp)
            Text("Finanças Alice", color = Cores.Texto, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            Image(
                painterResource(R.drawable.alice_oi), contentDescription = "Alice dando oi",
                modifier = Modifier.fillMaxWidth(0.8f), contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "Espero que gostem do app.\nSe não gostar, não tô nem aí!",
                color = Cores.Texto, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            BotaoPrincipal("Estou amando", tocar = entrar)
            Spacer(Modifier.height(12.dp))
            BotaoSecundario("É claro que estou amando", tocar = entrar)
            Spacer(Modifier.height(14.dp))
            when {
                fugas >= FUGAS -> Text("Desiste, você está amando.", color = Cores.Destaque, fontWeight = FontWeight.Bold)
                fugas > 0 -> Text(zoeiras[(fugas - 1) % zoeiras.size], color = Cores.TextoSuave, fontSize = 13.sp)
                else -> BotaoFujao(Modifier.onSizeChanged { botao = it }) { fugir() }
            }
        }
        // Depois do primeiro toque, o botão sai do lugar e fica fugindo pela tela
        if (fugas in 1 until FUGAS) {
            BotaoFujao(Modifier.offset { pos }.onSizeChanged { botao = it }) { fugir() }
        }
    }
}

@Composable
private fun BotaoFujao(modifier: Modifier, tocar: () -> Unit) {
    Text(
        "Não gostei", color = Cores.TextoSuave, fontSize = 14.sp,
        modifier = modifier.clip(RoundedCornerShape(50)).border(1.dp, Cores.Borda, RoundedCornerShape(50))
            .background(Cores.Cartao).clickable(onClick = tocar).padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
