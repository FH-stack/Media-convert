package com.hicham.mediaconvert

/** Les choix proposés à l'écran et les options yt-dlp correspondantes. */
enum class MediaFormat(val ytdlpOptions: List<Pair<String, String?>>) {
    VIDEO_BEST(
        listOf(
            "-f" to "bv*[ext=mp4]+ba[ext=m4a]/b[ext=mp4]/bv*+ba/b",
            "--merge-output-format" to "mp4",
            "--remux-video" to "mp4",
        )
    ),
    VIDEO_LIGHT(
        listOf(
            "-f" to "bv*[height<=720][ext=mp4]+ba[ext=m4a]/b[height<=720][ext=mp4]/bv*[height<=720]+ba/b[height<=720]/b",
            "--merge-output-format" to "mp4",
            "--remux-video" to "mp4",
        )
    ),
    AUDIO_MP3(
        listOf(
            "-f" to "ba/b",
            "-x" to null,
            "--audio-format" to "mp3",
            "--audio-quality" to "0",
        )
    ),
    AUDIO_M4A(
        listOf(
            "-f" to "ba[ext=m4a]/ba/b",
            "-x" to null,
            "--audio-format" to "m4a",
        )
    );

    val isAudio get() = this == AUDIO_MP3 || this == AUDIO_M4A
}
