package com.example.warehouselocationscanner.network

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import java.util.Base64

/**
 * Data model representing the user details returned upon successful authentication.
 * Captures user role to facilitate role-based access control (e.g. admin diagnostic tools).
 */
data class UserData(
    val username: String? = null,
    val fullname: String? = null,
    val role: String? = null,
    // Supports backends that return roles as either a comma-separated string or a JSON array.
    val roles: JsonElement? = null,
    @SerializedName("is_admin") val isAdmin: Boolean? = null
)

/**
 * Data model for the login API response.
 * Captures the authentication token and user profile returned by the server.
 * Supports nested user.role, top-level role/roles/is_admin, and JWT payload claims as fallback.
 */
data class LoginResponse(
    val token: String,
    val user: UserData? = null,
    // Fallback fields in case /api/login returns role metadata at the top level instead of under "user".
    val role: String? = null,
    val roles: JsonElement? = null,
    @SerializedName("is_admin") val isAdmin: Boolean? = null
) {
    /**
     * Resolves the user's role string from the login response using multiple fallbacks:
     * 1. Explicit boolean is_admin flags (nested or top-level)
     * 2. Nested user.role / user.roles
     * 3. Top-level role / roles
     * 4. Claims embedded in the JWT token payload (if token is a 3-part JWT)
     */
    fun resolvedRole(): String? {
        if (user?.isAdmin == true || isAdmin == true) return "admin"

        val candidates = listOf(
            user?.role,
            extractRolesString(user?.roles),
            role,
            extractRolesString(roles),
            extractRoleFromJwt(token)
        )
        return candidates.firstOrNull { !it.isNullOrBlank() }?.trim()
    }

    /**
     * Normalizes a JsonElement (either a JSON string or JSON array of strings) into a comma-separated string.
     */
    private fun extractRolesString(element: JsonElement?): String? {
        if (element == null || element.isJsonNull) return null
        return when {
            element.isJsonPrimitive -> element.asString
            element.isJsonArray -> element.asJsonArray
                .mapNotNull { if (it.isJsonPrimitive) it.asString else null }
                .joinToString(",")
            else -> null
        }
    }

    /**
     * Decodes the Base64URL payload segment of a JWT (if present) to inspect role/is_admin claims
     * without requiring any external JWT library.
     */
    private fun extractRoleFromJwt(jwt: String): String? {
        return try {
            val parts = jwt.split(".")
            if (parts.size < 2) return null
            val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
            val payloadJson = JsonParser.parseString(String(payloadBytes, Charsets.UTF_8))
            if (!payloadJson.isJsonObject) return null
            val obj = payloadJson.asJsonObject
            if (obj.has("is_admin") && obj.get("is_admin").isJsonPrimitive && obj.get("is_admin").asBoolean) {
                return "admin"
            }
            extractRolesString(obj.get("role")) ?: extractRolesString(obj.get("roles"))
        } catch (_: Exception) {
            null
        }
    }
}
