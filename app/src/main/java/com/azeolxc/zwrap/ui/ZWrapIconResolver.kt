package com.azeolxc.zwrap.ui

import androidx.annotation.DrawableRes
import com.azeolxc.zwrap.R
import java.util.Locale

enum class ZWrapIconRes(@DrawableRes val drawableRes: Int) {
    FOLDER_DEFAULT(R.drawable.ic_folder_default),
    FOLDER_ANDROID(R.drawable.ic_folder_android),
    FOLDER_DOWNLOAD(R.drawable.ic_folder_download),
    FOLDER_DCIM(R.drawable.ic_folder_dcim),
    FOLDER_PICTURES(R.drawable.ic_folder_pictures),
    FOLDER_MUSIC(R.drawable.ic_folder_music),
    FOLDER_MOVIES(R.drawable.ic_folder_movies),
    FOLDER_DOCUMENTS(R.drawable.ic_folder_documents),
    FOLDER_PODCASTS(R.drawable.ic_folder_podcasts),
    FOLDER_ALARMS(R.drawable.ic_folder_alarms),
    FOLDER_FAVORITE(R.drawable.ic_folder_favorite),
    FOLDER_HIDDEN(R.drawable.ic_folder_hidden),
    FOLDER_ROOT(R.drawable.ic_folder_root),
    FOLDER_ARCHIVE(R.drawable.ic_folder_archive),
    FILE_ZIP(R.drawable.ic_file_zip),
    FILE_7Z(R.drawable.ic_file_7z),
    FILE_RAR(R.drawable.ic_file_rar),
    FILE_TAR(R.drawable.ic_file_tar),
    FILE_ISO(R.drawable.ic_file_iso),
    FILE_SPLIT(R.drawable.ic_file_split),
    FILE_ARCHIVE_GENERIC(R.drawable.ic_file_archive_generic),
    FILE_APK(R.drawable.ic_file_apk),
    FILE_AAB(R.drawable.ic_file_aab),
    FILE_EXE(R.drawable.ic_file_exe),
    FILE_SH(R.drawable.ic_file_sh),
    FILE_BIN(R.drawable.ic_file_bin),
    FILE_JPG(R.drawable.ic_file_jpg),
    FILE_PNG(R.drawable.ic_file_png),
    FILE_WEBP(R.drawable.ic_file_webp),
    FILE_GIF(R.drawable.ic_file_gif),
    FILE_SVG(R.drawable.ic_file_svg),
    FILE_IMAGE_GENERIC(R.drawable.ic_file_image_generic),
    FILE_MP4(R.drawable.ic_file_mp4),
    FILE_MKV(R.drawable.ic_file_mkv),
    FILE_VIDEO_GENERIC(R.drawable.ic_file_video_generic),
    FILE_MP3(R.drawable.ic_file_mp3),
    FILE_FLAC(R.drawable.ic_file_flac),
    FILE_AUDIO_GENERIC(R.drawable.ic_file_audio_generic),
    FILE_PDF(R.drawable.ic_file_pdf),
    FILE_DOC(R.drawable.ic_file_doc),
    FILE_XLS(R.drawable.ic_file_xls),
    FILE_PPT(R.drawable.ic_file_ppt),
    FILE_TXT(R.drawable.ic_file_txt),
    FILE_EPUB(R.drawable.ic_file_epub),
    FILE_FONT(R.drawable.ic_file_font),
    FILE_JSON(R.drawable.ic_file_json),
    FILE_CODE(R.drawable.ic_file_code),
    FILE_HTML(R.drawable.ic_file_html),
    FILE_DB(R.drawable.ic_file_db),
    FILE_KEY(R.drawable.ic_file_key),
    FILE_GENERIC(R.drawable.ic_file_generic),
    FILE_TORRENT(R.drawable.ic_file_torrent),
    FILE_SYMLINK(R.drawable.ic_file_symlink)
}

object ZWrapIconResolver {

