package com.example.domain

import com.example.data.model.AnswerRecord
import com.example.data.model.AppPreferences
import com.example.data.model.EXAM_ID_2027
import com.example.data.model.EXAM_SCOPE_ALL
import com.example.data.model.StudyMode
import org.json.JSONArray
import org.json.JSONObject

data class BackupRestoreResult(
    val activeScope: String,
    val darkMode: Boolean,
    val scopePreferences: Map<String, AppPreferences>,
    val essayTextsByExam: Map<String, String>,
    val recordsByExam: Map<String, List<AnswerRecord>>,
    val restoredCount: Int
)

object BackupSerializer {

    fun exportToJson(
        activeScope: String,
        darkMode: Boolean,
        knownExamIds: List<String>,
        scopePreferences: Map<String, AppPreferences>,
        essayTextsByExam: Map<String, String>,
        recordsByExam: Map<String, Map<Int, AnswerRecord>>
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", "3.0")
        root.put("storageKey", "mentor_eaoap_ans_v2")
        root.put("activeExamId", activeScope)
        root.put("darkMode", darkMode)
        root.put("exportedAt", System.currentTimeMillis())

        val examsObj = JSONObject()
        knownExamIds.forEach { examId ->
            val prefs = scopePreferences[examId] ?: AppPreferences(activeExamScope = examId, darkMode = darkMode)
            val records = recordsByExam[examId].orEmpty()
            val examNode = JSONObject().apply {
                put("examId", examId)
                put("preferences", encodeScopePrefs(prefs, essayTextsByExam[examId].orEmpty()))
                put("records", encodeRecords(records))
            }
            examsObj.put(examId, examNode)
        }
        root.put("exams", examsObj)

        // Also export ALL-scope timer/mode settings
        scopePreferences[EXAM_SCOPE_ALL]?.let { allPrefs ->
            root.put("allScopePreferences", encodeScopePrefs(allPrefs, ""))
        }

        return root.toString(2)
    }

    private fun encodeScopePrefs(preferences: AppPreferences, essayText: String): JSONObject = JSONObject().apply {
        put("mode", preferences.mode.key)
        put("examSubmitted", preferences.examSubmitted)
        put("examDurationSeconds", preferences.examDurationSeconds)
        put("timerSeconds", preferences.timerSeconds)
        put("currentQuestionKey", preferences.currentQuestionKey)
        put("essayText", essayText)
        put("simulatedEssayGrade", preferences.simulatedEssayGrade)
    }

    private fun encodeRecords(records: Map<Int, AnswerRecord>): JSONArray {
        val recordsArr = JSONArray()
        records.values.sortedBy { it.questionId }.forEach { rec ->
            val obj = JSONObject().apply {
                put("globalKey", rec.globalKey)
                put("questionId", rec.questionId)
                if (rec.selected != null) put("selected", rec.selected)
                put("checked", rec.checked)
                if (rec.errorTag != null) put("errorTag", rec.errorTag)
                put("mastered", rec.mastered)
                put("timeSpentSec", rec.timeSpentSec)
                put("eliminatedOptions", JSONArray(rec.eliminatedOptions.sorted()))
                put("flagged", rec.flagged)
                put("srsIntervalDays", rec.srsIntervalDays)
                put("srsEaseFactor", rec.srsEaseFactor)
                put("srsRepetitions", rec.srsRepetitions)
                if (rec.srsNextReviewEpochDay != null) put("srsNextReviewEpochDay", rec.srsNextReviewEpochDay)
                if (rec.srsLastRatedAt != null) put("srsLastRatedAt", rec.srsLastRatedAt)
            }
            recordsArr.put(obj)
        }
        return recordsArr
    }

