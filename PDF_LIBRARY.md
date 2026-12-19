# مكتبة الكتب والملفات PDF — دُرُوسي 2026–2027

## 1. القدرات التقنية المنفّذة (`PdfLibraryManager.kt` + `PdfLibraryScreen.kt` + `PdfReaderScreen.kt`)
- **التنزيل الآمن عبر `HTTPS` فقط:** يرفض أي رابط لا يبدأ بـ `https://`.
- **دعم الإيقاف المؤقت والاستكمال (`HTTP Range`):** يحفظ الملف الجزئي بامتداد `.part` ويستأنف باستخدام ترويسة `Range: bytes=<offset>-`.
- **منع التكرار والتحقق من المساحة:** `activeJobs` يمنع تنزيل نفس الملف مرتين بالتوازي، و`StatFs` يتحقق من توفر المساحة قبل البدء.
- **التحقق من سلامة الملف (`%PDF-`):** يفحص وجود ترويسة PDF السحرية وحجم لا يقل عن 64 بايت قبل الاستبدال الآمن عبر `.bak`.
- **حذف مؤكّد:** لا يُحذف أي ملف محلي إلا بعد تأكيد صريح في `AlertDialog`.
- **بدون أذونات تخزين عامة:** الحفظ يتم داخل `filesDir/official_books_pdf/` الخاص بالتطبيق.
- **قارئ PDF داخلي مطوّر (`PdfReaderScreen.kt`):**
  - **وضع ليلي (`Night Mode`)** بفلتر عكس ألوان `ColorFilter.colorMatrix`.
  - **وضع ملء الشاشة (`Fullscreen`)** بنقرة واحدة أو عبر زر الشريط العلوي.
  - تكبير/تصغير وسحب مزدوج النقر وشريط تمرير للانتقال السريع بين الصفحات.
  - حماية مفاتيح Room الخارجية: عند فتح كتاب رسمي محمّل بـ `id <= 0` يتم تجاوز حفظ `PdfBookmarkEntity` تلقائياً لمنع خطأ Foreign Key.

## 2. جدول الأصول المسجّلة حالياً (21 بطاقة — جميعها روابط بوابات `is_direct_pdf = false`)

| المعرّف | المادة | النوع | مباشر؟ | الحالة | الرابط |
|---|---|---|---|---|---|
| `ar_part1` | اللغة العربية | `student_part1` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `ar_part2` | اللغة العربية | `student_part2` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `ar_assessments` | اللغة العربية | `assessments` | لا (بوابة) | `link_found_only` | https://darvieg.com/books/baccalaureate-2/ |
| `en_part1` | الإنجليزية | `student_part1` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `en_assessments` | الإنجليزية | `assessments` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `hist_part1` | التاريخ المصري | `student_part1` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `hist_assessments` | التاريخ المصري | `assessments` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `phys_part1` | الفيزياء | `student_part1` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `phys_assessments` | الفيزياء | `assessments` | لا (بوابة) | `link_found_only` | https://darvieg.com/books/baccalaureate-2/ |
| `math_part1` | الرياضيات | `student_part1` | لا (بوابة) | `link_found_only` | https://darvieg.com/books/baccalaureate-2/ |
| `math_assessments` | الرياضيات | `assessments` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `chem_part1` | الكيمياء | `student_part1` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `chem_assessments` | الكيمياء | `assessments` | لا (بوابة) | `not_found` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `prog_part1` | البرمجة والذكاء الاصطناعي | `student_part1` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `prog_assessments` | البرمجة والذكاء الاصطناعي | `assessments` | لا (بوابة) | `link_found_only` | https://trackademi.com/books/sec-2-baccalaureate |
| `acc_part1` | المحاسبة | `student_part1` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `acc_assessments` | المحاسبة | `assessments` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `ba_part1` | إدارة الأعمال | `student_part1` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `psy_part1` | علم النفس | `student_part1` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `lang2_portal` | اللغة الأجنبية الثانية | `student_part1` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |
| `fin_part1` | الثقافة المالية | `student_part1` | لا (بوابة) | `link_found_only` | https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/ |

> **ملاحظة:** لا يتم عرض زر «تحميل PDF» إلا عند ضبط `is_direct_pdf: true` لرابط ملف `.pdf` مباشر وموثّق، وإلا يعرض التطبيق بصدق شارة «بوابة رسمية (ليس PDF مباشر)» وزر «فتح البوابة الرسمية».
