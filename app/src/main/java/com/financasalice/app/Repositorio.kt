package com.financasalice.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth

/** Todos os dados do app, em memória (a tela se redesenha sozinha) e gravados a cada mudança. */
class Repositorio(private val armazenamento: Armazenamento, private val hoje: () -> LocalDate = { LocalDate.now() }) {
    private val lidos: Dados? = armazenamento.ler()?.let { runCatching { Json.ler(it) }.getOrNull() }

    var dados by mutableStateOf(atualizar(lidos ?: Dados.inicial()))
        private set

    /** Havia dados neste celular, mas o arquivo não abriu: a tela avisa (o original fica guardado). */
    var naoAbriu by mutableStateOf(armazenamento.perdeu)

    /** A última mudança está na tela, mas não foi para o arquivo (celular sem espaço). */
    var naoSalvou by mutableStateOf(false)

    init {
        if (lidos != null && lidos != dados) gravar()
        garantirFixas(YearMonth.from(hoje()))
    }

    /** Dados gravados por versões anteriores ganham o que falta: a fatura de cada compra e o dia do pagamento adiantado. */
    private fun atualizar(d: Dados): Dados = acertar(
        d.cartoes.filter { c -> d.lancamentos.any { it.tipo == Tipo.DESPESA_CARTAO && it.cartaoId == c.id && it.faturaRef == null } }
            .fold(d) { x, c -> Calculos.organizarFaturas(x, c) },
    )

    private fun acertar(d: Dados) = Calculos.acertarPagamentos(Calculos.acertarContas(d), hoje())

    private fun mudar(f: (Dados) -> Dados) {
        dados = acertar(f(dados))
        gravar()
    }

    /** Sem espaço no celular: a mudança continua na memória, a tela avisa e a próxima gravação leva tudo. */
    fun gravar() {
        naoSalvou = try { armazenamento.gravar(Json.escrever(dados)); false } catch (e: IOException) { true }
    }

    private fun Dados.comId(): Pair<Long, Dados> = proximoId to copy(proximoId = proximoId + 1)

    /** Lança as contas fixas até [mes] (não passa de um ano à frente). */
    fun garantirFixas(mes: YearMonth) {
        val limite = YearMonth.from(hoje()).plusMonths(12)
        val ate = if (mes.isAfter(limite)) limite else maxOf(mes, YearMonth.from(hoje()))
        val novo = Calculos.gerarFixas(dados, ate)
        if (novo !== dados) mudar { novo }
    }

    // ---------------- Lançamentos ----------------

    /** Novo lançamento. Despesa no cartão com [parcelas] > 1 vira uma parcela por mês. */
    fun adicionar(l: Lancamento, parcelas: Int = 1) = mudar { d ->
        val novos = Calculos.parcelar(l, parcelas, d.proximoId, fatura = d.faturaPara(l))
        d.copy(lancamentos = d.lancamentos + novos, proximoId = d.proximoId + novos.size)
    }

    /** Lançamento que se repete todo mês: vira conta fixa, e este é o primeiro mês dela. */
    fun adicionarRecorrente(l: Lancamento) = mudar { d ->
        val fixaId = d.proximoId
        val mes = YearMonth.from(l.data)
        val noCartao = l.tipo == Tipo.DESPESA_CARTAO
        val fixa = ContaFixa(
            id = fixaId, descricao = l.descricao, valor = l.valor, dia = l.data.dayOfMonth,
            despesa = l.tipo != Tipo.RECEITA, cartaoId = l.cartaoId.takeIf { noCartao }, categoriaId = l.categoriaId, contaId = l.contaId,
            inicio = mes, geradoAte = mes,
        )
        d.copy(
            fixas = d.fixas + fixa,
            lancamentos = d.lancamentos + l.copy(id = fixaId + 1, fixaId = fixaId, faturaRef = d.faturaPara(l)),
            proximoId = fixaId + 2,
        )
    }.also { garantirFixas(YearMonth.from(hoje())) }

    private fun Dados.faturaPara(l: Lancamento): YearMonth? =
        if (l.tipo != Tipo.DESPESA_CARTAO) l.faturaRef else cartao(l.cartaoId)?.let { Calculos.mesFatura(it, l.data) }

