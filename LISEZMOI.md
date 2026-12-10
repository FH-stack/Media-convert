# Media Convert (Android)

App perso pour télécharger et convertir des vidéos TikTok, Instagram, YouTube et Facebook,
directement sur le téléphone (yt-dlp + ffmpeg intégrés, pas de serveur).

## Utilisation
- **Coller un lien** dans le champ (ou bouton « Coller »), choisir le format, puis « Télécharger ».
- **Partager** depuis TikTok / Instagram / YouTube / Facebook → choisir « Media Convert » :
  le téléchargement démarre tout seul avec le format sélectionné.
- Les fichiers arrivent dans **Téléchargements/MediaConvert** (visibles dans la galerie / Fichiers).
- Si un réseau ne marche plus : bouton « Mettre à jour le moteur (yt-dlp) ».

Formats : MP4 meilleure qualité, MP4 léger (720p max), MP3, M4A.

## Compiler l'APK sous Windows
1. Installer **Android Studio** : https://developer.android.com/studio
2. *File > Open* → choisir ce dossier `MediaConvert`. Attendre la fin de la synchro Gradle
   (le 1er coup télécharge pas mal de choses). Accepter les mises à jour proposées si besoin.
3. *Build > Build App Bundle(s) / APK(s) > Build APK(s)*.
4. L'APK est dans `app\build\outputs\apk\debug\` : prendre **`app-arm64-v8a-debug.apk`**
   (tous les téléphones récents).

En ligne de commande (dans le dossier) : `gradlew.bat assembleDebug`

## Installer sur le téléphone
- Soit brancher le téléphone en USB (débogage USB activé) et cliquer ▶ Run dans Android Studio,
- soit copier l'APK sur le téléphone et l'ouvrir (autoriser « Installer des applis inconnues »).

Au tout premier lancement, l'app prépare son moteur pendant quelques secondes.

## APK compilé automatiquement
À chaque push sur `main`, GitHub Actions compile l'APK : onglet **Actions** du dépôt →
dernier run « Build APK » → section *Artifacts* → `MediaConvert-apk`.