    private fun decodeScopePrefs(
        pObj: JSONObject?,
        scopeId: String,
        darkMode: Boolean,
        fallback: AppPreferences
    ): Pair<AppPreferences, String> {
        if (pObj == null) {
            return fallback.copy(activeExamScope = scopeId, darkMode = darkMode) to ""
        }
        val duration = pObj.optInt("examDurationSeconds", AppPreferences.DEFAULT_EXAM_SECONDS)
            .coerceIn(AppPreferences.MIN_EXAM_SECONDS, AppPreferences.MAX_EXAM_SECONDS)
        val qKeyRaw = pObj.optString("currentQuestionKey", "").ifBlank {
            val legacyId = pObj.optInt("currentQId", -1)
            if (legacyId > 0 && scopeId != EXAM_SCOPE_ALL) "${scopeId}_$legacyId" else ""
        }
        val essay = pObj.optString("essayText", "")
        val prefs = AppPreferences(
            activeExamScope = scopeId,
            darkMode = darkMode,
            mode = StudyMode.fromKey(pObj.optString("mode", fallback.mode.key)),
            examSubmitted = pObj.optBoolean("examSubmitted", false),
            examDurationSeconds = duration,
            timerSeconds = pObj.optInt("timerSeconds", duration).coerceAtLeast(0),
            currentQuestionKey = qKeyRaw,
            simulatedEssayGrade = pObj.optDouble("simulatedEssayGrade", 7.5).coerceIn(0.0, 10.0)
        )
        return prefs to essay
    }

