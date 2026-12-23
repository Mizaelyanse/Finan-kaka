package com.financasalice.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

enum class Filtro(val rotulo: String) { Todos("Todos"), Receitas("Receitas"), Despesas("Despesas"), Cartao("Cartão"), Pendentes("A pagar") }

/** Lançamentos sem categoria também têm a sua bolinha no filtro. */
private const val SEM_CATEGORIA = 0L

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TelaLancamentos(repo: Repositorio, mes: YearMonth, mudarMes: (YearMonth) -> Unit, oculto: Boolean, abrir: (Lancamento) -> Unit) {
    val d = repo.dados
    var filtro by rememberSaveable { mutableStateOf(Filtro.Todos) }
    var busca by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf<Long?>(null) } // null = todas

    val doMes = d.lancamentos.filter { Calculos.doMes(it, mes) }
    val doTipo = doMes.filter { l ->
        when (filtro) {
            Filtro.Todos -> true
            Filtro.Receitas -> l.tipo == Tipo.RECEITA
            Filtro.Despesas -> l.tipo == Tipo.DESPESA || l.tipo == Tipo.PAGAMENTO_FATURA
            Filtro.Cartao -> l.tipo == Tipo.DESPESA_CARTAO
            Filtro.Pendentes -> !l.pago && (l.tipo == Tipo.DESPESA || l.tipo == Tipo.RECEITA)
        }
    }
    // Só as categorias usadas no mês, sempre na mesma ordem (a dos cadastros)
    val usadas = doTipo.map { it.categoriaId ?: SEM_CATEGORIA }.toSet() + setOfNotNull(categoria)
    val categorias = d.categorias.filter { it.id in usadas }.map { it.id } + listOf(SEM_CATEGORIA).filter { it in usadas }
    val lista = doTipo.filter { categoria == null || (it.categoriaId ?: SEM_CATEGORIA) == categoria }.filter { l ->
        busca.isBlank() || listOf(l.descricao, d.categoria(l.categoriaId)?.nome.orEmpty(), l.observacao).any { it.contains(busca.trim(), ignoreCase = true) }
    }.sortedWith(compareByDescending<Lancamento> { it.data }.thenByDescending { it.id })

    val entradas = doMes.filter { it.tipo == Tipo.RECEITA }.sumOf { it.valor }
    val saidas = Calculos.gastos(d, mes)

    Column(Modifier.fillMaxSize()) {
        val atual = YearMonth.now()
        val saldo = if (mes == atual) Calculos.saldoTotal(d, LocalDate.now()) else Calculos.saldoTotal(d, mes.atEndOfMonth())
        Column(Modifier.fillMaxWidth().background(Cores.Barra).statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Transações", color = Cores.TextoBarra, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).background(Cores.BarraForte).padding(horizontal = 26.dp, vertical = 9.dp),
            )
            SeletorMes(mes, mudarMes)
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(Cores.Cartao).padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PainelValor("Saldo atual", Formato.moeda(saldo, oculto), if (saldo < 0) Cores.Despesa else Cores.Receita, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(40.dp).background(Cores.Borda))
                Spacer(Modifier.width(16.dp))
                PainelValor("Balanço mensal", Formato.moeda(entradas - saidas, oculto), if (entradas - saidas < 0) Cores.Despesa else Cores.Receita, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth().background(Cores.Cartao).padding(horizontal = 18.dp).padding(bottom = 12.dp)) {
                Text("Entradas ${Formato.moeda(entradas, oculto)}", color = Cores.TextoSuave, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text("Saídas ${Formato.moeda(saidas, oculto)}", color = Cores.TextoSuave, fontSize = 12.sp)
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 14.dp, end = 14.dp, bottom = 100.dp)) {
            item {
                Spacer(Modifier.height(12.dp))
                Campo("Buscar", busca, { busca = it })
                Spacer(Modifier.height(10.dp))
            }
            // Filtros grudados no topo: continuam à mão enquanto a lista rola
            stickyHeader(key = "filtros") {
                Column(Modifier.fillMaxWidth().background(Cores.Fundo).padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Filtro.entries.forEach { f -> PilulaFiltro(f.rotulo, f == filtro) { filtro = f } }
                    }
                    if (categorias.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categorias.forEach { id ->
                            val c = d.categoria(id)
                            // Tocar de novo na mesma cor volta para todas
                            PilulaFiltro(c?.nome ?: "Sem categoria", id == categoria, corCategoria(c)) { categoria = if (categoria == id) null else id }
                        }
                    }
                    categoria?.let { id ->
                        val c = d.categoria(id)
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(corCategoria(c).copy(alpha = 0.18f)).padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${c?.nome ?: "Sem categoria"} em ${Formato.mes(mes).lowercase()}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(if (lista.size == 1) "1 lançamento" else "${lista.size} lançamentos", color = Cores.TextoSuave, fontSize = 12.sp)
                            }
                            Text(Formato.moeda(lista.sumOf { it.valor }, oculto), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                }
            }
            item {
                if (lista.isEmpty()) {
                    if (doMes.isEmpty()) VazioIlustrado("Nenhuma transação em ${Formato.mes(mes).lowercase()}", "Adicione suas receitas e despesas usando o botão (+).")
                    else Vazio("Nada encontrado com esse filtro.", Modifier.padding(top = 20.dp))
                }
            }
            val porDia = lista.groupBy { it.data }
            porDia.forEach { (dia, itens) ->
                item(key = "dia$dia") { TituloSecao(Formato.diaPorExtenso(dia)) }
                items(itens, key = { it.id }) { l ->
                    Box(Modifier.padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp)).background(Cores.Cartao).padding(horizontal = 12.dp)) {
                        LinhaLancamento(l, d, oculto) { abrir(l) }
                    }
                }
            }
        }
    }
}

