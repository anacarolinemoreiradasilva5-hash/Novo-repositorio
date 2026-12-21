package com.example.security

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.InetAddress

object SecurityUrlValidator {

    data class ValidationResult(val valid: Boolean, val normalizedUrl: String = "", val error: String = "")

    fun validateProviderBaseUrl(rawUrl: String): ValidationResult {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) {
            return ValidationResult(false, error = "Informe a URL base do provedor.")
        }
        val parsed = trimmed.toHttpUrlOrNull()
            ?: return ValidationResult(false, error = "URL inválida. Use o formato https://api.provedor.com/v1")

        if (parsed.scheme.lowercase() != "https") {
            return ValidationResult(false, error = "Apenas conexões seguras HTTPS são permitidas para proteger sua API Key.")
        }

        val host = parsed.host.lowercase()
        if (host == "localhost" || host.endsWith(".local") || host == "metadata.google.internal") {
            return ValidationResult(false, error = "Endereços locais ou internos não são permitidos.")
        }

        if (isDisallowedIpLiteral(host)) {
            return ValidationResult(false, error = "IPs privados, loopback ou link-local não são permitidos.")
        }

        return ValidationResult(true, normalizedUrl = trimmed)
    }

    private fun isDisallowedIpLiteral(host: String): Boolean {
        val looksLikeIp = host.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$")) || host.contains(":")
        if (!looksLikeIp) return false
        return try {
            val addr = InetAddress.getByName(host)
            addr.isLoopbackAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isAnyLocalAddress ||
                addr.isMulticastAddress
        } catch (_: Exception) {
            true
        }
    }
}
