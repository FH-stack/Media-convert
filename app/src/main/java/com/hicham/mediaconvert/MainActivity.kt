package com.hicham.mediaconvert

import android.Manifest
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.lifecycle.lifecycleScope
import com.hicham.mediaconvert.databinding.ActivityMainBinding
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var downloader: Downloader
    private var downloadJob: Job? = null

    private val storagePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startDownload() else toast("Permission de stockage refusée")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        downloader = Downloader(applicationContext)

        binding.pasteButton.setOnClickListener { pasteFromClipboard() }
        binding.downloadButton.setOnClickListener {
            if (downloadJob?.isActive == true) cancelDownload() else checkPermissionAndDownload()
        }
        binding.updateButton.setOnClickListener { updateEngine() }

        showEngineStatus()
        handleShareIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    /** Lien reçu via le menu "Partager" d'une autre app : on le remplit et on lance directement. */
    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val url = Downloader.extractUrl(intent.getStringExtra(Intent.EXTRA_TEXT))
        if (url == null) {
            toast("Aucun lien trouvé dans le partage")
            return
        }
        binding.urlInput.setText(url)
        intent.action = null // évite de relancer au changement d'orientation
        if (downloadJob?.isActive != true) checkPermissionAndDownload()
    }

    private fun pasteFromClipboard() {
        val clip = getSystemService(ClipboardManager::class.java).primaryClip
        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        val url = Downloader.extractUrl(text)
        if (url != null) binding.urlInput.setText(url) else toast("Pas de lien dans le presse-papiers")
    }

    private fun selectedFormat(): MediaFormat = when (binding.formatGroup.checkedChipId) {
        R.id.fmtVideoLight -> MediaFormat.VIDEO_LIGHT
        R.id.fmtMp3 -> MediaFormat.AUDIO_MP3
        R.id.fmtM4a -> MediaFormat.AUDIO_M4A
        else -> MediaFormat.VIDEO_BEST
    }

    private fun checkPermissionAndDownload() {
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        else startDownload()
    }

    private fun startDownload() {
        val url = Downloader.extractUrl(binding.urlInput.text?.toString())
        if (url == null) {
            binding.urlLayout.error = "Lien invalide"
            return
        }
        binding.urlLayout.error = null
        val format = selectedFormat()

        downloadJob = lifecycleScope.launch {
            setBusy(true)
            setStatus("Préparation du moteur…")
            val ready = (application as App).engineReady.await()
            if (ready.isFailure) {
                setStatus("Erreur d'initialisation : ${ready.exceptionOrNull()?.message}")
                setBusy(false)
                return@launch
            }
            setStatus("Téléchargement…")
            try {
                val saved = withContext(Dispatchers.IO) {
                    downloader.download(url, format) { percent, line ->
                        runOnUiThread {
                            if (percent >= 0) {
                                binding.progress.isIndeterminate = false
                                binding.progress.setProgressCompat(percent.toInt(), true)
                            }
                            if (line.isNotBlank()) binding.statusText.text = line
                        }
                    }
                }
                setStatus("✅ Enregistré dans Téléchargements/MediaConvert :\n" + saved.joinToString("\n"))
                toast("Téléchargement terminé")
            } catch (e: YoutubeDL.CanceledException) {
                setStatus("Téléchargement annulé")
            } catch (e: Exception) {
                setStatus("❌ Échec : ${e.message?.lines()?.lastOrNull { it.isNotBlank() } ?: e}\n\n" +
                    "Astuce : essaie « Mettre à jour le moteur », les réseaux changent souvent leur site.")
            } finally {
                setBusy(false)
            }
        }
    }

    private fun cancelDownload() {
        downloader.cancel()
        downloadJob?.cancel()
    }

    private fun updateEngine() {
        lifecycleScope.launch {
            binding.updateButton.isEnabled = false
            setStatus("Mise à jour de yt-dlp…")
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    (application as App).engineReady.await().getOrThrow()
                    YoutubeDL.getInstance().updateYoutubeDL(applicationContext, YoutubeDL.UpdateChannel.STABLE)
                }
            }
            result.onSuccess { status ->
                val version = YoutubeDL.getInstance().versionName(applicationContext) ?: "?"
                setStatus(
                    if (status == YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE) "yt-dlp est déjà à jour ($version)"
                    else "yt-dlp mis à jour : $version"
                )
            }.onFailure { setStatus("Mise à jour impossible : ${it.message}") }
            binding.updateButton.isEnabled = true
        }
    }

    private fun showEngineStatus() {
        lifecycleScope.launch {
            val ready = (application as App).engineReady.await()
            if (binding.statusText.text.isNullOrEmpty()) {
                setStatus(
                    if (ready.isSuccess) "Prêt (yt-dlp ${YoutubeDL.getInstance().versionName(applicationContext) ?: ""})"
                    else "Erreur d'initialisation : ${ready.exceptionOrNull()?.message}"
                )
            }
        }
    }

    private fun setBusy(busy: Boolean) {
        binding.progress.visibility = View.GONE
        binding.progress.isIndeterminate = true
        if (busy) binding.progress.visibility = View.VISIBLE
        binding.downloadButton.setText(if (busy) R.string.cancel else R.string.download)
        binding.urlInput.isEnabled = !busy
        binding.formatGroup.children.forEach { it.isEnabled = !busy }
        binding.updateButton.isEnabled = !busy
    }

    private fun setStatus(text: String) {
        binding.statusText.text = text
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
