package com.example.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FormatAlignLeft
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LayersClear
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShortText
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.ViewCarousel

object ToolIds {
    // AI & Student Tools
    const val AI_CHAT = "ai_chat"
    const val STUDENT_MODE = "student_mode"
    const val STUDY_ANALYZER = "study_analyzer"
    const val DEGREE_ANALYST = "degree_analyst"
    const val ESSAY_HELPER = "essay_helper"
    const val CONCEPT_SHEET = "concept_sheet"
    const val AI_IMAGE_GEN = "ai_image_gen"
    const val AI_WRITING = "ai_writing"
    const val AI_SUMMARIZER = "ai_summarizer"
    const val AI_TRANSLATOR = "ai_translator"
    const val AI_CAPTION = "ai_caption"
    const val AI_PROMPT = "ai_prompt"
    const val AI_CODE = "ai_code"

    // Media Tools
    const val IMAGE_COMPRESSOR = "image_compressor"
    const val IMAGE_RESIZER = "image_resizer"
    const val IMAGE_CONVERTER = "image_converter"
    const val BG_REMOVER = "bg_remover"
    const val VIDEO_COMPRESSOR = "video_compressor"
    const val AUDIO_CONVERTER = "audio_converter"
    const val MP3_CONVERTER = "mp3_converter"
    const val VIDEO_TO_MP3 = "video_to_mp3"
    const val AUDIO_TRIMMER = "audio_trimmer"
    const val VIDEO_TRIMMER = "video_trimmer"
    const val THUMBNAIL_MAKER = "thumbnail_maker"
    const val THUMBNAIL_DOWNLOADER = "thumbnail_downloader"

    // Creator Tools
    const val YT_TITLE = "yt_title"
    const val YT_DESCRIPTION = "yt_description"
    const val SEO_TAGS = "seo_tags"
    const val HASHTAG_GEN = "hashtag_gen"
    const val LYRICS_FORMATTER = "lyrics_formatter"
    const val SRT_GENERATOR = "srt_generator"
    const val VOICEOVER_SCRIPT = "voiceover_script"
    const val THUMBNAIL_TEXT = "thumbnail_text"

    // Productivity Tools
    const val PDF_TOOLS = "pdf_tools"
    const val QR_GENERATOR = "qr_generator"
    const val TEXT_COUNTER = "text_counter"
    const val WORD_COUNTER = "word_counter"
    const val PASSWORD_GEN = "password_gen"
    const val NOTES = "notes"
    const val CALCULATOR = "calculator"
    const val UNIT_CONVERTER = "unit_converter"
}

object ToolCatalog {

