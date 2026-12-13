package com.example.data.model

enum class BillingMode {
    PRABAYAR,
    PASCABAYAR;

    companion object {
        fun fromRaw(raw: String?): BillingMode =
            entries.firstOrNull { it.name == raw } ?: PRABAYAR
    }
}
