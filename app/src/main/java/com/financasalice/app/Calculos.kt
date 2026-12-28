package com.financasalice.app

import java.time.LocalDate
import java.time.YearMonth

/** Contas do app. Sem nada de Android: testado no computador (CalculosTest). */
object Calculos {

    // ---------------- Cartão de crédito ----------------

    /** Em qual fatura (mês do vencimento) cai uma compra feita em [data]. */
    fun mesFatura(cartao: Cartao, data: LocalDate): YearMonth {
        val compra = YearMonth.from(data)
        val fechamento = if (data.dayOfMonth >= cartao.diaFechamento) compra.plusMonths(1) else compra
        return if (cartao.diaVencimento > cartao.diaFechamento) fechamento else fechamento.plusMonths(1)
    }

    /** Fatura de uma compra: a que foi gravada nela (mudar os dias do cartão não mexe no que já passou). */
    fun faturaDe(cartao: Cartao, l: Lancamento): YearMonth = l.faturaRef ?: mesFatura(cartao, l.data)

    fun dataVencimento(cartao: Cartao, mes: YearMonth): LocalDate =
        mes.atDay(cartao.diaVencimento.coerceAtMost(mes.lengthOfMonth()))

    fun comprasDaFatura(d: Dados, cartao: Cartao, mes: YearMonth): List<Lancamento> =
        d.lancamentos.filter { it.tipo == Tipo.DESPESA_CARTAO && it.cartaoId == cartao.id && faturaDe(cartao, it) == mes }

    fun totalFatura(d: Dados, cartao: Cartao, mes: YearMonth): Centavos = comprasDaFatura(d, cartao, mes).sumOf { it.valor }

    fun pagoFatura(d: Dados, cartao: Cartao, mes: YearMonth): Centavos =
        d.lancamentos.filter { it.tipo == Tipo.PAGAMENTO_FATURA && it.cartaoId == cartao.id && it.faturaRef == mes }.sumOf { it.valor }

    fun faltaPagarFatura(d: Dados, cartao: Cartao, mes: YearMonth): Centavos =
        (totalFatura(d, cartao, mes) - pagoFatura(d, cartao, mes)).coerceAtLeast(0)

    /**
     * Quanto do limite está tomado: tudo que foi comprado e ainda não foi pago. Com [hoje], a conta fixa
     * dos próximos meses fica de fora: ao contrário da parcela, ela só toma limite quando é cobrada.
     */
    fun limiteUsado(d: Dados, cartao: Cartao, hoje: LocalDate? = null): Centavos {
        val x = if (hoje == null) d else d.copy(lancamentos = d.lancamentos.filterNot { it.tipo == Tipo.DESPESA_CARTAO && it.fixaId != null && it.data.isAfter(hoje) })
        return faturasAbertas(x, cartao).sumOf { it.falta }
    }

    fun limiteDisponivel(d: Dados, cartao: Cartao): Centavos = cartao.limite - limiteUsado(d, cartao)

    data class FaturaAberta(val cartao: Cartao, val mes: YearMonth, val falta: Centavos) {
        val vencimento: LocalDate get() = dataVencimento(cartao, mes)
    }

    /** Faturas do cartão que ainda têm algo a pagar. */
    private fun faturasAbertas(d: Dados, cartao: Cartao): List<FaturaAberta> =
        d.lancamentos.filter { it.tipo == Tipo.DESPESA_CARTAO && it.cartaoId == cartao.id }
            .map { faturaDe(cartao, it) }.distinct()
            .map { FaturaAberta(cartao, it, faltaPagarFatura(d, cartao, it)) }.filter { it.falta > 0 }

    /** Faturas de todos os cartões não pagas até [mes], a mais antiga primeiro. */
    fun faturasAbertas(d: Dados, mes: YearMonth): List<FaturaAberta> =
        d.cartoes.flatMap { faturasAbertas(d, it) }.filter { !it.mes.isAfter(mes) }.sortedBy { it.vencimento }

