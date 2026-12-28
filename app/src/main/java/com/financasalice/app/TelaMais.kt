package com.financasalice.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

// =====================================================================
// Menu "Mais"
// =====================================================================

enum class GrupoMais(val rotulo: String) { Gerenciar("Gerenciar"), Acompanhar("Acompanhar"), Sobre("Sobre") }

@Composable
fun TelaMais(grupo: GrupoMais, mudarGrupo: (GrupoMais) -> Unit, mudarModo: (Boolean) -> Unit, abrir: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Topo("Mais opções", null) { SolELua(Cores.escuro, mudarModo) }
        Segmentos(GrupoMais.entries, grupo, { it.rotulo }, mudarGrupo, Modifier.padding(horizontal = 14.dp))
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(Cores.Cartao)
                .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp),
        ) {
            when (grupo) {
                GrupoMais.Gerenciar -> {
                    ItemMenuMais("▤", "Contas", "Carteira, banco, poupança") { abrir(Sub.CONTAS) }
                    ItemMenuMais("▭", "Cartões de crédito", "Limite, faturas e pagamento") { abrir(Sub.CARTOES) }
                    ItemMenuMais("◎", "Metas", "Objetivos para juntar dinheiro") { abrir(Sub.METAS) }
                    ItemMenuMais("◆", "Categorias", "Nomes e cores") { abrir(Sub.CATEGORIAS) }
                    ItemMenuMais("↻", "Contas fixas", "Aluguel, luz, salário: lançados todo mês") { abrir(Sub.FIXAS) }
                    ItemMenuMais("◷", "Avisos de vencimento", "O celular avisa antes da conta vencer") { abrir(Sub.AVISOS) }
                    ItemMenuMais("◕", "Bronca do gatinho", "Pop-up quando gastar demais numa categoria") { abrir(Sub.GATINHO) }
                    ItemMenuMais("⇩", "Backup e restaurar", "Guardar uma cópia dos dados") { abrir(Sub.BACKUP) }
                    ItemMenuMais("⇧", "Exportar planilha", "Excel / Google Planilhas", ultimo = true) { abrir(Sub.BACKUP) }
                }
                GrupoMais.Acompanhar -> {
                    ItemMenuMais("◔", "Gráficos", "Para onde vai e de onde vem o dinheiro") { abrir(Sub.GRAFICOS) }
                    ItemMenuMais("◌", "Gastos evitáveis", "O que dava pra não ter gastado") { abrir(Sub.EVITAVEIS) }
                    ItemMenuMais("▥", "Balanço mensal", "Mês a mês: receitas, gastos e médias") { abrir(Sub.RELATORIO) }
                    ItemMenuMais("▦", "Calendário", "Transações e vencimentos por dia", ultimo = true) { abrir(Sub.CALENDARIO) }
                }
                GrupoMais.Sobre -> {
                    ItemMenuMais("☆", "Sobre", "Finanças Digital · BLVCK BLOC") { abrir(Sub.SOBRE) }
                    ItemMenuMais("◇", "Privacidade", "Seus dados ficam só neste celular", ultimo = true) { abrir(Sub.SOBRE) }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

/** Sol (dia) e lua (noite): troca o modo do app. */
@Composable
fun SolELua(escuro: Boolean, mudar: (Boolean) -> Unit) {
    Row(
        Modifier.padding(end = 8.dp).clip(RoundedCornerShape(50)).background(Cores.BarraForte).padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(false to "☀", true to "☾").forEach { (noite, icone) ->
            val sel = noite == escuro
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(if (sel) Cores.Destaque else Color.Transparent)
                    .clickable { mudar(noite) }
                    .semantics { contentDescription = if (noite) "Modo noturno" else "Modo dia" },
                contentAlignment = Alignment.Center,
            ) {
                Text(icone, fontSize = 18.sp, color = if (sel) Color.White else Cores.TextoSuave, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ItemMenuMais(icone: String, titulo: String, sub: String, ultimo: Boolean = false, tocar: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = tocar).padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { Text(icone, fontSize = 20.sp, color = Cores.Texto) }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, fontSize = 17.sp)
            Text(sub, fontSize = 12.sp, color = Cores.TextoSuave)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Cores.Enfeite)
    }
    if (!ultimo) Divisor()
}

@Composable
fun ItemLista(titulo: String, sub: String? = null, direita: String? = null, corDireita: Color = Cores.Texto, icone: (@Composable () -> Unit)? = null, tocar: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = tocar).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icone != null) { icone(); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(titulo, fontWeight = FontWeight.SemiBold)
            if (sub != null) Text(sub, color = Cores.TextoSuave, fontSize = 12.sp)
        }
        if (direita != null) Text(direita, color = corDireita, fontWeight = FontWeight.SemiBold)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Cores.Enfeite)
    }
}

/** Tela interna com rolagem e um botão de adicionar no fim. */
@Composable
private fun TelaLista(titulo: String, voltar: () -> Unit, conteudo: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Topo(titulo, voltar)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            conteudo()
            Spacer(Modifier.height(20.dp))
        }
    }
}

