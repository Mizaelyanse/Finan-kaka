package com.financasalice.app

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/** Boas-vindas da Alice: aparece na primeira abertura de cada dia. */
object BoasVindas {
    private fun p(ctx: Context) = ctx.getSharedPreferences("preferencias", Context.MODE_PRIVATE)
    fun mostrarHoje(ctx: Context) = p(ctx).getString("boas_vindas", null) != LocalDate.now().toString()
    fun marcarVista(ctx: Context) = p(ctx).edit().putString("boas_vindas", LocalDate.now().toString()).apply()
}

@Composable
fun TelaBoasVindas(entrar: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Cores.Fundo).statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Oi! Bem-vindos ao", color = Cores.TextoSuave, fontSize = 16.sp)
        Text("Finanças Alice", color = Cores.Texto, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        Image(
            painterResource(R.drawable.alice_oi), contentDescription = "Alice dando oi",
            modifier = Modifier.fillMaxWidth(0.85f), contentScale = ContentScale.Fit,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "Espero que gostem do app.\nSe não gostar, não tô nem aí!",
            color = Cores.Texto, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        BotaoPrincipal("Estou amando", tocar = entrar)
        Spacer(Modifier.height(12.dp))
        BotaoSecundario("É claro que estou amando", tocar = entrar)
    }
}