    fun salvar(l: Lancamento) = mudar { d ->
        d.copy(lancamentos = d.lancamentos.map { antes ->
            if (antes.id != l.id) return@map antes
            // Compra no cartão só troca de fatura se mudar o dia ou o cartão
            val mesma = antes.faturaRef != null && antes.tipo == l.tipo && antes.data == l.data && antes.cartaoId == l.cartaoId
            l.copy(faturaRef = if (mesma) antes.faturaRef else d.faturaPara(l))
        })
    }

    fun excluir(l: Lancamento, todasAsParcelas: Boolean = false) = mudar { d ->
        d.copy(lancamentos = d.lancamentos.filterNot { it.id == l.id || (todasAsParcelas && l.grupo != null && it.grupo == l.grupo) })
    }

    /** Desfaz uma exclusão (o que ainda estiver aqui não muda). */
    fun devolver(excluidos: List<Lancamento>) = mudar { d ->
        val ids = d.lancamentos.map { it.id }.toSet()
        d.copy(lancamentos = d.lancamentos + excluidos.filter { it.id !in ids })
    }

    fun marcarPago(l: Lancamento, pago: Boolean) = salvar(l.copy(pago = pago, pagoEm = null))

    fun pagarFatura(cartao: Cartao, mes: YearMonth, valor: Centavos, contaId: Long, data: LocalDate) = mudar { d ->
        val (id, d2) = d.comId()
        d2.copy(
            lancamentos = d2.lancamentos + Lancamento(
                id = id, tipo = Tipo.PAGAMENTO_FATURA, valor = valor,
                descricao = "Fatura ${cartao.nome} ${Formato.mesCurto(mes)}", data = data,
                contaId = contaId, cartaoId = cartao.id, faturaRef = mes,
            ),
        )
    }

    // ---------------- Cadastros ----------------

    fun salvarConta(c: Conta) = mudar { d ->
        if (c.id == 0L) d.comId().let { (id, d2) -> d2.copy(contas = d2.contas + c.copy(id = id)) }
        else d.copy(contas = d.contas.map { if (it.id == c.id) c else it })
    }

    /**
     * Só dá para apagar conta sem histórico; com histórico, ela é arquivada. As contas fixas e o que
     * ainda está a pagar por ela passam para outra conta em uso.
     */
    fun excluirConta(c: Conta) = mudar { d ->
        val contas = if (Calculos.temHistorico(d, c)) d.contas.map { if (it.id == c.id) it.copy(arquivada = true) else it }
            else d.contas.filterNot { it.id == c.id }
        val outra = Calculos.contaSubstituta(d, c)?.id ?: return@mudar d.copy(contas = contas)
        d.copy(
            contas = contas,
            fixas = d.fixas.map { if (it.contaId == c.id) it.copy(contaId = outra) else it },
            lancamentos = d.lancamentos.map { if (it.contaId == c.id && !it.pago) it.copy(contaId = outra) else it },
        )
    }

    fun salvarCartao(c: Cartao) = mudar { d ->
        if (c.id == 0L) d.comId().let { (id, d2) -> d2.copy(cartoes = d2.cartoes + c.copy(id = id)) }
        else {
            val antes = d.cartao(c.id)
            val d2 = d.copy(cartoes = d.cartoes.map { if (it.id == c.id) c else it })
            if (antes == null || (antes.diaFechamento == c.diaFechamento && antes.diaVencimento == c.diaVencimento)) d2
            else Calculos.organizarFaturas(d2, c, antes)
        }
    }

    fun excluirCartao(c: Cartao) = mudar { d ->
        // As contas fixas dele passam para outro cartão em uso (ou para uma conta), já nos próximos meses
        val outro = d.cartoes.firstOrNull { !it.arquivado && it.id != c.id }?.id
        val conta = d.contas.firstOrNull { !it.arquivada }?.id
        val x = d.fixas.filter { it.cartaoId == c.id }.fold(d) { a, f ->
            Calculos.mudarFixa(a, f.copy(cartaoId = outro, contaId = conta.takeIf { outro == null }), hoje())
        }
        val usado = x.lancamentos.any { it.cartaoId == c.id }
        if (usado) x.copy(cartoes = x.cartoes.map { if (it.id == c.id) it.copy(arquivado = true) else it })
        else x.copy(cartoes = x.cartoes.filterNot { it.id == c.id })
    }

    fun salvarCategoria(c: Categoria) = mudar { d ->
        if (c.id == 0L) d.comId().let { (id, d2) -> d2.copy(categorias = d2.categorias + c.copy(id = id)) }
        else d.copy(categorias = d.categorias.map { if (it.id == c.id) c else it })
    }

