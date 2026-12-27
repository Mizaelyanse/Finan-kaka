package com.financasalice.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.file.Files
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

/** Milhares de operações sorteadas, fechando e abrindo o app: o saldo tem de bater com um caderno à parte e nada pode sumir. */
class SorteioTest {
    @Test fun nadaSomeEOSaldoBate() = repeat(40) { semente ->
        val s = Random(semente)
        var hoje = LocalDate.of(2026, 12, 1)
        val pasta = Files.createTempDirectory("sorteio").toFile()
        fun abre() = Repositorio(ArmazenamentoArquivo(pasta)) { hoje }
        var r = abre()
        var caderno = 0L
        val vivos = mutableSetOf<Long>()
        repeat(120) { passo ->
            val contas = r.dados.contas.filter { !it.arquivada }
            val conta = contas.random(s)
            val antes = r.dados.lancamentos.map { it.id }.toSet()
            when (s.nextInt(11)) {
                0, 1, 2 -> { val v = s.nextLong(1, 90_000); caderno -= v
                    r.adicionar(Lancamento(0, Tipo.DESPESA, v, "g$passo", hoje.plusDays(s.nextLong(-40, 40)), contaId = conta.id, pago = true)) }
                3 -> { val v = s.nextLong(1, 90_000); caderno += v
                    r.adicionar(Lancamento(0, Tipo.RECEITA, v, "r$passo", hoje.plusDays(s.nextLong(-40, 40)), contaId = conta.id, pago = true)) }
                4 -> r.adicionar(Lancamento(0, Tipo.DESPESA, 700, "p$passo", hoje.plusDays(s.nextLong(-9, 40)), contaId = conta.id, pago = false))
                5 -> r.dados.lancamentos.filter { it.tipo == Tipo.DESPESA && !it.pago }.randomOrNull(s)?.let { caderno -= it.valor; r.marcarPago(it, true) }
                6 -> r.dados.lancamentos.filter { it.tipo == Tipo.DESPESA && it.pago }.randomOrNull(s)?.let { val v = s.nextLong(1, 5_000); caderno += it.valor - v; r.salvar(it.copy(valor = v)) }
                7 -> r.dados.lancamentos.filter { it.tipo == Tipo.DESPESA && it.pago && it.parcelas == 1 }.randomOrNull(s)?.let { caderno += it.valor; r.excluir(it); vivos -= it.id }
                8 -> r.adicionarRecorrente(Lancamento(0, Tipo.DESPESA, 300, "f$passo", hoje, contaId = conta.id, pago = true)).also { caderno -= 300 }
                9 -> { hoje = hoje.plusDays(s.nextLong(1, 9)); r = abre() }
                10 -> { if (r.dados.cartoes.isEmpty()) r.salvarCartao(Cartao(0, "C", 500_000, s.nextInt(1, 32), s.nextInt(1, 32)))
                    r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 1_000, "c$passo", hoje, cartaoId = r.dados.cartoes[0].id), s.nextInt(1, 6)) }
            }
            vivos += r.dados.lancamentos.map { it.id }.toSet() - antes
            r.garantirFixas(YearMonth.from(hoje)); vivos += r.dados.lancamentos.map { it.id }
            assertEquals("saldo, semente $semente passo $passo", caderno, Calculos.saldoTotal(r.dados, hoje))
            assertEquals("lançamentos, semente $semente passo $passo", vivos, r.dados.lancamentos.map { it.id }.toSet())
            assertEquals("ids repetidos", r.dados.lancamentos.size, vivos.size)
            assertEquals("fechar e abrir", r.dados, abre().dados)
        }
        pasta.deleteRecursively()
    }
}
