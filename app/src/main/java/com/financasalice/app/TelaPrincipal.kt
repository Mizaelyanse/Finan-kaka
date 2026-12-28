package com.financasalice.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

/** Cabeçalho preto com o mês (setas para trocar) e o olho de esconder valores. */
@Composable
fun SeletorMes(mes: YearMonth, mudar: (YearMonth) -> Unit, modifier: Modifier = Modifier, escuro: Boolean = true) {
    val corSeta = if (escuro) Cores.TextoBarraSuave else Cores.TextoSuave
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { mudar(mes.minusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mês anterior", tint = corSeta)
        }
        Text(
            Formato.mes(mes), color = if (escuro) Cores.TextoBarra else Cores.Texto, fontSize = 19.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { mudar(YearMonth.from(Relogio.hoje)) }.padding(horizontal = 6.dp, vertical = 4.dp),
        )
        IconButton(onClick = { mudar(mes.plusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Próximo mês", tint = corSeta)
        }
    }
}

@Composable
fun TelaPrincipal(
    repo: Repositorio,
    mes: YearMonth,
    mudarMes: (YearMonth) -> Unit,
    oculto: Boolean,
    trocarOculto: () -> Unit,
    abrir: (Lancamento) -> Unit,
    abrirSub: (String) -> Unit,
    verTodos: () -> Unit,
    novaConta: () -> Unit,
    mostrarAlice: Boolean = true,
    pagar: (Lancamento) -> Unit = { repo.marcarPago(it, true) },
) {
    val d = repo.dados
    val hoje = Relogio.hoje
    val atual = YearMonth.from(hoje)
    val r = Calculos.resumo(d, mes)
    // Mês atual: saldo de hoje. Outro mês: saldo no fim dele.
    val saldo = if (mes == atual) Calculos.saldoTotal(d, hoje) else r.saldoFimDoMes
    val ate = if (mes == atual) hoje else mes.atEndOfMonth()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // ---------- Cabeçalho: saldo, olho, receitas e despesas ----------
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                .background(Brush.verticalGradient(listOf(Cores.Barra, Cores.Barra)))
                .statusBarsPadding()
                .padding(bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (mostrarAlice) AliceAviso(d)
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                LogoGato(42)
                Spacer(Modifier.weight(1f))
                SeletorMes(mes, mudarMes)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(42.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(if (mes == atual) "Saldo atual em contas" else "Saldo em contas no fim do mês", color = Cores.TextoBarraSuave, fontSize = 14.sp)
            TextoQueCabe(Formato.moeda(saldo, oculto), 36.sp, Modifier.padding(horizontal = 16.dp), Cores.TextoBarra, FontWeight.Bold)
            BotaoOlho(oculto, trocarOculto)
            if (!mes.isBefore(atual) && r.previsto != saldo) {
                TextoQueCabe(
                    "Previsto no fim do mês: " + Formato.moeda(r.previsto, oculto), 13.sp,
                    cor = if (r.previsto < 0) Cores.Despesa else Cores.TextoBarra, peso = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(50)).background(Cores.Fundo).padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ResumoSeta("Receitas", r.receitas, true, oculto, Modifier.weight(1f))
                ResumoSeta("Despesas", Calculos.gastos(d, mes), false, oculto, Modifier.weight(1f))
            }
        }

        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // ---------- Contas ----------
            TituloGrupo("Contas")
            Bloco {
                val contas = d.contas.filter { !it.arquivada }
                contas.forEachIndexed { i, c ->
                    val s = Calculos.saldoConta(d, c, ate)
                    Row(Modifier.fillMaxWidth().clickable { abrirSub(Sub.CONTAS) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconeBanco(c.banco, 40)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.nome, fontWeight = FontWeight.SemiBold)
                            Text(Formato.moeda(s, oculto), color = if (s < 0) Cores.Despesa else Cores.Receita, fontSize = 14.sp)
                        }
                    }
                    if (i < contas.lastIndex) Divisor()
                }
                Divisor()
                Spacer(Modifier.height(12.dp))
                BotaoPrincipal("Adicionar conta", Modifier.padding(horizontal = 24.dp), tocar = novaConta)
                Spacer(Modifier.height(12.dp))
                Divisor()
                LinhaValor("Total", Formato.moeda(contas.sumOf { Calculos.saldoConta(d, it, ate) }, oculto), negrito = true)
                val nasMetas = Calculos.metas(d).sumOf { it.guardado }
                if (nasMetas > 0) LinhaValor("Guardado nas metas", Formato.moeda(nasMetas, oculto), Cores.TextoSuave) { abrirSub(Sub.METAS) }
            }

            // ---------- Cartões ----------
            TituloGrupo("Cartões de crédito")
            Bloco {
                val cartoes = d.cartoes.filter { !it.arquivado }
                if (cartoes.isEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("▭", color = Cores.TextoSuave, fontSize = 34.sp)
                        Text("Nenhum cartão de crédito cadastrado.", fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text("Cadastre para acompanhar fatura e limite.", color = Cores.TextoSuave, fontSize = 13.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(14.dp))
                        BotaoPrincipal("Adicionar cartão", Modifier.padding(horizontal = 24.dp)) { abrirSub(Sub.CARTOES) }
                    }
                } else {
                    cartoes.forEachIndexed { i, c ->
                        ResumoCartao(d, c, mes, oculto) { abrirSub(Sub.fatura(c.id, mes)) }
                        if (i < cartoes.lastIndex) Divisor()
                    }
                }
            }

            // ---------- A pagar ----------
            val aPagar = Calculos.aPagar(d, mes)
            val faturas = Calculos.faturasAPagar(d, mes, hoje)
            if (aPagar.isNotEmpty() || faturas.isNotEmpty()) {
                TituloGrupo("Contas a pagar")
                ConviteAvisos()
                Bloco(titulo = "Pendentes", acao = { Text(Formato.moeda(aPagar.sumOf { it.valor } + faturas.sumOf { it.falta }, oculto), color = Cores.Despesa, fontWeight = FontWeight.Bold) }) {
                    faturas.forEach { f ->
                        val ver = { abrirSub(Sub.fatura(f.cartao.id, f.mes)) }
                        LinhaPendente("Fatura ${Formato.mesCurto(f.mes)} · ${f.cartao.nome}", f.vencimento, f.falta, hoje, oculto, ver, ver)
                    }
                    aPagar.take(6).forEach { l ->
                        LinhaPendente(l.descricao.ifBlank { d.categoria(l.categoriaId)?.nome ?: "Despesa" }, l.data, l.valor, hoje, oculto, { abrir(l) }) { pagar(l) }
                    }
                    if (aPagar.size > 6) TextButton(onClick = verTodos) { Text("Ver todas (${aPagar.size})", color = Cores.TextoSuave) }
                }
            }

            // ---------- Gastos evitáveis ----------
            QuadroEvitaveis(d, mes, oculto) { abrirSub(Sub.EVITAVEIS) }

            // ---------- Despesas por categoria ----------
            val gastos = Calculos.gastosPorCategoria(d, mes)
            TituloGrupo("Despesas por categoria")
            Bloco {
                if (gastos.isEmpty()) Vazio("Nenhuma despesa neste mês.")
                else {
                    val total = gastos.sumOf { it.second }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center) {
                            Rosca(gastos.map { corCategoria(it.first) to it.second.toFloat() }, Modifier.size(130.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Total", color = Cores.TextoSuave, fontSize = 11.sp)
                                Text(if (oculto) "•••" else Formato.moeda(total).removePrefix("R$ "), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            gastos.take(5).forEach { (cat, v) ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                                    Bolinha(corCategoria(cat), 10.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(cat?.nome ?: "Sem categoria", fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text((if (oculto) "•••" else Formato.moeda(v)) + "  ·  ${v * 100 / total}%", fontSize = 12.sp, color = Cores.TextoSuave)
                                    }
                                }
                            }
                            if (gastos.size > 5) Text("+ ${gastos.size - 5} categorias", fontSize = 12.sp, color = Cores.TextoApagado)
                        }
                    }
                }
            }

            // ---------- Últimos lançamentos ----------
            val ultimos = d.lancamentos.filter { Calculos.doMes(it, mes) }.sortedWith(compareByDescending<Lancamento> { it.data }.thenByDescending { it.id }).take(5)
            TituloGrupo("Últimas transações")
            Bloco(acao = null) {
                if (ultimos.isEmpty()) Vazio("Toque no + para lançar a primeira receita ou despesa.")
                ultimos.forEach { LinhaLancamento(it, d, oculto, compacta = true) { abrir(it) } }
                if (ultimos.isNotEmpty()) TextButton(onClick = verTodos) { Text("Ver todas", color = Cores.TextoSuave) }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

/** Receitas (seta para cima, verde) ou despesas (seta para baixo, vermelho) do cabeçalho. */
@Composable
private fun ResumoSeta(rotulo: String, valor: Centavos, entrada: Boolean, oculto: Boolean, modifier: Modifier) {
    val cor = if (entrada) Cores.Receita else Cores.Despesa
    // Quadrado branco: verde e vermelho com contraste total sobre o cabeçalho preto
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(Cores.Fundo).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(cor), contentAlignment = Alignment.Center) {
            Text(if (entrada) "↑" else "↓", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(rotulo, color = Cores.TextoSuave, fontSize = 12.sp)
            TextoQueCabe(Formato.moeda(valor, oculto), 16.sp, cor = cor, peso = FontWeight.Bold)
        }
    }
}

@Composable
fun TituloGrupo(texto: String) {
    Text(texto, color = Cores.TextoSuave, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, start = 4.dp))
}

@Composable
fun Divisor() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Cores.Borda))
}

