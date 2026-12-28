package com.example.data.model

/**
 * Full offline catalog of 80 real, locally executed file conversions across 6 categories.
 * Every entry maps to a genuine on-device codec, bitmap, PDF, parser, or archive engine.
 */
object ConversionCatalog {

    val all: List<ConversionSpec> = listOf(
        // ==================== ИЗОБРАЖЕНИЯ (20) ====================
        ConversionSpec(
            id = "jpg_to_png", sourceExt = "JPG", targetExt = "PNG",
            category = ConversionCategory.IMAGES, titleRu = "JPG → PNG",
            descriptionRu = "Без потерь качества с поддержкой прозрачности",
            engineLabel = "Bitmap", outputMime = "image/png",
            pickerMimeTypes = listOf("image/jpeg", "image/jpg"), popular = true
        ),
        ConversionSpec(
            id = "jpg_to_webp", sourceExt = "JPG", targetExt = "WEBP",
            category = ConversionCategory.IMAGES, titleRu = "JPG → WEBP",
            descriptionRu = "Современное сжатие — размер до 40% меньше",
            engineLabel = "Bitmap", outputMime = "image/webp",
            pickerMimeTypes = listOf("image/jpeg", "image/jpg"), popular = true
        ),
        ConversionSpec(
            id = "jpg_to_bmp", sourceExt = "JPG", targetExt = "BMP",
            category = ConversionCategory.IMAGES, titleRu = "JPG → BMP",
            descriptionRu = "Несжатый 24-битный растровый формат Windows",
            engineLabel = "BMP Codec", outputMime = "image/bmp",
            pickerMimeTypes = listOf("image/jpeg", "image/jpg")
        ),
        ConversionSpec(
            id = "jpg_to_pdf", sourceExt = "JPG", targetExt = "PDF",
            category = ConversionCategory.IMAGES, titleRu = "JPG → PDF",
            descriptionRu = "Упаковка фото в готовый PDF-документ",
            engineLabel = "PDF Engine", outputMime = "application/pdf",
            pickerMimeTypes = listOf("image/jpeg", "image/jpg"), popular = true
        ),
        ConversionSpec(
            id = "jpg_to_tiff", sourceExt = "JPG", targetExt = "TIFF",
            category = ConversionCategory.IMAGES, titleRu = "JPG → TIFF",
            descriptionRu = "Несжатый RGB TIFF для печати и архивов",
            engineLabel = "TIFF Writer", outputMime = "image/tiff",
            pickerMimeTypes = listOf("image/jpeg", "image/jpg")
        ),
        ConversionSpec(
            id = "jpg_to_ico", sourceExt = "JPG", targetExt = "ICO",
            category = ConversionCategory.IMAGES, titleRu = "JPG → ICO",
            descriptionRu = "Значок Windows 64×64 в формате ICO",
            engineLabel = "ICO Writer", outputMime = "image/x-icon",
            pickerMimeTypes = listOf("image/jpeg", "image/jpg")
        ),
        ConversionSpec(
            id = "png_to_jpg", sourceExt = "PNG", targetExt = "JPG",
            category = ConversionCategory.IMAGES, titleRu = "PNG → JPG",
            descriptionRu = "Сжатое изображение с настраиваемым качеством",
            engineLabel = "Bitmap", outputMime = "image/jpeg",
            pickerMimeTypes = listOf("image/png"), popular = true
        ),
        ConversionSpec(
            id = "png_to_webp", sourceExt = "PNG", targetExt = "WEBP",
            category = ConversionCategory.IMAGES, titleRu = "PNG → WEBP",
            descriptionRu = "Компактная альтернатива PNG с альфа-каналом",
            engineLabel = "Bitmap", outputMime = "image/webp",
            pickerMimeTypes = listOf("image/png")
        ),
        ConversionSpec(
            id = "png_to_bmp", sourceExt = "PNG", targetExt = "BMP",
            category = ConversionCategory.IMAGES, titleRu = "PNG → BMP",
            descriptionRu = "Чистый растровый BMP 24-бит без сжатия",
            engineLabel = "BMP Codec", outputMime = "image/bmp",
            pickerMimeTypes = listOf("image/png")
        ),
        ConversionSpec(
            id = "png_to_pdf", sourceExt = "PNG", targetExt = "PDF",
            category = ConversionCategory.IMAGES, titleRu = "PNG → PDF",
            descriptionRu = "Экспорт изображения в страницу PDF",
            engineLabel = "PDF Engine", outputMime = "application/pdf",
            pickerMimeTypes = listOf("image/png")
        ),
        ConversionSpec(
            id = "png_to_tiff", sourceExt = "PNG", targetExt = "TIFF",
            category = ConversionCategory.IMAGES, titleRu = "PNG → TIFF",
            descriptionRu = "Полиграфический RGB TIFF без потерь",
            engineLabel = "TIFF Writer", outputMime = "image/tiff",
            pickerMimeTypes = listOf("image/png")
        ),
        ConversionSpec(
            id = "png_to_ico", sourceExt = "PNG", targetExt = "ICO",
            category = ConversionCategory.IMAGES, titleRu = "PNG → ICO",
            descriptionRu = "Иконка сайта/Windows с сохранением пропорций",
            engineLabel = "ICO Writer", outputMime = "image/x-icon",
            pickerMimeTypes = listOf("image/png")
        ),
        ConversionSpec(
            id = "webp_to_jpg", sourceExt = "WEBP", targetExt = "JPG",
            category = ConversionCategory.IMAGES, titleRu = "WEBP → JPG",
            descriptionRu = "Универсальная совместимость со всеми программами",
            engineLabel = "Bitmap", outputMime = "image/jpeg",
            pickerMimeTypes = listOf("image/webp")
        ),
        ConversionSpec(
            id = "webp_to_png", sourceExt = "WEBP", targetExt = "PNG",
            category = ConversionCategory.IMAGES, titleRu = "WEBP → PNG",
            descriptionRu = "Перевод в PNG с сохранением прозрачности",
            engineLabel = "Bitmap", outputMime = "image/png",
            pickerMimeTypes = listOf("image/webp")
        ),
        ConversionSpec(
            id = "webp_to_pdf", sourceExt = "WEBP", targetExt = "PDF",
            category = ConversionCategory.IMAGES, titleRu = "WEBP → PDF",
            descriptionRu = "Создание PDF из картинки WebP",
            engineLabel = "PDF Engine", outputMime = "application/pdf",
            pickerMimeTypes = listOf("image/webp")
        ),
        ConversionSpec(
            id = "bmp_to_png", sourceExt = "BMP", targetExt = "PNG",
            category = ConversionCategory.IMAGES, titleRu = "BMP → PNG",
            descriptionRu = "Экономия места в 5–10 раз без потерь",
            engineLabel = "Bitmap", outputMime = "image/png",
            pickerMimeTypes = listOf("image/bmp", "image/x-ms-bmp")
        ),
        ConversionSpec(
            id = "bmp_to_jpg", sourceExt = "BMP", targetExt = "JPG",
            category = ConversionCategory.IMAGES, titleRu = "BMP → JPG",
            descriptionRu = "Сильное сжатие тяжёлого BMP-файла",
            engineLabel = "Bitmap", outputMime = "image/jpeg",
            pickerMimeTypes = listOf("image/bmp", "image/x-ms-bmp")
        ),
        ConversionSpec(
            id = "heic_to_jpg", sourceExt = "HEIC", targetExt = "JPG",
            category = ConversionCategory.IMAGES, titleRu = "HEIC → JPG",
            descriptionRu = "Открытие фото iPhone/HEIF в обычном JPG",
            engineLabel = "Bitmap", outputMime = "image/jpeg",
            pickerMimeTypes = listOf("image/heic", "image/heif", "image/*")
        ),
        ConversionSpec(
            id = "img_to_gray_png", sourceExt = "IMG", targetExt = "PNG",
            category = ConversionCategory.IMAGES, titleRu = "Фото → Ч/Б PNG",
            descriptionRu = "Преобразование любого фото в оттенки серого",
            engineLabel = "ColorMatrix", outputMime = "image/png",
            pickerMimeTypes = listOf("image/*")
        ),
        ConversionSpec(
            id = "img_to_svg", sourceExt = "IMG", targetExt = "SVG",
            category = ConversionCategory.IMAGES, titleRu = "Фото → SVG",
            descriptionRu = "Встраивание изображения в векторный SVG-контейнер",
            engineLabel = "SVG Embed", outputMime = "image/svg+xml",
            pickerMimeTypes = listOf("image/*")
        ),

        // ==================== АУДИО (14) ====================
        ConversionSpec(
            id = "mp3_to_wav", sourceExt = "MP3", targetExt = "WAV",
            category = ConversionCategory.AUDIO, titleRu = "MP3 → WAV",
            descriptionRu = "Декодирование в несжатый RIFF/WAVE PCM 16-бит",
            engineLabel = "MediaCodec", outputMime = "audio/wav",
            pickerMimeTypes = listOf("audio/mpeg", "audio/*"), popular = true
        ),
        ConversionSpec(
            id = "mp3_to_m4a", sourceExt = "MP3", targetExt = "M4A",
            category = ConversionCategory.AUDIO, titleRu = "MP3 → M4A",
            descriptionRu = "Перекодирование в современный AAC внутри MP4",
            engineLabel = "MediaCodec", outputMime = "audio/mp4",
            pickerMimeTypes = listOf("audio/mpeg", "audio/*")
        ),
        ConversionSpec(
            id = "mp3_to_aiff", sourceExt = "MP3", targetExt = "AIFF",
            category = ConversionCategory.AUDIO, titleRu = "MP3 → AIFF",
            descriptionRu = "Студийный PCM Big-Endian для Apple/Logic",
            engineLabel = "AIFF Writer", outputMime = "audio/aiff",
            pickerMimeTypes = listOf("audio/mpeg", "audio/*")
        ),
        ConversionSpec(
            id = "mp3_to_au", sourceExt = "MP3", targetExt = "AU",
            category = ConversionCategory.AUDIO, titleRu = "MP3 → AU",
            descriptionRu = "Классический аудиоформат Sun/Unix PCM",
            engineLabel = "AU Writer", outputMime = "audio/basic",
            pickerMimeTypes = listOf("audio/mpeg", "audio/*")
        ),
        ConversionSpec(
            id = "mp3_to_adpcm", sourceExt = "MP3", targetExt = "WAV",
            category = ConversionCategory.AUDIO, titleRu = "MP3 → ADPCM WAV",
            descriptionRu = "Компактное 4-битное IMA-ADPCM сжатие",
            engineLabel = "ADPCM Codec", outputMime = "audio/wav",
            pickerMimeTypes = listOf("audio/mpeg", "audio/*")
        ),
        ConversionSpec(
            id = "wav_to_m4a", sourceExt = "WAV", targetExt = "M4A",
            category = ConversionCategory.AUDIO, titleRu = "WAV → M4A",
            descriptionRu = "Сжатие несжатой записи в компактный AAC/M4A",
            engineLabel = "MediaCodec", outputMime = "audio/mp4",
            pickerMimeTypes = listOf("audio/wav", "audio/x-wav", "audio/*")
        ),
        ConversionSpec(
            id = "wav_to_aiff", sourceExt = "WAV", targetExt = "AIFF",
            category = ConversionCategory.AUDIO, titleRu = "WAV → AIFF",
            descriptionRu = "Конвертация без потерь из RIFF в AIFF",
            engineLabel = "AIFF Writer", outputMime = "audio/aiff",
            pickerMimeTypes = listOf("audio/wav", "audio/x-wav", "audio/*")
        ),
        ConversionSpec(
            id = "wav_to_pcm", sourceExt = "WAV", targetExt = "PCM",
            category = ConversionCategory.AUDIO, titleRu = "WAV → RAW PCM",
            descriptionRu = "Сырые сэмплы Signed 16-bit LE без заголовка",
            engineLabel = "PCM Dump", outputMime = "application/octet-stream",
            pickerMimeTypes = listOf("audio/wav", "audio/x-wav", "audio/*")
        ),
        ConversionSpec(
            id = "m4a_to_wav", sourceExt = "M4A", targetExt = "WAV",
            category = ConversionCategory.AUDIO, titleRu = "M4A → WAV",
            descriptionRu = "Разжатие AAC/M4A в студийный WAVE PCM",
            engineLabel = "MediaCodec", outputMime = "audio/wav",
            pickerMimeTypes = listOf("audio/mp4", "audio/m4a", "audio/*")
        ),
        ConversionSpec(
            id = "ogg_to_wav", sourceExt = "OGG", targetExt = "WAV",
            category = ConversionCategory.AUDIO, titleRu = "OGG → WAV",
            descriptionRu = "Декодирование Vorbis/Opus OGG в WAV",
            engineLabel = "MediaCodec", outputMime = "audio/wav",
            pickerMimeTypes = listOf("audio/ogg", "application/ogg", "audio/*")
        ),
        ConversionSpec(
            id = "ogg_to_m4a", sourceExt = "OGG", targetExt = "M4A",
            category = ConversionCategory.AUDIO, titleRu = "OGG → M4A",
            descriptionRu = "Перевод голосовых заметок OGG в AAC/M4A",
            engineLabel = "MediaCodec", outputMime = "audio/mp4",
            pickerMimeTypes = listOf("audio/ogg", "application/ogg", "audio/*")
        ),
        ConversionSpec(
            id = "flac_to_wav", sourceExt = "FLAC", targetExt = "WAV",
            category = ConversionCategory.AUDIO, titleRu = "FLAC → WAV",
            descriptionRu = "Распаковка FLAC без потерь в PCM WAV",
            engineLabel = "MediaCodec", outputMime = "audio/wav",
            pickerMimeTypes = listOf("audio/flac", "audio/*")
        ),
        ConversionSpec(
            id = "flac_to_m4a", sourceExt = "FLAC", targetExt = "M4A",
            category = ConversionCategory.AUDIO, titleRu = "FLAC → M4A",
            descriptionRu = "Уменьшение веса трека для смартфона",
            engineLabel = "MediaCodec", outputMime = "audio/mp4",
            pickerMimeTypes = listOf("audio/flac", "audio/*")
        ),
        ConversionSpec(
            id = "audio_to_waveform", sourceExt = "AUDIO", targetExt = "JSON",
            category = ConversionCategory.AUDIO, titleRu = "Аудио → Волноформа",
            descriptionRu = "Извлечение огибающей громкости RMS в JSON",
            engineLabel = "RMS Analyzer", outputMime = "application/json",
            pickerMimeTypes = listOf("audio/*")
        ),

        // ==================== ВИДЕО (12) ====================
        ConversionSpec(
            id = "mp4_to_m4a", sourceExt = "MP4", targetExt = "M4A",
            category = ConversionCategory.VIDEO, titleRu = "MP4 → M4A (Аудио)",
            descriptionRu = "Мгновенное извлечение аудиодорожки без потерь",
            engineLabel = "MediaMuxer", outputMime = "audio/mp4",
            pickerMimeTypes = listOf("video/*"), popular = true
        ),
        ConversionSpec(
            id = "mp4_to_wav", sourceExt = "MP4", targetExt = "WAV",
            category = ConversionCategory.VIDEO, titleRu = "MP4 → WAV",
            descriptionRu = "Извлечение звука из видео в несжатый WAV",
            engineLabel = "MediaCodec", outputMime = "audio/wav",
            pickerMimeTypes = listOf("video/*")
        ),
        ConversionSpec(
            id = "mp4_to_aiff", sourceExt = "MP4", targetExt = "AIFF",
            category = ConversionCategory.VIDEO, titleRu = "MP4 → AIFF",
            descriptionRu = "Извлечение звуковой дорожки в формат AIFF",
            engineLabel = "MediaCodec", outputMime = "audio/aiff",
            pickerMimeTypes = listOf("video/*")
        ),
        ConversionSpec(
            id = "mp4_to_gif", sourceExt = "MP4", targetExt = "GIF",
            category = ConversionCategory.VIDEO, titleRu = "MP4 → GIF",
            descriptionRu = "Анимированная GIF-гифка прямо на устройстве",
            engineLabel = "GIF89a Encoder", outputMime = "image/gif",
            pickerMimeTypes = listOf("video/*"), popular = true
        ),
        ConversionSpec(
            id = "mp4_mute", sourceExt = "MP4", targetExt = "MP4",
            category = ConversionCategory.VIDEO, titleRu = "MP4 → Без звука",
            descriptionRu = "Быстрое удаление аудиодорожки без пересжатия",
            engineLabel = "MediaMuxer", outputMime = "video/mp4",
            pickerMimeTypes = listOf("video/*")
        ),
        ConversionSpec(
            id = "mov_to_mp4", sourceExt = "MOV", targetExt = "MP4",
            category = ConversionCategory.VIDEO, titleRu = "MOV → MP4",
            descriptionRu = "Перепаковка контейнера без потери качества",
            engineLabel = "MediaMuxer", outputMime = "video/mp4",
            pickerMimeTypes = listOf("video/quicktime", "video/*")
        ),
        ConversionSpec(
            id = "mkv_to_mp4", sourceExt = "MKV", targetExt = "MP4",
            category = ConversionCategory.VIDEO, titleRu = "MKV → MP4",
            descriptionRu = "Копирование совместимых потоков в MP4",
            engineLabel = "MediaMuxer", outputMime = "video/mp4",
            pickerMimeTypes = listOf("video/x-matroska", "video/*")
        ),
        ConversionSpec(
            id = "3gp_to_mp4", sourceExt = "3GP", targetExt = "MP4",
            category = ConversionCategory.VIDEO, titleRu = "3GP → MP4",
            descriptionRu = "Перенос старого видео 3GP в контейнер MP4",
            engineLabel = "MediaMuxer", outputMime = "video/mp4",
            pickerMimeTypes = listOf("video/3gpp", "video/*")
        ),
        ConversionSpec(
            id = "video_to_png", sourceExt = "MP4", targetExt = "PNG",
            category = ConversionCategory.VIDEO, titleRu = "Видео → PNG кадр",
            descriptionRu = "Захват ключевого кадра в полном разрешении",
            engineLabel = "Frame Grabber", outputMime = "image/png",
            pickerMimeTypes = listOf("video/*")
        ),
        ConversionSpec(
            id = "video_to_jpg", sourceExt = "MP4", targetExt = "JPG",
            category = ConversionCategory.VIDEO, titleRu = "Видео → JPG кадр",
            descriptionRu = "Создание превью-обложки из видеофайла",
            engineLabel = "Frame Grabber", outputMime = "image/jpeg",
            pickerMimeTypes = listOf("video/*")
        ),
        ConversionSpec(
            id = "video_to_webp", sourceExt = "MP4", targetExt = "WEBP",
            category = ConversionCategory.VIDEO, titleRu = "Видео → WEBP кадр",
            descriptionRu = "Компактный снимок ключевого кадра видео",
            engineLabel = "Frame Grabber", outputMime = "image/webp",
            pickerMimeTypes = listOf("video/*")
        ),
        ConversionSpec(
            id = "video_to_sheet", sourceExt = "MP4", targetExt = "JPG",
            category = ConversionCategory.VIDEO, titleRu = "Видео → Раскадровка",
            descriptionRu = "Сетка 3×2 из 6 равномерных кадров ролика",
            engineLabel = "Canvas Grid", outputMime = "image/jpeg",
            pickerMimeTypes = listOf("video/*")
        ),

        // ==================== ДОКУМЕНТЫ И СУБТИТРЫ (14) ====================
        ConversionSpec(
            id = "txt_to_pdf", sourceExt = "TXT", targetExt = "PDF",
            category = ConversionCategory.DOCUMENTS, titleRu = "TXT → PDF",
            descriptionRu = "Многостраничный PDF с разбивкой по A4/Letter",
            engineLabel = "PDF Engine", outputMime = "application/pdf",
            pickerMimeTypes = listOf("text/plain", "text/*"), popular = true
        ),
        ConversionSpec(
            id = "txt_to_html", sourceExt = "TXT", targetExt = "HTML",
            category = ConversionCategory.DOCUMENTS, titleRu = "TXT → HTML",
            descriptionRu = "Оформленная веб-страница HTML5 с тёмной темой",
            engineLabel = "HTML Writer", outputMime = "text/html",
            pickerMimeTypes = listOf("text/plain", "text/*")
        ),
        ConversionSpec(
            id = "txt_to_md", sourceExt = "TXT", targetExt = "MD",
            category = ConversionCategory.DOCUMENTS, titleRu = "TXT → Markdown",
            descriptionRu = "Структурирование абзацев и заголовков в MD",
            engineLabel = "Text Engine", outputMime = "text/markdown",
            pickerMimeTypes = listOf("text/plain", "text/*")
        ),
        ConversionSpec(
            id = "md_to_html", sourceExt = "MD", targetExt = "HTML",
            category = ConversionCategory.DOCUMENTS, titleRu = "MD → HTML",
            descriptionRu = "Разбор заголовков, списков, ссылок и кода",
            engineLabel = "MD Parser", outputMime = "text/html",
            pickerMimeTypes = listOf("text/markdown", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "md_to_pdf", sourceExt = "MD", targetExt = "PDF",
            category = ConversionCategory.DOCUMENTS, titleRu = "MD → PDF",
            descriptionRu = "Вёрстка Markdown-документа в PDF-страницы",
            engineLabel = "PDF Engine", outputMime = "application/pdf",
            pickerMimeTypes = listOf("text/markdown", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "md_to_txt", sourceExt = "MD", targetExt = "TXT",
            category = ConversionCategory.DOCUMENTS, titleRu = "MD → TXT",
            descriptionRu = "Очистка текста от служебных символов разметки",
            engineLabel = "MD Parser", outputMime = "text/plain",
            pickerMimeTypes = listOf("text/markdown", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "html_to_txt", sourceExt = "HTML", targetExt = "TXT",
            category = ConversionCategory.DOCUMENTS, titleRu = "HTML → TXT",
            descriptionRu = "Удаление тегов и декодирование HTML-сущностей",
            engineLabel = "HTML Parser", outputMime = "text/plain",
            pickerMimeTypes = listOf("text/html", "text/*")
        ),
        ConversionSpec(
            id = "html_to_md", sourceExt = "HTML", targetExt = "MD",
            category = ConversionCategory.DOCUMENTS, titleRu = "HTML → Markdown",
            descriptionRu = "Преобразование заголовков, ссылок и списков",
            engineLabel = "HTML Parser", outputMime = "text/markdown",
            pickerMimeTypes = listOf("text/html", "text/*")
        ),
        ConversionSpec(
            id = "html_to_pdf", sourceExt = "HTML", targetExt = "PDF",
            category = ConversionCategory.DOCUMENTS, titleRu = "HTML → PDF",
            descriptionRu = "Извлечение текста страницы в формат PDF",
            engineLabel = "PDF Engine", outputMime = "application/pdf",
            pickerMimeTypes = listOf("text/html", "text/*")
        ),
        ConversionSpec(
            id = "pdf_to_png", sourceExt = "PDF", targetExt = "PNG",
            category = ConversionCategory.DOCUMENTS, titleRu = "PDF → PNG",
            descriptionRu = "Рендеринг первой страницы PDF в чёткий PNG",
            engineLabel = "PdfRenderer", outputMime = "image/png",
            pickerMimeTypes = listOf("application/pdf"), popular = true
        ),
        ConversionSpec(
            id = "pdf_to_jpg", sourceExt = "PDF", targetExt = "JPG",
            category = ConversionCategory.DOCUMENTS, titleRu = "PDF → JPG",
            descriptionRu = "Конвертация страницы PDF в фото JPG",
            engineLabel = "PdfRenderer", outputMime = "image/jpeg",
            pickerMimeTypes = listOf("application/pdf")
        ),
        ConversionSpec(
            id = "pdf_to_webp", sourceExt = "PDF", targetExt = "WEBP",
            category = ConversionCategory.DOCUMENTS, titleRu = "PDF → WEBP",
            descriptionRu = "Компактное изображение страницы документа",
            engineLabel = "PdfRenderer", outputMime = "image/webp",
            pickerMimeTypes = listOf("application/pdf")
        ),
        ConversionSpec(
            id = "srt_to_vtt", sourceExt = "SRT", targetExt = "VTT",
            category = ConversionCategory.DOCUMENTS, titleRu = "SRT → VTT",
            descriptionRu = "Перевод субтитров SubRip в веб-формат WebVTT",
            engineLabel = "Subtitle Engine", outputMime = "text/vtt",
            pickerMimeTypes = listOf("application/x-subrip", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "vtt_to_srt", sourceExt = "VTT", targetExt = "SRT",
            category = ConversionCategory.DOCUMENTS, titleRu = "VTT → SRT",
            descriptionRu = "Перевод субтитров WebVTT в SubRip для плееров",
            engineLabel = "Subtitle Engine", outputMime = "application/x-subrip",
            pickerMimeTypes = listOf("text/vtt", "text/plain", "*/*")
        ),

        // ==================== ДАННЫЕ И КОД (12) ====================
        ConversionSpec(
            id = "json_to_csv", sourceExt = "JSON", targetExt = "CSV",
            category = ConversionCategory.DATA, titleRu = "JSON → CSV",
            descriptionRu = "Таблица CSV (RFC-4180) из массива объектов JSON",
            engineLabel = "JSON Engine", outputMime = "text/csv",
            pickerMimeTypes = listOf("application/json", "text/plain", "*/*"), popular = true
        ),
        ConversionSpec(
            id = "json_to_xml", sourceExt = "JSON", targetExt = "XML",
            category = ConversionCategory.DATA, titleRu = "JSON → XML",
            descriptionRu = "Генерация валидного XML-дерева с экранированием",
            engineLabel = "JSON Engine", outputMime = "application/xml",
            pickerMimeTypes = listOf("application/json", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "json_to_yaml", sourceExt = "JSON", targetExt = "YAML",
            category = ConversionCategory.DATA, titleRu = "JSON → YAML",
            descriptionRu = "Читаемая YAML-конфигурация с отступами",
            engineLabel = "YAML Writer", outputMime = "text/yaml",
            pickerMimeTypes = listOf("application/json", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "json_to_pretty", sourceExt = "JSON", targetExt = "JSON",
            category = ConversionCategory.DATA, titleRu = "JSON → Формат",
            descriptionRu = "Красивое форматирование и проверка синтаксиса",
            engineLabel = "JSON Engine", outputMime = "application/json",
            pickerMimeTypes = listOf("application/json", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "csv_to_json", sourceExt = "CSV", targetExt = "JSON",
            category = ConversionCategory.DATA, titleRu = "CSV → JSON",
            descriptionRu = "Парсинг таблицы с учётом кавычек и разделителей",
            engineLabel = "RFC-4180", outputMime = "application/json",
            pickerMimeTypes = listOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "csv_to_xml", sourceExt = "CSV", targetExt = "XML",
            category = ConversionCategory.DATA, titleRu = "CSV → XML",
            descriptionRu = "Экспорт строк таблицы в XML-записи",
            engineLabel = "RFC-4180", outputMime = "application/xml",
            pickerMimeTypes = listOf("text/csv", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "csv_to_tsv", sourceExt = "CSV", targetExt = "TSV",
            category = ConversionCategory.DATA, titleRu = "CSV → TSV",
            descriptionRu = "Замена разделителей на табуляцию для Excel/SQL",
            engineLabel = "RFC-4180", outputMime = "text/tab-separated-values",
            pickerMimeTypes = listOf("text/csv", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "csv_to_html", sourceExt = "CSV", targetExt = "HTML",
            category = ConversionCategory.DATA, titleRu = "CSV → HTML таблица",
            descriptionRu = "Адаптивная таблица HTML с тёмным стилем",
            engineLabel = "HTML Writer", outputMime = "text/html",
            pickerMimeTypes = listOf("text/csv", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "xml_to_json", sourceExt = "XML", targetExt = "JSON",
            category = ConversionCategory.DATA, titleRu = "XML → JSON",
            descriptionRu = "Разбор XML через системный XmlPullParser",
            engineLabel = "XmlPullParser", outputMime = "application/json",
            pickerMimeTypes = listOf("application/xml", "text/xml", "text/plain", "*/*")
        ),
        ConversionSpec(
            id = "any_to_base64", sourceExt = "FILE", targetExt = "B64",
            category = ConversionCategory.DATA, titleRu = "Файл → Base64",
            descriptionRu = "Кодирование любого файла в строку Base64",
            engineLabel = "Base64", outputMime = "text/plain",
            pickerMimeTypes = listOf("*/*")
        ),
        ConversionSpec(
            id = "base64_to_bin", sourceExt = "B64", targetExt = "BIN",
            category = ConversionCategory.DATA, titleRu = "Base64 → Файл",
            descriptionRu = "Декодирование Base64 обратно в бинарные данные",
            engineLabel = "Base64", outputMime = "application/octet-stream",
            pickerMimeTypes = listOf("text/plain", "*/*")
        ),
        ConversionSpec(
            id = "any_to_sha256", sourceExt = "FILE", targetExt = "TXT",
            category = ConversionCategory.DATA, titleRu = "Файл → SHA-256 / MD5",
            descriptionRu = "Отчёт контрольных сумм для проверки целостности",
            engineLabel = "MessageDigest", outputMime = "text/plain",
            pickerMimeTypes = listOf("*/*")
        ),

        // ==================== АРХИВЫ И СЖАТИЕ (8) ====================
        ConversionSpec(
            id = "any_to_zip", sourceExt = "FILE", targetExt = "ZIP",
            category = ConversionCategory.ARCHIVES, titleRu = "Файл → ZIP",
            descriptionRu = "Быстрое сжатие одного или пакета файлов в ZIP",
            engineLabel = "Deflate ZIP", outputMime = "application/zip",
            pickerMimeTypes = listOf("*/*"), popular = true
        ),
        ConversionSpec(
            id = "any_to_gz", sourceExt = "FILE", targetExt = "GZ",
            category = ConversionCategory.ARCHIVES, titleRu = "Файл → GZIP (.gz)",
            descriptionRu = "Потоковое сжатие GZIP для логов и резервных копий",
            engineLabel = "GZIP", outputMime = "application/gzip",
            pickerMimeTypes = listOf("*/*")
        ),
        ConversionSpec(
            id = "gz_extract", sourceExt = "GZ", targetExt = "FILE",
            category = ConversionCategory.ARCHIVES, titleRu = "GZIP → Распаковать",
            descriptionRu = "Распаковка архива .gz в исходный файл",
            engineLabel = "GZIP", outputMime = "application/octet-stream",
            pickerMimeTypes = listOf("application/gzip", "application/x-gzip", "*/*")
        ),
        ConversionSpec(
            id = "any_to_tar", sourceExt = "FILE", targetExt = "TAR",
            category = ConversionCategory.ARCHIVES, titleRu = "Файл → TAR",
            descriptionRu = "Контейнер POSIX UStar без сжатия",
            engineLabel = "TAR Writer", outputMime = "application/x-tar",
            pickerMimeTypes = listOf("*/*")
        ),
        ConversionSpec(
            id = "any_to_tgz", sourceExt = "FILE", targetExt = "TGZ",
            category = ConversionCategory.ARCHIVES, titleRu = "Файл → TAR.GZ",
            descriptionRu = "Стандартный Linux-архив TAR + GZIP",
            engineLabel = "TAR + GZIP", outputMime = "application/gzip",
            pickerMimeTypes = listOf("*/*")
        ),
        ConversionSpec(
            id = "zip_to_tar", sourceExt = "ZIP", targetExt = "TAR",
            category = ConversionCategory.ARCHIVES, titleRu = "ZIP → TAR",
            descriptionRu = "Перепаковка записей из ZIP в формат TAR",
            engineLabel = "Archive Bridge", outputMime = "application/x-tar",
            pickerMimeTypes = listOf("application/zip", "*/*")
        ),
        ConversionSpec(
            id = "tar_to_zip", sourceExt = "TAR", targetExt = "ZIP",
            category = ConversionCategory.ARCHIVES, titleRu = "TAR → ZIP",
            descriptionRu = "Преобразование TAR-архива в универсальный ZIP",
            engineLabel = "Archive Bridge", outputMime = "application/zip",
            pickerMimeTypes = listOf("application/x-tar", "*/*")
        ),
        ConversionSpec(
            id = "any_to_zlib", sourceExt = "FILE", targetExt = "ZLIB",
            category = ConversionCategory.ARCHIVES, titleRu = "Файл → ZLIB",
            descriptionRu = "Бинарное сжатие потоком RFC-1950 Deflate",
            engineLabel = "Deflater", outputMime = "application/octet-stream",
            pickerMimeTypes = listOf("*/*")
        )
    )

    private val byId = all.associateBy { it.id }

    fun findById(id: String): ConversionSpec? = byId[id]

    fun countByCategory(category: ConversionCategory): Int =
        all.count { it.category == category }

    fun popular(): List<ConversionSpec> = all.filter { it.popular }

    fun suggestSpecForFile(ext: String, mimeType: String?): ConversionSpec {
        val e = ext.lowercase()
        val m = mimeType.orEmpty().lowercase()
        return when {
            e in listOf("jpg", "jpeg") -> byId["jpg_to_webp"]!!
            e == "png" -> byId["png_to_webp"]!!
            e == "webp" -> byId["webp_to_png"]!!
            e == "bmp" -> byId["bmp_to_png"]!!
            e in listOf("heic", "heif") -> byId["heic_to_jpg"]!!
            e == "mp3" -> byId["mp3_to_wav"]!!
            e == "wav" -> byId["wav_to_m4a"]!!
            e in listOf("m4a", "aac") -> byId["m4a_to_wav"]!!
            e in listOf("ogg", "opus") -> byId["ogg_to_wav"]!!
            e == "flac" -> byId["flac_to_wav"]!!
            e == "mp4" -> byId["mp4_to_m4a"]!!
            e == "mov" -> byId["mov_to_mp4"]!!
            e == "mkv" -> byId["mkv_to_mp4"]!!
            e == "3gp" -> byId["3gp_to_mp4"]!!
            e == "pdf" -> byId["pdf_to_png"]!!
            e == "txt" -> byId["txt_to_pdf"]!!
            e in listOf("md", "markdown") -> byId["md_to_html"]!!
            e in listOf("html", "htm") -> byId["html_to_txt"]!!
            e == "srt" -> byId["srt_to_vtt"]!!
            e == "vtt" -> byId["vtt_to_srt"]!!
            e == "json" -> byId["json_to_csv"]!!
            e == "csv" -> byId["csv_to_json"]!!
            e == "xml" -> byId["xml_to_json"]!!
            e == "gz" -> byId["gz_extract"]!!
            e == "zip" -> byId["zip_to_tar"]!!
            e == "tar" -> byId["tar_to_zip"]!!
            m.startsWith("image/") -> byId["jpg_to_webp"]!!
            m.startsWith("audio/") -> byId["mp3_to_wav"]!!
            m.startsWith("video/") -> byId["mp4_to_m4a"]!!
            else -> byId["any_to_zip"]!!
        }
    }

    fun compatibleSpecsFor(ext: String, mimeType: String?): List<ConversionSpec> {
        val e = ext.lowercase()
        val m = mimeType.orEmpty().lowercase()
        val cat = when {
            e in listOf("jpg", "jpeg", "png", "webp", "bmp", "gif", "heic", "heif") || m.startsWith("image/") ->
                ConversionCategory.IMAGES
            e in listOf("mp3", "wav", "m4a", "aac", "ogg", "opus", "flac", "amr") || m.startsWith("audio/") ->
                ConversionCategory.AUDIO
            e in listOf("mp4", "mov", "mkv", "webm", "3gp", "m4v", "avi") || m.startsWith("video/") ->
                ConversionCategory.VIDEO
            e in listOf("txt", "md", "markdown", "html", "htm", "pdf", "srt", "vtt") ->
                ConversionCategory.DOCUMENTS
            e in listOf("json", "csv", "xml", "tsv", "b64") ->
                ConversionCategory.DATA
            e in listOf("zip", "tar", "gz", "tgz", "zlib") ->
                ConversionCategory.ARCHIVES
            else -> null
        }
        val primary = if (cat != null) all.filter { it.category == cat } else emptyList()
        val universal = all.filter { it.sourceExt == "FILE" }
        return (primary + universal).distinctBy { it.id }
    }
}