// =====================================================================
// Contas
// =====================================================================

@Composable
fun TelaContas(repo: Repositorio, oculto: Boolean, voltar: () -> Unit) {
    val d = repo.dados
    var editando by remember { mutableStateOf<Conta?>(null) }
    var nova by rememberSaveable { mutableStateOf(false) }
    var excluir by remember { mutableStateOf<Conta?>(null) }
    val hoje = Relogio.hoje
    TelaLista("Contas", voltar) {
        Bloco {
            Text("Total em contas", color = Cores.TextoSuave, fontSize = 13.sp)
            Text(Formato.moeda(Calculos.saldoTotal(d, hoje), oculto), fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Bloco {
            val ativas = d.contas.filter { !it.arquivada }
            if (ativas.isEmpty()) Vazio("Nenhuma conta.")
            ativas.forEach { c ->
                val s = Calculos.saldoConta(d, c, hoje)
                ItemLista(c.nome, "Toque para editar", Formato.moeda(s, oculto), if (s < 0) Cores.Despesa else Cores.Texto, icone = { IconeBanco(c.banco) }) { editando = c }
            }
        }
        val arquivadas = d.contas.filter { it.arquivada }
        if (arquivadas.isNotEmpty()) Bloco(titulo = "Arquivadas") {
            arquivadas.forEach { c -> ItemLista(c.nome, "Fora do total · toque para reativar", Formato.moeda(Calculos.saldoConta(d, c, hoje), oculto), Cores.TextoApagado, icone = { IconeBanco(c.banco) }) { repo.salvarConta(c.copy(arquivada = false)) } }
        }
        BotaoSecundario("+ Nova conta") { nova = true }
    }
    if (nova || editando != null) {
        EditarConta(editando?.let { c -> d.conta(c.id) ?: c }, { nova = false; editando = null }, saldoHoje = editando?.let { Calculos.saldoConta(d, it, hoje) }, excluir = { excluir = it; editando = null }) { repo.salvarConta(it); nova = false; editando = null }
    }
    excluir?.let { c ->
        val usada = Calculos.temHistorico(d, c)
        val saldo = Calculos.saldoConta(d, c, hoje)
        val passa = d.fixas.any { it.contaId == c.id } || d.lancamentos.any { it.contaId == c.id && !it.pago }
        Confirmar(
            "Excluir conta",
            listOfNotNull(
                if (usada) "\"${c.nome}\" tem lançamentos, então será arquivada (some das listas, mas o histórico fica)." else "Excluir a conta \"${c.nome}\"?",
                if (saldo != 0L) "O saldo dela (${Formato.moeda(saldo, oculto)}) sai do total." else null,
                Calculos.contaSubstituta(d, c)?.takeIf { passa }?.let { "As contas fixas e as contas a pagar dela passam para \"${it.nome}\"." },
            ).joinToString("\n\n"),
            if (usada) "Arquivar" else "Excluir",
            confirmar = { repo.excluirConta(c); excluir = null }, cancelar = { excluir = null },
        )
    }
}

/** Campos do cadastro de conta (separados do diálogo para dar para testar). */
@Composable
internal fun CamposConta(
    banco: String, trocarBanco: () -> Unit, nome: String, mudarNome: (String) -> Unit,
    saldo: Centavos, mudarSaldo: (Centavos) -> Unit, negativo: Boolean, mudarNegativo: (Boolean) -> Unit, emUso: Boolean = false, fim: @Composable () -> Unit = {},
) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CampoClicavel("Banco", Bancos.porId(banco)?.nome ?: "Outro", icone = { IconeBanco(banco, 32) }, tocar = trocarBanco)
        Campo("Nome da conta", nome, mudarNome)
        CampoValor(if (emUso) "Saldo de hoje" else "Saldo inicial", kotlin.math.abs(saldo), mudarSaldo)
        Interruptor("Saldo negativo", negativo, mudar = mudarNegativo)
        Text(if (emUso) "Diferente do banco? Digite quanto tem lá agora. Seus lançamentos não mudam." else "Quanto a conta tem agora, antes do primeiro lançamento.", color = Cores.TextoSuave, fontSize = 12.sp)
        fim()
    }
}