    fun resolveFolder(
        name: String,
        isRootPath: Boolean = false,
        isBookmarked: Boolean = false,
        isArchiveMount: Boolean = false
    ): ZWrapIconRes {
        if (isArchiveMount) return ZWrapIconRes.FOLDER_ARCHIVE
        if (isRootPath) return ZWrapIconRes.FOLDER_ROOT
        if (isBookmarked) return ZWrapIconRes.FOLDER_FAVORITE
        if (name.startsWith('.')) return ZWrapIconRes.FOLDER_HIDDEN
        return when (name.lowercase(Locale.ROOT)) {
            "android" -> ZWrapIconRes.FOLDER_ANDROID
            "download", "downloads" -> ZWrapIconRes.FOLDER_DOWNLOAD
            "dcim", "camera" -> ZWrapIconRes.FOLDER_DCIM
            "pictures", "images" -> ZWrapIconRes.FOLDER_PICTURES
            "music", "audio" -> ZWrapIconRes.FOLDER_MUSIC
            "movies", "videos" -> ZWrapIconRes.FOLDER_MOVIES
            "documents" -> ZWrapIconRes.FOLDER_DOCUMENTS
            "podcasts", "audiobooks" -> ZWrapIconRes.FOLDER_PODCASTS
            "alarms", "notifications", "ringtones" -> ZWrapIconRes.FOLDER_ALARMS
            else -> ZWrapIconRes.FOLDER_DEFAULT
        }
    }

    fun resolveFile(fileName: String, isSymlink: Boolean = false): ZWrapIconRes {
        if (isSymlink) return ZWrapIconRes.FILE_SYMLINK
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "zip", "cbz" -> ZWrapIconRes.FILE_ZIP
            "7z" -> ZWrapIconRes.FILE_7Z
            "rar", "cbr" -> ZWrapIconRes.FILE_RAR
            "tar", "gz", "tgz", "bz2", "xz", "zst" -> ZWrapIconRes.FILE_TAR
            "iso", "img", "dmg" -> ZWrapIconRes.FILE_ISO
            "001", "z01", "part" -> ZWrapIconRes.FILE_SPLIT
            "cab", "lz4", "ar" -> ZWrapIconRes.FILE_ARCHIVE_GENERIC
            "apk", "apks", "xapk" -> ZWrapIconRes.FILE_APK
            "aab", "apkm" -> ZWrapIconRes.FILE_AAB
            "exe", "msi", "appimage" -> ZWrapIconRes.FILE_EXE
            "sh", "bat", "ps1" -> ZWrapIconRes.FILE_SH
            "bin", "so", "dll", "elf" -> ZWrapIconRes.FILE_BIN
            "jpg", "jpeg", "jfif" -> ZWrapIconRes.FILE_JPG
            "png" -> ZWrapIconRes.FILE_PNG
            "webp", "heic", "avif" -> ZWrapIconRes.FILE_WEBP
            "gif" -> ZWrapIconRes.FILE_GIF
            "svg", "ai", "eps" -> ZWrapIconRes.FILE_SVG
            "bmp", "raw", "dng", "psd" -> ZWrapIconRes.FILE_IMAGE_GENERIC
            "mp4", "mov", "m4v", "webm" -> ZWrapIconRes.FILE_MP4
            "mkv", "avi", "flv", "ts" -> ZWrapIconRes.FILE_MKV
            "3gp", "wmv", "mpg" -> ZWrapIconRes.FILE_VIDEO_GENERIC
            "mp3", "m4a", "aac", "wma" -> ZWrapIconRes.FILE_MP3
            "flac", "wav", "alac" -> ZWrapIconRes.FILE_FLAC
            "ogg", "opus", "amr", "mid" -> ZWrapIconRes.FILE_AUDIO_GENERIC
            "pdf" -> ZWrapIconRes.FILE_PDF
            "doc", "docx", "odt", "rtf" -> ZWrapIconRes.FILE_DOC
            "xls", "xlsx", "csv", "ods" -> ZWrapIconRes.FILE_XLS
            "ppt", "pptx", "odp" -> ZWrapIconRes.FILE_PPT
            "txt", "log", "md", "ini" -> ZWrapIconRes.FILE_TXT
            "epub", "mobi", "azw3" -> ZWrapIconRes.FILE_EPUB
            "ttf", "otf", "woff", "woff2" -> ZWrapIconRes.FILE_FONT
            "json", "yaml", "yml", "toml" -> ZWrapIconRes.FILE_JSON
            "kt", "kts", "java", "py", "js", "tsx", "rs", "c", "cpp" -> ZWrapIconRes.FILE_CODE
            "html", "htm", "css", "xml" -> ZWrapIconRes.FILE_HTML
            "db", "sqlite", "sql", "realm" -> ZWrapIconRes.FILE_DB
            "jks", "pem", "key", "crt", "p12" -> ZWrapIconRes.FILE_KEY
            "torrent" -> ZWrapIconRes.FILE_TORRENT
            else -> ZWrapIconRes.FILE_GENERIC
        }
    }
}
