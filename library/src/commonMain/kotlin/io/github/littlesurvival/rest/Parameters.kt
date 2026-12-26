package io.github.littlesurvival.rest

import io.ktor.http.ParametersBuilder

internal fun ParametersBuilder.page(page: Int) {
    require(page > 0) { "Page must be positive" }
    append("page", page.toString())
}

internal fun ParametersBuilder.id(key: String, value: Int?) {
    value?.let {
        require(it > 0) { "$key must be positive" }
        append(key, it.toString())
    }
}
