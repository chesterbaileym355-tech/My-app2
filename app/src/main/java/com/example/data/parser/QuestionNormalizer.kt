package com.example.data.parser

import com.example.data.local.ClubQuestionEntity
import com.example.data.local.QuestionProgressEntity
import com.example.data.local.QuizSessionEntity
import com.example.domain.model.Question
import com.example.domain.model.QuestionSource
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.util.UUID

data class ProgressBackupPayload(
    val progress: List<QuestionProgressEntity>,
    val sessions: List<QuizSessionEntity>,
    val clubQuestions: List<ClubQuestionEntity>
)

object QuestionNormalizer {

    fun parseJsonQuestions(
        rawJson: String,
        defaultSectionId: Int = 1,
        defaultSectionName: String = "General Physiology",
        forcedSource: QuestionSource? = null
    ): List<Question> {
        val trimmed = rawJson.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return emptyList()

        val root = JSONTokener(trimmed).nextValue()
        val result = mutableListOf<Question>()

        when (root) {
            is JSONObject -> {
                if (root.has("sections") && root.optJSONArray("sections") != null) {
                    val sections = root.getJSONArray("sections")
                    for (i in 0 until sections.length()) {
                        val secObj = sections.optJSONObject(i) ?: continue
                        result += parseSectionObject(secObj, defaultSectionId + i, defaultSectionName, forcedSource)
                    }
                } else if (root.has("questions")) {
                    result += parseSectionObject(root, defaultSectionId, defaultSectionName, forcedSource)
                } else if (root.has("stem")) {
                    parseQuestionItem(
                        item = root,
                        index = 0,
                        fallbackSectionId = defaultSectionId,
                        fallbackSectionName = defaultSectionName,
                        forcedSource = forcedSource
                    )?.let { result += it }
                }
            }
            is JSONArray -> {
                for (i in 0 until root.length()) {
                    val item = root.get(i)
                    if (item is JSONObject && item.has("questions")) {
                        result += parseSectionObject(item, defaultSectionId + i, defaultSectionName, forcedSource)
                    } else {
                        parseQuestionItem(
                            item = item,
                            index = i,
                            fallbackSectionId = defaultSectionId,
                            fallbackSectionName = defaultSectionName,
                            forcedSource = forcedSource
                        )?.let { result += it }
                    }
                }
            }
        }
        return result
    }

    private fun parseSectionObject(
        obj: JSONObject,
        fallbackSectionId: Int,
        fallbackSectionName: String,
        forcedSource: QuestionSource?
    ): List<Question> {
        val sectionId = obj.optInt("sectionId", fallbackSectionId).coerceAtLeast(1)
        val sectionName = obj.optString("sectionName", fallbackSectionName).ifBlank { fallbackSectionName }
        val questionsArr = obj.optJSONArray("questions") ?: return emptyList()
        val out = ArrayList<Question>(questionsArr.length())
        for (i in 0 until questionsArr.length()) {
            val item = questionsArr.get(i)
            parseQuestionItem(
                item = item,
                index = i,
                fallbackSectionId = sectionId,
                fallbackSectionName = sectionName,
                forcedSource = forcedSource
            )?.let { out += it }
        }
        return out
    }

    private fun parseQuestionItem(
        item: Any?,
        index: Int,
        fallbackSectionId: Int,
        fallbackSectionName: String,
        forcedSource: QuestionSource?
    ): Question? {
        return when (item) {
            is JSONObject -> {
                val stem = item.optString("stem").trim()
                val optionsArr = item.optJSONArray("options") ?: return null
                val options = (0 until optionsArr.length()).map { optionsArr.optString(it).trim() }
                if (stem.isBlank() || options.size < 4) return null
                val secId = item.optInt("sectionId", fallbackSectionId).coerceAtLeast(1)
                val secName = item.optString("sectionName", fallbackSectionName).ifBlank { fallbackSectionName }
                val correctIdx = item.optInt("correctIndex", 0).coerceIn(0, 3)
                val explanation = item.optString("explanation", "").trim()
                val source = forcedSource ?: QuestionSource.fromWire(item.optString("source", "builtin"))
                val id = item.optString("id").takeIf { it.isNotBlank() }
                    ?: "${if (source == QuestionSource.CLUB) "club" else "sec${secId.toString().padStart(2, '0')}"}_q${(index + 1).toString().padStart(2, '0')}_${UUID.randomUUID().toString().take(6)}"
                Question(
                    id = id,
                    sectionId = secId,
                    sectionName = secName,
                    stem = stem,
                    options = options.take(4),
                    correctIndex = correctIdx,
                    explanation = explanation,
                    source = source
                )
            }
            // compact_v1 format: [stem, [optA, optB, optC, optD], correctIndex, explanation]
            is JSONArray -> {
                if (item.length() < 4) return null
                val stem = item.optString(0).trim()
                val optionsArr = item.optJSONArray(1) ?: return null
                val options = (0 until optionsArr.length()).map { optionsArr.optString(it).trim() }
                if (stem.isBlank() || options.size < 4) return null
                val correctIdx = item.optInt(2, 0).coerceIn(0, 3)
                val explanation = item.optString(3, "").trim()
                val source = forcedSource ?: QuestionSource.BUILTIN
                val prefix = if (source == QuestionSource.CLUB) "club" else "sec${fallbackSectionId.toString().padStart(2, '0')}"
                Question(
                    id = "${prefix}_q${(index + 1).toString().padStart(2, '0')}_${stem.hashCode().toUInt().toString(16)}",
                    sectionId = fallbackSectionId,
                    sectionName = fallbackSectionName,
                    stem = stem,
                    options = options.take(4),
                    correctIndex = correctIdx,
                    explanation = explanation,
                    source = source
                )
            }
            else -> null
        }
    }

