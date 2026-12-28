package com.financasalice.app

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

/** Dados <-> JSON (arquivo do celular e backup). Campos novos devem ter valor padrão ao ler. */
object Json {
    const val VERSAO = 1

    fun escrever(d: Dados): String = JSONObject().apply {
        put("app", "financas-alice") // identificador interno dos backups (não muda, para os antigos continuarem valendo)
        put("versao", VERSAO)
        put("proximoId", d.proximoId)
        put("contas", arr(d.contas) { c ->
            JSONObject().put("id", c.id).put("nome", c.nome).put("saldoInicial", c.saldoInicial).put("arquivada", c.arquivada).put("banco", c.banco)
        })
        put("cartoes", arr(d.cartoes) { c ->
            JSONObject().put("id", c.id).put("nome", c.nome).put("limite", c.limite)
                .put("diaFechamento", c.diaFechamento).put("diaVencimento", c.diaVencimento).put("arquivado", c.arquivado)
        })
        put("categorias", arr(d.categorias) { c ->
            JSONObject().put("id", c.id).put("nome", c.nome).put("despesa", c.despesa).put("cor", c.cor)
        })
        put("lancamentos", arr(d.lancamentos) { l ->
            JSONObject().put("id", l.id).put("tipo", l.tipo.name).put("valor", l.valor).put("descricao", l.descricao)
                .put("data", l.data.toString()).talvez("categoriaId", l.categoriaId).talvez("contaId", l.contaId)
                .talvez("contaDestinoId", l.contaDestinoId).talvez("cartaoId", l.cartaoId).put("pago", l.pago)
                .put("parcela", l.parcela).put("parcelas", l.parcelas).talvez("grupo", l.grupo).talvez("fixaId", l.fixaId)
                .talvez("faturaRef", l.faturaRef?.toString()).put("observacao", l.observacao).put("evitavel", l.evitavel)
                .talvez("pagoEm", l.pagoEm?.toString()).talvez("metaId", l.metaId)
        })
        put("fixas", arr(d.fixas) { f ->
            JSONObject().put("id", f.id).put("descricao", f.descricao).put("valor", f.valor).put("dia", f.dia)
                .put("despesa", f.despesa).talvez("categoriaId", f.categoriaId).talvez("contaId", f.contaId)
                .put("inicio", f.inicio.toString()).put("ativa", f.ativa).talvez("geradoAte", f.geradoAte?.toString())
                .talvez("cartaoId", f.cartaoId)
        })
        put("metas", arr(d.metas) { m ->
            JSONObject().put("id", m.id).put("nome", m.nome).put("alvo", m.alvo).put("guardado", m.guardado)
                .talvez("prazo", m.prazo?.toString())
        })
        put("orcamentos", arr(d.orcamentos) { o -> JSONObject().put("categoriaId", o.categoriaId).put("limite", o.limite) })
        put("comparacoes", arr(d.comparacoes) { c -> JSONObject().put("nome", c.nome).put("valor", c.valor) })
        put("avisos", arr(d.avisos) { a -> JSONObject().put("categoriaId", a.categoriaId).put("limite", a.limite).put("ativo", a.ativo) })
    }.toString()