    val allTools: List<ToolDefinition> = listOf(
        // B. AI Tools
        ToolDefinition(
            id = ToolIds.AI_CHAT,
            name = "AI Chat",
            shortDescription = "Streaming conversational assistant with history",
            category = ToolCategory.AI,
            icon = Icons.Outlined.SmartToy,
            isQuickAction = true,
            keywords = listOf("assistant", "gemini", "chat", "ask", "llm")
        ),
        ToolDefinition(
            id = ToolIds.STUDENT_MODE,
            name = "Student Mode",
            shortDescription = "Department study analyzer, question bank & exam answers",
            category = ToolCategory.STUDENT,
            icon = Icons.Outlined.School,
            isQuickAction = true,
            keywords = listOf(
                "student", "mode", "degree", "department", "study", "material",
                "question bank", "exam", "answers", "college", "university", "syllabus"
            )
        ),
        ToolDefinition(
            id = ToolIds.STUDY_ANALYZER,
            name = "Study Analyzer",
            shortDescription = "Capture or paste notes for key points & exam questions",
            category = ToolCategory.STUDENT,
            icon = Icons.Outlined.Summarize,
            isQuickAction = true,
            keywords = listOf(
                "study", "analyzer", "notes", "camera", "scan", "summary",
                "key points", "exam questions", "highlight", "revision", "student"
            )
        ),
        ToolDefinition(
            id = ToolIds.DEGREE_ANALYST,
            name = "Degree Question Analyst",
            shortDescription = "Department-wise exam question breakdown & answers",
            category = ToolCategory.STUDENT,
            icon = Icons.Outlined.School,
            isQuickAction = false,
            keywords = listOf(
                "degree", "student", "college", "university", "department", "exam",
                "question", "paper", "analyst", "answers", "btech", "bsc", "bcom",
                "ba", "bba", "bca", "semester", "syllabus", "study", "marks"
            )
        ),
        ToolDefinition(
            id = ToolIds.ESSAY_HELPER,
            name = "Essay & Lab Helper",
            shortDescription = "Academic outlines, thesis builders & lab reports",
            category = ToolCategory.STUDENT,
            icon = Icons.Outlined.EditNote,
            keywords = listOf("essay", "report", "lab", "thesis", "academic", "student")
        ),
        ToolDefinition(
            id = ToolIds.CONCEPT_SHEET,
            name = "Formula & Concept Sheet",
            shortDescription = "Exam cheat sheets, definitions & mnemonics",
            category = ToolCategory.STUDENT,
            icon = Icons.Outlined.Summarize,
            keywords = listOf("formula", "concept", "cheat sheet", "revision", "exam", "student")
        ),
        ToolDefinition(
            id = ToolIds.AI_IMAGE_GEN,
            name = "AI Image Generator",
            shortDescription = "Generate crisp artwork from text prompts",
            category = ToolCategory.AI,
            icon = Icons.Outlined.AutoAwesome,
            isQuickAction = true,
            keywords = listOf("image", "art", "generate", "picture", "draw")
        ),
        ToolDefinition(
            id = ToolIds.AI_WRITING,
            name = "AI Writing Assistant",
            shortDescription = "Draft, rewrite, and polish emails or essays",
            category = ToolCategory.AI,
            icon = Icons.Outlined.EditNote,
            keywords = listOf("write", "email", "blog", "grammar", "rewrite")
        ),
        ToolDefinition(
            id = ToolIds.AI_SUMMARIZER,
            name = "AI Summarizer",
            shortDescription = "Distill long articles into crisp key takeaways",
            category = ToolCategory.AI,
            icon = Icons.Outlined.Summarize,
            keywords = listOf("summary", "tldr", "bullets", "condense")
        ),
        ToolDefinition(
            id = ToolIds.AI_TRANSLATOR,
            name = "AI Translator",
            shortDescription = "Natural multi-language translation with tone",
            category = ToolCategory.AI,
            icon = Icons.Outlined.Translate,
            keywords = listOf("language", "translate", "hindi", "telugu", "spanish")
        ),
        ToolDefinition(
            id = ToolIds.AI_CAPTION,
            name = "AI Caption Generator",
            shortDescription = "Engaging captions for Instagram, X & LinkedIn",
            category = ToolCategory.AI,
            icon = Icons.Outlined.ClosedCaption,
            keywords = listOf("social", "instagram", "post", "caption")
        ),
        ToolDefinition(
            id = ToolIds.AI_PROMPT,
            name = "AI Prompt Generator",
            shortDescription = "Upgrade brief ideas into structured prompts",
            category = ToolCategory.AI,
            icon = Icons.Outlined.AutoFixHigh,
            keywords = listOf("prompt", "engineering", "chatgpt", "midjourney")
        ),
        ToolDefinition(
            id = ToolIds.AI_CODE,
            name = "AI Code Assistant",
            shortDescription = "Generate, debug, and explain code cleanly",
            category = ToolCategory.AI,
            icon = Icons.Outlined.Code,
            keywords = listOf("kotlin", "python", "debug", "refactor", "programming")
        ),

        // C. Media Tools
        ToolDefinition(
            id = ToolIds.THUMBNAIL_MAKER,
            name = "Thumbnail Maker",
            shortDescription = "Design 16:9, 1:1 & 9:16 thumbnails with AI",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.ViewCarousel,
            isQuickAction = true,
            keywords = listOf("youtube", "cover", "banner", "design", "thumbnail")
        ),
        ToolDefinition(
            id = ToolIds.BG_REMOVER,
            name = "Background Remover",
            shortDescription = "Isolate subjects with AI or instant cutout",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.LayersClear,
            isQuickAction = true,
            keywords = listOf("cutout", "transparent", "png", "erase", "background")
        ),
        ToolDefinition(
            id = ToolIds.IMAGE_COMPRESSOR,
            name = "Image Compressor",
            shortDescription = "Shrink image file sizes with quality preview",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.Compress,
            keywords = listOf("compress", "reduce", "size", "jpeg", "optimize")
        ),
        ToolDefinition(
            id = ToolIds.IMAGE_RESIZER,
            name = "Image Resizer",
            shortDescription = "Resize dimensions precisely with aspect lock",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.AspectRatio,
            keywords = listOf("resize", "dimensions", "width", "height", "scale")
        ),
        ToolDefinition(
            id = ToolIds.IMAGE_CONVERTER,
            name = "Image Converter",
            shortDescription = "Convert photos between PNG, JPEG & WebP",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.Image,
            keywords = listOf("convert", "png", "jpg", "webp", "format")
        ),
        ToolDefinition(
            id = ToolIds.VIDEO_COMPRESSOR,
            name = "Video Compressor",
            shortDescription = "Reduce video size on-device with Media3",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.VideoFile,
            keywords = listOf("video", "compress", "mp4", "shrink")
        ),
        ToolDefinition(
            id = ToolIds.AUDIO_CONVERTER,
            name = "Audio Converter",
            shortDescription = "Transcode audio tracks into clean M4A/AAC",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.AudioFile,
            keywords = listOf("audio", "convert", "aac", "m4a")
        ),
        ToolDefinition(
            id = ToolIds.MP3_CONVERTER,
            name = "MP3 Converter",
            shortDescription = "Convert audio or video files to portable audio",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.MusicNote,
            keywords = listOf("mp3", "sound", "music", "convert")
        ),
        ToolDefinition(
            id = ToolIds.VIDEO_TO_MP3,
            name = "Video to MP3",
            shortDescription = "Extract clean audio track from any video",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.GraphicEq,
            keywords = listOf("extract", "video", "audio", "mp3")
        ),
        ToolDefinition(
            id = ToolIds.AUDIO_TRIMMER,
            name = "Audio Trimmer",
            shortDescription = "Cut exact start and end audio segments",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.ContentCut,
            keywords = listOf("trim", "cut", "ringtone", "clip", "audio")
        ),
        ToolDefinition(
            id = ToolIds.VIDEO_TRIMMER,
            name = "Video Trimmer",
            shortDescription = "Trim video clips cleanly on-device",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.Movie,
            keywords = listOf("trim", "cut", "clip", "video", "shorts")
        ),
        ToolDefinition(
            id = ToolIds.THUMBNAIL_DOWNLOADER,
            name = "Thumbnail Downloader",
            shortDescription = "Fetch HD thumbnails from any YouTube link",
            category = ToolCategory.MEDIA,
            icon = Icons.Outlined.Download,
            keywords = listOf("youtube", "download", "thumbnail", "hd")
        ),

        // D. Creator Tools
        ToolDefinition(
            id = ToolIds.YT_TITLE,
            name = "YouTube Title Generator",
            shortDescription = "High-CTR video titles tailored to your niche",
            category = ToolCategory.CREATOR,
            icon = Icons.Outlined.Title,
            keywords = listOf("youtube", "title", "ctr", "video", "hooks")
        ),
        ToolDefinition(
            id = ToolIds.YT_DESCRIPTION,
            name = "YouTube Description Generator",
            shortDescription = "SEO-ready descriptions with chapter outlines",
            category = ToolCategory.CREATOR,
            icon = Icons.Outlined.Description,
            keywords = listOf("youtube", "description", "seo", "chapters")
        ),
        ToolDefinition(
            id = ToolIds.SEO_TAGS,
            name = "SEO Tags Generator",
            shortDescription = "Keyword-rich tags tuned to 500-char limits",
            category = ToolCategory.CREATOR,
            icon = Icons.Outlined.Sell,
            keywords = listOf("seo", "tags", "keywords", "ranking")
        ),
        ToolDefinition(
            id = ToolIds.HASHTAG_GEN,
            name = "Hashtag Generator",
            shortDescription = "Balanced reach and niche hashtag clusters",
            category = ToolCategory.CREATOR,
            icon = Icons.Outlined.Tag,
            keywords = listOf("hashtag", "instagram", "shorts", "reels")
        ),
        ToolDefinition(
            id = ToolIds.LYRICS_FORMATTER,
            name = "Lyrics Formatter",
            shortDescription = "Clean spacing, verse markers & AI polish",
            category = ToolCategory.CREATOR,
            icon = Icons.Outlined.FormatAlignLeft,
            keywords = listOf("lyrics", "song", "verse", "chorus", "format")
        ),
        ToolDefinition(
            id = ToolIds.SRT_GENERATOR,
            name = "SRT Subtitle Generator",
            shortDescription = "Build timed .srt subtitle files from scripts",
            category = ToolCategory.CREATOR,
            icon = Icons.Outlined.Subtitles,
            keywords = listOf("srt", "subtitles", "captions", "timestamps")
        ),
        ToolDefinition(
            id = ToolIds.VOICEOVER_SCRIPT,
            name = "Voice-over Script Generator",
            shortDescription = "Paced narration scripts with delivery cues",
            category = ToolCategory.CREATOR,
            icon = Icons.Outlined.RecordVoiceOver,
            keywords = listOf("voiceover", "narration", "script", "reel")
        ),
        ToolDefinition(
            id = ToolIds.THUMBNAIL_TEXT,
            name = "Thumbnail Text Generator",
            shortDescription = "Punchy 2–4 word visual hooks for thumbnails",
            category = ToolCategory.CREATOR,
            icon = Icons.Outlined.Mic,
            keywords = listOf("thumbnail", "hook", "text", "overlay")
        ),

        // E. Productivity Tools
        ToolDefinition(
            id = ToolIds.PDF_TOOLS,
            name = "PDF Tools",
            shortDescription = "Images to PDF, Text to PDF & Page Viewer",
            category = ToolCategory.PRODUCTIVITY,
            icon = Icons.Outlined.PictureAsPdf,
            keywords = listOf("pdf", "document", "export", "scan", "viewer")
        ),
        ToolDefinition(
            id = ToolIds.QR_GENERATOR,
            name = "QR Code Generator",
            shortDescription = "Create custom QR codes for links & Wi-Fi",
            category = ToolCategory.PRODUCTIVITY,
            icon = Icons.Outlined.QrCode2,
            keywords = listOf("qr", "barcode", "wifi", "link")
        ),
        ToolDefinition(
            id = ToolIds.TEXT_COUNTER,
            name = "Text Counter",
            shortDescription = "Characters, lines, keywords & case transforms",
            category = ToolCategory.PRODUCTIVITY,
            icon = Icons.Outlined.TextFields,
            keywords = listOf("characters", "count", "uppercase", "lowercase")
        ),
        ToolDefinition(
            id = ToolIds.WORD_COUNTER,
            name = "Word Counter",
            shortDescription = "Word goal tracker, read time & vocabulary stats",
            category = ToolCategory.PRODUCTIVITY,
            icon = Icons.Outlined.ShortText,
            keywords = listOf("word", "essay", "reading time", "goal")
        ),
        ToolDefinition(
            id = ToolIds.PASSWORD_GEN,
            name = "Password Generator",
            shortDescription = "Cryptographic passwords with entropy meter",
            category = ToolCategory.PRODUCTIVITY,
            icon = Icons.Outlined.Password,
            keywords = listOf("password", "security", "random", "strong")
        ),
        ToolDefinition(
            id = ToolIds.NOTES,
            name = "Notes",
            shortDescription = "Fast local notes with pinning & search",
            category = ToolCategory.PRODUCTIVITY,
            icon = Icons.Outlined.EditNote,
            keywords = listOf("note", "memo", "scratchpad", "todo")
        ),
        ToolDefinition(
            id = ToolIds.CALCULATOR,
            name = "Calculator",
            shortDescription = "Standard & scientific math with history tape",
            category = ToolCategory.PRODUCTIVITY,
            icon = Icons.Outlined.Calculate,
            keywords = listOf("calc", "math", "scientific", "compute")
        ),
        ToolDefinition(
            id = ToolIds.UNIT_CONVERTER,
            name = "Unit Converter",
            shortDescription = "Length, weight, temp, area, volume & data",
            category = ToolCategory.PRODUCTIVITY,
            icon = Icons.Outlined.Straighten,
            keywords = listOf("convert", "units", "meters", "kg", "celsius", "mb")
        )
    )

    val quickActions: List<ToolDefinition> = listOf(
        findById(ToolIds.AI_CHAT)!!,
        findById(ToolIds.AI_IMAGE_GEN)!!,
        findById(ToolIds.THUMBNAIL_MAKER)!!,
        findById(ToolIds.BG_REMOVER)!!
    )

    fun byCategory(category: ToolCategory): List<ToolDefinition> =
        allTools.filter { it.category == category }

    fun findById(id: String): ToolDefinition? = allTools.firstOrNull { it.id == id }

    fun search(query: String, category: ToolCategory? = null): List<ToolDefinition> {
        val base = if (category == null) allTools else byCategory(category)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return base
        return base.filter { tool ->
            tool.name.lowercase().contains(q) ||
                tool.shortDescription.lowercase().contains(q) ||
                tool.category.title.lowercase().contains(q) ||
                tool.keywords.any { it.contains(q) }
        }
    }
}