    fun parseCsvQuestions(
        rawCsv: String,
        existingSections: Map<String, Int>
    ): List<Question> {
        val cleaned = rawCsv.removePrefix("\uFEFF")
        val rows = parseCsvRows(cleaned)
        if (rows.isEmpty()) return emptyList()

        val firstRowLower = rows.first().map { it.trim().lowercase() }
        val startIndex = if (firstRowLower.any { it.contains("question") || it.contains("section") }) 1 else 0
        val out = mutableListOf<Question>()

        for (i in startIndex until rows.size) {
            val cols = rows[i]
            if (cols.size < 7) continue
            val sectionRaw = cols[0].trim().ifBlank { "Club Additions" }
            val stem = cols[1].trim()
            val optA = cols[2].trim()
            val optB = cols[3].trim()
            val optC = cols[4].trim()
            val optD = cols[5].trim()
            val correctRaw = cols[6].trim().uppercase()
            val explanation = cols.getOrNull(7)?.trim().orEmpty()

            if (stem.isBlank() || optA.isBlank() || optB.isBlank() || optC.isBlank() || optD.isBlank()) {
                continue
            }

            val correctIdx = when (correctRaw) {
                "A", "0", "1" -> if (correctRaw == "1") 0 else 0
                "B", "2" -> 1
                "C", "3" -> 2
                "D", "4" -> 3
                else -> 0
            }

            val parsedSecNum = sectionRaw.toIntOrNull()
            val sectionId = when {
                parsedSecNum != null -> parsedSecNum.coerceAtLeast(1)
                existingSections[sectionRaw.lowercase()] != null -> existingSections.getValue(sectionRaw.lowercase())
                else -> 15
            }
            val sectionName = if (parsedSecNum != null) "Section $parsedSecNum" else sectionRaw

            out += Question(
                id = "club_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}",
                sectionId = sectionId,
                sectionName = sectionName,
                stem = stem,
                options = listOf(optA, optB, optC, optD),
                correctIndex = correctIdx,
                explanation = explanation,
                source = QuestionSource.CLUB
            )
        }
        return out
    }

    fun buildBlankCsvTemplate(): String {
        val header = "Section,Question,OptionA,OptionB,OptionC,OptionD,CorrectLetter,Explanation"
        val sampleRow = "\"The Receptors\",\"Example: Which macromolecule forms a cellular receptor?\",\"Protein\",\"Lipid\",\"Carbohydrate\",\"Nucleic acid\",\"A\",\"Receptors are specialized protein macromolecules.\""
        return "$header\n$sampleRow\n"
    }

    fun exportClubQuestionsJson(questions: List<Question>): String {
        val arr = JSONArray()
        questions.forEach { q ->
            val obj = JSONObject().apply {
                put("id", q.id)
                put("sectionId", q.sectionId)
                put("sectionName", q.sectionName)
                put("stem", q.stem)
                put("options", JSONArray(q.options))
                put("correctIndex", q.correctIndex)
                put("explanation", q.explanation)
                put("source", "club")
            }
            arr.put(obj)
        }
        return JSONObject().apply {
            put("app", "Physiology QBank - Medical Coding Club")
            put("version", 1)
            put("questionsCount", questions.size)
            put("questions", arr)
        }.toString(2)
    }

