package com.financasalice.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.YearMonth

/** O que a Alice fala no topo da Principal (a parte das frases é testada no computador). */
object Alice {
    /** Já apareceu desde que o app foi aberto? (uma vez por abertura) */
    var jaFalou = false

    const val TEMPO_MS = 7_000L

    fun saudacao(hora: Int): String = when (hora) {
        in 0..4 -> "Boa madrugada!"
        in 5..11 -> "Bom dia!"
        in 12..17 -> "Boa tarde!"
        else -> "Boa noite!"
    }

    fun fraseDoDia(dia: DayOfWeek): String = when (dia) {
        DayOfWeek.MONDAY -> "Semana nova, gastos poucos, tá?"
        DayOfWeek.TUESDAY -> "Anotou tudo do fim de semana?"
        DayOfWeek.WEDNESDAY -> "Metade da semana! Segura o saldo."
        DayOfWeek.THURSDAY -> "O fim de semana tá chegando... e o iFood sabe."
        DayOfWeek.FRIDAY -> "Sextou! Mas com juízo."
        DayOfWeek.SATURDAY -> "Passeio bom é o que cabe no bolso."
        DayOfWeek.SUNDAY -> "Domingo: descanso do cartão também!"
    }

    /**
     * A fala de agora (curta). Comentário do mês, quando tem, vence a frase do dia.
     * As frases são nossas: o usuário não escolhe nem troca.
     */
    fun fala(d: Dados, agora: LocalDateTime): String {
        if (agora.hour in 0..4) return "Gastando até essa hora? Vai dormir!"
        val mes = YearMonth.from(agora)
        val hoje = agora.toLocalDate()
        val doMes = d.lancamentos.filter { Calculos.doMes(it, mes) }
        val receitas = doMes.filter { it.tipo == Tipo.RECEITA }.sumOf { it.valor }
        val gastos = Calculos.gastos(d, mes)
        val atrasadas = d.lancamentos.any { it.tipo == Tipo.DESPESA && !it.pago && it.data.isBefore(hoje) }
        val frase = when {
            doMes.isEmpty() -> "Ainda não anotou nada esse mês!"
            atrasadas -> "Tem conta atrasada! Paga antes que o gatinho veja."
            receitas > 0 && gastos > receitas -> "Mês no vermelho... hoje só olha, não compra!"
            receitas > 0 && gastos <= receitas * 7 / 10 && hoje.dayOfMonth >= 20 -> "Tá sobrando dinheiro! Me dá um sorvete?"
            else -> fraseDoDia(agora.dayOfWeek)
        }
        return "${saudacao(agora.hour)} $frase"
    }
}

/** Notificação da Alice no topo: desce, fica [Alice.TEMPO_MS] e sobe. Tocar fecha antes. */
@Composable
fun AliceAviso(d: Dados) {
    var visivel by remember { mutableStateOf(false) }
    val texto = remember { Alice.fala(d, LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        if (Alice.jaFalou) return@LaunchedEffect
        Alice.jaFalou = true
        visivel = true
        delay(Alice.TEMPO_MS)
        visivel = false
    }
    AnimatedVisibility(
        visivel,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(18.dp)).background(Cores.Fundo).clickable { visivel = false }
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painterResource(R.drawable.alice_avatar), contentDescription = "Alice",
                modifier = Modifier.size(44.dp).clip(CircleShape).border(2.dp, Cores.Destaque, CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Alice", fontSize = 12.sp, color = Cores.Destaque, fontWeight = FontWeight.Bold)
                Text(texto, fontSize = 14.sp, color = Cores.Texto, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
