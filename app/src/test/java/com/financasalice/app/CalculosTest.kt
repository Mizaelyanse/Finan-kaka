package com.financasalice.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalculosTest {
    private val hoje = LocalDate.of(2026, 12, 15)
    private fun dia(m: Int, d: Int, a: Int = 2026) = LocalDate.of(a, m, d)
    private fun repo() = Repositorio(ArmazenamentoMemoria()) { hoje }

    private val nubank = Cartao(1, "Nubank", 300_000, diaFechamento = 5, diaVencimento = 12)
    private val viraMes = Cartao(2, "Outro", 100_000, diaFechamento = 25, diaVencimento = 5)

    @Test fun faturaRespeitaFechamento() {
        // Antes do fechamento: fatura deste mês
        assertEquals(YearMonth.of(2026, 12), Calculos.mesFatura(nubank, dia(12, 4)))
        // No dia do fechamento ou depois: próxima
        assertEquals(YearMonth.of(2027, 1), Calculos.mesFatura(nubank, dia(12, 5)))
        assertEquals(YearMonth.of(2027, 1), Calculos.mesFatura(nubank, dia(12, 20)))
        // Vencimento antes do fechamento: vence no mês seguinte ao fechamento
        assertEquals(YearMonth.of(2027, 1), Calculos.mesFatura(viraMes, dia(12, 10)))
        assertEquals(YearMonth.of(2027, 2), Calculos.mesFatura(viraMes, dia(12, 26)))
    }

    @Test fun parcelasSomamOTotalExato() {
        val base = Lancamento(0, Tipo.DESPESA_CARTAO, 10_000, "TV", dia(12, 1), cartaoId = 1)
        val p = Calculos.parcelar(base, 3, 50)
        assertEquals(3, p.size)
        assertEquals(10_000L, p.sumOf { it.valor })
        assertEquals(listOf(3334L, 3333L, 3333L), p.map { it.valor })
        assertEquals(listOf(dia(12, 1), dia(1, 1, 2027), dia(2, 1, 2027)), p.map { it.data })
        assertTrue(p.all { it.grupo == 50L && it.parcelas == 3 })
        assertEquals(listOf(50L, 51L, 52L), p.map { it.id })
    }

    @Test fun saldoSoContaOQueFoiPago() {
        val r = repo()
        val banco = r.dados.contas[1]
        val carteira = r.dados.contas[0]
        r.salvarConta(banco.copy(saldoInicial = 100_000))
        r.adicionar(Lancamento(0, Tipo.RECEITA, 500_000, "Salário", dia(12, 5), contaId = banco.id))
        r.adicionar(Lancamento(0, Tipo.DESPESA, 120_000, "Aluguel", dia(12, 10), contaId = banco.id))
        r.adicionar(Lancamento(0, Tipo.DESPESA, 30_000, "Luz", dia(12, 20), contaId = banco.id, pago = false))
        r.adicionar(Lancamento(0, Tipo.TRANSFERENCIA, 10_000, "", dia(12, 11), contaId = banco.id, contaDestinoId = carteira.id))
        val d = r.dados
        assertEquals(470_000L, Calculos.saldoConta(d, d.conta(banco.id)!!))
        assertEquals(10_000L, Calculos.saldoConta(d, d.conta(carteira.id)!!))
        assertEquals(480_000L, Calculos.saldoTotal(d))
        // Antes do salário
        assertEquals(100_000L, Calculos.saldoTotal(d, dia(12, 4)))

        val res = Calculos.resumo(d, YearMonth.of(2026, 12))
        assertEquals(500_000L, res.receitas)
        assertEquals(150_000L, res.despesas)
        assertEquals(30_000L, res.despesasPendentes)
        assertEquals(450_000L, res.previsto) // 480.000 - 30.000 da luz
        assertEquals(1, Calculos.aPagar(d, YearMonth.of(2026, 12)).size)
    }

    @Test fun cartaoSoSaiDaContaQuandoPagaAFatura() {
        val r = repo()
        r.salvarCartao(nubank.copy(id = 0))
        val c = r.dados.cartoes.first()
        val banco = r.dados.contas[1]
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 60_000, "Mercado", dia(12, 1), cartaoId = c.id, categoriaId = r.dados.categorias[1].id))
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 30_000, "Tênis", dia(12, 8), cartaoId = c.id), parcelas = 3)
        val dez = YearMonth.of(2026, 12)
        val jan = YearMonth.of(2027, 1)
        assertEquals(60_000L, Calculos.totalFatura(r.dados, c, dez))
        assertEquals(10_000L, Calculos.totalFatura(r.dados, c, jan))
        assertEquals(90_000L, Calculos.limiteUsado(r.dados, c))
        assertEquals(210_000L, Calculos.limiteDisponivel(r.dados, c))
        assertEquals(0L, Calculos.saldoTotal(r.dados))

        // Paga parte da fatura de dezembro
        r.pagarFatura(c, dez, 20_000, banco.id, dia(12, 12))
        assertEquals(40_000L, Calculos.faltaPagarFatura(r.dados, c, dez))
        assertEquals(-20_000L, Calculos.saldoTotal(r.dados))
        r.pagarFatura(c, dez, 40_000, banco.id, dia(12, 12))
        assertEquals(0L, Calculos.faltaPagarFatura(r.dados, c, dez))
        assertEquals(30_000L, Calculos.limiteUsado(r.dados, c))

        // Gastos por categoria contam a compra no cartão pelo mês da compra
        val g = Calculos.gastosPorCategoria(r.dados, dez)
        assertEquals(70_000L, g.sumOf { it.second })
        // Pagamento de fatura não é despesa (senão contaria duas vezes)
        assertEquals(0L, Calculos.resumo(r.dados, dez).despesas)
        assertEquals(60_000L, Calculos.resumo(r.dados, dez).cartao)
    }

    @Test fun despesasIguaisEmTodasAsTelasEPrevistoComAtrasadas() {
        val r = repo()
        r.salvarCartao(nubank.copy(id = 0))
        val c = r.dados.cartoes.first()
        val banco = r.dados.contas[1].id
        r.adicionar(Lancamento(0, Tipo.DESPESA, 10_000, "Mercado", dia(12, 2), contaId = banco))
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 5_000, "Pizza", dia(12, 10), cartaoId = c.id)) // fatura de janeiro
        r.adicionar(Lancamento(0, Tipo.DESPESA, 7_000, "Luz de novembro", dia(11, 20), contaId = banco, pago = false))
        val dez = YearMonth.of(2026, 12)
        // Gasto de dezembro: despesa + compra no cartão feita em dezembro
        assertEquals(15_000L, Calculos.gastos(r.dados, dez))
        assertEquals(15_000L, Calculos.gastosPorCategoria(r.dados, dez).sumOf { it.second })
        // Previsto desconta a luz atrasada de novembro
        val res = Calculos.resumo(r.dados, dez)
        assertEquals(7_000L, res.despesasPendentes)
        assertEquals(-10_000L - 7_000L, res.previsto)
    }

    private fun assuntos(r: Repositorio, q: java.time.LocalDateTime) = Alice.assuntos(r.dados, q).map { it.second }

    @Test fun frasesDaAliceSaoCurtasESemRepetir() {
        val todas = FrasesAlice.todas()
        println("Alice tem ${todas.size} frases")
        assertTrue(todas.size > 130)
        assertEquals(emptyList<String>(), todas.filter { it.length > 72 })
        assertEquals(emptyList<String>(), todas.groupBy { it }.filter { it.value.size > 1 }.keys.toList())
    }

    @Test fun aliceFalaDoQueEstaAcontecendo() {
        val r = repo()
        val manha = java.time.LocalDateTime.of(2026, 12, 14, 9, 0) // segunda-feira
        assertTrue(FrasesAlice.semLancamento in assuntos(r, manha))
        // De madrugada, só frase de madrugada
        assertEquals(listOf(FrasesAlice.madrugada), assuntos(r, manha.withHour(2)))
        assertTrue("Sério? Essas horas? Vou nem perguntar." in FrasesAlice.madrugada)

        val banco = r.dados.contas[1].id
        r.adicionar(Lancamento(0, Tipo.RECEITA, 100_000, "Salário", dia(12, 14), contaId = banco))
        r.adicionar(Lancamento(0, Tipo.DESPESA, 20_000, "Luz", dia(12, 15), contaId = banco, pago = false))
        var a = assuntos(r, manha)
        assertTrue(FrasesAlice.dinheiroHoje in a && FrasesAlice.venceAmanha in a && FrasesAlice.manha in a)
        assertFalse(FrasesAlice.semLancamento in a || FrasesAlice.vermelho in a || FrasesAlice.atrasada in a)
        assertTrue(FrasesAlice.venceHoje in assuntos(r, manha.plusDays(1)))
        assertTrue(FrasesAlice.atrasada in assuntos(r, manha.plusDays(2)))
        // Dia 21: sumiu há 6 dias, e está sobrando dinheiro
        a = assuntos(r, manha.plusDays(7).withHour(21))
        assertTrue(FrasesAlice.sumiu in a && FrasesAlice.sobrando in a && FrasesAlice.noite in a)
        // Gastou mais do que ganhou
        r.adicionar(Lancamento(0, Tipo.DESPESA, 150_000, "Aluguel", dia(12, 14), contaId = banco))
        assertTrue(FrasesAlice.vermelho in assuntos(r, manha))
        assertTrue(assuntos(r, java.time.LocalDateTime.of(2026, 12, 25, 10, 0)).any { "Feliz Natal! Hoje eu não reclamo de nada." in it })
    }

    @Test fun aliceNaoRepeteAsUltimasFalas() {
        val r = repo()
        val q = java.time.LocalDateTime.of(2026, 12, 14, 9, 0)
        val sorte = kotlin.random.Random(1)
        val vistas = mutableListOf<String>()
        // 30 aberturas seguidas na mesma manhã: nenhuma frase repetida
        repeat(30) { vistas += Alice.fala(r.dados, q, vistas, sorte) }
        assertEquals(30, vistas.toSet().size)
        // Madrugada: usa todas antes de repetir, e depois volta para a mais antiga
        val noite = mutableListOf<String>()
        repeat(FrasesAlice.madrugada.size) { noite += Alice.fala(r.dados, q.withHour(3), noite, sorte) }
        assertEquals(FrasesAlice.madrugada.toSet(), noite.toSet())
        assertEquals(noite.first(), Alice.fala(r.dados, q.withHour(3), noite, sorte))
    }

    @Test fun reconheceGastoEvitavel() {
        val g = { t: String -> Evitavel.grupo(t) }
        listOf("iFood", "Pizza de sexta", "Habib's", "AÇAÍ 500ml", "Uber Eats", "McDonald's").forEach { assertEquals(it, GrupoEvitavel.FAST_FOOD, g(it)) }
        listOf("Uber centro", "99", "99 pop", "Táxi").forEach { assertEquals(it, GrupoEvitavel.CORRIDAS, g(it)) }
        listOf("Shopee", "Mercado Livre").forEach { assertEquals(it, GrupoEvitavel.COMPRINHAS, g(it)) }
        assertEquals(GrupoEvitavel.BESTEIRINHAS, g("Só um docinho"))
        // Não confunde pedaço de palavra nem gasto necessário
        listOf("Mercado do mês", "Aluguel", "Camiseta 99", "Farmácia", "Balança", "Uberlândia passagem", "").forEach { assertEquals(it, null, g(it)) }
    }

    @Test fun evitavelAprendeSomaECompara() {
        val r = repo()
        val banco = r.dados.contas[1].id
        fun gasto(v: Long, n: String, data: LocalDate, ev: Boolean = true) =
            Lancamento(0, Tipo.DESPESA, v, n, data, contaId = banco, evitavel = ev).also { r.adicionar(it) }
        gasto(20_000, "iFood", dia(10, 10)); gasto(25_000, "Pizza", dia(11, 10))
        // 450: passa do tênis (300). Outubro + novembro
        val novembro = gasto(0 + 1_000, "iFood", dia(11, 12))
        assertEquals(30_000L, Evitavel.alertaPara(r.dados, novembro)!!.comparacao.valor)
        val ult = gasto(80_000, "ifood", dia(12, 1))
        val a = Evitavel.alertaPara(r.dados, ult)!!
        assertEquals(126_000L, a.total)
        assertEquals("comprar um celular", a.comparacao.nome)
        assertTrue(Evitavel.frase(a).contains("dava pra comprar um celular"))
        // Não evitável nunca dispara, nem valor pequeno
        assertEquals(null, Evitavel.alertaPara(r.dados, ult.copy(evitavel = false)))
        assertEquals(null, Evitavel.alertaPara(r.dados, gasto(12_000, "Uber", dia(12, 2))))
        val dez = YearMonth.of(2026, 12)
        assertEquals(92_000L, Evitavel.total(r.dados, dez))
        assertEquals(listOf(GrupoEvitavel.FAST_FOOD, GrupoEvitavel.CORRIDAS), Evitavel.porGrupo(r.dados, dez).map { it.grupo })
        assertEquals(552_000L, Evitavel.economiaAno(92_000))
        // Palpite: pela palavra; depois, pelo que a pessoa marcou da última vez
        assertTrue(Evitavel.palpite("Uber", r.dados.lancamentos))
        gasto(3_000, "Uber hospital", dia(12, 3), ev = false)
        assertFalse(Evitavel.palpite("uber hospital", r.dados.lancamentos))
        gasto(3_000, "Figurinha", dia(12, 3), ev = true)
        assertTrue(Evitavel.palpite("FIGURINHA", r.dados.lancamentos))
        assertFalse(Evitavel.palpite("Aluguel", r.dados.lancamentos))
    }

    @Test fun dadosAntigosGanhamGastoEvitavel() {
        val r = repo()
        val banco = r.dados.contas[1].id
        r.adicionar(Lancamento(0, Tipo.DESPESA, 5_000, "iFood", dia(12, 1), contaId = banco))
        r.adicionar(Lancamento(0, Tipo.DESPESA, 5_000, "Luz", dia(12, 1), contaId = banco))
        r.adicionar(Lancamento(0, Tipo.RECEITA, 5_000, "Vendi doce", dia(12, 1), contaId = banco))
        val antigo = org.json.JSONObject(r.exportar()).apply {
            remove("comparacoes")
            getJSONArray("lancamentos").let { l -> (0 until l.length()).forEach { l.getJSONObject(it).remove("evitavel") } }
        }.toString()
        val lido = Json.ler(antigo)
        assertEquals(listOf(true, false, false), lido.lancamentos.map { it.evitavel })
        assertEquals(Evitavel.comparacoesPadrao, lido.comparacoes)
        // Comparações editadas voltam iguais no backup, inclusive se apagar todas
        r.salvarComparacao(Evitavel.comparacoesPadrao[3], Comparacao("levar a Alice no parque", 40_000))
        assertEquals(r.dados, Json.ler(r.exportar()))
        r.dados.comparacoes.forEach { r.excluirComparacao(it) }
        assertEquals(0, Json.ler(r.exportar()).comparacoes.size)
    }

    @Test fun coresAntigasViramVivas() {
        val r = repo()
        val comida = r.dados.categorias.first { it.nome == "Alimentação" }
        assertEquals(0xFFFF7A00, comida.cor)
        // Despesas: nenhuma cor repetida, todas da paleta
        val cores = r.dados.categorias.filter { it.despesa }.map { it.cor }
        assertEquals(cores.size, cores.toSet().size)
        assertTrue(CoresCategoria.paleta.containsAll(cores))
        // Arquivo antigo, com o bege, e uma cor que não era da paleta
        r.salvarCategoria(comida.copy(cor = 0xFFC9A66B)); r.salvarCategoria(Categoria(0, "Moto", true, 0xFF123456))
        val lido = Json.ler(r.exportar())
        assertEquals(0xFFFF7A00, lido.categorias.first { it.nome == "Alimentação" }.cor)
        assertEquals(0xFF123456, lido.categorias.first { it.nome == "Moto" }.cor)
        // Trocar de novo não muda nada
        assertTrue(CoresCategoria.paleta.all { CoresCategoria.atual(it) == it })
    }

    @Test fun bancoDaConta() {
        mapOf("Nubank" to "nubank", "Conta Itaú da Ana" to "itau", "Banco do Brasil" to "bb", "Caixa Tem" to "caixa", "Carteira" to "carteira",
            "Mercado Pago" to "mercadopago", "Poupança" to Bancos.OUTRO, "Internet" to Bancos.OUTRO, "Banco" to Bancos.OUTRO)
            .forEach { (nome, id) -> assertEquals(nome, id, Bancos.reconhecer(nome)) }
        assertEquals(Bancos.lista.size, Bancos.lista.map { it.id }.toSet().size)
        assertEquals(Bancos.lista.size, Bancos.lista.map { it.sigla }.toSet().size)
        // Nome: preenche, troca junto com o banco, mas respeita o que a pessoa escreveu
        assertEquals("Nubank", Bancos.nomeAoEscolher("", Bancos.OUTRO, "nubank"))
        assertEquals("Itaú", Bancos.nomeAoEscolher("Nubank", "nubank", "itau"))
        assertEquals("Conta da Ana", Bancos.nomeAoEscolher("Conta da Ana", "nubank", "itau"))
        // Escolha salva volta igual; arquivo antigo descobre pelo nome
        val r = repo()
        r.salvarConta(Conta(0, "Salário", banco = "inter")); r.salvarConta(Conta(0, "Meu Nubank"))
        assertEquals(r.dados, Json.ler(r.exportar()))
        val antigo = org.json.JSONObject(r.exportar()).apply { getJSONArray("contas").let { l -> (0 until l.length()).forEach { l.getJSONObject(it).remove("banco") } } }.toString()
        assertEquals(listOf("carteira", Bancos.OUTRO, Bancos.OUTRO, "nubank"), Json.ler(antigo).contas.map { it.banco })
    }

    @Test fun nivelDaBronca() {
        assertEquals(0, Calculos.nivelBronca(30_000, 30_000))
        assertEquals(1, Calculos.nivelBronca(30_001, 30_000))
        assertEquals(1, Calculos.nivelBronca(44_999, 30_000))
        assertEquals(2, Calculos.nivelBronca(45_000, 30_000))
        assertEquals(3, Calculos.nivelBronca(60_000, 30_000))
        assertTrue(fraseGatinho("Alimentação", 3).contains("rola"))
        assertTrue(fraseGatinho("Pets", 2).isNotBlank())
        assertTrue(fraseGatinho("Saúde", 3).contains("saúde"))
    }

    @Test fun broncaDoGatinho() {
        val r = repo()
        val comida = r.dados.categorias.first { it.nome == "Alimentação" }
        assertEquals(30_000L, r.dados.avisos.single { it.categoriaId == comida.id }.limite)
        val l1 = Lancamento(0, Tipo.DESPESA, 25_000, "iFood", dia(12, 3), comida.id, r.dados.contas[0].id)
        r.adicionar(l1)
        assertEquals(null, Calculos.broncaPara(r.dados, l1))
        val l2 = l1.copy(valor = 6_000, data = dia(12, 4))
        r.adicionar(l2)
        assertEquals(comida.id, Calculos.broncaPara(r.dados, l2)?.categoriaId)
        // Desligada: sem bronca
        r.salvarAviso(r.dados.avisos.first().copy(ativo = false))
        assertEquals(null, Calculos.broncaPara(r.dados, l2))
        // Backup antigo (sem "avisos") ganha a regra padrão
        val antigo = Json.escrever(r.dados.copy(avisos = emptyList())).replace(",\"avisos\":[]", "")
        assertEquals(3, Json.ler(antigo).avisos.size)
    }

    @Test fun excluirParcelas() {
        val r = repo()
        r.salvarCartao(nubank.copy(id = 0))
        val c = r.dados.cartoes.first()
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 30_000, "Tênis", dia(12, 1), cartaoId = c.id), parcelas = 3)
        val primeira = r.dados.lancamentos.first { it.parcela == 1 }
        r.excluir(primeira)
        assertEquals(2, r.dados.lancamentos.size)
        r.excluir(r.dados.lancamentos.first(), todasAsParcelas = true)
        assertEquals(0, r.dados.lancamentos.size)
    }

    @Test fun contasFixasLancamTodoMesSemDuplicar() {
        val r = repo()
        r.salvarFixa(ContaFixa(0, "Aluguel", 150_000, 31, true, null, r.dados.contas[1].id, YearMonth.of(2026, 10)))
        // Outubro, novembro e dezembro (mês atual)
        assertEquals(3, r.dados.lancamentos.size)
        assertTrue(r.dados.lancamentos.all { !it.pago && it.fixaId != null })
        assertEquals(dia(11, 30), r.dados.lancamentos[1].data) // dia 31 vira o último dia do mês
        // Abrir de novo não duplica
        r.garantirFixas(YearMonth.of(2026, 12))
        assertEquals(3, r.dados.lancamentos.size)
        // Olhar o mês seguinte lança ele
        r.garantirFixas(YearMonth.of(2027, 1))
        assertEquals(4, r.dados.lancamentos.size)
        // Apagar um mês não faz ele voltar
        r.excluir(r.dados.lancamentos.first())
        r.garantirFixas(YearMonth.of(2027, 1))
        assertEquals(3, r.dados.lancamentos.size)
        // Excluir a fixa apaga só os não pagos
        r.marcarPago(r.dados.lancamentos.first(), true)
        r.excluirFixa(r.dados.fixas.first())
        assertEquals(1, r.dados.lancamentos.size)
        assertTrue(r.dados.lancamentos.first().pago)
    }

    @Test fun lancamentoRecorrente() {
        val r = repo()
        r.adicionarRecorrente(Lancamento(0, Tipo.DESPESA, 9_990, "Internet", dia(11, 15), contaId = r.dados.contas[1].id, pago = true))
        // Novembro (o digitado) e dezembro (lançado pela fixa)
        assertEquals(2, r.dados.lancamentos.size)
        assertEquals(1, r.dados.fixas.size)
        assertTrue(r.dados.lancamentos.first { it.data == dia(11, 15) }.pago)
        assertFalse(r.dados.lancamentos.first { it.data == dia(12, 15) }.pago)
    }

    @Test fun backupIdaEVolta() {
        val r = repo()
        r.salvarCartao(nubank.copy(id = 0))
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 30_000, "Tênis \"top\"", dia(12, 1), cartaoId = r.dados.cartoes.first().id), parcelas = 2)
        r.pagarFatura(r.dados.cartoes.first(), YearMonth.of(2026, 12), 15_000, r.dados.contas[0].id, dia(12, 12))
        r.salvarMeta(Meta(0, "Viagem", 500_000, 100_000, dia(6, 30, 2027)))
        r.salvarOrcamento(r.dados.categorias[0].id, 80_000)
        r.salvarFixa(ContaFixa(0, "Luz", 20_000, 10, true, null, null, YearMonth.of(2026, 12)))
        val texto = r.exportar()
        val outro = repo()
        outro.importar(texto)
        assertEquals(r.dados, outro.dados)
    }

    @Test(expected = IllegalArgumentException::class)
    fun backupDeOutroAppNaoEntra() {
        repo().importar("{\"app\":\"outro\"}")
    }

    @Test fun gravaEmCadaMudancaEReabre() {
        val mem = ArmazenamentoMemoria()
        val r = Repositorio(mem) { hoje }
        r.adicionar(Lancamento(0, Tipo.RECEITA, 1_000, "Pix", hoje, contaId = r.dados.contas[0].id))
        val reaberto = Repositorio(mem) { hoje }
        assertEquals(1, reaberto.dados.lancamentos.size)
        assertEquals(r.dados, reaberto.dados)
    }

    @Test fun metaPorMes() {
        val m = Meta(1, "Sofá", 300_000, 60_000, dia(5, 31, 2027))
        // dez, jan, fev, mar, abr, mai = 6 meses para juntar 240.000
        assertEquals(40_000L, Calculos.porMesParaMeta(m, hoje))
        assertEquals(0.2f, Calculos.progressoMeta(m), 0.001f)
    }

    @Test fun formatoMoeda() {
        assertEquals("R$ 1.234,56", Formato.moeda(123_456).replace('\u00A0', ' '))
        assertEquals("-R$ 0,05", Formato.moeda(-5))
        assertEquals(123_450L, Formato.lerValor("1.234,5"))
    }
}