    fun exportProgressBackupJson(
        progress: List<QuestionProgressEntity>,
        sessions: List<QuizSessionEntity>,
        clubQuestions: List<ClubQuestionEntity>
    ): String {
        val progArr = JSONArray().apply {
            progress.forEach { p ->
                put(JSONObject().apply {
                    put("questionId", p.questionId)
                    put("attemptsCount", p.attemptsCount)
                    put("correctCount", p.correctCount)
                    put("wrongCount", p.wrongCount)
                    put("lastSelectedIndex", p.lastSelectedIndex ?: JSONObject.NULL)
                    put("isCorrectLast", p.isCorrectLast ?: JSONObject.NULL)
                    put("isFavorite", p.isFavorite)
                    put("lastAttemptAt", p.lastAttemptAt)
                })
            }
        }
        val sessArr = JSONArray().apply {
            sessions.forEach { s ->
                put(JSONObject().apply {
                    put("mode", s.mode)
                    put("title", s.title)
                    put("totalQuestions", s.totalQuestions)
                    put("correctCount", s.correctCount)
                    put("durationSeconds", s.durationSeconds)
                    put("createdAt", s.createdAt)
                })
            }
        }
        val clubArr = JSONArray().apply {
            clubQuestions.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("sectionId", c.sectionId)
                    put("sectionName", c.sectionName)
                    put("stem", c.stem)
                    put("options", JSONArray(listOf(c.optionA, c.optionB, c.optionC, c.optionD)))
                    put("correctIndex", c.correctIndex)
                    put("explanation", c.explanation)
                    put("createdAt", c.createdAt)
                })
            }
        }
        return JSONObject().apply {
            put("backupType", "physio_qbank_progress_v1")
            put("exportedAt", System.currentTimeMillis())
            put("progress", progArr)
            put("sessions", sessArr)
            put("clubQuestions", clubArr)
        }.toString(2)
    }

    fun parseProgressBackupJson(rawJson: String): ProgressBackupPayload? {
        val trimmed = rawJson.trim().removePrefix("\uFEFF")
        val root = JSONObject(trimmed)
        if (!root.has("progress") && !root.has("sessions")) return null

        val progArr = root.optJSONArray("progress") ?: JSONArray()
        val progress = (0 until progArr.length()).mapNotNull { i ->
            val obj = progArr.optJSONObject(i) ?: return@mapNotNull null
            val qId = obj.optString("questionId")
            if (qId.isBlank()) return@mapNotNull null
            QuestionProgressEntity(
                questionId = qId,
                attemptsCount = obj.optInt("attemptsCount", 0),
                correctCount = obj.optInt("correctCount", 0),
                wrongCount = obj.optInt("wrongCount", 0),
                lastSelectedIndex = if (obj.isNull("lastSelectedIndex")) null else obj.optInt("lastSelectedIndex"),
                isCorrectLast = if (obj.isNull("isCorrectLast")) null else obj.optBoolean("isCorrectLast"),
                isFavorite = obj.optBoolean("isFavorite", false),
                lastAttemptAt = obj.optLong("lastAttemptAt", 0L)
            )
        }

        val sessArr = root.optJSONArray("sessions") ?: JSONArray()
        val sessions = (0 until sessArr.length()).mapNotNull { i ->
            val obj = sessArr.optJSONObject(i) ?: return@mapNotNull null
            QuizSessionEntity(
                mode = obj.optString("mode", "TUTOR"),
                title = obj.optString("title", "Quiz Session"),
                totalQuestions = obj.optInt("totalQuestions", 0),
                correctCount = obj.optInt("correctCount", 0),
                durationSeconds = obj.optInt("durationSeconds", 0),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val clubArr = root.optJSONArray("clubQuestions") ?: JSONArray()
        val clubQuestions = (0 until clubArr.length()).mapNotNull { i ->
            val obj = clubArr.optJSONObject(i) ?: return@mapNotNull null
            val opts = obj.optJSONArray("options") ?: return@mapNotNull null
            if (opts.length() < 4) return@mapNotNull null
            ClubQuestionEntity(
                id = obj.optString("id").ifBlank { "club_${UUID.randomUUID()}" },
                sectionId = obj.optInt("sectionId", 15),
                sectionName = obj.optString("sectionName", "Club Additions"),
                stem = obj.optString("stem"),
                optionA = opts.optString(0),
                optionB = opts.optString(1),
                optionC = opts.optString(2),
                optionD = opts.optString(3),
                correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 3),
                explanation = obj.optString("explanation", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }

        return ProgressBackupPayload(progress = progress, sessions = sessions, clubQuestions = clubQuestions)
    }

    private fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                inQuotes -> {
                    if (c == '"') {
                        if (i + 1 < input.length && input[i + 1] == '"') {
                            currentField.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentField.append(c)
                    }
                }
                c == '"' -> inQuotes = true
                c == ',' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                }
                c == '\n' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                    if (currentRow.any { it.isNotBlank() }) {
                        rows.add(currentRow)
                    }
                    currentRow = mutableListOf()
                }
                c == '\r' -> {
                    // ignore CR, handle LF or standalone CR
                    if (i + 1 >= input.length || input[i + 1] != '\n') {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        if (currentRow.any { it.isNotBlank() }) {
                            rows.add(currentRow)
                        }
                        currentRow = mutableListOf()
                    }
                }
                else -> currentField.append(c)
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            if (currentRow.any { it.isNotBlank() }) {
                rows.add(currentRow)
            }
        }
        return rows
    }
}