    /**
     * Faturas para "Contas a pagar": as atrasadas e as de meses anteriores ao que está na tela. A deste
     * mês ainda no prazo já aparece no quadro dos cartões (menos a de cartão arquivado, que não tem quadro).
     */
    fun faturasAPagar(d: Dados, mes: YearMonth, hoje: LocalDate): List<FaturaAberta> =
        faturasAbertas(d, mes).filter { it.mes.isBefore(mes) || it.vencimento.isBefore(hoje) || it.cartao.arquivado }

    /**
     * Grava em cada compra do cartão a fatura dela, pelos dias de [cartao]. [antes]: como o cartão era.
     * Fatura que já tem pagamento fica como está, e as parcelas de uma compra caem sempre uma em cada fatura.
     */
    fun organizarFaturas(d: Dados, cartao: Cartao, antes: Cartao = cartao): Dados {
        val compras = d.lancamentos.filter { it.tipo == Tipo.DESPESA_CARTAO && it.cartaoId == cartao.id }
        if (compras.isEmpty()) return d
        val pagas = d.lancamentos.filter { it.tipo == Tipo.PAGAMENTO_FATURA && it.cartaoId == cartao.id }.mapNotNull { it.faturaRef }.toSet()
        val faturas = HashMap<Long, YearMonth>()
        compras.groupBy { it.grupo ?: -it.id }.values.forEach { grupo ->
            val primeira = dataDaCompra(grupo)
            var ultima: YearMonth? = null
            val usadas = HashSet<YearMonth>()
            grupo.sortedBy { it.parcela }.forEach { l ->
                val atual = faturaDe(antes, l)
                val certa = if (primeira == null) mesFatura(cartao, l.data) else mesFatura(cartao, primeira).plusMonths(l.parcela - 1L)
                var m = if (atual in pagas || certa in pagas) atual else certa
                if (primeira != null && atual !in pagas) {
                    ultima?.let { u -> if (!m.isAfter(u)) m = u.plusMonths(1) }
                    while (m in usadas || (m != atual && m in pagas)) m = m.plusMonths(1)
                }
                usadas += m
                ultima = maxOf(ultima ?: m, m)
                faturas[l.id] = m
            }
        }
        return d.copy(lancamentos = d.lancamentos.map { l -> faturas[l.id]?.let { if (it == l.faturaRef) l else l.copy(faturaRef = it) } ?: l })
    }

    /** Dia em que a compra parcelada foi feita, pelas parcelas dela. Nulo: alguma teve a data mudada à mão. */
    private fun dataDaCompra(grupo: List<Lancamento>): LocalDate? {
        val dia = grupo.maxOf { it.data.dayOfMonth } // compra no dia 31 vira 28 em fevereiro
        val mes = YearMonth.from(grupo.first().data).minusMonths(grupo.first().parcela - 1L)
        val noRitmo = grupo.all { l -> l.data == noDia(mes.plusMonths(l.parcela - 1L), dia) }
        return if (noRitmo) noDia(mes, dia) else null
    }

    private fun noDia(mes: YearMonth, dia: Int): LocalDate = mes.atDay(dia.coerceIn(1, mes.lengthOfMonth()))

    // ---------------- Contas ----------------

    /** Efeito de um lançamento no saldo de uma conta (já pago). */
    fun efeito(l: Lancamento, contaId: Long): Centavos {
        if (!l.pago) return 0
        return when (l.tipo) {
            Tipo.RECEITA -> if (l.contaId == contaId) l.valor else 0
            Tipo.DESPESA, Tipo.PAGAMENTO_FATURA -> if (l.contaId == contaId) -l.valor else 0
            Tipo.TRANSFERENCIA -> (if (l.contaDestinoId == contaId) l.valor else 0) - (if (l.contaId == contaId) l.valor else 0)
            Tipo.DESPESA_CARTAO -> 0 // sai da conta só quando a fatura é paga
        }
    }

    /** Saldo da conta considerando o que foi pago até [ate] (inclusive). Sem data: tudo. */
    fun saldoConta(d: Dados, conta: Conta, ate: LocalDate? = null): Centavos =
        conta.saldoInicial + d.lancamentos.filter { ate == null || !(it.pagoEm ?: it.data).isAfter(ate) }.sumOf { efeito(it, conta.id) }

