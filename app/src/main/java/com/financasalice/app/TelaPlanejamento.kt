package com.financasalice.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.YearMonth

@Composable
fun TelaPlanejamento(repo: Repositorio, mes: YearMonth, mudarMes: (YearMonth) -> Unit, oculto: Boolean, abrirSub: (String) -> Unit) {
    val d = repo.dados
    var limiteDe by remember { mutableStateOf<Categoria?>(null) }
    val cats = d.categorias.filter { it.despesa }
    val comLimite = cats.mapNotNull { c -> d.orcamentos.firstOrNull { it.categoriaId == c.id }?.let { c to it.limite } }
    val semLimite = cats.filter { c -> d.orcamentos.none { it.categoriaId == c.id } }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(Cores.Barra).statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            SeletorMes(mes, mudarMes)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // ---------- Orçamento ----------
            val limiteTotal = comLimite.sumOf { it.second }
            val gastoTotal = comLimite.sumOf { Calculos.gastoNaCategoria(d, it.first.id, mes) }
            Bloco(titulo = "Orçamento do mês") {
                if (comLimite.isEmpty()) {
                    Vazio("Defina quanto quer gastar no máximo em cada categoria. O app avisa quando estiver perto do limite.")
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(Formato.moeda(gastoTotal, oculto), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("  de ${Formato.moeda(limiteTotal, oculto)}", color = Cores.TextoSuave, modifier = Modifier.padding(bottom = 3.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Progresso(if (limiteTotal > 0) gastoTotal.toFloat() / limiteTotal else 0f, corUso(gastoTotal, limiteTotal), altura = 10.dp)
                    Spacer(Modifier.height(6.dp))
                    val sobra = limiteTotal - gastoTotal
                    Text(
                        if (sobra >= 0) "Ainda pode gastar ${Formato.moeda(sobra, oculto)}" else "Passou ${Formato.moeda(-sobra, oculto)} do orçamento",
                        color = if (sobra >= 0) Cores.TextoSuave else Cores.Despesa, fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    comLimite.sortedByDescending { (c, l) -> Calculos.gastoNaCategoria(d, c.id, mes).toFloat() / l }.forEach { (c, limite) ->
                        val gasto = Calculos.gastoNaCategoria(d, c.id, mes)
                        Column(Modifier.fillMaxWidth().clickable { limiteDe = c }.padding(vertical = 9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Bolinha(corCategoria(c), 10.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(c.nome, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                Text("${Formato.moeda(gasto, oculto)} / ${Formato.moeda(limite, oculto)}", fontSize = 13.sp, color = Cores.TextoSuave)
                            }
                            Spacer(Modifier.height(6.dp))
                            Progresso(gasto.toFloat() / limite, corUso(gasto, limite), altura = 6.dp)
                            if (gasto > limite) Text("Passou ${Formato.moeda(gasto - limite, oculto)}", color = Cores.Despesa, fontSize = 12.sp)
                            else if (gasto * 100 >= limite * 80) Text("Perto do limite", color = Cores.AvisoTexto, fontSize = 12.sp)
                        }
                    }
                }
            }
            if (semLimite.isNotEmpty()) Bloco(titulo = "Categorias sem limite") {
                semLimite.forEach { c ->
                    val gasto = Calculos.gastoNaCategoria(d, c.id, mes)
                    Row(Modifier.fillMaxWidth().clickable { limiteDe = c }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Bolinha(corCategoria(c), 10.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(c.nome, modifier = Modifier.weight(1f))
                        if (gasto > 0) Text(Formato.moeda(gasto, oculto), color = Cores.TextoSuave, fontSize = 13.sp)
                        Spacer(Modifier.width(10.dp))
                        Text("Definir", color = Cores.Destaque, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            // ---------- Últimos meses ----------
            Bloco(titulo = "Últimos 6 meses", acao = { TextButton(onClick = { abrirSub(Sub.RELATORIO) }) { Text("Relatório", color = Cores.TextoSuave) } }) {
                GraficoBarras(Calculos.historico(d, mes, 6))
                Spacer(Modifier.height(8.dp))
                Row {
                    Bolinha(Cores.Receita, 10.dp); Text("  Receitas", fontSize = 12.sp, color = Cores.TextoSuave)
                    Spacer(Modifier.width(16.dp))
                    Bolinha(Cores.Despesa, 10.dp); Text("  Gastos", fontSize = 12.sp, color = Cores.TextoSuave)
                }
            }
            Spacer(Modifier.height(90.dp))
        }
    }

    limiteDe?.let { c ->
        val atual = d.orcamentos.firstOrNull { it.categoriaId == c.id }?.limite ?: 0L
        var v by remember(c.id) { mutableLongStateOf(atual) }
        AlertDialog(
            onDismissRequest = { limiteDe = null }, properties = DialogoDeCadastro,
            containerColor = Cores.CartaoAlto,
            title = { Text("Limite: ${c.nome}", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Quanto gastar no máximo por mês nesta categoria. Zero tira o limite.", color = Cores.TextoSuave, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    CampoValor("Limite mensal", v, { v = it })
                }
            },
            confirmButton = { TextButton(onClick = { repo.salvarOrcamento(c.id, v); limiteDe = null }) { Text("Salvar") } },
            dismissButton = { TextButton(onClick = { limiteDe = null }) { Text("Cancelar") } },
        )
    }
}

private fun corUso(gasto: Long, limite: Long) = when {
    limite <= 0 -> Cores.Destaque
    gasto > limite -> Cores.Despesa
    gasto * 100 >= limite * 80 -> Cores.Aviso
    else -> Cores.Destaque
}

/** Barras lado a lado: receitas (verde) e gastos (vermelho) de cada mês. */
@Composable
fun GraficoBarras(barras: List<Calculos.Barra>) {
    val maximo = barras.maxOfOrNull { maxOf(it.receitas, it.gastos) }?.takeIf { it > 0 } ?: 1L
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val n = barras.size
        val grupo = size.width / n
        val larg = (grupo * 0.28f).coerceAtMost(18.dp.toPx())
        drawLine(Cores.Borda, Offset(0f, size.height - 1), Offset(size.width, size.height - 1), 1.dp.toPx())
        barras.forEachIndexed { i, b ->
            val centro = grupo * i + grupo / 2
            val hR = size.height * b.receitas / maximo
            val hG = size.height * b.gastos / maximo
            val r = CornerRadius(4.dp.toPx())
            if (hR > 0) drawRoundRect(Cores.Receita, Offset(centro - larg - 2, size.height - hR), Size(larg, hR), r)
            if (hG > 0) drawRoundRect(Cores.Despesa, Offset(centro + 2, size.height - hG), Size(larg, hG), r)
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        barras.forEach {
            Text(Formato.mesCurto(it.mes).substringBefore("/"), fontSize = 11.sp, color = Cores.TextoSuave, textAlign = TextAlign.Center, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Clip)
        }
    }
}
