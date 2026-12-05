package com.example.domain.model

import androidx.compose.ui.graphics.vector.ImageVector

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AiProvider(val displayName: String, val subtitle: String) {
    GEMINI_BUILTIN(
        displayName = "Gemini (Built-in)",
        subtitle = "Zero-config Firebase AI Logic with App Check"
    ),
    CUSTOM_OPENAI(
        displayName = "Custom OpenAI-Compatible",
        subtitle = "Use your own API key & endpoint"
    )
}

enum class ToolCategory(val title: String, val shortLabel: String) {
    AI("AI Tools", "AI"),
    STUDENT("Student Tools", "Students"),
    MEDIA("Media Tools", "Media"),
    CREATOR("Creator Tools", "Creator"),
    PRODUCTIVITY("Productivity Tools", "Utilities")
}

data class ToolDefinition(
    val id: String,
    val name: String,
    val shortDescription: String,
    val category: ToolCategory,
    val icon: ImageVector,
    val isQuickAction: Boolean = false,
    val keywords: List<String> = emptyList()
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: String = "English",
    val aiProvider: AiProvider = AiProvider.GEMINI_BUILTIN,
    val geminiModel: String = "gemini-4-hydrogen",
    val customBaseUrl: String = "https://api.openai.com/v1/",
    val customModel: String = "gpt-4o-mini",
    val customApiKey: String = "",
    val requestTimeoutSeconds: Int = 45,
    val defaultImageQuality: Int = 82,
    val dailyAiRequestsUsed: Int = 0,
    val dailyAiRequestLimit: Int = 200,
    val studentModeEnabled: Boolean = false,
    val studentDepartment: String = "CSE",
    val studentSemester: String = ""
)

data class ChatAttachment(
    val id: String = java.util.UUID.randomUUID().toString(),
    val localPath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isImage: Boolean
)

data class ChatThread(
    val id: Long = 0,
    val title: String,
    val updatedAt: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: Long = 0,
    val threadId: Long = 0,
    val isUser: Boolean,
    val content: String,
    val attachments: List<ChatAttachment> = emptyList(),
    val generatedImagePath: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class HistoryItem(
    val id: Long = 0,
    val toolId: String,
    val toolName: String,
    val summary: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class NoteItem(
    val id: Long = 0,
    val title: String,
    val content: String,
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class QuestionBankItem(
    val id: Long = 0,
    val department: String,
    val subject: String,
    val question: String,
    val marksLabel: String = "5 Marks",
    val difficulty: String = "Medium",
    val answerMarkdown: String = "",
    val isMastered: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class HighlightedExamQuestion(
    val question: String,
    val marksLabel: String = "5 Marks",
    val likelihood: String = "High",
    val whyItMatters: String = "",
    val answerOutline: String = ""
)

data class StudyAnalysisReport(
    val topicTitle: String,
    val overview: String,
    val keyPoints: List<String>,
    val keyTerms: List<String>,
    val potentialQuestions: List<HighlightedExamQuestion>
) {
    fun toFormattedMarkdown(): String = buildString {
        appendLine("## $topicTitle")
        if (overview.isNotBlank()) {
            appendLine()
            appendLine(overview)
        }
        if (keyPoints.isNotEmpty()) {
            appendLine()
            appendLine("### Key Points")
            keyPoints.forEachIndexed { index, pt ->
                appendLine("${index + 1}. $pt")
            }
        }
        if (keyTerms.isNotEmpty()) {
            appendLine()
            appendLine("### Key Terms & Formulas")
            appendLine(keyTerms.joinToString(" • "))
        }
        if (potentialQuestions.isNotEmpty()) {
            appendLine()
            appendLine("### Potential Exam Questions")
            potentialQuestions.forEachIndexed { index, q ->
                appendLine("${index + 1}. **[${q.marksLabel} • ${q.likelihood} Priority]** ${q.question}")
                if (q.whyItMatters.isNotBlank()) {
                    appendLine("   - *Why it matters:* ${q.whyItMatters}")
                }
                if (q.answerOutline.isNotBlank()) {
                    appendLine("   - *Key answer outline:* ${q.answerOutline}")
                }
            }
        }
    }.trim()
}
