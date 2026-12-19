# مصادر الفيديو التعليمية — دُرُوسي 2026–2027

## 1. الحالة الصادقة للفيديوهات المربوطة بكل درس
- **عدد روابط الفيديو المربوطة مباشرة داخل الدروس:** **0**.
- لم يتم إدراج أي `youtube_id` مخمّن أو غير متحقق منه في ملفات JSON (`videos: []`).
- بدلاً من ذلك يوفّر كل درس:
  1. رسالة واضحة وصادقة: **«لم يتم العثور على فيديو موثوق مرتبط بعد»**.
  2. حقل `suggested_video_search_query` مخصّص لكل درس.
  3. زر **«ابحث في القنوات التعليمية»** ينقل الطالب مباشرةً إلى `SubjectVideosScreen` داخل التطبيق.

## 2. القنوات التعليمية المعتمدة والمتحقق منها (`EducationalCatalog.kt`)
تم التحقق سابقاً وإصلاح معرّفات القنوات والـ handles لحل أخطاء 404/URL في `YouTubePlaylistHelper.kt`:
- معرّفات القنوات (`UC...`) المحدّثة والمفعّلة داخل التطبيق:
  - `UCdur25RCItdfoXA89ORWSkw`
  - `UC7fHSfm6zxGJYC-P7RMzX7w`
  - `UCuFTsaKokXaSn3LlbvA9tdg`
  - `UClvucpj2qZ3OUM2not9YVpA`
  - `UCnxju7_Ug6VbC6en6tBL6Aw`
  - `UCSNkfKl4cU-55Nm-ovsvOHQ`
  - `UCveX_0uBOHVHbpV838OGXVA`
- الـ handles المفعّلة والمحمية بتحليل HTML من `extractChannelIdFromHtml`:
  - `@amroragab`, `@elkheta-seniors`, `@PhysicsMahmoudMagdy`, `@-mrlotfyzahran4469`, `@مستر-احمد-سرور`, `@magfullmark`

## 3. المشغّل الداخلي (`LessonStudyScreen` & `InAppVideoPlayerDialog`)
- يعتمد على `WebView` + `https://www.youtube-nocookie.com/embed/{youtubeId}?rel=0&playsinline=1&start={safeStart}`.
- يدعم:
  - **وضع ملء الشاشة** داخل حوار أسود كامل.
  - **معامل `startSeconds`** لاستئناف المشاهدة من الموضع المحفوظ في `CurriculumProgressStore.videoPositionsSeconds`.
  - تقييد التنقل داخل `WebViewClient` لنطاقَي `youtube-nocookie.com` و`youtube.com` فقط.
  - تنظيف الـ `WebView` داخل `DisposableEffect` لمنع تسرب الذاكرة.
- **قاعدة إكمال الدرس:** الضغط على «تسجيل مشاهدة» أو مشاهدة الفيديو وحدها ترفع التقدّم إلى `+25%` فقط (`IN_PROGRESS`) ولا تُكمِل الدرس أبداً دون قراءة الشرح وإتمام التدريبات/الاختبار.
