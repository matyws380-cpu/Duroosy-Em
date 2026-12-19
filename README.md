# دروسي 5.0 — Duroosy (الهوية الملكية • مركز التحديثات • مجتمع دروسي)

تطبيق مذاكرة وتنظيم دراسي متكامل لنظام Android مبني بـ **Kotlin** و**Jetpack Compose** و**Material 3** مع دعم كامل للغة العربية (RTL) والوضعين الداكن والفاتح.

## أبرز المميزات
- **الهوية الملكية الجديدة (Royal Blue) وشخصية دُرّي (Dorry)**: ألوان `#1247A8` و`#071B3A` و`#EAF3FF` و`#FFFFFF` و`#F5F7FB` و`#E5B64B`، مع شخصية دُرّي ثلاثية الأبعاد و10 تعبيرات تفاعلية بـ Compose Canvas.
- **مركز التحديثات الذكي (WorkManager)**: فحص دوري، تنزيل قابل للاستئناف (HTTP `Range`)، خيار `Wi-Fi فقط` افتراضياً، شاشة كاملة بـ 14 حالة فعلية ومؤشر MB/السرعة/الوقت المتبقي، تحقق أمني مشدد (**SHA-256 + سلامة APK + اسم الحزمة + رقم الإصدار + شهادة التوقيع + HTTPS GitHub**)، واحتفاظ بالملف المتحقق منه عند إلغاء التثبيت.
- **مجتمع دروسي — رأيك يطوّرنا (Firebase Firestore)**: تقييمات، آراء بإعجابات وتعليقات وبلاغات إساءة (بدون كشف البريد)، اقتراحات بتصويت مضاد للتكرار وحالات تنفيذ، بلاغات أعطال خاصة (`DR-XXXXXX`)، ولوحة إدارة موثقة خادمياً — مع تسجيل دخول عبر Google (`CredentialManager`) لهذا القسم فقط.
- **دُرّي AI**: مدرس ذكي بذاكرة محادثة متعددة الأدوار، 8 أساليب شرح، عرض Markdown، إدخال صوتي عربي، وقراءة صوتية (TTS).
- **أدوات المذاكرة والتنظيم (بدون إنترنت)**: المواد والدروس، الجدول الذكي، مؤقت التركيز (+ استراحة 5 د)، المراجعة المتباعدة (SM-2)، الامتحانات التجريبية، دفتر الأخطاء، مكتبة PDF، مساعد الحفظ، تدبر وفهم، بنك الأسئلة، ونسخ احتياطي **v4 ZIP (SHA-256)**.

## المتطلبات والبناء والاختبار
- **JDK**: 17 | **Android SDK**: `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`
- **Build & Test**:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ./gradlew :app:assembleDebug
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```

## الملفات التوثيقية
- [`UI_REDESIGN_REPORT.md`](UI_REDESIGN_REPORT.md) — تقرير إعادة التصميم بالهوية الملكية
- [`DEVELOPMENT_AUDIT.md`](DEVELOPMENT_AUDIT.md) — التقرير التقني وما تم تنفيذه وإصلاحه
- [`DEVELOPMENT_ROADMAP.md`](DEVELOPMENT_ROADMAP.md) — خارطة الطريق القادمة
- [`CHANGELOG_AR.md`](CHANGELOG_AR.md) — سجل التغييرات بالعربية
- [`TEST_REPORT.md`](TEST_REPORT.md) — تقرير الاختبارات والتحقق الفعلي
- [`GITHUB_RELEASE_GUIDE.md`](GITHUB_RELEASE_GUIDE.md) — دليل إعداد GitHub Secrets وFirebase Admin والتحديثات
- [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md) — سياسة الخصوصية
