# FIXES_REPORT — دُرُوسي (DUROOSY 5.0)

*تاريخ التحديث: 19 ديسمبر 2026*

## الإصلاحات المنفّذة والمحقّقة
1. **إصلاح انهيار جلب قنوات يوتيوب (`YouTubePlaylistHelper.kt` & `EducationalCatalog.kt`)**:
   - معالجة الروابط ومعرّفات `@handle` بصورة آمنة وتجنّب `IllegalArgumentException` عند جلب القنوات المنسّقة.
2. **تحسين التباين وظهور النصوص السوداء والداكنة**:
   - توحيد ألوان النصوص الصريحة عبر شاشات التطبيق، `PdfReaderScreen.kt`، و`InAppVideoPlayerDialog.kt`.
3. **ضغط واجهة `HomeScreen` ودعم الثيمات والخلفيات**:
   - تصغير البطاقات الكبيرة لتحسين الرؤية بدون تمرير زائد، وإضافة 12 ثيماً مع دعم خلفية صورة مخصّصة مع طبقة تباين للنص.
4. **إصلاح حفظ علامات PDF (`StudyRepository.savePdfBookmark`)**:
   - إضافة حارس يمنع أخطاء Foreign Key عند محاولة حفظ علامة لملف مؤقت (`fileId <= 0L`).
5. **إصلاح تحذير الإهمال في اختبارات Unit/Robolectric (`CurriculumSystemTest.kt`)**:
   - استبدال `createTempDir` بـ `kotlin.io.path.createTempDirectory("pdf_test").toFile()`.
6. **تنظيف وتحسين صور أغلفة المواد**:
   - إزالة الهامش الأبيض الخارجي من `img_subj_second_lang` وتحويل الـ 13 صورة إلى WebP `960×540` بجودة 82، لتخفيض الحجم من ~9.78 MB إلى ~0.78 MB.
7. **تنظيف `CurriculumVisuals.kt`**:
   - إزالة الاستيرادات غير المستخدمة (`PI`, `cos`, `sin`) وإظهار `docTypeLabel` داخل `BookCoverThumbnail`.
8. **ترقية المزامنة السحابية (`CurriculumCmsSync.kt`) وقواعد Firestore**:
   - إضافة فحص تكامل البيانات ومنع المعرّفات المكررة والكتابة الذرية (`tmp` → `renameTo`) عند جلب `curriculum_manifest/active`.
