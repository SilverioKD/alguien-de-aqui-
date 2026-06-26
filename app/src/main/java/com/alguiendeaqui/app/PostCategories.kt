package com.alguiendeaqui.app

const val CATEGORY_CHISME = "chisme"
const val CATEGORY_CONFESION = "confesion"
const val CATEGORY_RANDOM = "random"
const val CATEGORY_VI_ALGO = "vi_algo"
const val CATEGORY_INDIRECTAS = "indirectas"
const val CATEGORY_FUNABLES = "funables"
const val CATEGORY_TEORIAS = "teorias"

fun canonicalCategory(category: String?): String {
    return when (category?.trim()?.lowercase()) {
        CATEGORY_CONFESION, "confesión", "confesion", "amor" -> CATEGORY_CONFESION
        CATEGORY_RANDOM, "divertido" -> CATEGORY_RANDOM
        CATEGORY_VI_ALGO, "vi algo" -> CATEGORY_VI_ALGO
        CATEGORY_INDIRECTAS, "indirecta" -> CATEGORY_INDIRECTAS
        CATEGORY_FUNABLES, "funable" -> CATEGORY_FUNABLES
        CATEGORY_TEORIAS, "teoria", "teoría" -> CATEGORY_TEORIAS
        CATEGORY_CHISME, "quemón", "quemon", "tranquilo" -> CATEGORY_CHISME
        else -> CATEGORY_CHISME
    }
}

fun categoryLabel(category: String?): String {
    return when (canonicalCategory(category)) {
        CATEGORY_CONFESION -> "confesión"
        CATEGORY_RANDOM -> "random"
        CATEGORY_VI_ALGO -> "vi algo"
        CATEGORY_INDIRECTAS -> "indirecta"
        CATEGORY_FUNABLES -> "funable"
        CATEGORY_TEORIAS -> "teoría"
        else -> "chisme"
    }
}