    /** Lançamentos da categoria apagada ficam sem categoria ("Sem categoria"). */
    fun excluirCategoria(c: Categoria) = mudar { d ->
        d.copy(
            categorias = d.categorias.filterNot { it.id == c.id },
            lancamentos = d.lancamentos.map { if (it.categoriaId == c.id) it.copy(categoriaId = null) else it },
            fixas = d.fixas.map { if (it.categoriaId == c.id) it.copy(categoriaId = null) else it },
            orcamentos = d.orcamentos.filterNot { it.categoriaId == c.id },
            avisos = d.avisos.filterNot { it.categoriaId == c.id },
        )
    }

    fun salvarFixa(f: ContaFixa) {
        mudar { d ->
            if (f.id == 0L) d.comId().let { (id, d2) -> d2.copy(fixas = d2.fixas + f.copy(id = id, inicio = comeco(f))) }
            else Calculos.mudarFixa(d, f, hoje())
        }
        garantirFixas(YearMonth.from(hoje()))
    }

    /** No cartão, o dia que já passou neste mês não entra: a compra cairia numa fatura que pode já estar fechada. */
    private fun comeco(f: ContaFixa): YearMonth {
        val mes = YearMonth.from(hoje())
        return if (f.cartaoId != null && f.inicio == mes && f.dia < hoje().dayOfMonth) mes.plusMonths(1) else f.inicio
    }

    /** Apaga a conta fixa e os lançamentos dela que ainda não foram pagos (no cartão: os que ainda não chegaram). */
    fun excluirFixa(f: ContaFixa) = mudar { d ->
        d.copy(
            fixas = d.fixas.filterNot { it.id == f.id },
            lancamentos = d.lancamentos.filterNot { it.fixaId == f.id && (!it.pago || (it.tipo == Tipo.DESPESA_CARTAO && it.data.isAfter(hoje()))) },
        )
    }

    fun salvarMeta(m: Meta) = mudar { d ->
        if (m.id == 0L) d.comId().let { (id, d2) -> d2.copy(metas = d2.metas + m.copy(id = id)) }
        else d.copy(metas = d.metas.map { if (it.id == m.id) m else it })
    }

    /** O que saiu das contas para a meta volta para elas. */
    fun excluirMeta(m: Meta) = mudar { d -> d.copy(metas = d.metas.filterNot { it.id == m.id }, lancamentos = d.lancamentos.filterNot { it.metaId == m.id }) }

    /**
     * Tira da conta e põe na meta ([guardar]) ou o contrário. Não é gasto nem receita: o dinheiro só muda de lugar.
     * O que já estava na meta sem ter saído de uma conta (campo "Já guardado") também sai sem entrar em conta
     * nenhuma: senão, retirar criaria um dinheiro que não existe.
     */
    fun moverMeta(m: Meta, contaId: Long?, valor: Centavos, guardar: Boolean) = mudar { d ->
        val meta = d.metas.firstOrNull { it.id == m.id } ?: return@mudar d
        val pelaConta = if (guardar) valor else Calculos.saiParaAConta(d, meta, valor)
        val porFora = if (guardar) 0 else minOf(valor, Calculos.guardadoNa(d, meta)) - pelaConta
        val x = if (porFora > 0) d.copy(metas = d.metas.map { if (it.id == m.id) it.copy(guardado = it.guardado - porFora) else it }) else d
        if (pelaConta <= 0 || contaId == null) return@mudar x
        x.copy(proximoId = x.proximoId + 1, lancamentos = x.lancamentos + Lancamento(
            x.proximoId, Tipo.TRANSFERENCIA, pelaConta, if (guardar) "Guardado: ${meta.nome}" else "Retirado: ${meta.nome}", hoje(),
            contaId = contaId.takeIf { guardar }, contaDestinoId = contaId.takeIf { !guardar }, metaId = m.id,
        ))
    }

    fun salvarOrcamento(categoriaId: Long, limite: Centavos) = mudar { d ->
        val resto = d.orcamentos.filterNot { it.categoriaId == categoriaId }
        d.copy(orcamentos = if (limite > 0) resto + Orcamento(categoriaId, limite) else resto)
    }

    fun salvarAviso(a: AvisoGato) = mudar { d -> d.copy(avisos = d.avisos.filterNot { it.categoriaId == a.categoriaId } + a) }

