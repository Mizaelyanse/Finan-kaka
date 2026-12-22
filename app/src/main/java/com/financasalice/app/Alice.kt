package com.financasalice.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.YearMonth

/** O que a Alice fala no topo da Principal. Sem Android: testado no computador. */
object Alice {
    fun saudacao(hora: Int): String = when (hora) {
        in 0..4 -> "Gastando até essa hora? Vai dormir!"
        in 5..11 -> "Bom dia!"
        in 12..17 -> "Boa tarde!"
        else -> "Boa noite!"
    }

    fun fraseDoDia(dia: DayOfWeek): String = when (dia) {
        DayOfWeek.MONDAY -> "Segunda-feira! Semana nova, gastos novos... mas poucos, tá?"
        DayOfWeek.TUESDAY -> "Terça é dia de conferir se anotou tudo do fim de semana."
        DayOfWeek.WEDNESDAY -> "Metade da semana! Será que o dinheiro chega vivo na sexta?"
        DayOfWeek.THURSDAY -> "Quinta-feira: cuidado, o fim de semana tá chegando e o iFood sabe disso."
        DayOfWeek.FRIDAY -> "Sextou! Mas o saldo também precisa chegar na segunda, hein."
        DayOfWeek.SATURDAY -> "Sábado! Passeio bom é o que cabe no bolso."
        DayOfWeek.SUNDAY -> "Domingo é dia de descanso... do cartão também!"
    }

    /**
     * Falas de agora: a primeira já vem com a saudação. Comentários do mês entram na frente
     * da frase do dia quando têm algo a dizer. Tocar no balão passa para a próxima.
     */
    fun falas(d: Dados, agora: LocalDateTime): List<String> {
        val mes = YearMonth.from(agora)
        val hoje = agora.toLocalDate()
        val doMes = d.lancamentos.filter { Calculos.doMes(it, mes) }
        val receitas = doMes.filter { it.tipo == Tipo.RECEITA }.sumOf { it.valor }
        val gastos = Calculos.gastos(d, mes)
        val atrasadas = d.lancamentos.count { it.tipo == Tipo.DESPESA && !it.pago && it.data.isBefore(hoje) }
        val comentarios = buildList {
            if (doMes.isEmpty()) add("Ainda não anotou nada esse mês! Bora começar? É só tocar no +.")
            if (atrasadas > 0) add(if (atrasadas == 1) "Tem uma conta atrasada aí! Paga antes que o gatinho veja." else "Tem $atrasadas contas atrasadas! Paga antes que o gatinho veja.")
            if (receitas > 0 && gastos > receitas) add("Eita... o mês tá no vermelho. Hoje a gente só olha, não compra nada, tá?")
            if (receitas > 0 && gastos <= receitas * 7 / 10 && hoje.dayOfMonth >= 20) add("Tá sobrando dinheiro esse mês! Me dá um sorvete?")
        }
        val lista = comentarios + fraseDoDia(agora.dayOfWeek) + listOf(
            "Dinheiro não traz felicidade, mas anotar ele traz organização!",
            "Prometo não julgar seus gastos... o gatinho julga.",
            "Se o saldo tiver feio, finge que não viu e anota mesmo assim.",
        )
        return lista.mapIndexed { i, f -> if (i == 0) "${saudacao(agora.hour)} $f" else f }
    }
}

/** Avatar da Alice com o balão de fala. Tocar troca a frase. */
@Composable
fun AliceFalando(d: Dados, modifier: Modifier = Modifier) {
    val falas = Alice.falas(d, LocalDateTime.now())
    var i by rememberSaveable { mutableIntStateOf(0) }
    Row(modifier.fillMaxWidth().clickable { i++ }, verticalAlignment = Alignment.CenterVertically) {
        Image(
            painterResource(R.drawable.alice_avatar), contentDescription = "Alice",
            modifier = Modifier.size(52.dp).clip(CircleShape).border(2.dp, Cores.Destaque, CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        // Balão com a "pontinha" virada para a Alice
        Text(
            falas[i % falas.size],
            fontSize = 13.sp, color = Cores.Texto, fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp))
                .background(Cores.Fundo).padding(horizontal = 12.dp, vertical = 9.dp),
        )
    }
}