    fun ler(texto: String): Dados {
        val o = JSONObject(texto)
        require(o.optString("app") == "financas-alice") { "Este arquivo não é um backup do Finanças Digital." }
        val dados = Dados(
            proximoId = o.getLong("proximoId"),
            contas = lista(o, "contas") { Conta(it.getLong("id"), it.getString("nome"), it.optLong("saldoInicial"), it.optBoolean("arquivada"),
                // Conta de antes dos ícones: descobre o banco pelo nome
                it.textoOuNulo("banco") ?: Bancos.reconhecer(it.getString("nome"))) },
            cartoes = lista(o, "cartoes") {
                Cartao(it.getLong("id"), it.getString("nome"), it.optLong("limite"), it.optInt("diaFechamento", 1),
                    it.optInt("diaVencimento", 10), it.optBoolean("arquivado"))
            },
            categorias = lista(o, "categorias") { Categoria(it.getLong("id"), it.getString("nome"), it.optBoolean("despesa", true), CoresCategoria.atual(it.optLong("cor", 0xFF8E8E93))) },
            lancamentos = lista(o, "lancamentos") {
                Lancamento(
                    id = it.getLong("id"),
                    tipo = Tipo.valueOf(it.getString("tipo")),
                    valor = it.getLong("valor"),
                    descricao = it.optString("descricao"),
                    data = LocalDate.parse(it.getString("data")),
                    categoriaId = it.longOuNulo("categoriaId"),
                    contaId = it.longOuNulo("contaId"),
                    contaDestinoId = it.longOuNulo("contaDestinoId"),
                    cartaoId = it.longOuNulo("cartaoId"),
                    pago = it.optBoolean("pago", true),
                    parcela = it.optInt("parcela", 1),
                    parcelas = it.optInt("parcelas", 1),
                    grupo = it.longOuNulo("grupo"),
                    fixaId = it.longOuNulo("fixaId"),
                    faturaRef = it.textoOuNulo("faturaRef")?.let(YearMonth::parse),
                    observacao = it.optString("observacao"),
                    // Lançamento de antes dessa função existir: reconhece pela descrição
                    evitavel = if (it.has("evitavel")) it.getBoolean("evitavel")
                    else Evitavel.podeSer(Tipo.valueOf(it.getString("tipo"))) && it.longOuNulo("fixaId") == null && Evitavel.grupo(it.optString("descricao")) != null,
                    pagoEm = it.textoOuNulo("pagoEm")?.let(LocalDate::parse),
                    metaId = it.longOuNulo("metaId"),
                )
            },
            fixas = lista(o, "fixas") {
                ContaFixa(
                    id = it.getLong("id"), descricao = it.getString("descricao"), valor = it.getLong("valor"),
                    dia = it.optInt("dia", 1), despesa = it.optBoolean("despesa", true),
                    categoriaId = it.longOuNulo("categoriaId"), contaId = it.longOuNulo("contaId"),
                    inicio = YearMonth.parse(it.getString("inicio")), ativa = it.optBoolean("ativa", true),
                    geradoAte = it.textoOuNulo("geradoAte")?.let(YearMonth::parse),
                    cartaoId = it.longOuNulo("cartaoId"),
                )
            },
            metas = lista(o, "metas") {
                Meta(it.getLong("id"), it.getString("nome"), it.getLong("alvo"), it.optLong("guardado"),
                    it.textoOuNulo("prazo")?.let(LocalDate::parse))
            },
            orcamentos = lista(o, "orcamentos") { Orcamento(it.getLong("categoriaId"), it.getLong("limite")) },
            comparacoes = if (o.has("comparacoes")) lista(o, "comparacoes") { Comparacao(it.getString("nome"), it.getLong("valor")) } else Evitavel.comparacoesPadrao,
            avisos = lista(o, "avisos") { AvisoGato(it.getLong("categoriaId"), it.getLong("limite"), it.optBoolean("ativo", true)) },
        )
        // Dados de antes da bronca do gatinho existir: ganham a regra padrão
        return if (o.has("avisos")) dados else dados.comAvisosPadrao()
    }

    private fun <T> arr(l: List<T>, f: (T) -> JSONObject) = JSONArray().apply { l.forEach { put(f(it)) } }

    private fun <T> lista(o: JSONObject, chave: String, f: (JSONObject) -> T): List<T> {
        val a = o.optJSONArray(chave) ?: return emptyList()
        return (0 until a.length()).map { f(a.getJSONObject(it)) }
    }

    private fun JSONObject.longOuNulo(k: String): Long? = if (has(k) && !isNull(k)) getLong(k) else null
    private fun JSONObject.textoOuNulo(k: String): String? = if (has(k) && !isNull(k)) getString(k) else null
    private fun JSONObject.talvez(k: String, v: Any?): JSONObject = if (v == null) this else put(k, v)
}