    private fun decodeRecords(arr: JSONArray, examId: String): List<AnswerRecord> {
        val list = mutableListOf<AnswerRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val qId = o.optInt("questionId", -1)
            if (qId <= 0) continue

            val elimSet = mutableSetOf<String>()
            val elimArr = o.optJSONArray("eliminatedOptions")
            if (elimArr != null) {
                for (j in 0 until elimArr.length()) {
                    val opt = elimArr.optString(j)
                    if (opt in listOf("A", "B", "C", "D")) elimSet.add(opt)
                }
            }

            val selectedRaw = if (o.isNull("selected")) null else o.optString("selected", "").ifBlank { null }
            val validSelected = selectedRaw?.takeIf { it in listOf("A", "B", "C", "D") }
            val errorTagRaw = if (o.isNull("errorTag")) null else o.optString("errorTag", "").ifBlank { null }

            list.add(
                AnswerRecord(
                    questionId = qId,
                    examId = examId,
                    selected = validSelected,
                    checked = o.optBoolean("checked", false),
                    errorTag = errorTagRaw,
                    mastered = o.optBoolean("mastered", false),
                    timeSpentSec = o.optInt("timeSpentSec", 0).coerceAtLeast(0),
                    eliminatedOptions = elimSet,
                    flagged = o.optBoolean("flagged", false),
                    srsIntervalDays = o.optInt("srsIntervalDays", 0).coerceAtLeast(0),
                    srsEaseFactor = o.optDouble("srsEaseFactor", 2.5).coerceIn(1.3, 3.0),
                    srsRepetitions = o.optInt("srsRepetitions", 0).coerceAtLeast(0),
                    srsNextReviewEpochDay = if (o.has("srsNextReviewEpochDay") && !o.isNull("srsNextReviewEpochDay")) {
                        o.optLong("srsNextReviewEpochDay")
                    } else null,
                    srsLastRatedAt = if (o.has("srsLastRatedAt") && !o.isNull("srsLastRatedAt")) {
                        o.optLong("srsLastRatedAt")
                    } else null
                )
            )
        }
        return list
    }

    private fun parseCompositeKey(rawKey: String, defaultExamId: String): Pair<String, Int>? {
        val lastUnderscore = rawKey.lastIndexOf('_')
        if (lastUnderscore > 0) {
            val id = rawKey.substring(lastUnderscore + 1).toIntOrNull()
            if (id != null && id > 0) {
                return rawKey.substring(0, lastUnderscore) to id
            }
        }
        val plainId = rawKey.toIntOrNull()
        return if (plainId != null && plainId > 0) defaultExamId to plainId else null
    }

    fun parseBackupJson(rawJson: String, currentPrefs: AppPreferences): Result<BackupRestoreResult> {
        return runCatching {
            val root = JSONObject(rawJson)

            // Format A: Multi-exam Android schema v3.0 (supports any examId plug-and-play)
            if (root.has("exams")) {
                val activeScope = root.optString("activeExamId", currentPrefs.activeExamScope).ifBlank { EXAM_SCOPE_ALL }
                val darkMode = root.optBoolean("darkMode", currentPrefs.darkMode)
                val examsObj = root.getJSONObject("exams")
                val prefsMap = linkedMapOf<String, AppPreferences>()
                val essaysMap = linkedMapOf<String, String>()
                val recordsMap = linkedMapOf<String, List<AnswerRecord>>()
                var totalCount = 0

                val keys = examsObj.keys()
                while (keys.hasNext()) {
                    val examId = keys.next()
                    val node = examsObj.optJSONObject(examId) ?: continue
                    val (restoredPrefs, essay) = decodeScopePrefs(
                        pObj = node.optJSONObject("preferences"),
                        scopeId = examId,
                        darkMode = darkMode,
                        fallback = AppPreferences(activeExamScope = examId, darkMode = darkMode)
                    )
                    val recArr = node.optJSONArray("records") ?: JSONArray()
                    val list = decodeRecords(recArr, examId)
                    prefsMap[examId] = restoredPrefs
                    if (essay.isNotEmpty()) essaysMap[examId] = essay
                    recordsMap[examId] = list
                    totalCount += list.size
                }

                root.optJSONObject("allScopePreferences")?.let { allObj ->
                    val (allPrefs, _) = decodeScopePrefs(
                        pObj = allObj,
                        scopeId = EXAM_SCOPE_ALL,
                        darkMode = darkMode,
                        fallback = AppPreferences(activeExamScope = EXAM_SCOPE_ALL, darkMode = darkMode)
                    )
                    prefsMap[EXAM_SCOPE_ALL] = allPrefs
                }

                if (prefsMap.isEmpty()) {
                    error("Backup v3.0 sem provas válidas encontradas.")
                }
                return@runCatching BackupRestoreResult(
                    activeScope = activeScope,
                    darkMode = darkMode,
                    scopePreferences = prefsMap,
                    essayTextsByExam = essaysMap,
                    recordsByExam = recordsMap,
                    restoredCount = totalCount
                )
            }

            // Format B: Native Android schema v2.0 (single exam)
            if (root.has("records")) {
                val examId = root.optString("examId", EXAM_ID_2027).ifBlank { EXAM_ID_2027 }
                val pObj = root.optJSONObject("preferences")
                val darkMode = pObj?.optBoolean("darkMode", currentPrefs.darkMode) ?: currentPrefs.darkMode
                val (restoredPrefs, essay) = decodeScopePrefs(pObj, examId, darkMode, currentPrefs)
                val list = decodeRecords(root.getJSONArray("records"), examId)
                return@runCatching BackupRestoreResult(
                    activeScope = examId,
                    darkMode = darkMode,
                    scopePreferences = mapOf(examId to restoredPrefs),
                    essayTextsByExam = if (essay.isNotEmpty()) mapOf(examId to essay) else emptyMap(),
                    recordsByExam = mapOf(examId to list),
                    restoredCount = list.size
                )
            }

            // Format C: Compatibility with Web Mentor EAOAP backup JSON (both single-exam & mentor_eaoap_ans_v2 global keys)
            if (root.has("answers") || root.has("state")) {
                val defaultExamId = root.optString("examId", EXAM_ID_2027).ifBlank { EXAM_ID_2027 }
                val src = root.optJSONObject("state") ?: root
                val darkMode = src.optBoolean("darkMode", currentPrefs.darkMode)

                val flaggedKeys = mutableSetOf<Pair<String, Int>>()
                val fArr = src.optJSONArray("flagged")
                if (fArr != null) {
                    for (i in 0 until fArr.length()) {
                        val raw = fArr.opt(i)?.toString() ?: continue
                        parseCompositeKey(raw, defaultExamId)?.let(flaggedKeys::add)
                    }
                }

                val answersObj = src.optJSONObject("answers") ?: JSONObject()
                val srsObj = src.optJSONObject("srs") ?: JSONObject()
                val elimObj = src.optJSONObject("eliminated") ?: JSONObject()
                val timesObj = src.optJSONObject("questionTimes") ?: JSONObject()

                val allCompositeKeys = linkedMapOf<Pair<String, Int>, String>()
                flaggedKeys.forEach { pair -> allCompositeKeys[pair] = "${pair.first}_${pair.second}" }
                answersObj.keys().forEach { k ->
                    parseCompositeKey(k, defaultExamId)?.let { pair -> allCompositeKeys[pair] = k }
                }
                timesObj.keys().forEach { k ->
                    parseCompositeKey(k, defaultExamId)?.let { pair ->
                        allCompositeKeys.putIfAbsent(pair, k)
                    }
                }

                val grouped = linkedMapOf<String, MutableList<AnswerRecord>>()
                allCompositeKeys.forEach { (pair, rawKey) ->
                    val (examId, qId) = pair
                    val a = answersObj.optJSONObject(rawKey) ?: answersObj.optJSONObject(qId.toString())
                    val s = srsObj.optJSONObject(rawKey) ?: srsObj.optJSONObject(qId.toString())
                    val elimSet = mutableSetOf<String>()
                    val eArr = elimObj.optJSONArray(rawKey) ?: elimObj.optJSONArray(qId.toString())
                    if (eArr != null) {
                        for (j in 0 until eArr.length()) {
                            val opt = eArr.optString(j)
                            if (opt in listOf("A", "B", "C", "D")) elimSet.add(opt)
                        }
                    }

                    val selectedRaw = a?.takeIf { !it.isNull("selected") }?.optString("selected", "")?.ifBlank { null }
                    val errTag = a?.takeIf { !it.isNull("errorTag") }?.optString("errorTag", "")?.ifBlank { null }
                    val timeSec = a?.optInt("timeSpentSec", timesObj.optInt(rawKey, 0)) ?: timesObj.optInt(rawKey, 0)

                    val record = AnswerRecord(
                        questionId = qId,
                        examId = examId,
                        selected = selectedRaw?.takeIf { it in listOf("A", "B", "C", "D") },
                        checked = a?.optBoolean("checked", false) ?: false,
                        errorTag = errTag,
                        mastered = a?.optBoolean("mastered", false) ?: false,
                        timeSpentSec = timeSec.coerceAtLeast(0),
                        eliminatedOptions = elimSet,
                        flagged = pair in flaggedKeys,
                        srsIntervalDays = s?.optInt("interval", 0) ?: 0,
                        srsEaseFactor = s?.optDouble("ease", 2.5)?.coerceIn(1.3, 3.0) ?: 2.5,
                        srsRepetitions = s?.optInt("reps", 0) ?: 0
                    )
                    grouped.getOrPut(examId) { mutableListOf() }.add(record)
                }

                val essay = src.optString("essay", "")
                val activeScope = if (grouped.size > 1) EXAM_SCOPE_ALL else grouped.keys.firstOrNull() ?: defaultExamId
                val restoredPrefs = AppPreferences(
                    activeExamScope = activeScope,
                    darkMode = darkMode,
                    mode = StudyMode.fromKey(src.optString("mode", currentPrefs.mode.key)),
                    examSubmitted = src.optBoolean("examSubmitted", false),
                    timerSeconds = src.optInt("timerSeconds", AppPreferences.DEFAULT_EXAM_SECONDS).coerceAtLeast(0),
                    simulatedEssayGrade = src.optDouble("simulatedEssayGrade", 7.5).coerceIn(0.0, 10.0)
                )

                val totalRestored = grouped.values.sumOf { it.size }
                return@runCatching BackupRestoreResult(
                    activeScope = activeScope,
                    darkMode = darkMode,
                    scopePreferences = mapOf(activeScope to restoredPrefs),
                    essayTextsByExam = if (essay.isNotEmpty()) mapOf(defaultExamId to essay) else emptyMap(),
                    recordsByExam = grouped,
                    restoredCount = totalRestored
                )
            }

            error("Arquivo JSON não corresponde ao formato de backup do Mentor EAOAP.")
        }
    }
}
