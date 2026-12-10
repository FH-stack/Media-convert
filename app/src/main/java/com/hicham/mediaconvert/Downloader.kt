package com.hicham.mediaconvert

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File

/**
 * Télécharge un lien avec yt-dlp dans un dossier temporaire de l'app,
 * puis copie le résultat dans Téléchargements/MediaConvert.
 */
class Downloader(private val context: Context) {

    companion object {
        const val PROCESS_ID = "media-convert-download"
        const val OUTPUT_SUBDIR = "MediaConvert"

        private val URL_REGEX = Regex("""https?://[^\s"'<>]+""")

        /** Extrait le premier lien d'un texte partagé ("Regarde cette vidéo ! https://vm.tiktok.com/..."). */
        fun extractUrl(text: String?): String? =
            text?.let { URL_REGEX.find(it)?.value?.trimEnd('.', ',', ')', ']') }
    }

    /** @return la liste des noms de fichiers enregistrés. */
    fun download(
        url: String,
        format: MediaFormat,
        onProgress: (percent: Float, line: String) -> Unit,
    ): List<String> {
        val workDir = File(context.cacheDir, "downloads").apply {
            deleteRecursively()
            mkdirs()
        }

        val request = YoutubeDLRequest(url).apply {
            addOption("-o", "${workDir.absolutePath}/%(title).80B [%(id)s].%(ext)s")
            addOption("--no-mtime")
            addOption("--no-playlist")
            addOption("--restrict-filenames")
            format.ytdlpOptions.forEach { (key, value) ->
                if (value == null) addOption(key) else addOption(key, value)
            }
        }

        YoutubeDL.getInstance().execute(request, PROCESS_ID, false) { progress, _, line ->
            onProgress(progress, line)
        }

        val files = workDir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
            .orEmpty()
        if (files.isEmpty()) error("Aucun fichier produit par yt-dlp")

        return files.map { file ->
            saveToDownloads(file, format)
            file.delete()
            file.name
        }
    }

    private fun saveToDownloads(file: File, format: MediaFormat) {
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension)
            ?: if (format.isAudio) "audio/*" else "video/*"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$OUTPUT_SUBDIR")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Impossible de créer le fichier dans Téléchargements")
            resolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                OUTPUT_SUBDIR
            ).apply { mkdirs() }
            file.copyTo(File(dir, file.name), overwrite = true)
        }
    }

    fun cancel() {
        YoutubeDL.getInstance().destroyProcessById(PROCESS_ID)
    }
}