/** Pílula de filtro. Com [cor], leva a bolinha da categoria e fica toda na cor quando escolhida. */
@Composable
private fun PilulaFiltro(texto: String, escolhida: Boolean, cor: Color? = null, tocar: () -> Unit) {
    val fundo = if (escolhida) cor ?: Cores.Destaque else Cores.Cartao
    val tinta = if (!escolhida) (if (cor == null) Cores.TextoSuave else Cores.Texto) else if (cor != null && cor.luminance() > 0.3f) Color.Black else Color.White
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(fundo).clickable(onClick = tocar).padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (cor != null && !escolhida) { Bolinha(cor, 13.dp); Spacer(Modifier.width(6.dp)) }
        Text(texto, fontSize = 12.sp, maxLines = 1, color = tinta, fontWeight = if (escolhida) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun PainelValor(rotulo: String, valor: String, cor: Color, modifier: Modifier) {
    Column(modifier) {
        Text(rotulo, color = Cores.TextoSuave, fontSize = 13.sp)
        Text(valor, color = cor, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Estado vazio com um desenho simples (moedas empilhadas). */
@Composable
fun VazioIlustrado(titulo: String, texto: String) {
    Column(Modifier.fillMaxWidth().padding(top = 40.dp, bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.Canvas(Modifier.size(150.dp, 110.dp)) {
            val w = size.width; val h = size.height
            drawOval(Cores.Cartao, androidx.compose.ui.geometry.Offset(0f, h * 0.78f), androidx.compose.ui.geometry.Size(w, h * 0.2f))
            listOf(0.22f to 5, 0.5f to 8, 0.78f to 3).forEach { (x, n) ->
                repeat(n) { i ->
                    val y = h * 0.8f - i * h * 0.085f
                    drawOval(Cores.Borda, androidx.compose.ui.geometry.Offset(w * x - w * 0.12f, y - h * 0.05f), androidx.compose.ui.geometry.Size(w * 0.24f, h * 0.1f))
                    drawOval(Cores.TextoApagado, androidx.compose.ui.geometry.Offset(w * x - w * 0.12f, y - h * 0.08f), androidx.compose.ui.geometry.Size(w * 0.24f, h * 0.1f))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(titulo, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(texto, color = Cores.TextoSuave, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
    }
}

/** Uma linha de lançamento: ícone, descrição, categoria/conta e valor. */
@Composable
fun LinhaLancamento(l: Lancamento, d: Dados, oculto: Boolean, compacta: Boolean = false, tocar: () -> Unit) {
    val cat = d.categoria(l.categoriaId)
    val titulo = l.descricao.ifBlank { cat?.nome ?: l.tipo.rotulo }
    val onde = when (l.tipo) {
        Tipo.TRANSFERENCIA -> "${d.conta(l.contaId)?.nome ?: "?"} → ${d.conta(l.contaDestinoId)?.nome ?: "?"}"
        Tipo.DESPESA_CARTAO -> d.cartao(l.cartaoId)?.nome ?: "Cartão"
        Tipo.PAGAMENTO_FATURA -> d.conta(l.contaId)?.nome ?: ""
        else -> d.conta(l.contaId)?.nome ?: ""
    }
    val detalhe = listOfNotNull(
        cat?.nome?.takeIf { l.tipo != Tipo.TRANSFERENCIA && l.tipo != Tipo.PAGAMENTO_FATURA },
        onde.ifBlank { null },
        if (l.parcelas > 1) "${l.parcela}/${l.parcelas}" else null,
        if (compacta) Formato.diaMes(l.data) else null,
    ).joinToString(" · ")
    val sinal = when (l.tipo) { Tipo.RECEITA -> "+"; Tipo.TRANSFERENCIA -> ""; else -> "-" }
    val pendente = !l.pago && (l.tipo == Tipo.RECEITA || l.tipo == Tipo.DESPESA)
    Row(Modifier.fillMaxWidth().clickable(onClick = tocar).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconeTipo(l.tipo, cor = if (l.tipo == Tipo.DESPESA || l.tipo == Tipo.RECEITA || l.tipo == Tipo.DESPESA_CARTAO) corCategoria(cat).takeIf { cat != null } ?: corTipo(l.tipo) else corTipo(l.tipo))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detalhe.isNotBlank()) Text(detalhe, fontSize = 12.sp, color = Cores.TextoSuave, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                if (oculto) "R$ •••" else sinal + Formato.moeda(l.valor),
                color = when (l.tipo) {
                    Tipo.RECEITA -> Cores.Receita
                    Tipo.TRANSFERENCIA -> Cores.TextoSuave
                    else -> Cores.Despesa
                },
                fontWeight = FontWeight.Bold,
            )
            if (pendente) {
                val atrasado = l.data.isBefore(LocalDate.now())
                Text(
                    if (l.tipo == Tipo.RECEITA) "a receber" else if (atrasado) "atrasada" else "a pagar",
                    fontSize = 11.sp, color = if (atrasado && l.tipo == Tipo.DESPESA) Cores.Despesa else Cores.Aviso,
                )
            }
        }
    }
}
