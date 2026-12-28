package com.financasalice.app

import androidx.compose.runtime.remember
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

private val tiposEscolha = listOf(Tipo.DESPESA, Tipo.RECEITA, Tipo.DESPESA_CARTAO, Tipo.TRANSFERENCIA)

/** Criar ou editar receita, despesa, despesa no cartão, transferência ou pagamento de fatura. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormLancamento(repo: Repositorio, tipoInicial: Tipo, existente: Lancamento?, salvo: (Lancamento) -> Unit = {}, excluidos: (List<Lancamento>) -> Unit = {}, fechar: () -> Unit) {
    val d = repo.dados
    val hoje = Relogio.hoje
    val contasAtivas = d.contas.filter { !it.arquivada || it.id == existente?.contaId || it.id == existente?.contaDestinoId }
    val cartoesAtivos = d.cartoes.filter { !it.arquivado || it.id == existente?.cartaoId }

    var tipo by rememberSaveable { mutableStateOf(existente?.tipo ?: tipoInicial) }
    var valor by rememberSaveable { mutableLongStateOf(existente?.valor ?: 0L) }
    var descricao by rememberSaveable { mutableStateOf(existente?.descricao ?: "") }
    var categoriaId by rememberSaveable { mutableStateOf(existente?.categoriaId) }
    var contaId by rememberSaveable { mutableStateOf(existente?.contaId ?: Calculos.contaProvavel(d, tipoInicial)) }
    var destinoId by rememberSaveable { mutableStateOf(existente?.contaDestinoId ?: contasAtivas.firstOrNull { it.id != contaId }?.id) }
    var cartaoId by rememberSaveable { mutableStateOf(existente?.cartaoId ?: Calculos.cartaoProvavel(d)) }
    var dataTexto by rememberSaveable { mutableStateOf((existente?.data ?: hoje).toString()) }
    val data = LocalDate.parse(dataTexto)
    // Até a pessoa mexer no botão, a data decide: hoje ou antes, já pago
    var pagoManual by rememberSaveable { mutableStateOf(existente?.pago) }
    val pago = pagoManual ?: !data.isAfter(hoje)
    var parcelas by rememberSaveable { mutableIntStateOf(1) }
    var repetir by rememberSaveable { mutableStateOf(false) }
    var observacao by rememberSaveable { mutableStateOf(existente?.observacao ?: "") }
    // Gasto evitável: palpite pela descrição, até a pessoa mexer no botão
    var evitavelManual by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val evitavel = Evitavel.podeSer(tipo) && (evitavelManual
        ?: existente?.takeIf { Evitavel.normalizar(it.descricao) == Evitavel.normalizar(descricao) }?.evitavel
        ?: Evitavel.palpite(descricao, d.lancamentos.filter { it.id != existente?.id }))
    var excluir by rememberSaveable { mutableStateOf(false) }
    // Voltar com algo preenchido pergunta antes de jogar fora
    val preenchido = listOf(valor, descricao.trim(), observacao.trim(), if (existente == null) null else listOf(categoriaId, contaId, destinoId, cartaoId, dataTexto, pago, evitavelManual)).toString()
    val aoAbrir = rememberSaveable { preenchido }
    var sair by rememberSaveable { mutableStateOf(false) }
    val voltar = { if (preenchido == aoAbrir) fechar() else sair = true }
    BackHandler(onBack = voltar)
    var erro by rememberSaveable { mutableStateOf<String?>(null) }

    // Dinheiro guardado ou retirado de uma meta: um dos lados é a meta, não uma conta
    val daMeta = existente?.metaId != null
    val retirou = daMeta && existente?.contaId == null

    val nomeTipo = when (tipo) {
        Tipo.RECEITA -> "receita"; Tipo.DESPESA -> "despesa"; Tipo.DESPESA_CARTAO -> "despesa no cartão"
        Tipo.TRANSFERENCIA -> "transferência"; Tipo.PAGAMENTO_FATURA -> "pagamento de fatura"
    }

    val gravou = remember { booleanArrayOf(false) } // dois toques rápidos não lançam duas vezes
    fun salvar() {
        if (gravou[0]) return
        erro = when {
            valor <= 0 -> "Digite o valor."
            tipo == Tipo.DESPESA_CARTAO && cartaoId == null -> "Cadastre um cartão primeiro (Mais → Cartões de crédito)."
            tipo != Tipo.DESPESA_CARTAO && contasAtivas.isEmpty() -> "Cadastre uma conta primeiro (Mais → Contas)."
            tipo != Tipo.DESPESA_CARTAO && contaId == null && !retirou -> "Escolha a conta."
            tipo == Tipo.TRANSFERENCIA && !daMeta && (destinoId == null || destinoId == contaId) -> "Escolha uma conta de destino diferente da de origem."
            else -> null
        }
        if (erro != null) return
        gravou[0] = true
        val base = Lancamento(
            id = existente?.id ?: 0,
            tipo = tipo,
            valor = valor,
            descricao = descricao.trim(),
            data = data,
            categoriaId = if (tipo == Tipo.TRANSFERENCIA || tipo == Tipo.PAGAMENTO_FATURA) null else categoriaId,
            contaId = if (tipo == Tipo.DESPESA_CARTAO || retirou) null else contaId,
            contaDestinoId = if (tipo == Tipo.TRANSFERENCIA && (!daMeta || retirou)) destinoId else null,
            metaId = existente?.metaId,
            cartaoId = if (tipo == Tipo.DESPESA_CARTAO || tipo == Tipo.PAGAMENTO_FATURA) (if (tipo == Tipo.PAGAMENTO_FATURA) existente?.cartaoId else cartaoId) else null,
            pago = if (tipo == Tipo.RECEITA || tipo == Tipo.DESPESA) pago else true,
            parcela = existente?.parcela ?: 1,
            parcelas = existente?.parcelas ?: 1,
            grupo = existente?.grupo,
            fixaId = existente?.fixaId,
            faturaRef = existente?.faturaRef,
            observacao = observacao.trim(),
            evitavel = evitavel,
            pagoEm = existente?.pagoEm?.takeIf { existente.data == data },
        )
        when {
            existente != null -> repo.salvar(base)
            repetir && (tipo == Tipo.RECEITA || tipo == Tipo.DESPESA || (tipo == Tipo.DESPESA_CARTAO && parcelas == 1)) -> repo.adicionarRecorrente(base)
            else -> repo.adicionar(base, if (tipo == Tipo.DESPESA_CARTAO) parcelas else 1)
        }
        salvo(base)
        fechar()
    }

    // Com o teclado aberto, o botão Salvar sobe junto e continua à mão
    Column(Modifier.fillMaxSize().background(Cores.Fundo).imePadding()) {
        Topo(if (existente == null) "Nova $nomeTipo".replace("Nova pagamento", "Novo pagamento") else "Editar $nomeTipo", voltar) {
            if (existente != null) IconButton(onClick = { excluir = true }) { Icon(Icons.Filled.Delete, contentDescription = "Excluir", tint = Cores.Despesa) }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (existente == null) Segmentos(tiposEscolha, tipo, { it.rotulo.replace("Despesa cartão", "Cartão").replace("Transferência", "Transf.") }, { tipo = it; categoriaId = null })

            CampoValor("Valor", valor, { valor = it; erro = null }, grande = true)
            Campo(
                when (tipo) { Tipo.RECEITA -> "Descrição (ex.: salário)"; Tipo.TRANSFERENCIA -> "Descrição (opcional)"; else -> "Descrição (ex.: mercado)" },
                descricao, { descricao = it },
            )

            if (tipo != Tipo.TRANSFERENCIA && tipo != Tipo.PAGAMENTO_FATURA) {
                val cats = d.categorias.filter { it.despesa == (tipo != Tipo.RECEITA) }
                Text("Categoria", color = Cores.TextoSuave, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cats.forEach { c ->
                        val sel = c.id == categoriaId
                        Row(
                            Modifier.clip(RoundedCornerShape(50))
                                .background(if (sel) Cores.Destaque else Cores.Cartao)
                                .border(1.dp, if (sel) Cores.Destaque else Cores.Borda, RoundedCornerShape(50))
                                .clickable { categoriaId = if (sel) null else c.id }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Bolinha(corCategoria(c), 9.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(c.nome, fontSize = 13.sp, color = if (sel) Cores.SobreDestaque else Cores.Texto, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }

            when (tipo) {
                Tipo.DESPESA_CARTAO -> {
                    if (cartoesAtivos.isEmpty()) Text("Nenhum cartão cadastrado. Cadastre em Mais → Cartões de crédito.", color = Cores.AvisoTexto)
                    else {
                        Seletor("Cartão", cartoesAtivos, d.cartao(cartaoId), { it.nome }, { cartaoId = it.id })
                        d.cartao(cartaoId)?.let { c ->
                            val fatura = existente?.takeIf { it.data == data && it.cartaoId == c.id }?.faturaRef ?: Calculos.mesFatura(c, data)
                            Text("Entra na fatura de ${Formato.mes(fatura, true).lowercase()}. Só sai do saldo quando a fatura for paga.", color = Cores.TextoSuave, fontSize = 13.sp)
                        }
                    }
                }
                Tipo.TRANSFERENCIA -> {
                    if (!retirou) Seletor("De (sai desta conta)", contasAtivas, d.conta(contaId), { it.nome }, { contaId = it.id }, icone = { IconeBanco(it.banco, 26) })
                    if (!daMeta || retirou) Seletor("Para (entra nesta conta)", contasAtivas, d.conta(destinoId), { it.nome }, { destinoId = it.id }, icone = { IconeBanco(it.banco, 26) })
                }
                else -> Seletor(if (tipo == Tipo.RECEITA) "Entra na conta" else "Sai da conta", contasAtivas, d.conta(contaId), { it.nome }, { contaId = it.id }, icone = { IconeBanco(it.banco, 26) })
            }

            CampoData(if (tipo == Tipo.DESPESA_CARTAO) "Data da compra" else "Data", data, { dataTexto = it.toString() })

            if (tipo == Tipo.RECEITA || tipo == Tipo.DESPESA) {
                Interruptor(if (tipo == Tipo.RECEITA) "Já recebido" else "Já pago", pago, when {
                    !pago -> "Fica em \"a pagar\" e não mexe no saldo até marcar como pago."
                    data.isAfter(hoje) -> "Já conta no saldo, mesmo vencendo depois."
                    else -> null
                }) { pagoManual = it }
                if (existente == null) Interruptor("Repetir todo mês", repetir, "Vira uma conta fixa: o app lança sozinho todo mês (edite em Mais → Contas fixas).") { repetir = it }
            }

            if (tipo == Tipo.DESPESA_CARTAO && existente == null) {
                if (parcelas == 1) Interruptor("Repetir todo mês", repetir, "Assinatura ou mensalidade: entra sozinha na fatura todo mês (edite em Mais → Contas fixas).") { repetir = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Parcelas", fontWeight = FontWeight.SemiBold)
                        Text(if (parcelas > 1) "${parcelas}x de ${Formato.moeda(valor / parcelas)}" else "À vista", color = Cores.TextoSuave, fontSize = 13.sp)
                    }
                    BotaoRedondo("−") { if (parcelas > 1) parcelas-- }
                    Text("$parcelas", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp))
                    BotaoRedondo("+") { if (parcelas < 48) parcelas++ }
                }
            }
            if (existente != null && existente.parcelas > 1) Text("Parcela ${existente.parcela} de ${existente.parcelas}", color = Cores.TextoSuave)
            if (daMeta) Text(if (retirou) "Retirado de uma meta: mudar o valor muda a meta também." else "Guardado numa meta: mudar o valor muda a meta também.", color = Cores.TextoSuave, fontSize = 13.sp)
            if (existente?.fixaId != null) Text("Lançado por uma conta fixa.", color = Cores.TextoSuave, fontSize = 13.sp)

            if (Evitavel.podeSer(tipo)) {
                val grupo = Evitavel.grupo(descricao)
                Interruptor(
                    "Gasto evitável", evitavel,
                    if (evitavel && grupo != null) "Reconhecido como ${grupo.rotulo.lowercase()}." else "Dava pra não ter gastado? Entra na conta do \"dava pra evitar\".",
                ) { evitavelManual = it }
            }

            Campo("Observação (opcional)", observacao, { observacao = it }, linhas = 2)
            erro?.let { Text(it, color = Cores.Despesa, fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.height(4.dp))
        }
        Column(Modifier.background(Cores.Fundo).navigationBarsPadding().padding(16.dp)) {
            BotaoPrincipal(if (existente == null) "Salvar" else "Salvar alterações") { salvar() }
        }
    }

    fun apagar(todas: Boolean) {
        val l = existente ?: return
        val some = d.lancamentos.filter { it.id == l.id || (todas && l.grupo != null && it.grupo == l.grupo) }
        repo.excluir(l, todas); excluidos(some); fechar()
    }
    if (sair) Confirmar("Sair sem salvar?", "O que você preencheu ainda não foi salvo e vai se perder.", "Sair", confirmar = { sair = false; fechar() }, cancelar = { sair = false })
    if (excluir && existente != null) {
        if (existente.parcelas > 1) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { excluir = false },
                containerColor = Cores.CartaoAlto,
                title = { Text("Excluir parcela", fontWeight = FontWeight.Bold) },
                text = { Text("Esta é a parcela ${existente.parcela} de ${existente.parcelas}. Excluir só ela ou a compra toda?") },
                confirmButton = { androidx.compose.material3.TextButton(onClick = { apagar(true) }) { Text("Todas", color = Cores.Despesa) } },
                dismissButton = { androidx.compose.material3.TextButton(onClick = { apagar(false) }) { Text("Só esta") } },
            )
        } else {
            Confirmar("Excluir lançamento", "Excluir \"${existente.descricao.ifBlank { existente.tipo.rotulo }}\" de ${Formato.moeda(existente.valor)}?", confirmar = { apagar(false) }, cancelar = { excluir = false })
        }
    }
}

@Composable
fun Interruptor(texto: String, ligado: Boolean, ajuda: String? = null, mudar: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { mudar(!ligado) }, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(texto, fontWeight = FontWeight.SemiBold)
            if (ajuda != null) Text(ajuda, color = Cores.TextoSuave, fontSize = 12.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            ligado, mudar,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = Cores.Destaque,
                uncheckedThumbColor = Cores.Enfeite, uncheckedTrackColor = Cores.Cartao, uncheckedBorderColor = Cores.Borda,
            ),
        )
    }
}

@Composable
fun BotaoRedondo(texto: String, tocar: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        Modifier.size(40.dp).clip(CircleShape).background(Cores.CartaoAlto).border(1.dp, Cores.Borda, CircleShape).clickable(onClick = tocar),
        contentAlignment = Alignment.Center,
    ) { Text(texto, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}
