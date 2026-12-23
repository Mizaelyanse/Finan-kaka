package com.financasalice.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate

/**
 * O dia de hoje para as telas. O Android deixa o app aberto em segundo plano por dias:
 * ao voltar para ele, [voltou] acerta o dia e tudo se redesenha.
 */
object Relogio {
    var hoje: LocalDate by mutableStateOf(LocalDate.now())

    /** Conta as vezes que a pessoa voltou ao app depois de um tempo fora (cada uma é uma "abertura"). */
    var aberturas by mutableIntStateOf(0)
        private set

    /** Menos que isso fora do app (escolher um arquivo, olhar uma mensagem) não conta como abrir de novo. */
    const val FORA_MS = 60_000L

    private var saiuEm: Long? = null

    fun saiu(agora: Long) { saiuEm = agora }

    fun voltou(agora: Long, dia: LocalDate = LocalDate.now()) {
        hoje = dia
        val saida = saiuEm ?: return
        saiuEm = null
        if (agora - saida >= FORA_MS) { Alice.jaFalou = false; aberturas++ }
    }
}
