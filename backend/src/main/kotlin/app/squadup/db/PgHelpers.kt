package app.squadup.db

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.jdbc.core.ConnectionCallback
import org.springframework.jdbc.core.JdbcTemplate
import java.sql.Array
import java.sql.ResultSet
import java.util.UUID

inline fun <reified T> ObjectMapper.readJson(json: String?): T {
    if (json.isNullOrBlank()) throw IllegalStateException("Unexpected null JSON")
    return readValue(json, object : TypeReference<T>() {})
}

fun ResultSet.getUuid(col: String): UUID = UUID.fromString(getString(col))

fun ResultSet.getUuidOrNull(col: String): UUID? = getString(col)?.let(UUID::fromString)

fun ResultSet.getStringList(col: String): List<String> {
    val sqlArray: Array = getArray(col) ?: return emptyList()
    @Suppress("UNCHECKED_CAST")
    val arr = sqlArray.array as? kotlin.Array<Any?> ?: return emptyList()
    return arr.mapNotNull { it?.toString() }
}

fun ResultSet.getUuidList(col: String): List<UUID> {
    val sqlArray: Array = getArray(col) ?: return emptyList()
    @Suppress("UNCHECKED_CAST")
    val arr = sqlArray.array as? kotlin.Array<Any?> ?: return emptyList()
    return arr.mapNotNull {
        when (it) {
            is UUID -> it
            is String -> UUID.fromString(it)
            else -> null
        }
    }
}

fun JdbcTemplate.createTextArray(values: Collection<String>): Array =
    execute(ConnectionCallback { conn -> conn.createArrayOf("text", values.toTypedArray()) })!!

fun JdbcTemplate.createIntArray(values: Collection<Int>): Array =
    execute(ConnectionCallback { conn -> conn.createArrayOf("int4", values.toTypedArray().map { it as java.lang.Integer }.toTypedArray()) })!!

fun JdbcTemplate.createUuidArray(values: Collection<UUID>): Array =
    execute(ConnectionCallback { conn -> conn.createArrayOf("uuid", values.toTypedArray()) })!!
