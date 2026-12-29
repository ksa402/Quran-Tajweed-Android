# Quran Tajweed — القرآن الكريم بالتجويد الملون

<a href="https://rookieenough.github.io/Orion-Data/app/?id=quran-tajweed-android"><img src="https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png" alt="Get it on Orion Store" height="56"></a>

> **100% Offline • On-Device AI Voice Tracking (Tilawa v6) • FOSS (MIT) • Material 3 • 604 Madinah Mushaf Fonts • Arabic & English (RTL / LTR)**

- **Package ID:** `com.qurantajweed.app`
- **Version:** `2.11.3`
- **Min SDK:** Android 8.0 (API 26) • **Target SDK:** Android 16 (API 36)
- **License:** [MIT](./LICENSE)
- **🌐 نسخة الويب (جرّب التطبيق مباشرة من المتصفح) / Live Web Version:** **[ksa402.github.io/Quran-Tajweed-Web](https://ksa402.github.io/Quran-Tajweed-Web/)** ([المستودع / Source Repo](https://github.com/ksa402/Quran-Tajweed-Web))
- **Privacy Policy / سياسة الخصوصية:** [docs/privacy.html](./docs/privacy.html)
- **FOSS Store Metadata:** Full [Fastlane Metadata](./fastlane/metadata/android) & [`.fdroid.yml`](./.fdroid.yml) included for **Obtainium**, **Neo Store**, **Droid-ify**, **Orion**, **IzzyOnDroid**, and **F-Droid**.

---

## Screenshots / لقطات الشاشة

| القراءة بالتجويد الملون / Tajweed Reader | قائمة السور / Surahs Home | العلامات المرجعية / Bookmarks | الإعدادات / Settings |
| :---: | :---: | :---: | :---: |
| <img src="./fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpeg" width="200" alt="Tajweed Reader" /> | <img src="./fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpeg" width="200" alt="Surahs Home" /> | <img src="./fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpeg" width="200" alt="Bookmarks" /> | <img src="./fastlane/metadata/android/en-US/images/phoneScreenshots/4.jpeg" width="200" alt="Settings" /> |

---

## العربية

تطبيق أندرويد مفتوح المصدر لقراءة القرآن الكريم برسم المصحف الشريف (خطوط مجمع الملك فهد للطباعة - 604 صفحة) مع تلوين أحكام التجويد السبعة بدقة عالية، وميزة **متابعة التلاوة والتمرير بالصوت عبر الذكاء الاصطناعي المحلي (Tilawa v6)** — ويعمل **بالكامل بدون إنترنت**.

### المميزات الرئيسية
- **متابعة التلاوة والتمرير بالصوت (ذكاء اصطناعي محلي بدون إنترنت):**
  - مدمج بمحرك **[Tilawa](https://github.com/yazinsai/tilawa) بآخر إصداراته** (v6: نموذج تتبع ومدقّق، أصغر من v3 بنحو النصف) ويعمل محلياً بالكامل عبر `ONNX Runtime Android` دون إرسال أي صوت للإنترنت.
  - يُحمَّل النموذج (37 MB) **لمرة واحدة فقط** من الإعدادات (مع التحقق من بصمة SHA-256)، وبعدها يُفعّل التتبع بالصوت تلقائياً ويعمل بدون اتصال بالإنترنت نهائياً.
  - **تمرير تلقائي بناءً على صوتك فقط:** يتتبع قراءتك كلمة بكلمة مع تظليل خلفي زمردي للكلمة الحالية، وينزل المصحف بسلاسة مع تقدّم تلاوتك (لا يرتبط بسرعة زمنية ثابتة).
  - **الانتقال التلقائي للسورة التالية:** عند قراءة آخر كلمة من السورة ينتقل التطبيق (بعد ثانية ونصف) إلى السورة التالية ويبقى التتبع الصوتي شغالاً. مفعّل افتراضياً ويمكن إيقافه من الإعدادات.
  - **تنبيهات أخطاء القراءة والتجاوز (اختيارية — مغلقة افتراضياً):** يمكنك تفعيلها من الإعدادات للتنبيه عند الخطأ في كلمة، أو تجاوز كلمة، أو إضافة كلمة، أو تجاوز آيات مع تظليل موضع التنبيه على المصحف.
- **أحكام التجويد الملونة (أو المصحف العادي):** تلوين الحروف وفق أحكام التجويد السبعة المعتمدة مع دليل تفاعلي للألوان، وإمكانية التبديل إلى المصحف العادي بلون موحد.
- **قراءة مستمرة وسلسة (120Hz):** عرض متواصل للآيات مع حفظ لحظي لموضع القراءة، وتوسيط تلقائي للآية عند تدوير الشاشة بين الطول والعرض.
- **4 سمات مريحة للعين:** أسود عميق (OLED)، داكن كحلي (Dark)، ورق دافئ (Sepia)، وأبيض نهاري (Light).
- **دعم كامل للغتين العربية والإنجليزية:** يتبع لغة الجهاز تلقائياً مع إمكانية التغيير اليدوي من الإعدادات ودعم كامل للاتجاهين (RTL / LTR).
- **أدوات قراءة متقدمة:** نزول تلقائي بالسرعة أو بالصوت، تكبير وتصغير الخط، إشارات مرجعية، تذكير بسورة الكهف يوم الجمعة، وبحث سريع باسم السورة أو رقم الصفحة أو نص الآية (يدعم البحث مثل `2:255`).
- **إبقاء الشاشة مضاءة:** تبقى الشاشة مضاءة تلقائياً أثناء فتح التطبيق.
- **المتابعة في الخلفية (اختيارية):** يكمل التطبيق متابعة قراءتك لو انتقلت لتطبيق آخر، ويتوقف تلقائياً بعد سكوت طويل. **الأرقام الإنجليزية** خيار في الإعدادات.
- **حساب جوجل ومزامنة سحابية (اختيارية):** مزامنة آخر موضع والعلامات وسجل القراءة بين الجوال والويب (التفاصيل بالأسفل).

### التحميل والتثبيت / تجربة نسخة الويب
- **تجربة التطبيق مباشرة عبر المتصفح (نسخة الويب الكاملة):** يمكنك استخدام وتجربة التطبيق بكامل مميزاته (بما فيها التتبع بالصوت عبر الذكاء الاصطناعي المحلي) مباشرة على موقع الويب: **[https://ksa402.github.io/Quran-Tajweed-Web/](https://ksa402.github.io/Quran-Tajweed-Web/)** (الكود المصدري: **[Quran-Tajweed-Web](https://github.com/ksa402/Quran-Tajweed-Web)**).
- يمكنك تحميل ملف تطبيق الأندرويد من صفحة [الإصدارات (**Releases**)](../../releases/latest) أو إضافته في متاجر التطبيقات مفتوحة المصدر (مثل Obtainium / Neo Store / Orion):
- آخر إصدار: **[صفحة الإصدارات (Releases)](../../releases/latest)** (`v2.11.3` • مضغوط ومحسن بـ R8). يوجد ملفان: `arm64-v8a` لمعظم الجوالات الحديثة، و`armeabi-v7a` للأجهزة القديمة 32 بت.

### البناء من المصدر
يتطلب JDK 17 أو أحدث وAndroid SDK 36.

```bash
cd android-app
./gradlew assembleRelease
```

---

## English

An open-source, **100% offline** Android application (**Quran Tajweed**) for reading the Noble Quran rendered with authentic Madinah Mushaf calligraphy (604 per-page King Fahad Complex fonts), accurate **color-coded Tajweed** layers, and **on-device AI voice recitation tracking** powered by **Tilawa v6**.

### Key Features
- **On-Device AI Voice Recitation Tracking (100% Offline):**
  - Powered by the latest **[Tilawa](https://github.com/yazinsai/tilawa)** model (v6: a tracker and a verifier, about half the size of v3) running natively via `ONNX Runtime Android` — audio never leaves your device.
  - One-time download of the 37 MB local model in Settings (SHA-256 verified); once downloaded, voice tracking activates automatically and works **100% offline**.
  - **Voice-Driven Auto-Scroll:** Follows your recitation word-by-word with a clean emerald word highlight and scrolls the Mushaf smoothly at your exact reading pace (not a fixed timer).
  - **Auto-advance to the next surah:** after you read the last word of a surah the app moves on to the next one (after 1.5 s) and keeps voice tracking running. ON by default; can be turned off in Settings.
  - **Optional Mistake & Skip Alerts (OFF by default):** Toggle in Settings to highlight wrong words, omitted words, added words, and skipped passages with a non-intrusive live alert banner.
- **Color-Coded Tajweed & Standard Mode:** Highlights the 7 standard Tajweed rules with an interactive color guide, plus an option to switch to a monochrome standard Mushaf.
- **Fluid Continuous Reading:** Smooth 120fps vertical scrolling with automatic reading-position saving, instant resume banner, and focal-centered orientation lock when rotating between portrait and landscape.
- **4 Eye-Comfort Themes:** Pure OLED Black, Dark Slate, Warm Sepia Paper, and Daylight White.
- **Full Bilingual UI (Arabic & English):** Automatically adapts to your device's default language (RTL for Arabic, LTR for English) with manual language switching in Settings.
- **Smart Reader Tools:** Voice-driven or variable-speed auto-scroll, customizable font size, bookmarks, Friday Surah Al-Kahf reminder, quick Surah/Ayah jump modal, and fast search by Surah name (Arabic/English), page number, or verse key (e.g., `2:255`).
- **Always-On Screen:** Keeps the display awake automatically while the app is open.
- **Background following (optional):** keeps following your recitation when you switch apps and stops by itself after a long silence. **Western digits** option in Settings.
- **Google account & optional cloud sync:** keeps your last position, bookmarks and reading history in sync between phone and web (details below).

### Download & Install / Try the Web Version
- **Try directly in your browser (Full Web Edition):** You can try and use the full web version (including on-device AI voice recitation tracking) right here: **[https://ksa402.github.io/Quran-Tajweed-Web/](https://ksa402.github.io/Quran-Tajweed-Web/)** (Source repo: **[Quran-Tajweed-Web](https://github.com/ksa402/Quran-Tajweed-Web)**).
- Download the Android APK directly from the **[Releases](../../releases/latest)** tab or add this repository URL to **Obtainium / Neo Store / Orion**:
- Latest APK: **[Releases](../../releases/latest)** (`v2.11.3` • R8-shrunk release build). Two files: `arm64-v8a` for most modern phones, `armeabi-v7a` for old 32-bit devices.

### Build from Source
Requires JDK 17 or newer and Android SDK 36.

```bash
cd android-app
./gradlew assembleRelease
```

---

## License & Credits / الرخصة والحقوق

- The [MIT License](./LICENSE) covers the application source code.
- The Quran fonts (King Fahd Quran Printing Complex) and the Quran text and Tajweed data belong to their respective owners and remain subject to their terms.
- On-device voice recitation tracking uses **[Tilawa](https://github.com/yazinsai/tilawa)** (MIT License) and **ONNX Runtime Android** (MIT License).

رخصة [MIT](./LICENSE) تشمل الكود المصدري للتطبيق. خطوط المصحف (مجمع الملك فهد لطباعة المصحف الشريف) ونص القرآن وبيانات التجويد حقوقها لأصحابها وتخضع لشروطهم. كما يعتمد التتبع الصوتي المحلي على مشروع **[Tilawa](https://github.com/yazinsai/tilawa)** (رخصة MIT) و**ONNX Runtime Android**.

---

## Support / الدعم

If you find this project helpful, you can support its development here:
- **Buy Me a Coffee:** https://buymeacoffee.com/ksa402

## ☁️ المزامنة السحابية بحساب جوجل / Cloud sync with Google

سجّل الدخول من **الإعدادات ← الحساب والمزامنة السحابية** لمزامنة آخر موضع قراءة (لكل جهاز على حدة) والعلامات المرجعية وسجل القراءة بين الجوال و[نسخة الويب](https://ksa402.github.io/Quran-Tajweed-Web/). اختيارية. تُرسَل التغييرات فقط (سجل بسجل) وليس الملف كله، وتعمل أولاً دون إنترنت ثم تُرفع عند توفر الاتصال. **المزامنة التلقائية** مفعّلة افتراضياً (رفع كل 30 ثانية أثناء القراءة وسحب كل دقيقة)، ويمكن إيقافها واستخدام زر **«مزامنة الآن»** يدوياً.

Sign in from **Settings → Account & Cloud Sync** to keep your last reading position (kept per device), bookmarks and reading history in sync with the [web version](https://ksa402.github.io/Quran-Tajweed-Web/). It is optional. Sync is incremental (per record, not the whole file) and offline-first: changes are queued and uploaded when you are online. **Auto-sync** is ON by default (push every 30 s while reading, pull every minute); you can turn it off and use **Sync now** manually. Data lives under `users/{uid}/sessions`, `/bookmarks` and `/devices` in your own account (Firebase Auth + Cloud Firestore, free plan, no analytics); rules (`firestore.rules`) are in the web repo.

## 🕘 سجل القراءة / Reading History

أيقونة الساعة بجانب الإعدادات تفتح **سجل القراءة**: يُسجَّل تلقائيًا اسم السورة ونطاق الآيات ووقت كل جلسة. تُدمج جلسات السورة الواحدة في اليوم نفسه إذا كانت آياتها متصلة في بطاقة واحدة قابلة للتوسيع (زر «N جلسات قراءة»)، ويظهر وقت آخر قراءة ومصدرها (أندرويد / ويب). الضغط على أي سجل يفتحه عند آخر آية قرأتها. بطاقة «تابع القراءة» تعرض آخر موضع على كل جهاز. مستقل عن العلامات المرجعية، ويُحفظ ضمن ملف XML ويتزامن مع السحابة.

The clock icon next to Settings opens the **Reading History**: the surah, verse range and time of every reading session are recorded automatically. Sessions of the same surah on the same day whose verses connect are merged into one expandable card ("N reading sessions"), showing the time of the latest reading and where it was read (Android / Web). Tapping a record opens it at the last verse you read. The Continue card shows the last position on each device. It is independent of bookmarks, is stored in the XML backup and syncs to the cloud.

## 🧠 نموذج التتبع الصوتي والترخيص / Voice model & license

- **تلقائيًا على آخر إصدار:** كل يوم يأخذ هذا المستودع نسخة احتياطية من أي إصدار جديد من [Tilawa](https://github.com/yazinsai/tilawa) (انظر الإصدارات `tilawa-backup-*`)، ويختبره على تلاوات حقيقية، وإذا نجح صار الافتراضي في التطبيق والموقع دون تحديث. إذا لم يتوافق مع المحرك تُفتح مسألة (Issue) ويبقى الإصدار الحالي.
- **اختيار إصدار أقدم:** الإعدادات ← المتابعة بالصوت ← إصدار النموذج.
- **المدقّق:** جزء من v6 نفسه (ومع v3 يعمل مدقّق v5 المنفصل). عند تفعيل تنبيهات الأخطاء، يتحقق من الحروف والحركات في كل كلمة. أحكام التجويد (الغنة والقلقلة والمد…) لا يُحكم عليها لأنها تعطي تنبيهات خاطئة على القرّاء المتقنين.
- **Always the newest version:** every day this repository backs up any new [Tilawa](https://github.com/yazinsai/tilawa) release (see the `tilawa-backup-*` releases), checks it on real recitations and, if it passes, makes it the default in the app and on the website without an app update ([`models/models.json`](./models/models.json)). If the engine cannot run it, an issue is opened and the current version stays.
- **Older versions:** Settings → Voice tracking → Model version.
- **Verifier:** part of v6 itself (v3 uses the separate v5 one). With mistake alerts on, it checks the letters and vowels of each word. Tajweed rules (ghunna, qalqalah, madd…) are not judged: they gave false alerts on well-known reciters.
- Every download is checked against its SHA-256. v6, v3 and v5 weights: **MIT**; v2 weights: **CC BY 4.0**; unmodified, by the [Tilawa](https://github.com/yazinsai/tilawa) project. Licence and data credits are in `LICENSE-tilawa.txt` and `NOTICE-tilawa.md` in the backup releases.