    /** Soma das contas em uso. Conta arquivada fica fora, como nas listas. */
    fun saldoTotal(d: Dados, ate: LocalDate? = null): Centavos = d.contas.filter { !it.arquivada }.sumOf { saldoConta(d, it, ate) }

    /** Receita ou despesa marcada como paga antes do vencimento mexe no saldo no dia em que foi marcada. */
    fun acertarPagamentos(d: Dados, hoje: LocalDate): Dados {
        fun certo(l: Lancamento): LocalDate? = when {
            l.tipo != Tipo.RECEITA && l.tipo != Tipo.DESPESA || !l.pago -> null
            else -> l.pagoEm ?: hoje.takeIf { l.data.isAfter(it) }
        }
        if (d.lancamentos.all { it.pagoEm == certo(it) }) return d
        return d.copy(lancamentos = d.lancamentos.map { l -> certo(l).let { if (it == l.pagoEm) l else l.copy(pagoEm = it) } })
    }

    /**
     * Conta fixa ou lançamento que aponta para uma conta que não existe (ou, se ainda não foi pago, arquivada)
     * nunca mexeria no saldo: passa para a primeira conta em uso.
     */
    fun acertarContas(d: Dados): Dados {
        val outra = d.contas.firstOrNull { !it.arquivada }?.id ?: return d
        val existem = d.contas.map { it.id }.toSet()
        val emUso = d.contas.filter { !it.arquivada }.map { it.id }.toSet()
        fun perdido(l: Lancamento) = when (l.tipo) {
            Tipo.RECEITA, Tipo.DESPESA -> l.contaId !in (if (l.pago) existem else emUso)
            Tipo.PAGAMENTO_FATURA -> l.contaId !in existem
            else -> false
        }
        fun fixaPerdida(f: ContaFixa) = f.cartaoId == null && f.contaId !in emUso
        if (d.fixas.none(::fixaPerdida) && d.lancamentos.none(::perdido)) return d
        return d.copy(
            fixas = d.fixas.map { if (fixaPerdida(it)) it.copy(contaId = outra) else it },
            lancamentos = d.lancamentos.map { if (perdido(it)) it.copy(contaId = outra) else it },
        )
    }

    /** Conta mais provável para um lançamento novo: a do último do mesmo tipo (senão, a do último que usou conta). */
    fun contaProvavel(d: Dados, tipo: Tipo): Long? {
        val emUso = d.contas.filter { !it.arquivada }.map { it.id }.toSet()
        val usados = d.lancamentos.filter { it.contaId in emUso && it.fixaId == null }
        return (usados.filter { it.tipo == tipo }.maxByOrNull { it.id } ?: usados.maxByOrNull { it.id })?.contaId
            ?: d.contas.firstOrNull { !it.arquivada }?.id
    }

    /** Cartão da última compra (senão, o primeiro em uso). */
    fun cartaoProvavel(d: Dados): Long? {
        val emUso = d.cartoes.filter { !it.arquivado }.map { it.id }
        return d.lancamentos.filter { it.tipo == Tipo.DESPESA_CARTAO && it.cartaoId in emUso }.maxByOrNull { it.id }?.cartaoId ?: emUso.firstOrNull()
    }

    /** Quem recebe as contas fixas e as contas a pagar de uma conta que vai ser excluída ou arquivada. */
    fun contaSubstituta(d: Dados, c: Conta): Conta? = d.contas.firstOrNull { !it.arquivada && it.id != c.id }

    /** A conta tem dinheiro que já entrou ou saiu? Então ela é arquivada, não apagada. */
    fun temHistorico(d: Dados, c: Conta): Boolean =
        d.lancamentos.any { it.contaDestinoId == c.id || (it.contaId == c.id && (it.pago || contaSubstituta(d, c) == null)) }

    // ---------------- Mês ----------------

