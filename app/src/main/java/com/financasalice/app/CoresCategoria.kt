package com.financasalice.app

/**
 * Cores das categorias: vivas e bem diferentes entre si, porque o filtro das Transações é por cor.
 * As primeiras versões tinham tons apagados; [atual] troca cada um pelo vivo correspondente.
 */
object CoresCategoria {
    private val antigaParaNova: Map<Long, Long> = linkedMapOf(
        0xFF8E8E93 to 0xFFE6B800,
        0xFF6FA287 to 0xFF2EAD5B,
        0xFFC9A66B to 0xFFFF7A00,
        0xFF6C8EBF to 0xFF2F80ED,
        0xFFB07AA1 to 0xFF8D6E63,
        0xFFC96F6F to 0xFFE5383B,
        0xFF7FB3B3 to 0xFF00ACC1,
        0xFF9C8FCF to 0xFF8447E0,
        0xFFD08A5C to 0xFFEC407A,
        0xFFA3A36B to 0xFFA0B400,
        0xFF5F7A8C to 0xFF78909C,
        0xFF5C5C61 to 0xFF9E9E9E,
        0xFFD9D9DE to 0xFF5C6BC0,
        0xFF4E6E58 to 0xFF00897B,
        0xFF8C5F5F to 0xFFB5472F,
        0xFF6B6B8F to 0xFFC13FB0,
    )

    /** Opções na hora de criar ou editar uma categoria. */
    val paleta: List<Long> = antigaParaNova.values.toList()

    /** Cor de um arquivo salvo (ou backup antigo) já na paleta nova. Cor que não era da paleta fica como está. */
    fun atual(cor: Long): Long = antigaParaNova[cor] ?: cor
}
