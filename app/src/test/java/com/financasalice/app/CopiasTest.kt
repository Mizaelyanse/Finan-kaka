package com.financasalice.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.time.YearMonth

class CopiasTest {
    private var hoje = LocalDate.of(2026, 12, 1)
    private val pasta: File = Files.createTempDirectory("copias").toFile()
    private fun abre() = Repositorio(ArmazenamentoArquivo(pasta) { hoje }) { hoje }
    private fun Repositorio.gasta(nome: String) = adicionar(Lancamento(0, Tipo.DESPESA, 1_000, nome, hoje, contaId = dados.contas[0].id))
    private val Repositorio.nomes get() = dados.lancamentos.map { it.descricao }

    @Test fun voltaAoComecoDoDiaEDesfaz() {
        var r = abre()
        r.gasta("dia 1"); r.gasta("dia 1 b")
        hoje = hoje.plusDays(1); r = abre()
        r.gasta("dia 2"); r.dados.lancamentos.filter { it.descricao != "dia 2" }.forEach { r.excluir(it) }
        assertEquals(listOf("dia 2"), r.nomes)
        r.voltarACopia(hoje)
        assertEquals(listOf("dia 1", "dia 1 b"), r.nomes)
        r.voltarAoGuardado()
        assertEquals(listOf("dia 2"), r.nomes)
    }

    @Test fun guardaSoAsDezMaisNovasEApagarTudoApagaElas() {
        val r = abre()
        repeat(15) { r.gasta("$it"); hoje = hoje.plusDays(1) }
        assertEquals(10, r.copias().size)
        assertEquals(hoje.minusDays(1), r.copias().first())
        r.apagarTudo()
        assertTrue(r.copias().isEmpty())
    }

    @Test fun contaPerdidaVoltaADescontar() {
        val inicial = Dados.inicial()
        val velho = inicial.copy(proximoId = 900, lancamentos = listOf(
            Lancamento(800, Tipo.DESPESA, 5_000, "Luz", hoje, contaId = 777, pago = true),
            Lancamento(801, Tipo.DESPESA, 300, "Água", hoje, contaId = null, pago = true)))
        val r = Repositorio(ArmazenamentoMemoria(Json.escrever(velho))) { hoje }
        assertEquals(-5_300L, Calculos.saldoTotal(r.dados, hoje))
    }

    @Test fun lancamentoPagoDeContaArquivadaFicaNela() {
        val r = abre(); val banco = r.dados.contas[1]
        r.adicionar(Lancamento(0, Tipo.DESPESA, 1_000, "x", hoje, contaId = banco.id))
        r.excluirConta(banco)
        assertEquals(banco.id, r.dados.lancamentos.single().contaId)
    }

    @Test fun atualizacaoSemAApi() {
        assertEquals(24, Atualizacao.versaoNoEndereco("https://github.com/Mizaelyanse/Finan-kaka/releases/tag/v24"))
        assertNull(Atualizacao.versaoNoEndereco("https://github.com/Mizaelyanse/Finan-kaka/releases"))
        assertNull(Atualizacao.versaoNoEndereco(null))
    }
}
