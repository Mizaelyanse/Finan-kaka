package com.financasalice.app

import java.text.Normalizer
import java.time.YearMonth

/** Tipos de gasto que quase sempre dava para evitar. [com]: como entra na frase "gastou X com ...". */
enum class GrupoEvitavel(val rotulo: String, val com: String) {
    FAST_FOOD("Fast food e delivery", "fast food e delivery"),
    CORRIDAS("Corridas de app", "corrida de app"),
    COMPRINHAS("Comprinhas online", "comprinha online"),
    BESTEIRINHAS("Besteirinhas", "besteirinha"),
    OUTROS("Outros evitáveis", "coisa que dava pra evitar"),
}

/** "Com esse dinheiro dava pra [nome]". O usuário edita a lista. */
data class Comparacao(val nome: String, val valor: Centavos)

/**
 * Gasto evitável, só com regras (sem IA e sem internet): reconhece pela descrição, soma e compara
 * com coisas de verdade.
 */
object Evitavel {
    /** Só interrompe com pop-up a partir deste valor; abaixo disso, aparece apenas no quadro. */
    const val ALERTA_MINIMO: Centavos = 30_000
    const val MESES_ALERTA = 3L

    val comparacoesPadrao = listOf(
        Comparacao("pagar um mês de internet", 10_000),
        Comparacao("comprar um tênis novo", 30_000),
        Comparacao("fazer a compra do mês", 70_000),
        Comparacao("comprar um celular", 120_000),
        Comparacao("passar um fim de semana na praia", 250_000),
        Comparacao("comprar uma TV gigante", 400_000),
    )

    // Palavras inteiras, sem acento. A ordem dos grupos importa: "uber eats" é comida, não corrida.
    private val palavras = mapOf(
        GrupoEvitavel.FAST_FOOD to listOf(
            "ifood", "uber eats", "99food", "99 food", "rappi", "ze delivery", "delivery", "mc", "mcdonalds", "mc donalds", "mequi",
            "burger king", "burguer king", "bk", "habibs", "subway", "bobs", "kfc", "giraffas", "pizza", "pizzas", "pizzaria", "lanche", "lanches",
            "lanchonete", "hamburguer", "hamburgueria", "burger", "burguer", "fast food", "pastel", "cachorro quente", "hot dog", "esfiha", "esfirra", "acai",
        ),
        GrupoEvitavel.CORRIDAS to listOf("uber", "99pop", "99app", "99 pop", "99 app", "99taxi", "indriver", "indrive", "cabify", "taxi", "corrida de app"),
        GrupoEvitavel.COMPRINHAS to listOf("shopee", "shein", "aliexpress", "ali express", "temu", "mercado livre", "mercadolivre", "wish"),
        GrupoEvitavel.BESTEIRINHAS to listOf(
            "doce", "doces", "docinho", "docinhos", "sorvete", "sorveteria", "picole", "chocolate", "bala", "balas", "chiclete", "refri", "refrigerante",
            "energetico", "salgado", "salgadinho", "cerveja", "cervejas", "cervejinha", "besteira", "besteiras", "besteirinha",
        ),
    )

    /** "iFood - Habib's" vira "ifood habibs": minúsculas, sem acento nem pontuação. */
    fun normalizar(t: String): String = Normalizer.normalize(t.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "").replace("'", "").replace("’", "")
        .replace(Regex("[^a-z0-9]+"), " ").trim()

    /** Grupo reconhecido pela descrição, ou null. */
    fun grupo(descricao: String): GrupoEvitavel? {
        val t = " ${normalizar(descricao)} "
        palavras.forEach { (g, lista) -> if (lista.any { " $it " in t }) return g }
        // "99" sozinho só vale no começo ("99 centro"): "camiseta 99" não é corrida
        return if (t.startsWith(" 99 ")) GrupoEvitavel.CORRIDAS else null
    }

    fun podeSer(tipo: Tipo) = tipo == Tipo.DESPESA || tipo == Tipo.DESPESA_CARTAO