@Composable
fun EditarConta(conta: Conta?, fechar: () -> Unit, saldoHoje: Centavos? = null, excluir: ((Conta) -> Unit)? = null, salvar: (Conta) -> Unit) {
    var nome by rememberSaveable { mutableStateOf(conta?.nome ?: "") }
    var saldo by rememberSaveable { mutableLongStateOf(saldoHoje ?: conta?.saldoInicial ?: 0L) }
    var negativo by rememberSaveable { mutableStateOf(saldo < 0) }
    var banco by rememberSaveable { mutableStateOf(conta?.banco ?: Bancos.OUTRO) }
    // Conta nova começa pela lista de bancos
    var escolhendo by rememberSaveable { mutableStateOf(conta == null) }
    if (escolhendo) {
        EscolherBanco(fechar = { escolhendo = false }) { id ->
            nome = Bancos.nomeAoEscolher(nome, banco, id)
            banco = id
            escolhendo = false
        }
        return
    }
    AlertDialog(
        onDismissRequest = fechar, properties = DialogoDeCadastro,
        containerColor = Cores.CartaoAlto,
        title = { Text(if (conta == null) "Nova conta" else "Editar conta", fontWeight = FontWeight.Bold) },
        text = {
            CamposConta(banco, { escolhendo = true }, nome, { nome = it }, saldo, { saldo = it }, negativo, { negativo = it }, emUso = saldoHoje != null) {
                if (conta != null && excluir != null) TextButton(onClick = { excluir(conta) }) { Text("Excluir conta", color = Cores.Despesa) }
            }
        },
        confirmButton = {
            TextButton(enabled = nome.isNotBlank(), onClick = umaVez {
                val v = kotlin.math.abs(saldo) * if (negativo) -1 else 1
                salvar((conta ?: Conta(0, "")).copy(nome = nome.trim(), saldoInicial = if (conta != null && saldoHoje != null) conta.saldoInicial + v - saldoHoje else v, banco = banco))
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = fechar) { Text("Cancelar") } },
    )
}

// =====================================================================
// Cartões e fatura
// =====================================================================

@Composable
fun TelaCartoes(repo: Repositorio, mes: YearMonth, oculto: Boolean, voltar: () -> Unit, abrirFatura: (Cartao, YearMonth) -> Unit) {
    val d = repo.dados
    var editando by remember { mutableStateOf<Cartao?>(null) }
    var novo by rememberSaveable { mutableStateOf(false) }
    var excluir by remember { mutableStateOf<Cartao?>(null) }
    TelaLista("Cartões de crédito", voltar) {
        val ativos = d.cartoes.filter { !it.arquivado }
        if (ativos.isEmpty()) Bloco { Vazio("Cadastre seu cartão para lançar compras, parceladas ou não, e acompanhar a fatura e o limite.") }
        ativos.forEach { c ->
            Bloco(titulo = c.nome, acao = { TextButton(onClick = { editando = c }) { Text("Editar", color = Cores.TextoSuave) } }) {
                ResumoCartao(d, c, mes, oculto) { abrirFatura(c, mes) }
                Text("Fecha dia ${c.diaFechamento} · vence dia ${c.diaVencimento}", color = Cores.TextoApagado, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                BotaoSecundario("Ver fatura") { abrirFatura(c, mes) }
            }
        }
        val arquivados = d.cartoes.filter { it.arquivado }
        if (arquivados.isNotEmpty()) Bloco(titulo = "Arquivados") {
            arquivados.forEach { c -> ItemLista(c.nome, "Arquivado · toque para reativar") { repo.salvarCartao(c.copy(arquivado = false)) } }
        }
        BotaoSecundario("+ Novo cartão") { novo = true }
    }
    if (novo || editando != null) {
        EditarCartao(editando, { novo = false; editando = null }, { excluir = it; editando = null }) { repo.salvarCartao(it); novo = false; editando = null }
    }
    excluir?.let { c ->
        val usado = d.lancamentos.any { it.cartaoId == c.id }
        val deve = Calculos.limiteUsado(d, c, Relogio.hoje)
        Confirmar(
            "Excluir cartão",
            (if (usado) "\"${c.nome}\" tem compras lançadas, então será arquivado (o histórico fica)." + (if (deve > 0) "\n\nAinda faltam ${Formato.moeda(deve, oculto)} em faturas: elas aparecem em Contas a pagar até você pagar." else "") else "Excluir o cartão \"${c.nome}\"?") +
                if (d.fixas.any { it.cartaoId == c.id }) "\n\nAs contas fixas dele passam para ${d.cartoes.firstOrNull { !it.arquivado && it.id != c.id }?.let { "o cartão \"${it.nome}\"" } ?: "uma conta, como \"a pagar\""}." else "",
            if (usado) "Arquivar" else "Excluir",
            confirmar = { repo.excluirCartao(c); excluir = null }, cancelar = { excluir = null },
        )
    }
}