@Composable
private fun LinhaPendente(titulo: String, vence: LocalDate, valor: Centavos, hoje: LocalDate, oculto: Boolean, abrir: () -> Unit, pagar: () -> Unit) {
    val atrasada = vence.isBefore(hoje)
    Row(Modifier.fillMaxWidth().clickable(onClick = abrir).padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titulo, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    atrasada -> "Atrasada · venceu ${Formato.diaMes(vence)}"
                    vence == hoje -> "Vence hoje"
                    else -> "Vence ${Formato.diaMes(vence)}"
                },
                fontSize = 12.sp, color = if (atrasada) Cores.Despesa else if (vence == hoje) Cores.AvisoTexto else Cores.TextoSuave,
            )
        }
        Text(Formato.moeda(valor, oculto), fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(10.dp))
        Text(
            "Pagar", color = Cores.SobreDestaque, fontWeight = FontWeight.Bold, fontSize = 13.sp,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(Cores.Destaque).clickable(onClick = pagar).padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/** Nome do cartão, fatura do mês e barra do limite. */
@Composable
fun ResumoCartao(d: Dados, c: Cartao, mes: YearMonth, oculto: Boolean, tocar: () -> Unit) {
    val total = Calculos.totalFatura(d, c, mes)
    val falta = Calculos.faltaPagarFatura(d, c, mes)
    val usado = Calculos.limiteUsado(d, c, Relogio.hoje)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = tocar).padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("▭", color = Cores.Cartao2, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(c.nome, fontWeight = FontWeight.SemiBold)
                val st = when {
                    total == 0L -> "Sem compras nesta fatura"
                    falta == 0L -> "Fatura paga"
                    Calculos.dataVencimento(c, mes).isBefore(Relogio.hoje) -> "Venceu ${Formato.diaMes(Calculos.dataVencimento(c, mes))}: não paga"
                    else -> "Vence ${Formato.diaMes(Calculos.dataVencimento(c, mes))}"
                }
                val vencida = falta > 0 && Calculos.dataVencimento(c, mes).isBefore(Relogio.hoje)
                Text(st, fontSize = 12.sp, color = if (total > 0 && falta == 0L) Cores.Receita else if (vencida) Cores.Despesa else Cores.TextoSuave)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Formato.moeda(total, oculto), fontWeight = FontWeight.Bold)
                Text("Fatura ${Formato.mesCurto(mes)}", fontSize = 11.sp, color = Cores.TextoApagado)
            }
        }
        Spacer(Modifier.height(8.dp))
        Progresso(if (c.limite > 0) usado.toFloat() / c.limite else 0f, if (c.limite > 0 && usado > c.limite) Cores.Despesa else Cores.Cartao2, altura = 6.dp)
        Spacer(Modifier.height(4.dp))
        Text(if (c.limite > 0) "Limite disponível: ${Formato.moeda(c.limite - usado, oculto)} de ${Formato.moeda(c.limite, oculto)}" else "Em aberto: ${Formato.moeda(usado, oculto)} · limite não informado", fontSize = 12.sp, color = Cores.TextoSuave)
    }
}

fun corCategoria(c: Categoria?): Color = if (c == null) Cores.Enfeite else Color(c.cor.toInt())

@Composable
fun TituloSecao(texto: String) {
    Text(texto.uppercase(), style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
}
