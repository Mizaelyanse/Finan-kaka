package com.financasalice.app

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Visto uma vez só (marca própria: quem já usava o app também vê, depois de atualizar). */
object Tutorial {
    private fun p(ctx: Context) = ctx.getSharedPreferences("abertura", Context.MODE_PRIVATE)
    fun jaVisto(ctx: Context) = p(ctx).getBoolean("tutorial_visto", false)
    fun marcarVisto(ctx: Context) = p(ctx).edit().putBoolean("tutorial_visto", true).apply()
}

/** Os 3 passos da Alice (a última brincadeira, prometido). */
private val passos = listOf(
    Triple("Vamos ao passo a passo?", "Prometo que são só 3. Já estamos no primeiro!", "Bora"),
    Triple("Aqui no + é onde a mágica acontece", "Você lança receitas, despesas, compras no cartão e transferências.", "Entendi"),
    Triple("Pronto, é só isso.", "Agora se vira! Qualquer coisa, o gatinho tá de olho.", "Valeu, Alice!"),
)

/**
 * Tutorial por cima da Principal, só na primeira vez (logo depois das boas-vindas).
 * No passo 2 a tela escurece e só o botão + fica aceso.
 */
@Composable
fun TutorialAlice(fim: () -> Unit) {
    var passo by rememberSaveable { mutableIntStateOf(0) }
    val densidade = LocalDensity.current
    val baseNav = WindowInsets.navigationBars.getBottom(densidade)
    Box(
        Modifier.fillMaxSize()
            // Segura os toques: o app por baixo não reage durante o tutorial
            .clickable(remember { MutableInteractionSource() }, null) {},
    ) {
        // Fundo escuro com um "furo" em volta do + no passo 2
        Canvas(Modifier.fillMaxSize()) {
            // Tela toda menos o círculo (EvenOdd): o furo mostra o + de verdade por baixo
            val fundo = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
            }
            if (passo == 1) {
                val centro = Offset(size.width / 2, size.height - baseNav - (30 + 32).dp.toPx())
                fundo.addOval(Rect(centro, 42.dp.toPx()))
                drawPath(fundo, Color.Black.copy(alpha = 0.78f))
                drawCircle(Color.White, radius = 46.dp.toPx(), center = centro, style = Stroke(3.dp.toPx()))
            } else {
                drawPath(fundo, Color.Black.copy(alpha = 0.78f))
            }
        }
        AnimatedContent(passo, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "passo", modifier = Modifier.fillMaxSize()) { p ->
            Box(Modifier.fillMaxSize()) {
                val (titulo, texto, botao) = passos[p]
                // Passo 2 fica logo acima do +; os outros, no meio da tela
                val lugar = if (p == 1) {
                    Modifier.align(Alignment.BottomCenter).padding(bottom = with(densidade) { baseNav.toDp() } + 130.dp)
                } else Modifier.align(Alignment.Center)
                BalaoTutorial(titulo, texto, botao, "${p + 1} de ${passos.size}", lugar) {
                    if (p < passos.lastIndex) passo = p + 1 else fim()
                }
            }
        }
    }
}

@Composable
private fun BalaoTutorial(titulo: String, texto: String, botao: String, contador: String, modifier: Modifier, proximo: () -> Unit) {
    Column(modifier.padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // A Alice numa bolinha
        Image(
            painterResource(R.drawable.alice_avatar), contentDescription = "Alice",
            modifier = Modifier.size(86.dp).clip(CircleShape).border(3.dp, Cores.Destaque, CircleShape),
        )
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Cores.CartaoAlto).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(contador, color = Cores.TextoSuave, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(titulo, color = Cores.Texto, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(texto, color = Cores.TextoSuave, fontSize = 15.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            BotaoPrincipal(botao, tocar = proximo)
        }
    }
}
