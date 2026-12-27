package com.financasalice.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun TelaMetas(repo: Repositorio, oculto: Boolean, voltar: () -> Unit) {
    val d = repo.dados
    var editando by remember { mutableStateOf<Meta?>(null) }
    var nova by rememberSaveable { mutableStateOf(false) }
    var movendo by remember { mutableStateOf<Pair<Meta, Boolean>?>(null) } // meta, guardar(true)/retirar(false)
    val hoje = Relogio.hoje

    Column(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Topo("Metas", voltar)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val total = d.metas.sumOf { it.guardado }
            val alvo = d.metas.sumOf { it.alvo }
            Bloco {
                Text("Guardado nas metas", color = Cores.TextoSuave, fontSize = 13.sp)
                Text(Formato.moeda(total, oculto), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                if (alvo > 0) {
                    Spacer(Modifier.height(10.dp))
                    Progresso(total.toFloat() / alvo, Cores.Destaque)
                    Spacer(Modifier.height(6.dp))
                    Text("de ${Formato.moeda(alvo, oculto)} somando todas as metas", color = Cores.TextoSuave, fontSize = 12.sp)
                }
            }
            if (d.metas.isEmpty()) Bloco {
                Text("Nenhuma meta ainda", fontWeight = FontWeight.Bold)
                Vazio("Crie objetivos como viagem, reserva de emergência ou um móvel novo, e acompanhe quanto já foi guardado.")
            }
            d.metas.forEach { m ->
                val p = Calculos.progressoMeta(m)
                Bloco(titulo = m.nome, acao = { TextButton(onClick = { editando = m }) { Text("Editar", color = Cores.TextoSuave) } }) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(Formato.moeda(m.guardado, oculto), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${(p * 100).toInt()}%", color = if (p >= 1f) Cores.Receita else Cores.TextoSuave, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Progresso(p, if (p >= 1f) Cores.Receita else Cores.Destaque, altura = 10.dp)
                    Spacer(Modifier.height(8.dp))
                    Text("Meta: ${Formato.moeda(m.alvo, oculto)}" + (m.prazo?.let { " · até ${Formato.data(it)}" } ?: ""), color = Cores.TextoSuave, fontSize = 13.sp)
                    if (p < 1f) Calculos.porMesParaMeta(m, hoje)?.let {
                        Text("Guardar ${Formato.moeda(it, oculto)} por mês para chegar no prazo", color = Cores.TextoSuave, fontSize = 13.sp)
                    }
                    if (p >= 1f) Text("Meta alcançada!", color = Cores.Receita, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BotaoPrincipal("Guardar", Modifier.weight(1f)) { movendo = m to true }
                        BotaoSecundario("Retirar", Modifier.weight(1f)) { movendo = m to false }
                    }
                }
            }
            BotaoSecundario("+ Nova meta") { nova = true }
            Spacer(Modifier.height(30.dp))
        }
    }

    if (nova || editando != null) {
        EditarMeta(editando, fechar = { nova = false; editando = null }, excluir = { repo.excluirMeta(it); editando = null }) {
            repo.salvarMeta(it); nova = false; editando = null
        }
    }
    movendo?.let { (m, guardar) ->
        var v by remember { mutableLongStateOf(0L) }
        AlertDialog(
            onDismissRequest = { movendo = null }, properties = DialogoDeCadastro,
            containerColor = Cores.CartaoAlto,
            title = { Text(if (guardar) "Guardar em ${m.nome}" else "Retirar de ${m.nome}", fontWeight = FontWeight.Bold) },
            text = { CampoValor("Valor", v, { v = it }) },
            confirmButton = {
                TextButton(onClick = umaVez {
                    val novo = if (guardar) m.guardado + v else (m.guardado - v).coerceAtLeast(0)
                    repo.salvarMeta(m.copy(guardado = novo)); movendo = null
                }) { Text(if (guardar) "Guardar" else "Retirar") }
            },
            dismissButton = { TextButton(onClick = { movendo = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun EditarMeta(meta: Meta?, fechar: () -> Unit, excluir: (Meta) -> Unit, salvar: (Meta) -> Unit) {
    var nome by rememberSaveable { mutableStateOf(meta?.nome ?: "") }
    var alvo by rememberSaveable { mutableLongStateOf(meta?.alvo ?: 0L) }
    var guardado by rememberSaveable { mutableLongStateOf(meta?.guardado ?: 0L) }
    var comPrazo by rememberSaveable { mutableStateOf(meta?.prazo != null) }
    var prazo by rememberSaveable { mutableStateOf((meta?.prazo ?: Relogio.hoje.plusMonths(6)).toString()) }
    var confirmar by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = fechar, properties = DialogoDeCadastro,
        containerColor = Cores.CartaoAlto,
        title = { Text(if (meta == null) "Nova meta" else "Editar meta", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Campo("Nome (ex.: Viagem)", nome, { nome = it })
                CampoValor("Quanto quer juntar", alvo, { alvo = it })
                CampoValor("Já guardado", guardado, { guardado = it })
                Interruptor("Tem prazo", comPrazo) { comPrazo = it }
                if (comPrazo) CampoData("Prazo", LocalDate.parse(prazo), { prazo = it.toString() })
                if (meta != null) TextButton(onClick = { confirmar = true }) { Text("Excluir meta", color = Cores.Despesa) }
            }
        },
        confirmButton = {
            TextButton(enabled = nome.isNotBlank() && alvo > 0, onClick = umaVez {
                salvar(Meta(meta?.id ?: 0, nome.trim(), alvo, guardado, if (comPrazo) LocalDate.parse(prazo) else null))
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = fechar) { Text("Cancelar") } },
    )
    if (confirmar && meta != null) Confirmar("Excluir meta", "Excluir a meta \"${meta.nome}\"?", confirmar = { confirmar = false; excluir(meta) }, cancelar = { confirmar = false })
}
