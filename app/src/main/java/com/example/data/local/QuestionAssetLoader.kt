package com.example.data.local

import android.content.Context
import com.example.data.model.ExamMetadata
import com.example.data.model.JsonEssayPrompt
import com.example.data.model.Question
import com.example.domain.ExamCatalog
import com.example.domain.LoadedExam
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class QuestionAssetLoader(private val context: Context) {

    suspend fun loadExamFromAsset(assetFileName: String): LoadedExam = withContext(Dispatchers.IO) {
        val raw = context.assets.open(assetFileName)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

        val root = JSONObject(raw)
        val examId = root.getString("examId")
        val examName = root.optString("examName", examId)
        val year = root.optInt("year", 2027)
        val specialty = root.optString("specialty", "ANS")
        val version = root.optString("version", "A")

        val annulledIds = mutableSetOf<Int>()
        val annArr = root.optJSONArray("annulledQuestionIds")
        if (annArr != null) {
            for (i in 0 until annArr.length()) {
                annulledIds.add(annArr.getInt(i))
            }
        }

        val essayPromptJson = root.optJSONObject("essayPrompt")?.let { ep ->
            val theme = ep.optString("theme", "").trim()
            if (theme.isNotEmpty()) {
                JsonEssayPrompt(
                    theme = theme,
                    maxLines = ep.optInt("maxLines", 30).coerceAtLeast(10),
                    genre = ep.optString("genre", "Dissertativo-argumentativo")
                )
            } else {
                null
            }
        }

        val arr = root.getJSONArray("questions")
        val questions = ArrayList<Question>(arr.length())
        val adjustedNotes = mutableListOf<String>()

        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val optsObj = obj.getJSONObject("options")
            val optionsMap = linkedMapOf<String, String>()
            for (key in listOf("A", "B", "C", "D")) {
                if (optsObj.has(key)) {
                    optionsMap[key] = optsObj.getString(key)
                }
            }
            val qId = obj.getInt("id")
            val qExamId = obj.optString("examId", examId).ifBlank { examId }
            val qYear = obj.optInt("examYear", year)
            val answer = obj.getString("answer")
            val status = obj.optString("status", "normal")

            if (status == "annulled" || answer == "#") {
                annulledIds.add(qId)
            }
            if (status == "adjusted") {
                adjustedNotes.add("Q${qId.toString().padStart(2, '0')}=$answer")
            }

            questions.add(
                Question(
                    id = qId,
                    examId = qExamId,
                    examYear = qYear,
                    area = obj.getString("area"),
                    topic = obj.getString("topic"),
                    format = obj.getString("format"),
                    answer = answer,
                    status = status,
                    stemHtml = obj.getString("stemHtml"),
                    options = optionsMap,
                    hint = obj.optString("hint", ""),
                    explanation = obj.optString("explanation", "")
                )
            )
        }

        val sortedQuestions = questions.sortedBy { it.id }
        val hasGitAnnulled = sortedQuestions.any { it.area == "GIT" && it.isAnnulled }
        val hasCeAnnulled = sortedQuestions.any { it.area == "CE" && it.isAnnulled }

        val metadata = ExamMetadata(
            examId = examId,
            examName = examName,
            year = year,
            shortLabel = year.toString(),
            displayTitle = "EAOAP $year",
            subtitle = "EAOAP $year · $specialty (Versão $version)",
            specialty = specialty,
            version = version,
            assetFileName = assetFileName,
            totalQuestions = sortedQuestions.size,
            annulledQuestionIds = annulledIds,
            adjustedQuestionNotes = adjustedNotes,
            hasGitAnnulled = hasGitAnnulled,
            hasCeAnnulled = hasCeAnnulled,
            essayPromptJson = essayPromptJson
        )

        LoadedExam(
            metadata = metadata,
            questions = sortedQuestions,
            essayProposal = ExamCatalog.resolveEssayProposal(metadata)
        )
    }

    suspend fun loadAllExams(): List<LoadedExam> = withContext(Dispatchers.IO) {
        ExamCatalog.EXAMS
            .map { assetFile -> loadExamFromAsset(assetFile) }
            .sortedByDescending { it.metadata.year }
    }
}
