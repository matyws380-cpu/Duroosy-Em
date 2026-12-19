# CHANGELOG — سجل تغييرات دُرُوسي (DUROOSY 5.0)

## [5.0.2] — 2026-12-19 (Visual & Educational Release Preparation)
### مضاف
- **نظام بصري متكامل**: 13 غلاف WebP فريد لمواد البكالوريا المصرية (مُحسّنة إلى `960×540` بحجم `~0.78 MB`) + بيان الأصول `image_assets_manifest.json` + توثيق `IMAGE_ASSETS_SOURCES.md`.
- **أغلفة الكتب البديلة**: تصميم `BookCoverThumbnail` داخل `PdfLibraryScreen` بوسم واضح «دُرُوسي • بديل».
- **رسوم توضيحية تعليمية برمجية**: `LessonEducationalDiagramCard` داخل `LessonStudyScreen` يعمل 100% دون إنترنت.
- **توسيع بنك الأسئلة**: إضافة 49 سؤالاً أصلياً ليصبح الإجمالي **67 سؤالاً** (صفر تكرار، بحد أدنى سؤالان لكل درس في المواد الـ 13).
- **مزامنة Firestore CMS الاختيارية**: إضافة `CurriculumCmsSync.kt` وزر الفحص في `CurriculumBrowserScreen` وتوسيع `firestore.rules` بمجموعات CMS للقراءة للمسجّلين والكتابة للمشرفين فقط.
- **مجموعة تقارير كاملة**: `FINAL_AUDIT.md`, `FIXES_REPORT.md`, `FEATURES_STATUS.md`, `CURRICULUM_AUDIT.md`, `BOOKS_COMPLETENESS.md`, `LESSONS_COMPLETENESS.md`, `QUESTIONS_COMPLETENESS.md`, `CONTENT_SOURCES.md`, `IMAGE_ASSETS_SOURCES.md`, `FIREBASE_SETUP.md`, `RELEASE_GUIDE.md`, `DEVELOPMENT_PROGRESS.md`.

### مُصلَّح
- إزالة استيرادات غير مستخدمة في `CurriculumVisuals.kt` وإظهار نوع المستند على أغلفة الكتب.
- قص الهامش الأبيض الخارجي من `img_subj_second_lang` وتحويل جميع الأغلفة إلى WebP خفيف.

## [5.0.1] — 2026-12-18
- إضافة منظومة البكالوريا المصرية 2026–2027 (13 مادة، 19 درساً، مكتبة PDF الداخلية، مشغّل يوتيوب آمن، تخزين تقدّم الطالب).
- إصلاح انهيار جلب قنوات يوتيوب في `YouTubePlaylistHelper.kt`.
- تحسين التباين وإضافة 12 ثيماً مع دعم خلفية صورة مخصّصة وربط `UpdateConfig` بـ `matyws380-cpu/Duroosy-Em`.
