# RELEASE_GUIDE — دليل إصدار Release (DUROOSY 5.0)

*تاريخ التحديث: 19 ديسمبر 2026*

## الحالة الحالية داخل بيئة البناء
**NOT READY FOR PRODUCTION** — يوجد فقط `debug.keystore` داخل بيئة البناء الحالية، ولا يوجد مفتاح توقيع الإنتاج (`my-upload-key.jks`) أو متغيرات البيئة المطلوبة لتوقيع Release APK/AAB. **لا يُعتَبر Debug APK إصدار إنتاج.**

## متغيرات البيئة المطلوبة لتوقيع الإنتاج (`app/build.gradle.kts`)
يقرأ إعداد `signingConfigs.release` القيم التالية بأمان من البيئة (لا تضع كلمات المرور داخل الكود أو Git):
- `KEYSTORE_PATH`: المسار الكامل لملف `.jks` أو `.keystore`
- `STORE_PASSWORD`: كلمة مرور مخزن المفاتيح
- `KEY_PASSWORD`: كلمة مرور المفتاح الخاص

## خطوات بناء Release موقّع محلياً أو عبر GitHub Actions
1. احتفظ بنسخة آمنة من `my-upload-key.jks` خارج المستودع.
2. أضف Secrets في مستودع `matyws380-cpu/Duroosy-Em` (أو بيئتك المحلية).
3. تحقّق من اختبارات الوحدة والـ Robolectric:
   ```bash
   ./gradlew :app:testDebugUnitTest --no-daemon
   ```
4. ابنِ ملف AAB لمتجر Google Play:
   ```bash
   ./gradlew :app:bundleRelease --no-daemon
   ```
5. ابنِ APK موقّع للتوزيع المباشر عبر GitHub Releases:
   ```bash
   ./gradlew :app:assembleRelease --no-daemon
   ```
6. حدّث `latest.json` بقيمة `versionCode` و`sha256` الحقيقية لملف الـ APK المنشور.
7. انشر قواعد `firestore.rules` على مشروع Firebase الإنتاجي.