@Composable
private fun EditarCartao(cartao: Cartao?, fechar: () -> Unit, excluir: (Cartao) -> Unit, salvar: (Cartao) -> Unit) {
    var nome by rememberSaveable { mutableStateOf(cartao?.nome ?: "") }
    var limite by rememberSaveable { mutableLongStateOf(cartao?.limite ?: 0L) }
    var fecha by rememberSaveable { mutableIntStateOf(cartao?.diaFechamento ?: 1) }
    var vence by rememberSaveable { mutableIntStateOf(cartao?.diaVencimento ?: 10) }
    AlertDialog(
        onDismissRequest = fechar, properties = DialogoDeCadastro,
        containerColor = Cores.CartaoAlto,
        title = { Text(if (cartao == null) "Novo cartão" else "Editar cartão", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Campo("Nome (ex.: Nubank)", nome, { nome = it })
                CampoValor("Limite", limite, { limite = it })
                Seletor("Dia do fechamento", (1..31).toList(), fecha, { "Dia $it" }, { fecha = it })
                Seletor("Dia do vencimento", (1..31).toList(), vence, { "Dia $it" }, { vence = it })
                Text("Compras feitas a partir do dia do fechamento entram na fatura do mês seguinte." + if (cartao != null) " Faturas que já têm pagamento não mudam." else "", color = Cores.TextoSuave, fontSize = 12.sp)
                if (cartao != null) TextButton(onClick = { excluir(cartao) }) { Text("Excluir cartão", color = Cores.Despesa) }
            }
        },
        confirmButton = {
            TextButton(enabled = nome.isNotBlank(), onClick = umaVez {
                salvar((cartao ?: Cartao(0, "", 0, 1, 10)).copy(nome = nome.trim(), limite = limite, diaFechamento = fecha, diaVencimento = vence))
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = fechar) { Text("Cancelar") } },
    )
}

@Composable
fun TelaFatura(repo: Repositorio, cartao: Cartao, mes: YearMonth, oculto: Boolean, voltar: () -> Unit, abrir: (Lancamento) -> Unit, mudarMes: (YearMonth) -> Unit) {
    val d = repo.dados
    val compras = Calculos.comprasDaFatura(d, cartao, mes).sortedByDescending { it.data }
    val total = Calculos.totalFatura(d, cartao, mes)
    val pago = Calculos.pagoFatura(d, cartao, mes)
    val falta = Calculos.faltaPagarFatura(d, cartao, mes)
    var pagar by remember { mutableStateOf(false) }
    val pagamentos = d.lancamentos.filter { it.tipo == Tipo.PAGAMENTO_FATURA && it.cartaoId == cartao.id && it.faturaRef == mes }

    TelaLista("Fatura ${cartao.nome}", voltar) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { mudarMes(mes.minusMonths(1)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Fatura anterior", tint = Cores.TextoSuave) }
            Text(Formato.mes(mes, true), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Cores.Texto)
            IconButton(onClick = { mudarMes(mes.plusMonths(1)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Próxima fatura", tint = Cores.TextoSuave) }
        }
        Bloco {
            Text("Total da fatura", color = Cores.TextoSuave, fontSize = 13.sp)
            Text(Formato.moeda(total, oculto), fontSize = 30.sp, fontWeight = FontWeight.Bold)
            val venc = Calculos.dataVencimento(cartao, mes)
            val vencida = falta > 0 && venc.isBefore(Relogio.hoje)
            Text((if (vencida) "Venceu " else "Vence ") + Formato.data(venc), color = if (vencida) Cores.Despesa else Cores.TextoSuave, fontWeight = if (vencida) FontWeight.Bold else FontWeight.Normal)
            if (pago > 0) Text("Pago: ${Formato.moeda(pago, oculto)}", color = Cores.Receita)
            Spacer(Modifier.height(12.dp))
            when {
                total == 0L -> Vazio("Nenhuma compra nesta fatura.")
                falta == 0L -> Text("Fatura paga ✓", color = Cores.Receita, fontWeight = FontWeight.Bold)
                else -> BotaoPrincipal("Pagar fatura (${Formato.moeda(falta, oculto)})") { pagar = true }
            }
        }
        if (compras.isNotEmpty()) Bloco(titulo = "Compras (${compras.size})") {
            compras.forEach { LinhaLancamento(it, d, oculto, compacta = true) { abrir(it) } }
        }
        if (pagamentos.isNotEmpty()) Bloco(titulo = "Pagamentos") {
            pagamentos.forEach { LinhaLancamento(it, d, oculto, compacta = true) { abrir(it) } }
        }
    }

    if (pagar) {
        val contas = d.contas.filter { !it.arquivada }
        var valor by remember { mutableLongStateOf(falta) }
        var contaId by remember { mutableStateOf(Calculos.contaProvavel(d, Tipo.PAGAMENTO_FATURA)) }
        var data by remember { mutableStateOf(Relogio.hoje) }
        AlertDialog(
            onDismissRequest = { pagar = false }, properties = DialogoDeCadastro,
            containerColor = Cores.CartaoAlto,
            title = { Text("Pagar fatura", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoValor("Valor pago", valor, { valor = it })
                    Seletor("Pago com a conta", contas, d.conta(contaId), { it.nome }, { contaId = it.id }, icone = { IconeBanco(it.banco, 26) })
                    CampoData("Data do pagamento", data, { data = it })
                    Text("Pode pagar só uma parte: o resto continua em aberto.", color = Cores.TextoSuave, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(enabled = valor > 0 && contaId != null, onClick = umaVez {
                    repo.pagarFatura(cartao, mes, valor, contaId!!, data); pagar = false
                }) { Text("Pagar") }
            },
            dismissButton = { TextButton(onClick = { pagar = false }) { Text("Cancelar") } },
        )
    }
}

// =====================================================================
// Categorias
// =====================================================================

@Composable
fun TelaCategorias(repo: Repositorio, voltar: () -> Unit) {
    val d = repo.dados
    var editando by remember { mutableStateOf<Categoria?>(null) }
    var nova by remember { mutableStateOf<Boolean?>(null) } // true = despesa, false = receita
    var excluir by remember { mutableStateOf<Categoria?>(null) }
    TelaLista("Categorias", voltar) {
        listOf(true, false).forEach { despesa ->
            Bloco(titulo = if (despesa) "Despesas" else "Receitas") {
                d.categorias.filter { it.despesa == despesa }.forEach { c ->
                    Row(Modifier.fillMaxWidth().clickable { editando = c }.padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Bolinha(corCategoria(c), 14.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(c.nome, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Cores.Enfeite)
                    }
                }
                Spacer(Modifier.height(6.dp))
                BotaoSecundario(if (despesa) "+ Categoria de despesa" else "+ Categoria de receita") { nova = despesa }
            }
        }
    }
    val n = nova
    if (n != null || editando != null) {
        EditarCategoria(editando, n ?: editando!!.despesa, { nova = null; editando = null }, { excluir = it; editando = null }) {
            repo.salvarCategoria(it); nova = null; editando = null
        }
    }
    excluir?.let { c ->
        Confirmar("Excluir categoria", "Excluir \"${c.nome}\"? Os lançamentos dela ficam \"sem categoria\".", confirmar = { repo.excluirCategoria(c); excluir = null }, cancelar = { excluir = null })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditarCategoria(cat: Categoria?, despesa: Boolean, fechar: () -> Unit, excluir: (Categoria) -> Unit, salvar: (Categoria) -> Unit) {
    var nome by rememberSaveable { mutableStateOf(cat?.nome ?: "") }
    var cor by rememberSaveable { mutableLongStateOf(cat?.cor ?: CoresCategoria.paleta.first()) }
    AlertDialog(
        onDismissRequest = fechar, properties = DialogoDeCadastro,
        containerColor = Cores.CartaoAlto,
        title = { Text(if (cat == null) "Nova categoria" else "Editar categoria", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Campo("Nome", nome, { nome = it })
                Text("Cor", color = Cores.TextoSuave, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CoresCategoria.paleta.forEach { c ->
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(Color(c.toInt()))
                                .border(if (c == cor) 3.dp else 0.dp, Cores.Texto, CircleShape).clickable { cor = c },
                        )
                    }
                }
                if (cat != null) TextButton(onClick = { excluir(cat) }) { Text("Excluir categoria", color = Cores.Despesa) }
            }
        },
        confirmButton = {
            TextButton(enabled = nome.isNotBlank(), onClick = umaVez { salvar(Categoria(cat?.id ?: 0, nome.trim(), despesa, cor)) }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = fechar) { Text("Cancelar") } },
    )
}

// =====================================================================
// Contas fixas
// =====================================================================

@Composable
fun TelaFixas(repo: Repositorio, oculto: Boolean, voltar: () -> Unit) {
    val d = repo.dados
    var editando by remember { mutableStateOf<ContaFixa?>(null) }
    var nova by rememberSaveable { mutableStateOf(false) }
    var excluir by remember { mutableStateOf<ContaFixa?>(null) }
    TelaLista("Contas fixas", voltar) {
        Bloco {
            Text("O app lança estas contas todo mês. As que saem de uma conta ficam \"a pagar\"; as do cartão entram direto na fatura.", color = Cores.TextoSuave, fontSize = 13.sp)
        }
        listOf(true, false).forEach { despesa ->
            val lista = d.fixas.filter { it.despesa == despesa }.sortedBy { it.dia }
            if (lista.isNotEmpty()) Bloco(titulo = if (despesa) "Despesas fixas" else "Receitas fixas", acao = {
                Text(Formato.moeda(lista.filter { it.ativa }.sumOf { it.valor }, oculto), color = if (despesa) Cores.Despesa else Cores.Receita, fontWeight = FontWeight.Bold)
            }) {
                lista.forEach { f ->
                    ItemLista(
                        f.descricao,
                        "Todo dia ${f.dia}" + (d.categoria(f.categoriaId)?.let { " · ${it.nome}" } ?: "") + (d.cartao(f.cartaoId)?.let { " · fatura ${it.nome}" } ?: "") + if (!f.ativa) " · pausada" else "",
                        Formato.moeda(f.valor, oculto), if (f.ativa) Cores.Texto else Cores.TextoApagado,
                    ) { editando = f }
                }
            }
        }
        BotaoSecundario("+ Nova conta fixa") { nova = true }
    }
    if (nova || editando != null) {
        EditarFixa(repo.dados, editando, { nova = false; editando = null }, { excluir = it; editando = null }) { repo.salvarFixa(it); nova = false; editando = null }
    }
    excluir?.let { f ->
        Confirmar("Excluir conta fixa", "Excluir \"${f.descricao}\"? Os lançamentos já pagos ficam; os que ainda estão a pagar são apagados." + if (f.cartaoId != null) " No cartão, saem só os próximos meses." else "", confirmar = { repo.excluirFixa(f); excluir = null }, cancelar = { excluir = null })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditarFixa(d: Dados, f: ContaFixa?, fechar: () -> Unit, excluir: (ContaFixa) -> Unit, salvar: (ContaFixa) -> Unit) {
    var despesa by rememberSaveable { mutableStateOf(f?.despesa ?: true) }
    var descricao by rememberSaveable { mutableStateOf(f?.descricao ?: "") }
    var valor by rememberSaveable { mutableLongStateOf(f?.valor ?: 0L) }
    var dia by rememberSaveable { mutableIntStateOf(f?.dia ?: Relogio.hoje.dayOfMonth) }
    var categoriaId by rememberSaveable { mutableStateOf(f?.categoriaId) }
    var contaId by rememberSaveable { mutableStateOf(f?.contaId ?: d.contas.firstOrNull { !it.arquivada }?.id) }
    var ativa by rememberSaveable { mutableStateOf(f?.ativa ?: true) }
    var cartaoId by rememberSaveable { mutableStateOf(f?.cartaoId) }
    val cartoes = d.cartoes.filter { !it.arquivado || it.id == f?.cartaoId }
    AlertDialog(
        onDismissRequest = fechar, properties = DialogoDeCadastro,
        containerColor = Cores.CartaoAlto,
        title = { Text(if (f == null) "Nova conta fixa" else "Editar conta fixa", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (f == null) Segmentos(listOf(true, false), despesa, { if (it) "Despesa" else "Receita" }, { despesa = it; categoriaId = null; if (!it) cartaoId = null })
                Campo("Descrição (ex.: Aluguel)", descricao, { descricao = it })
                CampoValor("Valor", valor, { valor = it })
                Seletor("Dia do mês", (1..31).toList(), dia, { "Todo dia $it" }, { dia = it })
                Seletor("Categoria", d.categorias.filter { it.despesa == despesa }, d.categoria(categoriaId), { it.nome }, { categoriaId = it.id })
                if (despesa && cartoes.isNotEmpty()) Segmentos(listOf(false, true), cartaoId != null, { if (it) "No cartão" else "Na conta" }, { cartaoId = if (it) cartaoId ?: Calculos.cartaoProvavel(d) ?: cartoes.first().id else null })
                if (cartaoId != null) {
                    Seletor("Cartão", cartoes, d.cartao(cartaoId), { it.nome }, { cartaoId = it.id })
                    Text(if (f == null && dia < Relogio.hoje.dayOfMonth) "O dia $dia deste mês já passou: começa no mês que vem." else "Entra na fatura todo mês, sem precisar marcar como pago.", color = Cores.TextoSuave, fontSize = 12.sp)
                } else Seletor(if (despesa) "Sai da conta" else "Entra na conta", d.contas.filter { !it.arquivada }, d.conta(contaId), { it.nome }, { contaId = it.id }, icone = { IconeBanco(it.banco, 26) })
                if (f != null) Interruptor("Ativa", ativa, if (ativa) null else "Pausada: some dos próximos meses até você ativar de novo.") { ativa = it }
                if (f != null) Text("Mudanças valem para os próximos meses. O deste mês você muda tocando nele em Transações.", color = Cores.TextoSuave, fontSize = 12.sp)
                if (f != null) TextButton(onClick = { excluir(f) }) { Text("Excluir conta fixa", color = Cores.Despesa) }
            }
        },
        confirmButton = {
            TextButton(enabled = descricao.isNotBlank() && valor > 0, onClick = umaVez {
                salvar(
                    (f ?: ContaFixa(0, "", 0, 1, despesa, null, null, YearMonth.from(Relogio.hoje))).copy(
                        descricao = descricao.trim(), valor = valor, dia = dia, despesa = despesa,
                        categoriaId = categoriaId, ativa = ativa, cartaoId = cartaoId,
                        contaId = if (cartaoId != null) null else contaId,
                    ),
                )
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = fechar) { Text("Cancelar") } },
    )
}

// =====================================================================
// Backup e planilha
// =====================================================================

@Composable
fun TelaBackup(repo: Repositorio, voltar: () -> Unit) {
    val ctx = LocalContext.current
    var aviso by remember { mutableStateOf<String?>(null) }
    var confirmarImportar by remember { mutableStateOf<android.net.Uri?>(null) }
    var confirmarApagar by remember { mutableStateOf(false) }
    val hoje = Relogio.hoje

    val salvarBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) aviso = runCatching {
            ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(repo.exportar().toByteArray()) }
            "Backup salvo."
        }.getOrElse { "Não foi possível salvar: ${it.message}" }
    }
    val salvarPlanilha = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) aviso = runCatching {
            ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(repo.planilha().toByteArray()) }
            "Planilha salva. Abra no Excel ou no Google Planilhas."
        }.getOrElse { "Não foi possível salvar: ${it.message}" }
    }
    val salvarOriginal = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) aviso = runCatching {
            ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(checkNotNull(repo.ilegivel()).toByteArray()) }
            "Cópia do original salva."
        }.getOrElse { "Não foi possível salvar: ${it.message}" }
    }
    var confirmarVolta by remember { mutableStateOf(false) }
    val guardadoEm = repo.guardadoEm()
    val copias = remember(repo.dados) { repo.copias() }
    var confirmarCopia by remember { mutableStateOf<LocalDate?>(null) }
    val naoAbriu = repo.ilegivel() != null
    val abrirBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) confirmarImportar = uri }

    TelaLista("Backup e planilha", voltar) {
        Bloco(titulo = "Seus dados") {
            Text(
                "Tudo fica guardado só neste celular. Faça um backup de vez em quando e guarde no Google Drive ou mande no WhatsApp: se trocar ou perder o celular, é só restaurar.",
                color = Cores.TextoSuave, fontSize = 13.sp,
            )
            Spacer(Modifier.height(14.dp))
            BotaoPrincipal("Salvar backup") { salvarBackup.launch("financas-digital-$hoje.json") }
            Spacer(Modifier.height(10.dp))
            BotaoSecundario("Restaurar backup") { abrirBackup.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*")) }
        }
        if (naoAbriu) Bloco(titulo = "Arquivo que não abriu") {
            Text("O app não conseguiu ler um arquivo de dados deste celular. O original está guardado, sem mudanças.", color = Cores.TextoSuave, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            BotaoPrincipal("Tentar abrir de novo") {
                aviso = runCatching { if (repo.tentarIlegivel()) "Dados recuperados." else "Ainda não abriu. Salve uma cópia do original e guarde: uma versão nova do app pode conseguir ler." }
                    .getOrElse { "Não foi possível recuperar: ${it.message}" }
            }
            Spacer(Modifier.height(10.dp))
            BotaoSecundario("Salvar cópia do original") { salvarOriginal.launch("financas-digital-original-$hoje.json") }
        }
        if (guardadoEm != null) Bloco(titulo = "Desfazer a restauração") {
            Text("Os dados que estavam aqui antes de restaurar (em ${Formato.data(guardadoEm)}) estão guardados.", color = Cores.TextoSuave, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            BotaoSecundario("Voltar aos dados de antes") { confirmarVolta = true }
        }
        if (copias.isNotEmpty()) Bloco(titulo = "Cópias automáticas") {
            Text("O app guarda sozinho como tudo estava no começo de cada dia de uso. Sumiu alguma coisa? Volte para um dia antes.", color = Cores.TextoSuave, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            copias.forEach { dia -> ItemLista(Formato.diaPorExtenso(dia).replaceFirstChar { it.uppercase() }, "Começo do dia · toque para voltar") { confirmarCopia = dia } }
        }
        Bloco(titulo = "Planilha") {
            Text("Todos os lançamentos num arquivo CSV, que abre no Excel ou no Google Planilhas.", color = Cores.TextoSuave, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            BotaoSecundario("Exportar planilha") { salvarPlanilha.launch("financas-digital-$hoje.csv") }
        }
        Bloco(titulo = "Recomeçar") {
            Text("Apaga todos os lançamentos, contas, cartões e metas deste celular.", color = Cores.TextoSuave, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            BotaoSecundario("Apagar tudo", cor = Cores.Despesa) { confirmarApagar = true }
        }
    }

    aviso?.let {
        AlertDialog(
            onDismissRequest = { aviso = null }, containerColor = Cores.CartaoAlto,
            text = { Text(it) }, confirmButton = { TextButton(onClick = { aviso = null }) { Text("OK") } },
        )
    }
    confirmarImportar?.let { uri ->
        Confirmar(
            "Restaurar backup",
            "Os dados atuais deste celular serão trocados pelos do backup. Se for o arquivo errado, dá para voltar atrás aqui mesmo. Continuar?", "Restaurar",
            confirmar = {
                confirmarImportar = null
                aviso = runCatching {
                    val texto = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
                    repo.importar(texto)
                    "Backup restaurado."
                }.getOrElse { "Não foi possível restaurar: ${it.message ?: "arquivo inválido"}" }
            },
            cancelar = { confirmarImportar = null },
        )
    }
    confirmarCopia?.let { dia ->
        Confirmar(
            "Voltar ao começo de ${Formato.data(dia)}",
            "O que foi lançado ou mudado desde então sai do app. Os dados de agora ficam guardados, e dá para desfazer aqui mesmo.", "Voltar",
            confirmar = {
                confirmarCopia = null
                aviso = runCatching { repo.voltarACopia(dia); "Pronto, tudo como estava no começo de ${Formato.data(dia)}." }.getOrElse { "Não foi possível voltar: ${it.message}" }
            },
            cancelar = { confirmarCopia = null },
        )
    }
    if (confirmarVolta) {
        Confirmar(
            "Voltar aos dados de antes",
            "O app volta a ficar como estava antes de restaurar o backup. Os dados de agora ficam guardados no lugar deles.", "Voltar",
            confirmar = {
                confirmarVolta = false
                aviso = runCatching { repo.voltarAoGuardado(); "Pronto, seus dados de antes voltaram." }.getOrElse { "Não foi possível voltar: ${it.message}" }
            },
            cancelar = { confirmarVolta = false },
        )
    }
    if (confirmarApagar) {
        Confirmar(
            "Apagar tudo",
            "Isso não tem volta. Se quiser guardar, salve um backup antes.", "Apagar tudo",
            confirmar = { repo.apagarTudo(); confirmarApagar = false; aviso = "Tudo apagado." },
            cancelar = { confirmarApagar = false },
        )
    }
}

// =====================================================================
// Relatório
// =====================================================================

@Composable
fun TelaRelatorio(repo: Repositorio, mes: YearMonth, oculto: Boolean, voltar: () -> Unit) {
    val d = repo.dados
    var ate by remember { mutableStateOf(mes) }
    val barras = Calculos.historico(d, ate, 12)
    TelaLista("Relatório", voltar) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { ate = ate.minusMonths(12) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Anterior", tint = Cores.TextoSuave) }
            Text("${Formato.mesCurto(barras.first().mes)} a ${Formato.mesCurto(ate)}", fontWeight = FontWeight.Bold)
            IconButton(onClick = { ate = ate.plusMonths(12) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Próximo", tint = Cores.TextoSuave) }
        }
        Bloco { GraficoBarras(barras) }
        val comDados = barras.filter { it.receitas > 0 || it.gastos > 0 }
        Bloco(titulo = "Médias por mês") {
            if (comDados.isEmpty()) Vazio("Sem lançamentos neste período.")
            else {
                LinhaValor("Receitas", Formato.moeda(comDados.sumOf { it.receitas } / comDados.size, oculto), Cores.Receita)
                LinhaValor("Gastos", Formato.moeda(comDados.sumOf { it.gastos } / comDados.size, oculto), Cores.Despesa)
                val sobra = (comDados.sumOf { it.receitas } - comDados.sumOf { it.gastos }) / comDados.size
                LinhaValor("Sobra", Formato.moeda(sobra, oculto), if (sobra < 0) Cores.Despesa else Cores.Texto, negrito = true)
            }
        }
        Bloco(titulo = "Mês a mês") {
            Row(Modifier.padding(bottom = 6.dp)) {
                Text("Mês", Modifier.weight(1f), color = Cores.TextoSuave, fontSize = 12.sp)
                Text("Receitas", Modifier.weight(1.3f), color = Cores.TextoSuave, fontSize = 12.sp, textAlign = TextAlign.End)
                Text("Gastos", Modifier.weight(1.3f), color = Cores.TextoSuave, fontSize = 12.sp, textAlign = TextAlign.End)
                Text("Sobra", Modifier.weight(1.3f), color = Cores.TextoSuave, fontSize = 12.sp, textAlign = TextAlign.End)
            }
            barras.reversed().forEach { b ->
                val s = b.receitas - b.gastos
                Row(Modifier.padding(vertical = 6.dp)) {
                    Text(Formato.mesCurto(b.mes), Modifier.weight(1f), fontSize = 13.sp)
                    Text(if (oculto) "•••" else Formato.numero(b.receitas), Modifier.weight(1.3f), fontSize = 13.sp, color = Cores.Receita, textAlign = TextAlign.End)
                    Text(if (oculto) "•••" else Formato.numero(b.gastos), Modifier.weight(1.3f), fontSize = 13.sp, color = Cores.Despesa, textAlign = TextAlign.End)
                    Text(if (oculto) "•••" else Formato.numero(s), Modifier.weight(1.3f), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (s < 0) Cores.Despesa else Cores.Texto, textAlign = TextAlign.End)
                }
            }
        }
        Bloco(titulo = "Onde mais gastou (12 meses)") {
            val porCat = barras.flatMap { b -> Calculos.gastosPorCategoria(d, b.mes) }
                .groupBy { it.first?.id }.map { (_, l) -> l.first().first to l.sumOf { it.second } }.sortedByDescending { it.second }
            if (porCat.isEmpty()) Vazio("Sem gastos neste período.")
            porCat.take(8).forEach { (c, v) -> LinhaValor(c?.nome ?: "Sem categoria", Formato.moeda(v, oculto), bolinha = corCategoria(c)) }
        }
    }
}

// =====================================================================
// Sobre
// =====================================================================

@Composable
fun TelaSobre(voltar: () -> Unit) {
    TelaLista("Sobre", voltar) {
        Column(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LogoApp(120, corNome = Cores.Texto)
            Text("Versão ${BuildConfig.VERSION_NAME}", color = Cores.TextoSuave, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(30.dp))
            Text("Controle de gastos da casa. Os dados ficam só neste celular: nada vai para a internet.", color = Cores.TextoSuave, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(40.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.logo_blackblock), contentDescription = "BLVCK BLOC", modifier = Modifier.size(44.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Criado por", color = Cores.TextoSuave, fontSize = 12.sp)
                    Text("BLVCK BLOC", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
            }
        }
    }
}