    data class Resumo(
        val receitas: Centavos,
        val despesas: Centavos,
        val cartao: Centavos, // faturas que vencem no mês
        val receitasPendentes: Centavos, // a receber até o fim do mês (inclui atrasadas)
        val despesasPendentes: Centavos, // a pagar até o fim do mês (inclui atrasadas)
        val faturasAbertas: Centavos, // faturas não pagas até o fim do mês (inclui atrasadas)
        val saldoFimDoMes: Centavos, // saldo nas contas no último dia do mês (só o que foi pago)
    ) {
        /** Quanto vai sobrar se tudo que falta entrar e sair acontecer. */
        val previsto: Centavos get() = saldoFimDoMes + receitasPendentes - despesasPendentes - faturasAbertas
        val balanco: Centavos get() = receitas - despesas - cartao
    }

    fun doMes(l: Lancamento, mes: YearMonth) = YearMonth.from(l.data) == mes

    fun resumo(d: Dados, mes: YearMonth): Resumo {
        val doMes = d.lancamentos.filter { doMes(it, mes) }
        val rec = doMes.filter { it.tipo == Tipo.RECEITA }
        val desp = doMes.filter { it.tipo == Tipo.DESPESA }
        val cartao = d.cartoes.sumOf { totalFatura(d, it, mes) }
        return Resumo(
            receitas = rec.sumOf { it.valor },
            despesas = desp.sumOf { it.valor },
            cartao = cartao,
            receitasPendentes = pendentesAte(d, Tipo.RECEITA, mes),
            despesasPendentes = pendentesAte(d, Tipo.DESPESA, mes),
            faturasAbertas = faturasAbertas(d, mes).sumOf { it.falta },
            saldoFimDoMes = saldoTotal(d, mes.atEndOfMonth()),
        )
    }

    private fun pendentesAte(d: Dados, tipo: Tipo, mes: YearMonth): Centavos =
        d.lancamentos.filter { it.tipo == tipo && !it.pago && !it.data.isAfter(mes.atEndOfMonth()) }.sumOf { it.valor }

    /** Tudo que foi gasto no mês: despesas + compras no cartão (pela data da compra). O mesmo número em todas as telas. */
    fun gastos(d: Dados, mes: YearMonth): Centavos =
        d.lancamentos.filter { (it.tipo == Tipo.DESPESA || it.tipo == Tipo.DESPESA_CARTAO) && doMes(it, mes) }.sumOf { it.valor }

    /** Gastos do mês por categoria (despesas e compras no cartão pela data da compra), do maior para o menor. */
    fun gastosPorCategoria(d: Dados, mes: YearMonth): List<Pair<Categoria?, Centavos>> =
        d.lancamentos.filter { (it.tipo == Tipo.DESPESA || it.tipo == Tipo.DESPESA_CARTAO) && doMes(it, mes) }
            .groupBy { it.categoriaId }
            .map { (cat, l) -> d.categoria(cat) to l.sumOf { it.valor } }
            .sortedByDescending { it.second }

    fun gastoNaCategoria(d: Dados, categoriaId: Long, mes: YearMonth): Centavos =
        d.lancamentos.filter { (it.tipo == Tipo.DESPESA || it.tipo == Tipo.DESPESA_CARTAO) && it.categoriaId == categoriaId && doMes(it, mes) }
            .sumOf { it.valor }

    data class Barra(val mes: YearMonth, val receitas: Centavos, val gastos: Centavos)

    /** Últimos [n] meses até [ate]: receitas x gastos (despesas + compras no cartão). */
    fun historico(d: Dados, ate: YearMonth, n: Int = 6): List<Barra> = (n - 1 downTo 0).map { i ->
        val m = ate.minusMonths(i.toLong())
        val doMes = d.lancamentos.filter { doMes(it, m) }
        Barra(
            m,
            doMes.filter { it.tipo == Tipo.RECEITA }.sumOf { it.valor },
            doMes.filter { it.tipo == Tipo.DESPESA || it.tipo == Tipo.DESPESA_CARTAO }.sumOf { it.valor },
        )
    }

    /** Despesas não pagas até o fim do mês (atrasadas primeiro), para o lembrete da tela principal. */
    fun aPagar(d: Dados, mes: YearMonth): List<Lancamento> =
        d.lancamentos.filter { it.tipo == Tipo.DESPESA && !it.pago && !it.data.isAfter(mes.atEndOfMonth()) }
            .sortedBy { it.data }

