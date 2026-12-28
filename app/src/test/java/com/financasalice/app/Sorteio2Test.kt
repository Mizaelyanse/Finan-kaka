package com.financasalice.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

/** Cartões, faturas, contas fixas e exclusão de contas em ordem sorteada. */
class Sorteio2Test {
    @Test fun cartoesFixasEContas() = repeat(60) { semente ->
        val s = Random(semente)
        var hoje = LocalDate.of(2026, 1, 5)
        val mem = ArmazenamentoMemoria()
        var r = Repositorio(mem) { hoje }
        repeat(100) { passo ->
            val onde = "semente $semente passo $passo"
            val ativas = r.dados.contas.filter { !it.arquivada }
            val antes = r.dados
            when (s.nextInt(15)) {
                0 -> if (r.dados.cartoes.size < 3) r.salvarCartao(Cartao(0, "C$passo", 500_000, s.nextInt(1, 32), s.nextInt(1, 32)))
                1, 2, 3 -> r.dados.cartoes.randomOrNull(s)?.let { r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, s.nextLong(100, 90_000), "c$passo", hoje.minusDays(s.nextLong(0, 30)), cartaoId = it.id), s.nextInt(1, 7)) }
                4 -> r.dados.cartoes.randomOrNull(s)?.let { r.salvarCartao(it.copy(diaFechamento = s.nextInt(1, 32), diaVencimento = s.nextInt(1, 32))) }
                5 -> Calculos.faturasAbertas(r.dados, YearMonth.from(hoje).plusMonths(2)).randomOrNull(s)?.let { f ->
                    r.garantirFixas(YearMonth.from(hoje)); val usado = Calculos.limiteUsado(r.dados, f.cartao); val v = if (s.nextBoolean()) f.falta else f.falta / 2 + 1
                    r.pagarFatura(f.cartao, f.mes, v, ativas.random(s).id, hoje)
                    assertEquals("$onde limite", usado - v, Calculos.limiteUsado(r.dados, f.cartao)) }
                6 -> { r.salvarConta(Conta(0, "N$passo", 1_000)) }
                7 -> if (ativas.size > 1) { val c = ativas.random(s); val saldo = Calculos.saldoConta(r.dados, c, hoje); val t = Calculos.saldoTotal(r.dados, hoje)
                    r.excluirConta(c); assertEquals("$onde excluir conta", t - saldo, Calculos.saldoTotal(r.dados, hoje)) }
                8 -> r.salvarFixa(ContaFixa(0, "F$passo", 300, s.nextInt(1, 32), true, null, ativas.random(s).id, YearMonth.from(hoje)).let { f ->
                    r.dados.cartoes.filter { !it.arquivado }.randomOrNull(s)?.takeIf { s.nextBoolean() }?.let { f.copy(cartaoId = it.id, contaId = null) } ?: f })
                9 -> r.dados.fixas.randomOrNull(s)?.let { r.salvarFixa(it.copy(ativa = s.nextBoolean(), dia = s.nextInt(1, 32), valor = s.nextLong(1, 999)).let { f ->
                    val c = r.dados.cartoes.filter { !it.arquivado }.randomOrNull(s)
                    when (s.nextInt(3)) { 0 -> f.copy(cartaoId = null, contaId = ativas.random(s).id); 1 -> if (c != null) f.copy(cartaoId = c.id, contaId = null) else f; else -> f } }) }
                10 -> r.dados.lancamentos.filter { it.fixaId != null && !it.pago }.randomOrNull(s)?.let { val t = Calculos.saldoTotal(r.dados, hoje); r.marcarPago(it, true)
                    assertEquals("$onde pagar fixa", t - it.valor, Calculos.saldoTotal(r.dados, hoje)) }
                12 -> r.dados.cartoes.filter { !it.arquivado }.randomOrNull(s)?.let { r.excluirCartao(it)
                    assertTrue("$onde fixa em cartão fora de uso", r.dados.fixas.none { f -> f.cartaoId == it.id }) }
                13 -> { if (r.dados.metas.size < 2) r.salvarMeta(Meta(0, "M$passo", 100_000, s.nextLong(0, 900)))
                    val m = r.dados.metas.random(s); val g = Calculos.guardadoNa(r.dados, m); val t = Calculos.saldoTotal(r.dados, hoje); val c = ativas.random(s)
                    val guardar = s.nextBoolean(); val v = if (guardar) s.nextLong(1, 5_000) else s.nextLong(0, g + 1)
                    val volta = if (guardar) -v else Calculos.saiParaAConta(r.dados, m, v)
                    r.moverMeta(m, c.id, v, guardar)
                    assertEquals("$onde meta", if (guardar) g + v else g - v, Calculos.guardadoNa(r.dados, r.dados.metas.first { it.id == m.id }))
                    assertEquals("$onde saldo da meta", t + volta, Calculos.saldoTotal(r.dados, hoje)) }
                14 -> r.dados.fixas.randomOrNull(s)?.takeIf { s.nextInt(3) == 0 }?.let { f -> r.excluirFixa(f)
                    assertTrue("$onde fixa excluída volta", r.dados.lancamentos.none { it.fixaId == f.id && it.data.isAfter(hoje) && it.tipo == Tipo.DESPESA_CARTAO }) }
                11 -> { hoje = hoje.plusDays(s.nextLong(1, 25)); r = Repositorio(mem) { hoje } }
            }
            val d = r.dados
            assertEquals(onde, d, Json.ler(r.exportar()))
            assertEquals("$onde ids", d.lancamentos.size, d.lancamentos.map { it.id }.toSet().size)
            d.lancamentos.filter { it.grupo != null }.groupBy { it.grupo }.values.forEach { g -> assertEquals("$onde uma parcela por fatura", g.size, g.map { it.faturaRef }.toSet().size) }
            d.lancamentos.filter { it.fixaId != null }.groupBy { it.fixaId to YearMonth.from(it.data) }.values.forEach { assertEquals("$onde fixa repetida no mês", 1, it.size) }
            val ids = d.contas.map { it.id }; assertTrue("$onde conta perdida", d.lancamentos.all { it.contaId == null || it.contaId in ids })
            // Compras nunca somem
            assertTrue("$onde compra sumiu", d.lancamentos.map { it.id }.containsAll(antes.lancamentos.filter { it.tipo == Tipo.DESPESA_CARTAO && it.fixaId == null }.map { it.id }))
            assertTrue("$onde compra de fixa sem fatura", d.lancamentos.all { it.tipo != Tipo.DESPESA_CARTAO || (it.faturaRef != null && it.cartaoId != null && it.contaId == null) })
            assertEquals("$onde faturas", d.lancamentos.filter { it.tipo == Tipo.DESPESA_CARTAO }.sumOf { it.valor },
                d.cartoes.sumOf { c -> d.lancamentos.filter { it.cartaoId == c.id }.mapNotNull { it.faturaRef }.toSet().sumOf { Calculos.totalFatura(d, c, it) } })
        }
    }
}
