package com.example.uaspemrogrammanmobile.utils

import java.net.URLEncoder

object ImageUrlHelper {
    fun toProxyUrl(rawUrl: String): String {
        if (rawUrl.isBlank()) return ""
        val secureUrl = rawUrl.replace("http://", "https://")
        return if (secureUrl.contains("ibb.co")) {
            val encoded = URLEncoder.encode(secureUrl, "UTF-8")
            "https://wsrv.nl/?url=$encoded"
        } else {
            secureUrl
        }
    }
}