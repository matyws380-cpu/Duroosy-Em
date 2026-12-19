# FIREBASE_SETUP — إعداد Firebase وقواعد CMS (DUROOSY 5.0)

*تاريخ التحديث: 19 ديسمبر 2026*

## 1. الخدمات المفعّلة في المشروع
- **Firebase Authentication**: تسجيل الدخول بـ **Google Sign-In فقط** عبر Jetpack `CredentialManager` (`signInAnonymously()` و`signInWithEmailAndPassword()` غير مستخدمَين إطلاقاً).
- **Cloud Firestore**: قاعدة البيانات المُدارة بمعرّف `R.string.firestore_database_id`.
- **Firebase AI Logic + App Check**: لخدمات دُرّي الذكي دون تضمين مفاتيح Gemini API داخل الكود.

## 2. مجموعات Firestore وقواعد الأمان (`firestore.rules`)
- **المجتمع (موجودة مسبقاً)**: `admins`, `app_ratings`, `community_opinions` (+ `likes`/`comments`), `feature_suggestions` (+ `votes`), `bug_reports`, `content_reports`, `user_notifications`.
- **مجموعات CMS للمنهج (مُضافة حديثاً — قراءة للمسجّلين وكتابة للمشرفين فقط)**:
  - `curriculum_manifest/{docId}` (يقرأ `CurriculumCmsSync` المستند `active`)
  - `curriculum_lessons/{lessonId}`
  - `subjects/{subjectId}`
  - `learning_paths/{pathId}`
  - `video_resources/{videoId}`
  - `pdf_resources/{assetId}`
  - `quizzes/{quizId}`
  - `questions/{questionId}`
  - `image_assets/{imageId}`
  - `app_config/{configId}`
- **قاعدة افتراضية**: `match /{document=**} { allow read, write: if false; }`.

## 3. المزامنة الآمنة دون إنترنت (`CurriculumCmsSync.kt`)
- لا تطلب تسجيل دخول لاستخدام التطبيق — المحتوى المدمج محلياً (`assets/curriculum/*.json`) يعمل بالكامل دون إنترنت.
- عند ضغط الطالب المسجّل على زر المزامنة في `CurriculumBrowserScreen`:
  1. يقرأ `curriculum_manifest/active`.
  2. يتحقق من صحة JSON وعدم وجود معرّفات مكرّرة.
  3. يحفظ ذرياً إلى `filesDir/curriculum/bac_2026_2027_remote.json`.
  4. يعيد تحميل الفهرس فوراً أو يعود بأمان للمحتوى المحلي عند أي خطأ.

## 4. نشر القواعد
بعد تعديل `firestore.rules`، يُنصح بنشر القواعد إلى مشروع Firebase عبر أداة النشر أو Firebase CLI:
```bash
firebase deploy --only firestore:rules
```
