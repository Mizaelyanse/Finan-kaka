package com.financasalice.app

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Abertura completa (BLVCK BLOC, gatinho e boas-vindas) só na primeira vez depois de instalar
 * e uma vez depois da atualização do gatinho; nas outras, só o gatinho, rápido.
 */
object Abertura {
    private const val CHAVE = "vista_gato" // nova chave: quem já usava o app vê a abertura nova uma vez
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("abertura", Context.MODE_PRIVATE)
    fun jaVista(ctx: Context) = prefs(ctx).getBoolean(CHAVE, false)
    fun marcarVista(ctx: Context) = prefs(ctx).edit().putBoolean(CHAVE, true).apply()

    const val BLACK_BLOCK_MS = 4_000L
    const val ALICE_MS = 2_200L
    const val RAPIDA_MS = 1_000L
}

/** Primeira vez: "Criado por BLVCK BLOC" no fundo preto e depois o gatinho com "Finanças Digital" no branco. */
@Composable
fun AberturaApp(primeiraVez: Boolean, terminou: () -> Unit) {
    var etapa by rememberSaveable { mutableIntStateOf(if (primeiraVez) 0 else 1) }
    LaunchedEffect(etapa) {
        when (etapa) {
            0 -> { delay(Abertura.BLACK_BLOCK_MS); etapa = 1 }
            1 -> { delay(if (primeiraVez) Abertura.ALICE_MS else Abertura.RAPIDA_MS); terminou() }
        }
    }
    // BLVCK BLOC no preto; o gatinho do Finanças Digital no branco
    val fundo by animateColorAsState(if (etapa == 0) Cores.Preto else Color.White, label = "fundo")
    Box(Modifier.fillMaxSize().background(fundo), contentAlignment = Alignment.Center) {
        AnimatedContent(etapa, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "abertura") { e ->
            if (e == 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Image(painterResource(R.drawable.logo_blackblock), contentDescription = "Logo BLVCK BLOC", modifier = Modifier.size(64.dp))
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Criado por", color = Cores.TextoSuave, fontSize = 14.sp)
                        Text("BLVCK BLOC", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painterResource(R.drawable.logo_gato), contentDescription = "Logo Finanças Digital",
                        modifier = Modifier.size(if (primeiraVez) 230.dp else 190.dp),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("Finanças Digital", color = Color(0xFF111113), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Logo: o gatinho de terno num círculo branco (aparece bem no fundo preto e no modo noturno). */
@Composable
fun LogoGato(tamanho: Int) {
    Box(
        Modifier.size(tamanho.dp).clip(CircleShape).background(Color.White).border(2.dp, Cores.Borda, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painterResource(R.drawable.logo_gato), contentDescription = "Logo Finanças Digital",
            modifier = Modifier.fillMaxSize().padding((tamanho * 0.1f).dp),
        )
    }
}

@Composable
fun LogoApp(tamanho: Int, corNome: Color = Color.White) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LogoGato(tamanho)
        Spacer(Modifier.height(18.dp))
        Text("Finanças Digital", color = corNome, fontSize = (tamanho / 6.5).sp, fontWeight = FontWeight.Bold)
    }
}
