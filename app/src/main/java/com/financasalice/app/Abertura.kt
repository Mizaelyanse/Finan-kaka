package com.financasalice.app

import android.content.Context
import androidx.compose.animation.AnimatedContent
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

/** Abertura completa só na primeira vez depois de instalado; nas outras, só a logo, rápida. */
object Abertura {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("abertura", Context.MODE_PRIVATE)
    fun jaVista(ctx: Context) = prefs(ctx).getBoolean("vista", false)
    fun marcarVista(ctx: Context) = prefs(ctx).edit().putBoolean("vista", true).apply()

    const val BLACK_BLOCK_MS = 4_000L
    const val ALICE_MS = 2_200L
    const val RAPIDA_MS = 1_000L
}

/** Primeira vez: "Criado por BLVCK BLOC" no fundo preto e depois a logo Finanças Alice. */
@Composable
fun AberturaApp(primeiraVez: Boolean, terminou: () -> Unit) {
    var etapa by rememberSaveable { mutableIntStateOf(if (primeiraVez) 0 else 1) }
    LaunchedEffect(etapa) {
        when (etapa) {
            0 -> { delay(Abertura.BLACK_BLOCK_MS); etapa = 1 }
            1 -> { delay(if (primeiraVez) Abertura.ALICE_MS else Abertura.RAPIDA_MS); terminou() }
        }
    }
    Box(Modifier.fillMaxSize().background(Cores.Preto), contentAlignment = Alignment.Center) {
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
                LogoAlice(if (primeiraVez) 150 else 110)
            }
        }
    }
}

@Composable
fun LogoAlice(tamanho: Int, comNome: Boolean = true, corNome: Color = Color.White) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painterResource(R.drawable.logo_alice),
            contentDescription = "Logo Finanças Alice",
            modifier = Modifier.size(tamanho.dp).clip(CircleShape).border(2.dp, Cores.Borda, CircleShape),
        )
        if (comNome) {
            Spacer(Modifier.height(18.dp))
            Text("Finanças Alice", color = corNome, fontSize = (tamanho / 5.5).sp, fontWeight = FontWeight.Bold)
        }
    }
}
