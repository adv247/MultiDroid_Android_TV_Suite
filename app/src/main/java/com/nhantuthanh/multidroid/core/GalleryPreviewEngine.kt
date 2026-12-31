package com.nhantuthanh.multidroid.core

import java.io.File

/**
 * Clean-room Gallery Preview & Timestamp-Preserving Pull Helper
 * Inspired by T0biasCZe/AdbFileManager & JSleim/adb-file-explorer
 */
object GalleryPreviewEngine {
    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
    private val VIDEO_EXTS = setOf("mp4", "mkv", "mov", "webm", "avi")

    fun isPreviewableMedia(fileName: String): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return ext in IMAGE_EXTS || ext in VIDEO_EXTS
    }

    fun buildPullCommand(remotePath: String, localDir: String, keepModifiedDate: Boolean = true): String =
        if (keepModifiedDate) "adb pull -a \"$remotePath\" \"$localDir\""
        else "adb pull \"$remotePath\" \"$localDir\""

    fun cleanupTempPreviews(previewDir: File): Boolean =
        if (previewDir.exists()) previewDir.deleteRecursively() else true
}
