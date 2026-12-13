# أذكار الصباح والمساء

تطبيق أندرويد مستقل يعمل بدون إنترنت. الأذكار والعدّاد والمظهر والتذكيرات تُحفظ على الجهاز. لا حسابات، لا إعلانات، لا صلاحية للإنترنت.

- المجموعتان مستقلتان. ينقص المتبقّي بالضغط، ويُفتح أول ذكر لم يكتمل تلقائيًا. يُحفظ الإنجاز حسب تاريخ الجهاز المحلي.
- التذكيرات اختيارية. دقة التذكير العادي تعتمد على نظام الجهاز؛ خيار الوقت بالضبط يحتاج إذن أندرويد الخاص على الأجهزة الحديثة. لا يظهر تذكير لمجموعة اكتملت في اليوم نفسه.
- تمييز فترة الصباح والمساء يُحسب دون شبكة على توقيت القاهرة، ويُخفى في المناطق الزمنية الأخرى بدل تخمين المدينة. أوقات التذكير يختارها المستخدم ولا تعتمد على هذه الفترة.
- توثيق النص والمراجع في [`content/sources.md`](content/sources.md)، وليس في الواجهة.

## Build

Android SDK 36, Java 17. `./gradlew testDebugUnitTest assembleRelease`. For a signed distribution build, set `SABAH_KEYSTORE` and `SABAH_KEYSTORE_PASSWORD`; do not commit private signing material. `./gradlew assembleDebug assembleDebugAndroidTest` then `bash ci/emulator.sh` runs the emulator checks.
