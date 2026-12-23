package com.financasalice.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

/** Erros encontrados na auditoria da versão 22: cada um tem o seu teste para não voltar. */
class RegressaoTest {
    private var hoje = LocalDate.of(2026, 12, 23)
    private val dez = YearMonth.of(2026, 12)
    private val jan = YearMonth.of(2027, 1)
    private fun dia(m: Int, d: Int, a: Int = 2026) = LocalDate.of(a, m, d)
    private fun repo(a: Armazenamento = ArmazenamentoMemoria()) = Repositorio(a) { hoje }
    private fun pasta(): File = Files.createTempDirectory("dados").toFile()
    private val Repositorio.banco get() = dados.contas.first { it.nome == "Banco" }
    private fun Repositorio.comCartao(fecha: Int, vence: Int): Cartao { salvarCartao(Cartao(0, "C", 500_000, fecha, vence)); return dados.cartoes.last() }

    // ---------------- 1. Pagar antes do vencimento ----------------

    @Test fun pagarAntesDoVencimentoDescontaNaHora() {
        val r = repo()
        r.salvarConta(r.banco.copy(saldoInicial = 200_000))
        r.adicionar(Lancamento(0, Tipo.DESPESA, 150_000, "Aluguel", dia(12, 28), contaId = r.banco.id, pago = false))
        r.marcarPago(r.dados.lancamentos.first(), true)
        assertEquals(50_000L, Calculos.saldoTotal(r.dados, hoje))
        assertEquals(200_000L, Calculos.saldoTotal(r.dados, hoje.minusDays(1)))
        assertEquals(dia(12, 28), r.dados.lancamentos.first().data) // o vencimento continua lá
        assertEquals(r.dados, Json.ler(r.exportar()))
        // Desmarcar devolve o dinheiro
        r.marcarPago(r.dados.lancamentos.first(), false)
        assertEquals(200_000L, Calculos.saldoTotal(r.dados, hoje))
        assertNull(r.dados.lancamentos.first().pagoEm)
    }

    @Test fun contaDeJaneiroPagaEmDezembroSaiDoSaldoDeDezembro() {
        val r = repo()
        r.adicionar(Lancamento(0, Tipo.DESPESA, 10_000, "IPVA", dia(1, 10, 2027), contaId = r.banco.id, pago = true))
        assertEquals(-10_000L, Calculos.resumo(r.dados, dez).saldoFimDoMes)
        assertEquals(10_000L, Calculos.gastos(r.dados, jan)) // e continua sendo gasto de janeiro
        assertEquals(0L, Calculos.gastos(r.dados, dez))
    }

    @Test fun pagoAdiantadoGravadoPelaVersaoAntigaPassaAContar() {
        val r = repo()
        r.adicionar(Lancamento(0, Tipo.DESPESA, 10_000, "Luz", dia(12, 28), contaId = r.banco.id, pago = true))
        val antigo = r.exportar().replace(Regex(",?\"pagoEm\":\"[^\"]*\""), "")
        assertFalse("pagoEm" in antigo)
        assertEquals(-10_000L, Calculos.saldoTotal(repo(ArmazenamentoMemoria(antigo)).dados, hoje))
    }

    @Test fun contaPagaDepoisDoVencimentoContinuaNoDiaDela() {
        val r = repo()
        r.adicionar(Lancamento(0, Tipo.DESPESA, 10_000, "Luz", dia(12, 5), contaId = r.banco.id, pago = false))
        r.marcarPago(r.dados.lancamentos.first(), true)
        assertEquals(-10_000L, Calculos.saldoTotal(r.dados, dia(12, 5)))
    }

    // ---------------- 3. Fatura atrasada ----------------

