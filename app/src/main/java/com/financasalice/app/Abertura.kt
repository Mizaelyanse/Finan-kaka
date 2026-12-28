package com.financasalice.app

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Intro animada (6 s, ver Intro.kt) uma vez só: na primeira entrada depois de instalar ou, para quem já usava,
 * na primeira depois desta atualização. Nas outras, só a logo, rápido.
 */
object Abertura {
    private const val BOAS_VINDAS = "vista_gato" // nome antigo: quem já viu as boas-vindas não vê de novo
    private const val INTRO = "vista_intro_kaka"
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("abertura", Context.MODE_PRIVATE)
    fun viuBoasVindas(ctx: Context) = prefs(ctx).getBoolean(BOAS_VINDAS, false)
    fun viuIntro(ctx: Context) = prefs(ctx).getBoolean(INTRO, false)
    fun marcarVista(ctx: Context) = prefs(ctx).edit().putBoolean(BOAS_VINDAS, true).putBoolean(INTRO, true).apply()

    const val RAPIDA_MS = 1_000L
}

@Composable
fun AberturaApp(intro: Boolean, terminou: () -> Unit) {
    if (intro) { IntroKaka(terminou); return }
    LaunchedEffect(Unit) { delay(Abertura.RAPIDA_MS); terminou() }
    Column(
        Modifier.fillMaxSize().background(Color.White), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Image(painterResource(R.drawable.logo_app), contentDescription = "Logo Finanças Digital", modifier = Modifier.size(190.dp))
        Spacer(Modifier.height(16.dp))
        Text("Finanças Digital", color = Color(0xFF111113), fontSize = 28.sp, fontWeight = FontWeight.Bold)
    }
}

/** Logo do Finanças Digital (a mesma arte do ícone, redonda: serve de dia e de noite). */
@Composable
fun LogoGato(tamanho: Int) {
    Image(
        painterResource(R.drawable.logo_app),
        contentDescription = "Logo Finanças Digital",
        modifier = Modifier.size(tamanho.dp),
    )
}

@Composable
fun LogoApp(tamanho: Int, corNome: Color = Color.White) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LogoGato(tamanho)
        Spacer(Modifier.height(18.dp))
        Text("Finanças Digital", color = corNome, fontSize = (tamanho / 6.5).sp, fontWeight = FontWeight.Bold)
    }
}
