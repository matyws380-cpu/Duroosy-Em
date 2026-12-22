package com.example.curriculum

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object CurriculumRepository {
  private val ASSET_FILES =
    listOf(
      "curriculum/core_subjects.json",
      "curriculum/stem_subjects.json",
      "curriculum/business_arts_activities.json",
    )
  private const val REMOTE_OVERRIDE_FILE = "curriculum/bac_2026_2027_remote.json"

  @Volatile private var cachedCatalog: CurriculumCatalogPayload? = null

  fun resetCache() {
    cachedCatalog = null
  }

  suspend fun loadCatalog(context: Context, forceReload: Boolean = false): CurriculumCatalogPayload =
    withContext(Dispatchers.IO) {
      if (!forceReload) {
        cachedCatalog?.let { return@withContext it }
      }
      val appCtx = context.applicationContext
      val remoteFile = File(appCtx.filesDir, REMOTE_OVERRIDE_FILE)
      if (remoteFile.exists()) {
        val remoteParsed = runCatching { parseCatalogJson(remoteFile.readText(Charsets.UTF_8)) }.getOrNull()
        if (remoteParsed != null && remoteParsed.subjects.isNotEmpty()) {
          val mergedRemote = remoteParsed.copy(subjects = mergeExternalQuestionBanks(appCtx, remoteParsed.subjects))
          cachedCatalog = mergedRemote
          return@withContext mergedRemote
        }
      }

      val allSubjects = mutableListOf<CurriculumSubject>()
      for (assetPath in ASSET_FILES) {
        val raw =
          runCatching {
            appCtx.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
          }.getOrNull() ?: continue
        val parsed = runCatching { parseCatalogJson(raw) }.getOrNull() ?: continue
        allSubjects.addAll(parsed.subjects)
      }

      val mergedSubjects = mergeExternalQuestionBanks(appCtx, allSubjects)
      val merged =
        CurriculumCatalogPayload(
          schemaVersion = 1,
          academicYear = "2026-2027",
          gradeLabelAr = "الصف الثاني الثانوي — نظام البكالوريا المصرية",
          generatedAt = "2026-12-19",
          editorialDisclaimerAr =
            "تم تنظيم المواد والمسارات وفق إعلانات وزارة التربية والتعليم للعام 2026–2027. تم فحص ومطابقة كتب اللغة العربية والتاريخ الرسمية المتاحة؛ وتبقى المواد التي لم تُفحص ملفات PDF الخاصة بها بعد مُعلّمة صراحةً للمراجعة دون تخمين.",
          subjects = mergedSubjects,
        )
      cachedCatalog = merged
      merged
    }

  internal fun mergeExternalQuestionBanks(
    context: Context,
    subjects: List<CurriculumSubject>,
  ): List<CurriculumSubject> {
    val bankFiles = runCatching { context.assets.list("curriculum/banks").orEmpty() }.getOrDefault(emptyArray())
    if (bankFiles.isEmpty()) return subjects
    val extraByLesson = mutableMapOf<String, MutableList<CurriculumQuestion>>()
    val seenIds = mutableSetOf<String>()
    subjects.forEach { s -> s.allLessons.forEach { l -> l.questions.forEach { seenIds.add(it.questionId) } } }

    bankFiles.filter { it.endsWith(".json") }.sorted().forEach { fileName ->
      val raw = runCatching {
        context.assets.open("curriculum/banks/$fileName").bufferedReader(Charsets.UTF_8).use { it.readText() }
      }.getOrNull() ?: return@forEach
      runCatching {
        val root = JSONObject(raw)
        val byLesson = root.optJSONObject("lessons") ?: return@runCatching
        val keys = byLesson.keys()
        while (keys.hasNext()) {
          val lessonId = keys.next()
          val arr = byLesson.optJSONArray(lessonId) ?: continue
          val bucket = extraByLesson.getOrPut(lessonId) { mutableListOf() }
          for (i in 0 until arr.length()) {
            val q = arr.optJSONObject(i) ?: continue
            val parsed = parseQuestion(q, lessonId, i + 1)
            if (seenIds.add(parsed.questionId)) {
              bucket.add(parsed)
            }
          }
        }
      }
    }
    if (extraByLesson.isEmpty()) return subjects
    return subjects.map { subject ->
      subject.copy(
        parts = subject.parts.map { part ->
          part.copy(
            units = part.units.map { unit ->
              unit.copy(
                lessons = unit.lessons.map { lesson ->
                  val extras = extraByLesson[lesson.lessonId]
                  if (extras.isNullOrEmpty()) lesson else lesson.copy(questions = lesson.questions + extras)
                }
              )
            }
          )
        }
      )
    }
  }

  fun subjectsForSelectedTrack(
    catalog: CurriculumCatalogPayload,
    track: BacTrackId,
    specializationSubjectId: String,
  ): List<CurriculumSubject> {
    val core = catalog.subjects.filter { it.track == BacTrackId.CORE }
    val trackSpecs = catalog.subjects.filter { it.track == track }
    val chosenSpec =
      trackSpecs.firstOrNull { it.subjectId == specializationSubjectId }
        ?: trackSpecs.firstOrNull()
    val activities = catalog.subjects.filter { it.track == BacTrackId.ACTIVITIES }
    return buildList {
      addAll(core)
      if (chosenSpec != null) add(chosenSpec)
      addAll(activities)
    }
  }

  fun findSubject(catalog: CurriculumCatalogPayload, subjectId: String): CurriculumSubject? =
    catalog.subjects.firstOrNull { it.subjectId == subjectId }

  fun findLesson(catalog: CurriculumCatalogPayload, lessonId: String): Pair<CurriculumSubject, CurriculumLesson>? {
    catalog.subjects.forEach { subj ->
      val lesson = subj.allLessons.firstOrNull { it.lessonId == lessonId }
      if (lesson != null) return subj to lesson
    }
    return null
  }

  fun adjacentLessons(subject: CurriculumSubject, lessonId: String): Pair<CurriculumLesson?, CurriculumLesson?> {
    val all = subject.allLessons
    val idx = all.indexOfFirst { it.lessonId == lessonId }
    if (idx == -1) return null to null
    val prev = all.getOrNull(idx - 1)
    val next = all.getOrNull(idx + 1)
    return prev to next
  }

  fun findWeakQuestions(catalog: CurriculumCatalogPayload, weakIds: Set<String>): List<CurriculumQuestion> {
    if (weakIds.isEmpty()) return emptyList()
    return catalog.allLessons.flatMap { it.questions }.filter { it.questionId in weakIds }
  }

  fun questionsForUnit(unit: CurriculumUnit): List<CurriculumQuestion> =
    unit.lessons.flatMap { it.questions }

  fun questionsForSubject(subject: CurriculumSubject): List<CurriculumQuestion> =
    subject.allLessons.flatMap { it.questions }

  internal fun parseCatalogJson(raw: String): CurriculumCatalogPayload {
    val root = JSONObject(raw)
    val subjectsArr = root.optJSONArray("subjects") ?: JSONArray()
    val subjects = buildList {
      for (i in 0 until subjectsArr.length()) {
        subjectsArr.optJSONObject(i)?.let { add(parseSubject(it)) }
      }
    }
    return CurriculumCatalogPayload(
      schemaVersion = root.optInt("schema_version", 1),
      academicYear = root.optString("academic_year", "2026-2027"),
      gradeLabelAr = root.optString("grade_label_ar", "الصف الثاني الثانوي — البكالوريا المصرية"),
      generatedAt = root.optString("generated_at", ""),
      editorialDisclaimerAr = root.optString("editorial_disclaimer_ar", ""),
      subjects = subjects,
    )
  }

  private fun parseSubject(obj: JSONObject): CurriculumSubject {
    val subjectId = obj.getString("subject_id")
    val colorLong =
      runCatching {
        val hex = obj.optString("color_hex", "#1247A8").removePrefix("#")
        ("FF$hex").toLong(16)
      }.getOrDefault(0xFF1247A8L)

    return CurriculumSubject(
      subjectId = subjectId,
      titleAr = obj.getString("title_ar"),
      subtitleAr = obj.optString("subtitle_ar", ""),
      track = BacTrackId.fromKey(obj.optString("track")),
      isMandatoryInTrack = obj.optBoolean("is_mandatory_in_track", false),
      isExcludedFromTotal = obj.optBoolean("is_excluded_from_total", false),
      maxGrade = obj.optInt("max_grade", 100),
      availableLanguages = obj.optJSONArray("available_languages").toStringList().ifEmpty { listOf("العربية") },
      colorHex = colorLong,
      verificationStatus = BookVerificationStatus.fromKey(obj.optString("verification_status")),
      verificationNote = obj.optString("verification_note", ""),
      parts = parseParts(obj.optJSONArray("parts"), subjectId),
      pdfAssets = parsePdfAssets(obj.optJSONArray("pdf_assets"), subjectId),
      sources = parseSources(obj.optJSONArray("sources")),
    )
  }

  private fun parseParts(arr: JSONArray?, subjectId: String): List<CurriculumPart> {
    if (arr == null) return emptyList()
    return buildList {
      for (i in 0 until arr.length()) {
        val p = arr.optJSONObject(i) ?: continue
        val partNum = p.optInt("part_number", i + 1)
        val partTitle = p.optString("title", "الجزء $partNum")
        val unitsArr = p.optJSONArray("units") ?: JSONArray()
        val units = buildList {
          for (uIdx in 0 until unitsArr.length()) {
            val u = unitsArr.optJSONObject(uIdx) ?: continue
            val unitId = u.optString("unit_id", "${subjectId}_u${uIdx + 1}")
            val unitTitle = u.optString("title", "الوحدة ${uIdx + 1}")
            val lessonsArr = u.optJSONArray("lessons") ?: JSONArray()
            val lessons = buildList {
              for (lIdx in 0 until lessonsArr.length()) {
                val l = lessonsArr.optJSONObject(lIdx) ?: continue
                add(parseLesson(l, subjectId, partNum, partTitle, unitId, unitTitle, lIdx + 1))
              }
            }
            add(CurriculumUnit(unitId = unitId, title = unitTitle, orderIndex = uIdx + 1, lessons = lessons))
          }
        }
        add(CurriculumPart(partNumber = partNum, title = partTitle, units = units))
      }
    }
  }

  private fun parseLesson(
    obj: JSONObject,
    subjectId: String,
    partNumber: Int,
    partTitle: String,
    unitId: String,
    unitTitle: String,
    fallbackOrder: Int,
  ): CurriculumLesson {
    val lessonId = obj.getString("lesson_id")
    val explanationArr = obj.optJSONArray("explanation_sections") ?: JSONArray()
    val sections = buildList {
      for (i in 0 until explanationArr.length()) {
        val s = explanationArr.optJSONObject(i) ?: continue
        add(
          CurriculumSection(
            heading = s.optString("heading", ""),
            body = s.optString("body", ""),
            isOfficialDistinction = s.optBoolean("is_official", false),
          )
        )
      }
    }

    val termsArr = obj.optJSONArray("key_terms") ?: JSONArray()
    val terms = buildList {
      for (i in 0 until termsArr.length()) {
        val t = termsArr.optJSONObject(i) ?: continue
        add(
          CurriculumTerm(
            term = t.optString("term", ""),
            definition = t.optString("definition", ""),
            englishTerm = t.optString("en", t.optString("english_term", "")),
            simpleExplanation = t.optString("simple_explanation", ""),
            example = t.optString("example", ""),
            relatedTerms = t.optJSONArray("related_terms").toStringList(),
          )
        )
      }
    }

    val summarySecArr = obj.optJSONArray("summary_sections") ?: JSONArray()
    val summarySections = buildList {
      for (i in 0 until summarySecArr.length()) {
        val s = summarySecArr.optJSONObject(i) ?: continue
        add(
          CurriculumSection(
            heading = s.optString("heading", ""),
            body = s.optString("body", ""),
            isOfficialDistinction = s.optBoolean("is_official", false),
          )
        )
      }
    }

    val formulasArr = obj.optJSONArray("formulas") ?: JSONArray()
    val formulas = buildList {
      for (i in 0 until formulasArr.length()) {
        val f = formulasArr.optJSONObject(i) ?: continue
        add(
          CurriculumFormula(
            title = f.optString("title", ""),
            formula = f.optString("formula", ""),
            meaning = f.optString("meaning", ""),
            symbolsAndUnits = f.optJSONArray("symbols_and_units").toStringList(),
            whenToUse = f.optString("when_to_use", ""),
            conditions = f.optString("conditions", ""),
            derivation = f.optString("derivation", ""),
            commonMistake = f.optString("common_mistake", ""),
          )
        )
      }
    }

    val workedArr = obj.optJSONArray("worked_problems") ?: JSONArray()
    val workedProblems = buildList {
      for (i in 0 until workedArr.length()) {
        val wp = workedArr.optJSONObject(i) ?: continue
        add(
          CurriculumWorkedProblem(
            title = wp.optString("title", "مسألة محلولة"),
            givens = wp.optJSONArray("givens").toStringList(),
            required = wp.optString("required", ""),
            formula = wp.optString("formula", ""),
            formulaReason = wp.optString("formula_reason", ""),
            substitution = wp.optString("substitution", ""),
            steps = wp.optJSONArray("steps").toStringList(),
            finalAnswer = wp.optString("final_answer", ""),
            unit = wp.optString("unit", ""),
            sanityCheck = wp.optString("sanity_check", ""),
            difficulty = wp.optString("difficulty", "متوسط"),
          )
        )
      }
    }

    val expArr = obj.optJSONArray("experiments") ?: JSONArray()
    val experiments = buildList {
      for (i in 0 until expArr.length()) {
        val ex = expArr.optJSONObject(i) ?: continue
        add(
          CurriculumExperiment(
            title = ex.optString("title", "تجربة عملية"),
            goal = ex.optString("goal", ""),
            tools = ex.optJSONArray("tools").toStringList(),
            steps = ex.optJSONArray("steps").toStringList(),
            observation = ex.optString("observation", ""),
            result = ex.optString("result", ""),
          )
        )
      }
    }

    val timelineArr = obj.optJSONArray("timeline_events") ?: JSONArray()
    val timelineEvents = buildList {
      for (i in 0 until timelineArr.length()) {
        val ev = timelineArr.optJSONObject(i) ?: continue
        add(
          CurriculumTimelineEvent(
            dateText = ev.optString("date_text", ""),
            event = ev.optString("event", ""),
            people = ev.optJSONArray("people").toStringList(),
            place = ev.optString("place", ""),
            causes = ev.optString("causes", ""),
            results = ev.optString("results", ""),
            beforeAndAfter = ev.optString("before_and_after", ""),
          )
        )
      }
    }

    val placesArr = obj.optJSONArray("places") ?: JSONArray()
    val places = buildList {
      for (i in 0 until placesArr.length()) {
        val pl = placesArr.optJSONObject(i) ?: continue
        add(
          CurriculumPlace(
            name = pl.optString("name", ""),
            type = pl.optString("type", ""),
            significance = pl.optString("significance", ""),
          )
        )
      }
    }

    val peopleArr = obj.optJSONArray("people") ?: JSONArray()
    val people = buildList {
      for (i in 0 until peopleArr.length()) {
        val pe = peopleArr.optJSONObject(i) ?: continue
        add(
          CurriculumPerson(
            name = pe.optString("name", ""),
            period = pe.optString("period", ""),
            role = pe.optString("role", ""),
            achievements = pe.optString("achievements", ""),
            impact = pe.optString("impact", ""),
          )
        )
      }
    }

    val compArr = obj.optJSONArray("comparisons") ?: JSONArray()
    val comparisons = buildList {
      for (i in 0 until compArr.length()) {
        val c = compArr.optJSONObject(i) ?: continue
        val rowsArr = c.optJSONArray("rows") ?: JSONArray()
        val rows = buildList {
          for (r in 0 until rowsArr.length()) {
            add(rowsArr.optJSONArray(r).toStringList())
          }
        }
        add(
          CurriculumComparisonTable(
            title = c.optString("title", "مقارنة"),
            headers = c.optJSONArray("headers").toStringList(),
            rows = rows,
          )
        )
      }
    }

    val diagArr = obj.optJSONArray("diagrams") ?: JSONArray()
    val diagrams = buildList {
      for (i in 0 until diagArr.length()) {
        val d = diagArr.optJSONObject(i) ?: continue
        add(
          CurriculumDiagramInfo(
            title = d.optString("title", ""),
            caption = d.optString("caption", ""),
            elements = d.optJSONArray("elements").toStringList(),
          )
        )
      }
    }

    val examplesArr = obj.optJSONArray("examples") ?: JSONArray()
    val examples = buildList {
      for (i in 0 until examplesArr.length()) {
        val e = examplesArr.optJSONObject(i) ?: continue
        add(
          CurriculumExample(
            title = e.optString("title", "مثال محلول"),
            problem = e.optString("problem", ""),
            steps = e.optJSONArray("steps").toStringList(),
            finalAnswer = e.optString("final_answer", ""),
            isRealLife = e.optBoolean("is_real_life", false),
          )
        )
      }
    }

    val videosArr = obj.optJSONArray("videos") ?: JSONArray()
    val videos = buildList {
      for (i in 0 until videosArr.length()) {
        val v = videosArr.optJSONObject(i) ?: continue
        add(
          CurriculumVideo(
            videoId = v.optString("video_id", "${lessonId}_v${i + 1}"),
            title = v.optString("title", ""),
            channelName = v.optString("channel_name", ""),
            teacherName = v.optString("teacher_name", ""),
            url = v.optString("url", ""),
            youtubeId = v.optNullableString("youtube_id"),
            durationText = v.optNullableString("duration"),
            role = VideoRole.fromKey(v.optString("role")),
            matchLevel = VideoMatchLevel.fromKey(v.optString("match_level")),
            isAvailable = v.optBoolean("is_available", true),
            requiresInternet = v.optBoolean("requires_internet", true),
          )
        )
      }
    }

    val questionsArr = obj.optJSONArray("questions") ?: JSONArray()
    val questions = buildList {
      for (i in 0 until questionsArr.length()) {
        val q = questionsArr.optJSONObject(i) ?: continue
        add(parseQuestion(q, lessonId, i + 1))
      }
    }

    return CurriculumLesson(
      lessonId = lessonId,
      subjectId = subjectId,
      partNumber = partNumber,
      partTitle = partTitle,
      unitId = unitId,
      unitTitle = unitTitle,
      orderIndex = obj.optInt("order_index", fallbackOrder),
      title = obj.optString("title", ""),
      pageStart = if (obj.has("page_start") && !obj.isNull("page_start")) obj.optInt("page_start") else null,
      pageEnd = if (obj.has("page_end") && !obj.isNull("page_end")) obj.optInt("page_end") else null,
      contentStatus = BookVerificationStatus.fromKey(obj.optString("content_status")),
      objectives = obj.optJSONArray("objectives").toStringList(),
      prerequisites = obj.optJSONArray("prerequisites").toStringList(),
      intro = obj.optString("intro", ""),
      explanationSections = sections,
      keyTerms = terms,
      examples = examples,
      formulasOrRules = obj.optJSONArray("formulas_or_rules").toStringList(),
      commonMistakes = obj.optJSONArray("common_mistakes").toStringList(),
      summaryPoints = obj.optJSONArray("summary_points").toStringList(),
      memorizePoints = obj.optJSONArray("memorize_points").toStringList(),
      quickCheckQuestions = obj.optJSONArray("quick_check").toStringList(),
      videos = videos,
      suggestedVideoSearchQuery = obj.optString("suggested_video_search_query", ""),
      linkedPdfIds = obj.optJSONArray("linked_pdf_ids").toStringList(),
      questions = questions,
      sources = parseSources(obj.optJSONArray("sources")),
      lastVerified = obj.optNullableString("last_verified"),
      editorialNote = obj.optString("editorial_note", ""),
      estimatedMinutes = obj.optInt("estimated_minutes", 20).coerceIn(5, 180),
      codeSnippet = obj.optNullableString("code_snippet"),
      codeLanguage = obj.optNullableString("code_language"),
      contentStage = LessonContentStage.fromKey(obj.optString("content_stage")),
      textbookSource = obj.optString("textbook_source", ""),
      textbookContentStatus = obj.optString("textbook_content_status", ""),
      summarySource = obj.optString("summary_source", ""),
      summaryContentStatus = obj.optString("summary_content_status", ""),
      summarySections = summarySections,
      formulas = formulas,
      workedProblems = workedProblems,
      experiments = experiments,
      timelineEvents = timelineEvents,
      places = places,
      people = people,
      comparisons = comparisons,
      diagrams = diagrams,
      finalReviewPoints = obj.optJSONArray("final_review_points").toStringList(),
      examTips = obj.optJSONArray("exam_tips").toStringList(),
    )
  }

  private fun parseQuestion(q: JSONObject, lessonId: String, fallbackIndex: Int): CurriculumQuestion {
    val wrongReasonsObj = q.optJSONObject("wrong_option_reasons")
    val wrongMap = mutableMapOf<Int, String>()
    if (wrongReasonsObj != null) {
      val keys = wrongReasonsObj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        k.toIntOrNull()?.let { idx -> wrongMap[idx] = wrongReasonsObj.optString(k) }
      }
    }
    return CurriculumQuestion(
      questionId = q.optString("question_id", "${lessonId}_q$fallbackIndex"),
      lessonId = lessonId,
      type = QuestionType.fromKey(q.optString("type")),
      prompt = q.optString("prompt", ""),
      options = q.optJSONArray("options").toStringList(),
      correctOptionIndex = if (q.has("correct_index") && !q.isNull("correct_index")) q.optInt("correct_index") else null,
      modelAnswer = q.optString("model_answer", ""),
      explanation = q.optString("explanation", ""),
      wrongOptionReasons = wrongMap,
      difficulty = q.optString("difficulty", "متوسط"),
      skillMeasured = q.optString("skill", ""),
      marks = q.optInt("marks", 1),
      sourceRef = q.optString("source_ref", "تأليف أصلي لمنصة دروسي (2026–2027)"),
      stageTag = q.optString("stage_tag", "lesson_quiz"),
    )
  }

  private fun parsePdfAssets(arr: JSONArray?, subjectId: String): List<CurriculumPdfAsset> {
    if (arr == null) return emptyList()
    return buildList {
      for (i in 0 until arr.length()) {
        val a = arr.optJSONObject(i) ?: continue
        add(
          CurriculumPdfAsset(
            assetId = a.getString("asset_id"),
            subjectId = subjectId,
            title = a.optString("title", ""),
            documentType = PdfDocumentType.fromKey(a.optString("doc_type")),
            language = a.optString("language", "العربية"),
            sourceUrl = a.optString("source_url", ""),
            isDirectPdf = a.optBoolean("is_direct_pdf", false),
            sourceName = a.optString("source_name", "وزارة التربية والتعليم المصرية"),
            fileSizeBytes = if (a.has("size_bytes") && !a.isNull("size_bytes")) a.optLong("size_bytes") else null,
            versionTag = a.optString("version_tag", "2026-2027"),
            lastUpdated = a.optNullableString("last_updated"),
            verificationStatus = BookVerificationStatus.fromKey(a.optString("verification_status")),
            notes = a.optString("notes", ""),
          )
        )
      }
    }
  }

  private fun parseSources(arr: JSONArray?): List<CurriculumSourceRef> {
    if (arr == null) return emptyList()
    return buildList {
      for (i in 0 until arr.length()) {
        val s = arr.optJSONObject(i) ?: continue
        add(
          CurriculumSourceRef(
            title = s.optString("title", ""),
            url = s.optString("url", ""),
            priority = s.optInt("priority", 1),
            verifiedDate = s.optNullableString("verified_date"),
            note = s.optString("note", ""),
          )
        )
      }
    }
  }

  private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return buildList {
      for (i in 0 until length()) {
        val v = optString(i).trim()
        if (v.isNotEmpty()) add(v)
      }
    }
  }

  private fun JSONObject.optNullableString(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key).trim().takeIf { it.isNotEmpty() }
}