    /**
     * Palpite para um gasto novo. Aprende com o uso: se a mesma descrição já foi lançada antes,
     * vale o que a pessoa deixou marcado da última vez.
     */
    fun palpite(descricao: String, anteriores: List<Lancamento>): Boolean {
        val n = normalizar(descricao)
        if (n.isEmpty()) return false
        val ultimo = anteriores.filter { podeSer(it.tipo) && it.fixaId == null && normalizar(it.descricao) == n }.maxByOrNull { it.id }
        return ultimo?.evitavel ?: (grupo(descricao) != null)
    }

    // ---------------- Somas ----------------

    data class Resumo(val grupo: GrupoEvitavel, val total: Centavos, val itens: List<Lancamento>) {
        /** Compra parcelada conta uma vez só. */
        val vezes: Int get() = itens.distinctBy { it.grupo ?: it.id }.size
        val media: Centavos get() = if (vezes == 0) 0 else total / vezes
    }

    fun doMes(d: Dados, mes: YearMonth): List<Lancamento> =
        d.lancamentos.filter { it.evitavel && podeSer(it.tipo) && Calculos.doMes(it, mes) }

    fun total(d: Dados, mes: YearMonth): Centavos = doMes(d, mes).sumOf { it.valor }

    fun porGrupo(d: Dados, mes: YearMonth): List<Resumo> = doMes(d, mes)
        .groupBy { grupo(it.descricao) ?: GrupoEvitavel.OUTROS }
        .map { (g, l) -> Resumo(g, l.sumOf { it.valor }, l.sortedByDescending { it.data }) }
        .sortedByDescending { it.total }

    /** Quanto junta em um ano cortando metade do que foi evitável no mês. */
    fun economiaAno(totalMes: Centavos): Centavos = totalMes / 2 * 12

    /** A maior coisa da lista que cabe em [valor]. */
    fun davaPra(d: Dados, valor: Centavos): Comparacao? = d.comparacoes.filter { it.valor in 1..valor }.maxByOrNull { it.valor }

    // ---------------- Aviso da Alice ----------------

    data class Alerta(val grupo: GrupoEvitavel, val total: Centavos, val comparacao: Comparacao)

    /** Depois de salvar [l]: o grupo dele, somado nos últimos 3 meses, já pagava alguma coisa grande? */
    fun alertaPara(d: Dados, l: Lancamento): Alerta? {
        if (!l.evitavel || !podeSer(l.tipo)) return null
        val g = grupo(l.descricao) ?: GrupoEvitavel.OUTROS
        val mes = YearMonth.from(l.data)
        val total = (0 until MESES_ALERTA).sumOf { i ->
            doMes(d, mes.minusMonths(i)).filter { (grupo(it.descricao) ?: GrupoEvitavel.OUTROS) == g }.sumOf { it.valor }
        }
        val c = davaPra(d, total)?.takeIf { it.valor >= ALERTA_MINIMO } ?: return null
        return Alerta(g, total, c)
    }

    fun frase(a: Alerta, oculto: Boolean = false): String {
        val v = Formato.moeda(a.total, oculto)
        return when (a.grupo) {
            GrupoEvitavel.FAST_FOOD -> "$v com ${a.grupo.com} nos últimos 3 meses. Tem noção que dava pra ${a.comparacao.nome}?"
            GrupoEvitavel.CORRIDAS -> "$v em ${a.grupo.com} em 3 meses. A pé era de graça! Dava pra ${a.comparacao.nome}."
            GrupoEvitavel.COMPRINHAS -> "Era só uma comprinha, né? Já foram $v em 3 meses. Dava pra ${a.comparacao.nome}!"
            GrupoEvitavel.BESTEIRINHAS -> "$v de besteirinha em 3 meses! E nem dividiu comigo. Dava pra ${a.comparacao.nome}."
            GrupoEvitavel.OUTROS -> "Contei nos dedinhos: $v com ${a.grupo.com} em 3 meses. Dava pra ${a.comparacao.nome}!"
        }
    }
}
