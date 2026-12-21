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

    fun dataVencimento(cartao: Cartao, mes: YearMonth): LocalDate =
        mes.atDay(cartao.diaVencimento.coerceAtMost(mes.lengthOfMonth()))

    fun comprasDaFatura(d: Dados, cartao: Cartao, mes: YearMonth): List<Lancamento> =
        d.lancamentos.filter { it.tipo == Tipo.DESPESA_CARTAO && it.cartaoId == cartao.id && mesFatura(cartao, it.data) == mes }

    fun totalFatura(d: Dados, cartao: Cartao, mes: YearMonth): Centavos = comprasDaFatura(d, cartao, mes).sumOf { it.valor }

    fun pagoFatura(d: Dados, cartao: Cartao, mes: YearMonth): Centavos =
        d.lancamentos.filter { it.tipo == Tipo.PAGAMENTO_FATURA && it.cartaoId == cartao.id && it.faturaRef == mes }.sumOf { it.valor }

    fun faltaPagarFatura(d: Dados, cartao: Cartao, mes: YearMonth): Centavos =
        (totalFatura(d, cartao, mes) - pagoFatura(d, cartao, mes)).coerceAtLeast(0)

    /** Quanto do limite está tomado: tudo que foi comprado e ainda não foi pago. */
    fun limiteUsado(d: Dados, cartao: Cartao): Centavos {
        val meses = d.lancamentos.filter { it.tipo == Tipo.DESPESA_CARTAO && it.cartaoId == cartao.id }
            .map { mesFatura(cartao, it.data) }.toSet()
        return meses.sumOf { faltaPagarFatura(d, cartao, it) }
    }

    fun limiteDisponivel(d: Dados, cartao: Cartao): Centavos = cartao.limite - limiteUsado(d, cartao)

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
        conta.saldoInicial + d.lancamentos.filter { ate == null || !it.data.isAfter(ate) }.sumOf { efeito(it, conta.id) }

    fun saldoTotal(d: Dados, ate: LocalDate? = null): Centavos = d.contas.sumOf { saldoConta(d, it, ate) }

    // ---------------- Mês ----------------

    data class Resumo(
        val receitas: Centavos,
        val despesas: Centavos,
        val cartao: Centavos, // faturas que vencem no mês
        val receitasPendentes: Centavos, // a receber até o fim do mês (inclui atrasadas)
        val despesasPendentes: Centavos, // a pagar até o fim do mês (inclui atrasadas)
        val faturasAbertas: Centavos,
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
        val abertas = d.cartoes.sumOf { faltaPagarFatura(d, it, mes) }
        return Resumo(
            receitas = rec.sumOf { it.valor },
            despesas = desp.sumOf { it.valor },
            cartao = cartao,
            receitasPendentes = pendentesAte(d, Tipo.RECEITA, mes),
            despesasPendentes = pendentesAte(d, Tipo.DESPESA, mes),
            faturasAbertas = abertas,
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
            if (m.isAfter(ate)) return@map f
            while (!m.isAfter(ate)) {
                novos += Lancamento(
                    id = id++,
                    tipo = if (f.despesa) Tipo.DESPESA else Tipo.RECEITA,
                    valor = f.valor,
                    descricao = f.descricao,
                    data = m.atDay(f.dia.coerceIn(1, m.lengthOfMonth())),
                    categoriaId = f.categoriaId,
                    contaId = f.contaId,
                    pago = false,
                    fixaId = f.id,
                )
                m = m.plusMonths(1)
            }
            f.copy(geradoAte = ate)
        }
        if (novos.isEmpty()) return d
        return d.copy(fixas = fixas, lancamentos = d.lancamentos + novos, proximoId = id)
    }

    /** Compra parcelada: uma parcela por mês, a partir da data da compra. O resto dos centavos vai na 1ª. */
    fun parcelar(base: Lancamento, parcelas: Int, primeiroId: Long): List<Lancamento> {
        if (parcelas <= 1) return listOf(base.copy(id = primeiroId))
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
