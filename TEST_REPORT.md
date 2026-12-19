# TEST_REPORT — تقرير الاختبارات والبناء (DUROOSY 5.0 | 2026–2027)

*تاريخ التشغيل: 19 ديسمبر 2026*

## 1. بناء المشروع (`compile_applet`)
- **النتيجة**: **نجح (`Build succeeded - the applet is compiled`)**.

## 2. اختبارات الوحدة وRobolectric (`./gradlew :app:testDebugUnitTest --no-daemon`)
- **النتيجة**: **`BUILD SUCCESSFUL in 36s`** (`33 actionable tasks: 7 executed, 26 up-to-date`).
- **ما تم التحقق منه داخل `CurriculumSystemTest.kt`**:
  - وجود جميع المواد الـ 13، و**54 درساً** على الأقل (31 عربية مكتملة الشرح والأمثلة والمصطلحات).
  - دمج **البنك المعياري للأسئلة (`curriculum/banks/arabic_questions.json`)** بنجاح للوصول إلى **430 سؤالاً** (`356` للعربية بمعدل **7–16 سؤالاً لكل درس**، **0 معرّفات مكررة** و**0 أسئلة شكلية**).
  - التحقق من **أرقام الصفحات الحقيقية (`pageStart`/`pageEnd`) لجميع دروس اللغة العربية الـ 31** وبقاء `pageStart == null` لباقي المواد الـ 12 حتى فحص ملفاتها الرسمية.
  - التحقق من وجود **4 ملفات PDF مباشرة ومحقّقة للغة العربية** بروابط `https://` وأحجام ملفات فعلية موجبة (`fileSizeBytes > 0`).
  - وجود `estimatedMinutes > 0` وإجابة نموذجية وتفسير غير فارغَين لكل سؤال.
  - مطابقة دوال التجميع `questionsForSubject` و`questionsForUnit` للاختبارات الشاملة واختبارات الوحدات.
  - سلامة حفظ واسترجاع `bookmarkedLessonIds` و`readingFontScale` و`lessonScrollPositions` و`attemptsCount` و`weakQuestionIds`.
  - وجود 13 غلاف WebP فريد وبيان `image_assets_manifest.json` السليم (17 أصلاً).
  - قبول `%PDF-` الحقيقي ورفض HTML الفارغ، ورفض الحمولات الفارغة/المكرّرة في `CurriculumCmsSync`.

## 3. حدود الاختبار داخل البيئة السحابية
- لا يتوفر محاكي Android أو `adb` داخل الحاوية.
- لم يتم بناء Release موقّع لعدم وجود `my-upload-key.jks` أو متغيرات البيئة داخل الحاوية.
