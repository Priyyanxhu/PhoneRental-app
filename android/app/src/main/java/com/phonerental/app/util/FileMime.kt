package com.phonerental.app.util

import java.io.File

/**
 * Resolve a concrete MIME type for multipart uploads. Sending a wildcard image
 * type makes servers reject the part because it is not a concrete MIME type.
 */
object FileMime {
    fun of(file: File): String = when (file.extension.lowercase()) {
        "png" -> "image/png"
        "pdf" -> "application/pdf"
        "jpg", "jpeg" -> "image/jpeg"
        else -> "image/jpeg"
    }
}
