package com.financasalice.app

import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.YearMonth
import kotlin.random.Random

/** O que a Alice fala no topo da Principal (as frases ficam em FrasesAlice). */
object Alice {
    /** Já apareceu desde que o app foi aberto? (uma vez por abertura; voltar depois de um tempo fora conta, ver Relogio) */
    var jaFalou = false

    const val TEMPO_MS = 7_000L

    /** Quantas falas ela lembra para não repetir. */
    const val MEMORIA = 60

    /**
     * Sorteia a fala de agora. Cada assunto que vale neste momento entra com um peso (o que é útil,
     * como conta vencendo, pesa mais), e o que já foi dito há pouco fica de fora.
     * [vistas]: últimas falas, da mais antiga para a mais nova.
     */
    fun fala(d: Dados, agora: LocalDateTime, vistas: List<String> = emptyList(), sorte: Random = Random): String {
        val grupos = assuntos(d, agora)
        val novos = grupos.map { (peso, frases) -> peso to frases.filter { it !in vistas } }.filter { it.second.isNotEmpty() }
        // Já falou tudo que podia: volta para a que foi dita há mais tempo
        if (novos.isEmpty()) return grupos.flatMap { it.second }.minBy { vistas.lastIndexOf(it) }
        var n = sorte.nextInt(novos.sumOf { it.first })
        for ((peso, frases) in novos) { if (n < peso) return frases[sorte.nextInt(frases.size)]; n -= peso }
        return novos.last().second.first()
    }

    /** Assuntos que valem agora, com o peso de cada um no sorteio. */
    internal fun assuntos(d: Dados, agora: LocalDateTime): List<Pair<Int, List<String>>> {
        val f = FrasesAlice
        if (agora.hour in 0..4) return listOf(1 to f.madrugada)
        val hoje = agora.toLocalDate()
        val mes = YearMonth.from(hoje)
        val doMes = d.lancamentos.filter { Calculos.doMes(it, mes) }
        val receitas = doMes.filter { it.tipo == Tipo.RECEITA }.sumOf { it.valor }
        val gastos = Calculos.gastos(d, mes)
        val aPagar = d.lancamentos.filter { it.tipo == Tipo.DESPESA && !it.pago }.map { it.data }
        val ultima = d.lancamentos.map { it.data }.filter { !it.isAfter(hoje) }.maxOrNull()
        return buildList {
            fun se(vale: Boolean, peso: Int, frases: List<String>) { if (vale && frases.isNotEmpty()) add(peso to frases) }
            se(true, 6, f.data(hoje))
            // Úteis: ajudam a não esquecer
            se(aPagar.any { it == hoje }, 8, f.venceHoje)
            se(aPagar.any { it.isBefore(hoje) }, 6, f.atrasada)
            se(aPagar.any { it == hoje.plusDays(1) }, 6, f.venceAmanha)
            se(d.cartoes.any { c ->
                !c.arquivado && listOf(mes, mes.plusMonths(1)).any { m ->
                    Calculos.dataVencimento(c, m) in hoje..hoje.plusDays(2) && Calculos.faltaPagarFatura(d, c, m) > 0
                }
            }, 6, f.fatura)
            // Situação do mês
            se(doMes.isEmpty(), 8, f.semLancamento)
            se(ultima != null && ultima.isBefore(hoje.minusDays(5)), 5, f.sumiu)
            se(doMes.any { it.tipo == Tipo.RECEITA && it.pago && it.data == hoje }, 5, f.dinheiroHoje)
            se(receitas > 0 && gastos > receitas, 5, f.vermelho)
            se(receitas > 0 && gastos <= receitas * 7 / 10 && hoje.dayOfMonth >= 20, 5, f.sobrando)
            se(Calculos.metas(d).any { Calculos.progressoMeta(it) in 0.8f..0.999f }, 3, f.metaQuase)
            se(d.avisos.any { it.ativo && Calculos.nivelBronca(Calculos.gastoNaCategoria(d, it.categoriaId, mes), it.limite) > 0 }, 3, f.gatinhoContou)
            se(Evitavel.doMes(d, mes).size >= 3, 3, f.evitaveis)
            // Sempre no sorteio
            se(true, 3, when (agora.hour) { in 5..11 -> f.manha; in 12..17 -> f.tarde; else -> f.noite })
            se(true, 3, f.semana(agora.dayOfWeek))
            se(true, 4, f.gerais)
        }
    }

    // ---------- Memória das últimas falas ----------
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("alice", Context.MODE_PRIVATE)
    fun vistas(ctx: Context): List<String> = prefs(ctx).getString("vistas", "").orEmpty().split("\n").filter { it.isNotEmpty() }
    fun lembrar(ctx: Context, frase: String) =
        prefs(ctx).edit().putString("vistas", (vistas(ctx) - frase + frase).takeLast(MEMORIA).joinToString("\n")).apply()
}

/** Notificação da Alice no topo: desce, fica [Alice.TEMPO_MS] e sobe. Tocar fecha antes. */
@Composable
fun AliceAviso(d: Dados) {
    var visivel by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val abertura = Relogio.aberturas
    val texto = remember(abertura) { Alice.fala(d, LocalDateTime.now(), Alice.vistas(ctx)) }
    LaunchedEffect(abertura) {
        if (Alice.jaFalou) return@LaunchedEffect
        Alice.jaFalou = true
        Alice.lembrar(ctx, texto)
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