    // ---------------- Contas fixas ----------------

    /** Cria os lançamentos das contas fixas que ainda faltam até [ate]. Devolve os dados novos. */
    fun gerarFixas(d: Dados, ate: YearMonth): Dados {
        var id = d.proximoId
        val novos = mutableListOf<Lancamento>()
        val fixas = d.fixas.map { f ->
            if (!f.ativa) return@map f
            var m = f.geradoAte?.plusMonths(1) ?: f.inicio
            val cartao = d.cartao(f.cartaoId)
            if (m.isAfter(ate)) return@map f
            while (!m.isAfter(ate)) {
                val data = noDia(m, f.dia)
                novos += Lancamento(
                    id = id++,
                    tipo = if (!f.despesa) Tipo.RECEITA else if (cartao != null) Tipo.DESPESA_CARTAO else Tipo.DESPESA,
                    valor = f.valor,
                    descricao = f.descricao,
                    data = data,
                    categoriaId = f.categoriaId,
                    contaId = f.contaId.takeIf { cartao == null },
                    cartaoId = cartao?.id,
                    pago = cartao != null, // no cartão, quem fica "a pagar" é a fatura
                    fixaId = f.id,
                    faturaRef = cartao?.let { mesFatura(it, data) },
                )
                m = m.plusMonths(1)
            }
            f.copy(geradoAte = ate)
        }
        if (novos.isEmpty()) return d
        return d.copy(fixas = fixas, lancamentos = d.lancamentos + novos, proximoId = id)
    }

    /**
     * Muda uma conta fixa e o que ela já tinha lançado nos próximos meses (o que já foi pago fica).
     * O mês que a pessoa acertou à mão (a luz que veio mais cara) mantém o que ela digitou.
     */
    fun mudarFixa(d: Dados, f: ContaFixa, hoje: LocalDate): Dados {
        val antes = d.fixas.firstOrNull { it.id == f.id } ?: return d
        val mes = YearMonth.from(hoje)
        val adiante = d.lancamentos.filter { it.fixaId == f.id && YearMonth.from(it.data).isAfter(mes) }
        val (pagos, abertos) = adiante.partition { it.pago && it.tipo != Tipo.DESPESA_CARTAO }
        val ids = abertos.map { it.id }.toSet()
        var ate = antes.geradoAte
        if (!f.ativa && ate != null) {
            // Pausada: some dos próximos meses e, ao voltar, eles podem ser lançados de novo
            ate = minOf(ate, pagos.maxOfOrNull { YearMonth.from(it.data) } ?: mes)
        } else if (f.ativa && !antes.ativa) {
            // Voltou: os meses parados não viram dívida. Recomeça neste mês, ou no próximo se o dia já passou
            val ultimo = if (noDia(mes, f.dia).isBefore(hoje)) mes else mes.minusMonths(1)
            ate = maxOf(ate ?: ultimo, ultimo)
        }
        return d.copy(
            fixas = d.fixas.map { if (it.id == f.id) f.copy(geradoAte = ate) else it },
            lancamentos = if (!f.ativa) d.lancamentos.filterNot { it.id in ids } else d.lancamentos.map { l ->
                if (l.id !in ids) return@map l
                val m = YearMonth.from(l.data)
                val data = if (l.data == noDia(m, antes.dia)) noDia(m, f.dia) else l.data
                // Mudou de conta para cartão (ou o contrário), menos no mês que a pessoa já tinha trocado à mão
                val noPadrao = l.cartaoId == antes.cartaoId && (antes.cartaoId != null || l.contaId == antes.contaId)
                val cartao = d.cartao(if (noPadrao) f.cartaoId else l.cartaoId)
                l.copy(
                    tipo = if (l.tipo == Tipo.RECEITA) l.tipo else if (cartao != null) Tipo.DESPESA_CARTAO else Tipo.DESPESA,
                    cartaoId = cartao?.id,
                    pago = cartao != null,
                    faturaRef = cartao?.let { c -> l.faturaRef.takeIf { l.cartaoId == c.id && l.data == data } ?: mesFatura(c, data) },
                    descricao = if (l.descricao == antes.descricao) f.descricao else l.descricao,
                    valor = if (l.valor == antes.valor) f.valor else l.valor,
                    categoriaId = if (l.categoriaId == antes.categoriaId) f.categoriaId else l.categoriaId,
                    contaId = if (cartao != null) null else if (noPadrao) f.contaId else l.contaId,
                    data = data,
                )
            },
        )
    }

