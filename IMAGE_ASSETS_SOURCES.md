# IMAGE_ASSETS_SOURCES — مصادر النظام البصري والأغلفة

*تاريخ التحديث: 19 ديسمبر 2026*

## 1. الملخص العام
- **إجمالي الصور النقطية المدمجة محلياً**: **17 صورة** (`981,016` بايت ≈ **0.94 MB**).
- **أغلفة المواد الـ 13 الجديدة (WebP 960×540 جودة 82)**: `816,578` بايت ≈ **0.78 MB** (مُخفَّضة من ~9.78 MB بعد الضغط).
- **الروابط الخارجية المخمّنة للصور**: **صفر (`sourceUrl: null`)** — جميع الصور مدمجة محلياً وتعمل دون إنترنت.
- **البيان البرمجي**: متوفر في `image_assets_manifest.json` (الجذر) و`app/src/main/assets/curriculum/image_assets_manifest.json`.

## 2. أغلفة المواد الـ 13 (`sourceType: generated_by_duroosy`)
| الملف (`app/src/main/res/drawable/`) | المادة | الحجم (بايت) |
|---|---|---:|
| `img_subj_arabic.webp` | اللغة العربية | 94,820 |
| `img_subj_english.webp` | اللغة الإنجليزية | 63,822 |
| `img_subj_history.webp` | التاريخ المصري | 44,954 |
| `img_subj_physics.webp` | الفيزياء | 74,426 |
| `img_subj_mathematics.webp` | الرياضيات | 64,290 |
| `img_subj_chemistry.webp` | الكيمياء | 46,032 |
| `img_subj_programming.webp` | البرمجة والذكاء الاصطناعي | 46,130 |
| `img_subj_accounting.webp` | المحاسبة | 50,840 |
| `img_subj_business.webp` | إدارة الأعمال | 72,212 |
| `img_subj_psychology.webp` | علم النفس | 79,550 |
| `img_subj_second_lang.webp` | اللغة الأجنبية الثانية | 96,406 |
| `img_subj_financial.webp` | الثقافة المالية | 36,992 |
| `img_subj_pe.webp` | التربية الرياضية | 46,104 |

## 3. الأصول المدمجة السابقة (`sourceType: bundled_existing_duroosy`)
- `img_study_hero.jpg` (59,157 بايت) — بانر قسم المكتبة والدراسة
- `img_ai_assistant.jpg` (43,368 بايت) — المساعد الذكي
- `img_dorry_mascot.jpg` (33,275 بايت) — شخصية دُرّي
- `img_empty_backlog.jpg` (28,638 بايت) — حالات الفراغ

## 4. الرسوم التوضيحية داخل الدروس
- جميع الرسوم التوضيحية داخل `LessonStudyScreen` (`LessonEducationalDiagramCard`) مُولّدة برمجياً بـ Jetpack Compose `Canvas` وVector وتعمل 100% دون إنترنت دون أي حقوق خارجية.

## 5. تنويه أغلفة الكتب
- أغلفة الكتب العمودية في `PdfLibraryScreen` تحمل وسم **«دُرُوسي • بديل»** بوضوح لتمييزها عن أي غلاف رسمي ممسوح ضوئياً من وزارة التربية والتعليم.