    @Test fun faturaAtrasadaContinuaAparecendo() {
        hoje = dia(1, 20, 2027)
        val r = repo()
        val c = r.comCartao(5, 12)
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 80_000, "X", dia(12, 1), cartaoId = c.id))
        assertEquals(-80_000L, Calculos.resumo(r.dados, jan).previsto)
        assertEquals(listOf(dez to 80_000L), Calculos.faturasAPagar(r.dados, jan, hoje).map { it.mes to it.falta })
        // Pagou uma parte: sobra o resto
        r.pagarFatura(c, dez, 30_000, r.banco.id, hoje)
        assertEquals(50_000L, Calculos.faturasAPagar(r.dados, jan, hoje).single().falta)
        r.pagarFatura(c, dez, 50_000, r.banco.id, hoje)
        assertTrue(Calculos.faturasAPagar(r.dados, jan, hoje).isEmpty())
        assertEquals(-80_000L, Calculos.resumo(r.dados, jan).previsto) // saiu da conta: não desconta duas vezes
    }

    @Test fun faturaDoMesNoPrazoFicaSoNoQuadroDoCartao() {
        hoje = dia(12, 8)
        val r = repo()
        val c = r.comCartao(5, 12)
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 80_000, "X", dia(12, 1), cartaoId = c.id))
        assertTrue(Calculos.faturasAPagar(r.dados, dez, hoje).isEmpty())
        // Cartão arquivado não tem quadro: a dívida dele vai para a lista
        r.excluirCartao(c)
        assertEquals(1, Calculos.faturasAPagar(r.dados, dez, hoje).size)
    }

    // ---------------- 4 e 5. Contas fixas ----------------

    private fun Repositorio.fixa(valor: Long = 100_000, d: Int = 10, inicio: YearMonth = dez) {
        salvarFixa(ContaFixa(0, "Aluguel", valor, d, true, null, banco.id, inicio))
    }
    private fun Repositorio.valores() = dados.lancamentos.sortedBy { it.data }.map { YearMonth.from(it.data).monthValue to it.valor }

    @Test fun reajusteValeNosMesesQueJaTinhamSidoAbertos() {
        val r = repo()
        r.fixa()
        r.garantirFixas(YearMonth.of(2027, 4))
        // Fevereiro acertado à mão e março já pago não mudam
        r.salvar(r.dados.lancamentos.first { it.data == dia(2, 10, 2027) }.copy(valor = 111_100))
        r.marcarPago(r.dados.lancamentos.first { it.data == dia(3, 10, 2027) }, true)
        r.salvarFixa(r.dados.fixas.first().copy(valor = 130_000, dia = 31))
        assertEquals(listOf(12 to 100_000L, 1 to 130_000L, 2 to 111_100L, 3 to 100_000L, 4 to 130_000L), r.valores())
        assertEquals(listOf(dia(12, 10), dia(1, 31, 2027), dia(2, 28, 2027), dia(3, 10, 2027), dia(4, 30, 2027)), r.dados.lancamentos.map { it.data }.sorted())
        r.garantirFixas(YearMonth.of(2027, 5))
        assertEquals(6, r.dados.lancamentos.size)
    }

    @Test fun pausarTiraOsProximosMesesEReativarTrazDeVolta() {
        val r = repo()
        r.fixa()
        r.garantirFixas(YearMonth.of(2027, 4))
        r.salvarFixa(r.dados.fixas.first().copy(ativa = false))
        assertEquals(listOf(12 to 100_000L), r.valores())
        r.garantirFixas(YearMonth.of(2027, 4))
        assertEquals(1, r.dados.lancamentos.size)
        r.salvarFixa(r.dados.fixas.first().copy(ativa = true))
        r.garantirFixas(YearMonth.of(2027, 4))
        assertEquals(listOf(12, 1, 2, 3, 4), r.valores().map { it.first })
    }

    @Test fun pausarNaoDuplicaMesPagoAdiantado() {
        val r = repo()
        r.fixa()
        r.garantirFixas(YearMonth.of(2027, 3))
        r.marcarPago(r.dados.lancamentos.first { it.data == dia(2, 10, 2027) }, true)
        r.salvarFixa(r.dados.fixas.first().copy(ativa = false))
        r.salvarFixa(r.dados.fixas.first().copy(ativa = true))
        r.garantirFixas(YearMonth.of(2027, 4))
        assertEquals(1, r.dados.lancamentos.count { YearMonth.from(it.data) == YearMonth.of(2027, 2) })
    }

    @Test fun reativarNaoCriaDividaDosMesesParados() {
        hoje = dia(3, 10)
        val r = repo()
        r.fixa(d = 5, inicio = YearMonth.of(2026, 3))
        r.salvarFixa(r.dados.fixas.first().copy(ativa = false))
        hoje = dia(12, 23)
        r.salvarFixa(r.dados.fixas.first().copy(ativa = true))
        assertEquals(1, r.dados.lancamentos.size) // só a de março; o dia 5 de dezembro já passou
        r.garantirFixas(jan)
        assertEquals(listOf(dia(3, 5), dia(1, 5, 2027)), r.dados.lancamentos.map { it.data })
        // Se o dia ainda vai chegar, já entra neste mês
        r.salvarFixa(r.dados.fixas.first().copy(ativa = false))
        val outro = repo(ArmazenamentoMemoria(r.exportar().replace("\"geradoAte\":\"2026-12\"", "\"geradoAte\":\"2026-03\"")))
        outro.salvarFixa(outro.dados.fixas.first().copy(ativa = true, dia = 28))
        assertTrue(outro.dados.lancamentos.any { it.data == dia(12, 28) })
    }

    // ---------------- 6. Mudar os dias do cartão ----------------

    @Test fun mudarVencimentoNaoReabreFaturaPaga() {
        val r = repo()
        val c = r.comCartao(5, 12)
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 50_000, "X", dia(12, 1), cartaoId = c.id))
        r.pagarFatura(c, dez, 50_000, r.banco.id, dia(12, 12))
        r.salvarCartao(c.copy(diaVencimento = 3))
        assertEquals(0L, Calculos.limiteUsado(r.dados, r.dados.cartoes.first()))
        assertTrue(Calculos.faturasAPagar(r.dados, YearMonth.of(2027, 6), hoje).isEmpty())
    }

    @Test fun corrigirDiaDigitadoErradoReorganizaOQueNaoFoiPago() {
        val r = repo()
        val c = r.comCartao(25, 5)
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 50_000, "X", dia(12, 1), cartaoId = c.id))
        assertEquals(50_000L, Calculos.totalFatura(r.dados, c, jan))
        val certo = c.copy(diaFechamento = 5, diaVencimento = 12)
        r.salvarCartao(certo)
        assertEquals(50_000L, Calculos.totalFatura(r.dados, certo, dez))
    }

    @Test fun mudarODiaDaCompraTrocaAFatura() {
        val r = repo()
        val c = r.comCartao(5, 12)
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 50_000, "X", dia(12, 1), cartaoId = c.id))
        val l = r.dados.lancamentos.first()
        r.salvar(l.copy(valor = 60_000))
        assertEquals(60_000L, Calculos.totalFatura(r.dados, c, dez))
        r.salvar(r.dados.lancamentos.first().copy(data = dia(12, 20)))
        assertEquals(60_000L, Calculos.totalFatura(r.dados, c, jan))
    }

    // ---------------- 7. Parcelas ----------------

    @Test fun umaParcelaEmCadaFaturaEmQualquerCartao() {
        for (fecha in 1..31) for (vence in 1..31) for (d in 1..31) {
            val c = Cartao(1, "x", 0, fecha, vence)
            val data = dia(1, d, 2027)
            val fatura = Calculos.mesFatura(c, data)
            val p = Calculos.parcelar(Lancamento(0, Tipo.DESPESA_CARTAO, 1_200, "", data, cartaoId = 1), 12, 1, fatura)
            assertEquals((0L..11L).map { fatura.plusMonths(it) }, p.map { Calculos.faturaDe(c, it) })
        }
    }

    @Test fun parcelasGravadasPelaVersaoAntigaSaoAcertadas() {
        val r = repo()
        val c = r.comCartao(30, 7)
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 40_000, "TV", dia(1, 31, 2027), cartaoId = c.id), 4)
        val antigo = r.exportar().replace(Regex(",?\"faturaRef\":\"[^\"]*\""), "")
        val novo = repo(ArmazenamentoMemoria(antigo)).dados
        assertEquals(listOf(3, 4, 5, 6), novo.lancamentos.map { it.faturaRef!!.monthValue })
        assertEquals(r.dados, novo)
    }

    // ---------------- 8. Conta arquivada ----------------

    @Test fun contaArquivadaSaiDoTotalEDasContasFixas() {
        val r = repo()
        val carteira = r.dados.contas.first { it.nome == "Carteira" }
        r.adicionar(Lancamento(0, Tipo.RECEITA, 90_000, "x", dia(12, 1), contaId = carteira.id))
        r.salvarFixa(ContaFixa(0, "Luz", 20_000, 28, true, null, carteira.id, dez))
        r.excluirConta(carteira)
        assertTrue(r.dados.conta(carteira.id)!!.arquivada)
        assertEquals(0L, Calculos.saldoTotal(r.dados, hoje))
        assertEquals(r.banco.id, r.dados.fixas.first().contaId)
        // Pagar a conta de luz mexe mesmo no saldo: previsto e saldo continuam batendo
        assertEquals(-20_000L, Calculos.resumo(r.dados, dez).previsto)
        r.marcarPago(r.dados.lancamentos.first { it.fixaId != null }, true)
        assertEquals(-20_000L, Calculos.saldoTotal(r.dados, hoje))
        r.salvarConta(r.dados.conta(carteira.id)!!.copy(arquivada = false))
        assertEquals(70_000L, Calculos.saldoTotal(r.dados, hoje))
    }

    @Test fun contaSoComContaAPagarPodeSerApagada() {
        val r = repo()
        r.adicionar(Lancamento(0, Tipo.DESPESA, 90_000, "x", dia(12, 28), contaId = r.banco.id, pago = false))
        val b = r.banco
        r.excluirConta(b)
        assertNull(r.dados.conta(b.id))
        assertEquals(r.dados.contas.single().id, r.dados.lancamentos.single().contaId)
    }

    // ---------------- 9. Proteção dos dados ----------------

    private fun Repositorio.gasto(nome: String) = adicionar(Lancamento(0, Tipo.DESPESA, 100, nome, hoje, contaId = banco.id))

    @Test fun arquivoQueNaoAbreFicaGuardadoEAvisa() {
        val p = pasta()
        repo(ArmazenamentoArquivo(p)).apply { gasto("um"); gasto("dois"); gasto("três") }
        val bons = p.listFiles()!!.associate { it.name to it.readText() }
        p.listFiles()!!.forEach { it.writeText(it.readText().replace("\"DESPESA\"", "\"TIPO_NOVO\"")) }
        val r = repo(ArmazenamentoArquivo(p))
        assertTrue(r.naoAbriu)
        assertTrue(r.dados.lancamentos.isEmpty())
        repeat(3) { r.gasto("depois") }
        assertTrue("TIPO_NOVO" in r.ilegivel()!! && "três" in r.ilegivel()!!)
        assertFalse(r.tentarIlegivel())
        assertEquals(3, r.dados.lancamentos.size)
        // Abrindo o app de novo não avisa outra vez, mas o original continua lá
        assertFalse(repo(ArmazenamentoArquivo(p)).naoAbriu)
        // Uma versão nova que saiba ler recupera tudo
        p.listFiles()!!.filter { "TIPO_NOVO" in it.readText() }.forEach { it.writeText(it.readText().replace("TIPO_NOVO", "DESPESA")) }
        val r2 = repo(ArmazenamentoArquivo(p))
        assertTrue(r2.tentarIlegivel())
        assertEquals(listOf("um", "dois", "três"), r2.dados.lancamentos.map { it.descricao })
        assertNull(r2.ilegivel())
        assertTrue(bons.isNotEmpty())
    }

    @Test fun arquivoCortadoAbrePelaCopia() {
        val p = pasta()
        repo(ArmazenamentoArquivo(p)).apply { gasto("um"); gasto("dois") }
        File(p, "dados.json").apply { writeText(readText().take(80)) }
        val r = repo(ArmazenamentoArquivo(p))
        assertFalse(r.naoAbriu)
        assertEquals(listOf("um"), r.dados.lancamentos.map { it.descricao })
    }

    @Test fun desligouNoMeioDaGravacao() {
        val p = pasta()
        repo(ArmazenamentoArquivo(p)).apply { gasto("um"); gasto("dois") }
        // Entre as duas trocas: o arquivo já virou cópia e o novo ainda é o temporário
        val texto = File(p, "dados.json").readText()
        File(p, "dados.json").renameTo(File(p, "dados.tmp"))
        assertEquals(2, repo(ArmazenamentoArquivo(p)).dados.lancamentos.size)
        assertEquals(texto, File(p, "dados.json").readText())
        // Temporário pela metade não atrapalha
        File(p, "dados.tmp").writeText(texto.take(50))
        assertEquals(2, repo(ArmazenamentoArquivo(p)).dados.lancamentos.size)
    }

    @Test fun celularSemEspacoAvisaENaoPerdeNada() {
        var cheio = false
        val mem = ArmazenamentoMemoria()
        val r = repo(object : Armazenamento by mem { override fun gravar(texto: String) { if (cheio) throw IOException("No space left on device"); mem.gravar(texto) } })
        r.gasto("antes")
        cheio = true
        r.gasto("durante")
        assertTrue(r.naoSalvou)
        assertEquals(2, r.dados.lancamentos.size)
        assertEquals(1, Json.ler(mem.texto!!).lancamentos.size)
        cheio = false
        r.gravar()
        assertFalse(r.naoSalvou)
        assertEquals(2, Json.ler(mem.texto!!).lancamentos.size)
    }

    @Test fun restaurarBackupErradoTemVolta() {
        val p = pasta()
        val r = repo(ArmazenamentoArquivo(p))
        r.gasto("MEU GASTO")
        val meus = r.dados
        assertNull(r.guardadoEm())
        val errado = repo().apply { gasto("DE OUTRO") }.exportar()
        r.importar(errado)
        r.gasto("mais um")
        assertEquals(LocalDate.now(), r.guardadoEm())
        r.voltarAoGuardado()
        assertEquals(meus, r.dados)
        r.voltarAoGuardado() // e dá para mudar de ideia
        assertEquals(listOf("DE OUTRO", "mais um"), r.dados.lancamentos.map { it.descricao })
        // Arquivo que não é backup não mexe em nada
        val antes = r.dados
        assertTrue(runCatching { r.importar("{\"a\":1}") }.isFailure)
        assertEquals(antes, r.dados)
    }

    @Test fun apagarTudoApagaAsCopias() {
        val p = pasta()
        val r = repo(ArmazenamentoArquivo(p))
        r.gasto("SEGREDO"); r.gasto("SEGREDO")
        r.importar(r.exportar())
        r.apagarTudo()
        assertTrue(p.listFiles()!!.none { "SEGREDO" in it.readText() })
    }

    // ---------------- 11. O relógio e as aberturas ----------------

    @Test fun voltarAoAppDepoisDeUmTempoContaComoAbrir() {
        try {
            Relogio.saiu(0); Relogio.voltou(5_000)
            Alice.jaFalou = true
            val n = Relogio.aberturas
            Relogio.saiu(1_000); Relogio.voltou(1_000 + Relogio.FORA_MS - 1)
            assertTrue(Alice.jaFalou)
            Relogio.saiu(1_000); Relogio.voltou(1_000 + Relogio.FORA_MS, dia(1, 1, 2027))
            assertFalse(Alice.jaFalou)
            assertEquals(n + 1, Relogio.aberturas)
            assertEquals(dia(1, 1, 2027), Relogio.hoje)
        } finally { Relogio.hoje = LocalDate.now() }
    }

    // ---------------- 14. Leitura ----------------

    @Test fun textosClarosDaoParaLer() {
        fun contraste(a: Color, b: Color): Float {
            val (x, y) = listOf(a.luminance(), b.luminance()).sortedDescending()
            return (x + 0.05f) / (y + 0.05f)
        }
        try {
            for (noite in listOf(false, true)) {
                Cores.escuro = noite
                listOf(Cores.AvisoTexto, Cores.TextoApagado, Cores.TextoSuave).forEach { cor ->
                    assertTrue("noite=$noite $cor ${contraste(cor, Cores.Cartao)}", contraste(cor, Cores.Cartao) >= 4.5f)
                }
            }
        } finally { Cores.escuro = false }
    }

    // ---------------- Tudo junto, em históricos sorteados ----------------

    @Test fun historicosSorteadosSempreBatem() {
        val sorte = Random(42)
        repeat(200) { n ->
            hoje = dia(10, 1)
            val r = repo()
            var c = r.comCartao(sorte.nextInt(1, 32), sorte.nextInt(1, 32))
            repeat(60) {
                hoje = hoje.plusDays(sorte.nextLong(0, 4))
                val data = hoje.plusDays(sorte.nextLong(-20, 20))
                val v = sorte.nextLong(1, 90_000)
                val contas = r.dados.contas.filter { !it.arquivada }
                val conta = contas.random(sorte)
                when (sorte.nextInt(13)) {
                    0 -> r.adicionar(Lancamento(0, Tipo.RECEITA, v, "", data, contaId = conta.id, pago = sorte.nextBoolean()))
                    1, 2 -> r.adicionar(Lancamento(0, Tipo.DESPESA, v, "", data, contaId = conta.id, pago = sorte.nextBoolean()))
                    3 -> if (contas.size > 1) r.adicionar(Lancamento(0, Tipo.TRANSFERENCIA, v, "", data, contaId = contas[0].id, contaDestinoId = contas[1].id))
                    4, 5 -> r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, v, "", data, cartaoId = c.id), sorte.nextInt(1, 8))
                    6 -> r.dados.lancamentos.randomOrNull(sorte)?.let { r.excluir(it) }
                    7 -> Calculos.faturasAbertas(r.dados, YearMonth.from(hoje)).randomOrNull(sorte)?.let { r.pagarFatura(c, it.mes, it.falta, conta.id, hoje) }
                    8 -> r.dados.lancamentos.filter { it.tipo == Tipo.DESPESA }.randomOrNull(sorte)?.let { r.marcarPago(it, sorte.nextBoolean()) }
                    9 -> r.salvarFixa(ContaFixa(0, "F$n", v, sorte.nextInt(1, 32), true, null, conta.id, YearMonth.from(hoje)))
                    10 -> r.dados.fixas.randomOrNull(sorte)?.let { 
                        r.salvarFixa(it.copy(ativa = sorte.nextBoolean(), valor = v, dia = sorte.nextInt(1, 32)))
                        val f = r.dados.fixas.first { x -> x.id == it.id }
                        if (!f.ativa) assertTrue(r.dados.lancamentos.none { l -> l.fixaId == f.id && !l.pago && YearMonth.from(l.data).isAfter(YearMonth.from(hoje)) })
                    }
                    11 -> r.garantirFixas(YearMonth.from(hoje).plusMonths(sorte.nextLong(0, 5)))
                    12 -> {
                        val quitadas = r.dados.lancamentos.filter { it.tipo == Tipo.PAGAMENTO_FATURA }.mapNotNull { it.faturaRef }.toSet()
                        val antes = quitadas.associateWith { Calculos.totalFatura(r.dados, c, it) }
                        c = c.copy(diaFechamento = sorte.nextInt(1, 32), diaVencimento = sorte.nextInt(1, 32))
                        r.salvarCartao(c)
                        assertEquals(antes, quitadas.associateWith { Calculos.totalFatura(r.dados, c, it) }) // fatura paga não muda
                    }
                }
            }
            r.garantirFixas(YearMonth.from(hoje)) // abrir o app faz isso
            val d = r.dados
            val esperado = d.lancamentos.filter { it.pago }.sumOf {
                when (it.tipo) { Tipo.RECEITA -> it.valor; Tipo.DESPESA, Tipo.PAGAMENTO_FATURA -> -it.valor; else -> 0L }
            }
            assertEquals(esperado, Calculos.saldoTotal(d))
            assertEquals(d, Json.ler(Json.escrever(d)))
            assertEquals(d, repo(ArmazenamentoMemoria(Json.escrever(d))).dados)
            assertEquals(d.lancamentos.size, d.lancamentos.map { it.id }.toSet().size)
            // Uma parcela por fatura, e uma cobrança por mês de cada conta fixa
            d.lancamentos.filter { it.grupo != null }.groupBy { it.grupo }.values.forEach { g -> assertEquals(g.size, g.map { it.faturaRef }.toSet().size) }
            d.lancamentos.filter { it.fixaId != null }.groupBy { it.fixaId to YearMonth.from(it.data) }.forEach { (k, l) -> assertEquals("sorteio $n: $k", 1, l.size) }
        }
    }
}
