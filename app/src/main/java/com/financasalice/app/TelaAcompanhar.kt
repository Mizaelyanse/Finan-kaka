package com.financasalice.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

// =====================================================================
// Gráficos: despesas ou receitas do mês por categoria
// =====================================================================

@Composable
fun TelaGraficos(repo: Repositorio, mes: YearMonth, mudarMes: (YearMonth) -> Unit, oculto: Boolean, voltar: () -> Unit) {
    val d = repo.dados
    var despesas by rememberSaveable { mutableStateOf(true) }
    val itens = if (despesas) Calculos.gastosPorCategoria(d, mes)
    else d.lancamentos.filter { it.tipo == Tipo.RECEITA && Calculos.doMes(it, mes) }
        .groupBy { it.categoriaId }.map { (c, l) -> d.categoria(c) to l.sumOf { it.valor } }.sortedByDescending { it.second }
    val total = itens.sumOf { it.second }

    Column(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Topo("Gráficos", voltar)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { SeletorMes(mes, mudarMes, escuro = false) }
            Segmentos(listOf(true, false), despesas, { if (it) "Despesas" else "Receitas" }, { despesas = it })
            Bloco {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Rosca(itens.map { corCategoria(it.first) to it.second.toFloat() }, Modifier.size(210.dp), espessura = 30.dp)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (despesas) "Gastos" else "Receitas", color = Cores.TextoSuave, fontSize = 13.sp)
                        Text(Formato.moeda(total, oculto), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = if (despesas) Cores.Despesa else Cores.Receita)
                    }
                }
                if (despesas) Text("Inclui compras no cartão, pela data da compra.", color = Cores.TextoApagado, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
            }
            Bloco(titulo = "Por categoria") {
                if (itens.isEmpty()) Vazio(if (despesas) "Nenhuma despesa neste mês." else "Nenhuma receita neste mês.")
                itens.forEach { (c, v) ->
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Bolinha(corCategoria(c), 12.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(c?.nome ?: "Sem categoria", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${v * 100 / total}%", color = Cores.TextoSuave, fontSize = 13.sp)
                            Spacer(Modifier.width(12.dp))
                            Text(Formato.moeda(v, oculto), fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Progresso(v.toFloat() / total, corCategoria(c), altura = 6.dp)
                    }
                }
            }
        }
    }
}

// =====================================================================
// Calendário: o mês em grade, com o que entrou e saiu em cada dia
// =====================================================================

@Composable
fun TelaCalendario(repo: Repositorio, mes: YearMonth, mudarMes: (YearMonth) -> Unit, oculto: Boolean, voltar: () -> Unit, abrir: (Lancamento) -> Unit) {
    val d = repo.dados
    val hoje = Relogio.hoje
    var diaTexto by rememberSaveable(mes.toString()) { mutableStateOf((if (YearMonth.from(hoje) == mes) hoje else mes.atDay(1)).toString()) }
    val selecionado = LocalDate.parse(diaTexto)
    val doMes = d.lancamentos.filter { Calculos.doMes(it, mes) }.groupBy { it.data }

    Column(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Topo("Calendário", voltar)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { SeletorMes(mes, mudarMes, escuro = false) }
            Bloco {
                Row(Modifier.fillMaxWidth()) {
                    listOf("D", "S", "T", "Q", "Q", "S", "S").forEach {
                        Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, color = Cores.TextoSuave, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                val vazios = mes.atDay(1).dayOfWeek.value % 7 // domingo = 0
                val celulas = List(vazios) { null } + (1..mes.lengthOfMonth()).map { mes.atDay(it) }
                celulas.chunked(7).forEach { semana ->
                    Row(Modifier.fillMaxWidth()) {
                        semana.forEach { dia ->
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp)) {
                                if (dia != null) DiaCalendario(dia, doMes[dia].orEmpty(), dia == selecionado, dia == hoje) { diaTexto = dia.toString() }
                            }
                        }
                        repeat(7 - semana.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row {
                    Bolinha(Cores.Receita, 8.dp); Text("  entrada", fontSize = 11.sp, color = Cores.TextoSuave)
                    Spacer(Modifier.width(12.dp))
                    Bolinha(Cores.Despesa, 8.dp); Text("  saída", fontSize = 11.sp, color = Cores.TextoSuave)
                    Spacer(Modifier.width(12.dp))
                    Bolinha(Cores.Aviso, 8.dp); Text("  a pagar", fontSize = 11.sp, color = Cores.TextoSuave)
                }
            }
            val doDia = doMes[selecionado].orEmpty().sortedByDescending { it.id }
            Bloco(titulo = Formato.diaPorExtenso(selecionado, hoje).replaceFirstChar { it.uppercase() }) {
                if (doDia.isEmpty()) Vazio("Nada neste dia.")
                doDia.forEach { LinhaLancamento(it, d, oculto) { abrir(it) } }
            }
        }
    }
}

@Composable
private fun DiaCalendario(dia: LocalDate, itens: List<Lancamento>, selecionado: Boolean, hoje: Boolean, tocar: () -> Unit) {
    val entra = itens.any { it.tipo == Tipo.RECEITA }
    val sai = itens.any { it.tipo == Tipo.DESPESA || it.tipo == Tipo.DESPESA_CARTAO || it.tipo == Tipo.PAGAMENTO_FATURA }
    val pendente = itens.any { !it.pago && (it.tipo == Tipo.DESPESA || it.tipo == Tipo.RECEITA) }
    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
            .background(if (selecionado) Cores.Destaque else Color.Transparent)
            .then(if (hoje && !selecionado) Modifier.border(1.dp, Cores.TextoSuave, RoundedCornerShape(10.dp)) else Modifier)
            .clickable(onClick = tocar),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("${dia.dayOfMonth}", color = if (selecionado) Cores.SobreDestaque else Cores.Texto, fontWeight = if (selecionado || hoje) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(6.dp)) {
            if (entra) Box(Modifier.size(5.dp).clip(CircleShape).background(Cores.Receita))
            if (sai) Box(Modifier.size(5.dp).clip(CircleShape).background(Cores.Despesa))
            if (pendente) Box(Modifier.size(5.dp).clip(CircleShape).background(Cores.Aviso))
        }
    }
}