    /** Acrescenta as broncas padrão que faltam (sem mexer nas que já existem). */
    fun completarAvisosPadrao() {
        val novo = dados.comAvisosPadrao()
        if (novo != dados) mudar { novo }
    }

    fun excluirAviso(categoriaId: Long) = mudar { d -> d.copy(avisos = d.avisos.filterNot { it.categoriaId == categoriaId }) }

    /** Troca [antiga] pela [nova] (ou só acrescenta, se não havia). */
    fun salvarComparacao(antiga: Comparacao?, nova: Comparacao) = mudar { d -> d.copy(comparacoes = d.comparacoes.filterNot { it == antiga || it.nome == nova.nome } + nova) }

    fun excluirComparacao(c: Comparacao) = mudar { d -> d.copy(comparacoes = d.comparacoes - c) }

    // ---------------- Backup ----------------

    fun exportar(): String = Json.escrever(dados)

    /** Troca tudo pelos dados do backup, guardando os de agora. Erro (arquivo errado) não mexe em nada. */
    fun importar(texto: String) {
        val novo = Json.ler(texto)
        armazenamento.guardar(exportar())
        mudar { atualizar(novo) }
        garantirFixas(YearMonth.from(hoje()))
    }

    /** Dia em que os dados de antes da última restauração foram guardados. */
    fun guardadoEm(): LocalDate? = armazenamento.guardadoEm()

    /** Dias com cópia automática (os dados como estavam no começo do dia), do mais novo para o mais antigo. */
    fun copias(): List<LocalDate> = armazenamento.copias()
    fun voltarACopia(dia: LocalDate) = importar(checkNotNull(armazenamento.copia(dia)) { "Esta cópia não abriu." })

    /** Volta aos dados de antes da última restauração (os de agora ficam guardados no lugar deles). */
    fun voltarAoGuardado() = importar(checkNotNull(armazenamento.guardado()) { "Não há dados guardados." })

    /** O arquivo original que não abriu, para salvar uma cópia fora do app. */
    fun ilegivel(): String? = armazenamento.ilegiveis().firstOrNull()

    /** Tenta de novo os arquivos que não abriram (uma versão nova do app pode saber ler). */
    fun tentarIlegivel(): Boolean {
        val texto = armazenamento.ilegiveis().firstOrNull { t -> runCatching { Json.ler(t) }.isSuccess } ?: return false
        importar(texto)
        armazenamento.descartarIlegiveis()
        return true
    }

    fun apagarTudo() {
        mudar { Dados.inicial() }
        if (!naoSalvou) armazenamento.apagarCopias()
    }

    /** Planilha (CSV, abre no Excel/Sheets) com todos os lançamentos. */
    fun planilha(): String {
        val d = dados
        val linhas = d.lancamentos.sortedBy { it.data }.map { l ->
            listOf(
                Formato.data(l.data), l.tipo.rotulo, l.descricao, d.categoria(l.categoriaId)?.nome.orEmpty(),
                d.conta(l.contaId)?.nome ?: d.cartao(l.cartaoId)?.nome.orEmpty(), d.conta(l.contaDestinoId)?.nome ?: d.metas.firstOrNull { it.id == l.metaId }?.nome.orEmpty(),
                Formato.numero(l.valor), if (l.pago) "Sim" else "Não",
                if (l.parcelas > 1) "${l.parcela}/${l.parcelas}" else "", if (l.evitavel) "Sim" else "",
            ).joinToString(";") { "\"" + it.replace("\"", "\"\"") + "\"" }
        }
        return "\uFEFF" + (listOf("Data;Tipo;Descrição;Categoria;Conta/Cartão;Conta destino;Valor;Pago;Parcela;Evitável") + linhas).joinToString("\r\n")
    }

    companion object {
        /** Só para olhar (avisos com o app fechado): não cria, não muda e não move arquivo nenhum. */
        fun soLeitura(ctx: Context): Dados? = instancia?.dados ?: ArmazenamentoArquivo(ctx.applicationContext.filesDir).espiar()

        @Volatile private var instancia: Repositorio? = null
        fun doApp(ctx: Context): Repositorio = instancia ?: synchronized(this) {
            instancia ?: Repositorio(ArmazenamentoArquivo(ctx.applicationContext.filesDir)).also { instancia = it }
        }
        internal fun usarNosTestes(r: Repositorio) { instancia = r }
    }
}