    /**
     * Compra parcelada: uma parcela por mês, a partir da data da compra. O resto dos centavos vai na 1ª.
     * [fatura]: a da 1ª parcela (compra no cartão); as outras vão nas seguintes, uma em cada.
     */
    fun parcelar(base: Lancamento, parcelas: Int, primeiroId: Long, fatura: YearMonth? = null): List<Lancamento> {
        if (parcelas <= 1) return listOf(base.copy(id = primeiroId, faturaRef = fatura))
        val cada = base.valor / parcelas
        val resto = base.valor - cada * parcelas
        return (1..parcelas).map { i ->
            base.copy(
                id = primeiroId + i - 1,
                valor = cada + if (i == 1) resto else 0,
                data = base.data.plusMonths((i - 1).toLong()),
                parcela = i,
                parcelas = parcelas,
                grupo = primeiroId,
                faturaRef = fatura?.plusMonths(i - 1L),
            )
        }
    }

    /** Nível da bronca: 0 dentro do limite, 1 passou, 2 passou 50% acima, 3 o dobro ou mais. */
    fun nivelBronca(gasto: Centavos, limite: Centavos): Int = when {
        limite <= 0 || gasto <= limite -> 0
        gasto >= limite * 2 -> 3
        gasto * 2 >= limite * 3 -> 2
        else -> 1
    }

    /** Bronca a mostrar depois de salvar [l]: a categoria dele passou do limite no mês? */
    fun broncaPara(d: Dados, l: Lancamento): AvisoGato? {
        if (l.tipo != Tipo.DESPESA && l.tipo != Tipo.DESPESA_CARTAO) return null
        val cat = l.categoriaId ?: return null
        val aviso = d.avisos.firstOrNull { it.categoriaId == cat && it.ativo } ?: return null
        return aviso.takeIf { gastoNaCategoria(d, cat, YearMonth.from(l.data)) > it.limite }
    }

    /** Quanto a meta tem: o que já tinha, mais o que foi guardado pelas contas, menos o que foi retirado. */
    fun guardadoNa(d: Dados, m: Meta): Centavos = m.guardado + movimentoDaMeta(d, m.id)

    fun movimentoDaMeta(d: Dados, metaId: Long): Centavos =
        d.lancamentos.filter { it.metaId == metaId }.sumOf { if (it.contaId != null) it.valor else -it.valor }

    /** De [valor] retirado da meta, quanto volta para a conta: só o que tinha saído dela. */
    fun saiParaAConta(d: Dados, m: Meta, valor: Centavos): Centavos =
        minOf(valor, guardadoNa(d, m), movimentoDaMeta(d, m.id)).coerceAtLeast(0)

    /** As metas com [Meta.guardado] já somado, para mostrar. */
    fun metas(d: Dados): List<Meta> = d.metas.map { it.copy(guardado = guardadoNa(d, it).coerceAtLeast(0)) }

    fun progressoMeta(m: Meta): Float = if (m.alvo <= 0) 0f else (m.guardado.toFloat() / m.alvo).coerceIn(0f, 1f)

    /** Quanto guardar por mês para chegar na meta até o prazo. */
    fun porMesParaMeta(m: Meta, hoje: LocalDate): Centavos? {
        val prazo = m.prazo ?: return null
        val falta = (m.alvo - m.guardado).coerceAtLeast(0)
        if (falta == 0L) return 0
        val meses = (YearMonth.from(prazo).let { p ->
            (p.year - hoje.year) * 12 + (p.monthValue - hoje.monthValue)
        } + 1).coerceAtLeast(1)
        return (falta + meses - 1) / meses
    }
}
