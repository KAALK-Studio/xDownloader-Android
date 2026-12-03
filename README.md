# xDownloader

**English** | **[فارسی](#xdownloader-persian)**

**xDownloader** is a modern Android download manager developed by **Hoorband** for fast, reliable **HTTP/HTTPS** and **BitTorrent/Magnet** transfers. Built with Kotlin and Jetpack Compose, it combines a desktop-grade segmented download engine, interactive security and authentication handling, granular queue control, live telemetry, and full **English / Persian** localization in a clean, adaptive interface.

---

## Key Features

### 1. Multi-Segment HTTP/HTTPS Acceleration
- **Configurable Segments (1–32 per file):** Splits supported HTTP/HTTPS downloads into parallel byte-range chunks for faster throughput, automatically falling back to single-stream transfers when a server does not advertise `Accept-Ranges`.
- **Reliable Resume Support:** Tracks downloaded byte ranges and validates `ETag` / `Last-Modified` headers so stopped or paused downloads resume cleanly instead of restarting from zero.
- **Batch Link Entry:** Add multiple mixed HTTP/HTTPS URLs, magnet links, and `.torrent` files at once (separated by spaces or lines), paste directly from clipboard, or import local `.torrent` files.

### 2. Full BitTorrent & Magnet Support
- **Magnet Metadata & File Selection:** Resolves magnet metadata and trackers before queuing, allowing you to inspect torrent contents and choose exactly which files to download.
- **Torrent Controls:** Supports **Force Recheck**, **Edit Trackers**, **Start/Stop Seeding** after completion, and changing save locations.

### 3. Smart Security, SSL & Authentication Prompts
Instead of silently failing on tricky servers, xDownloader handles edge cases interactively:
- **Automatic Intermediate Certificate (AIA) Resolution:** Automatically resolves missing intermediate CA certificates via Authority Information Access (`AIA`) and validates the complete chain against Android's system trust store.
- **Interactive SSL/TLS Certificate Prompt:** If a server presents an unverified or self-signed certificate, the app shows the certificate's issuer, reason, and SHA-256 fingerprint so you can cancel or pin that exact certificate for the transfer.
- **HTTPS → HTTP Downgrade Warning:** Detects insecure redirects from HTTPS to HTTP and asks for your confirmation before following the redirect.
- **HTTP Basic & Digest Authentication:** Prompts for a username and password on `401 Unauthorized` or `407 Proxy Authentication Required` responses so authenticated downloads complete smoothly.

### 4. Queue Management, Scheduling & Bandwidth Control
- **Parallel Download Slots (1–32):** Strictly enforces your configured concurrent download limit, automatically queuing extra tasks and promoting waiting items as slots free up, with **Force Start** when you want to override queue limits.
- **Intuitive Click Cycle (`Start ↔ Stop`) & Explicit `Pause`:** Tapping a task's quick-action button toggles cleanly between **Start** and **Stop**, while **Pause** is preserved exclusively for explicit user selection via the item menu, ribbon, or details dialog.
- **Network Mode Control:** Choose **Any Network** or **Wi-Fi Only** to automatically hold transfers when on metered mobile data.
- **Download Scheduler:** Enable a custom time window (start/end time) to run downloads automatically during preferred hours.
- **Global Speed Limiter:** Set independent **Download** and **Upload** bandwidth caps in `KB/s` or `MB/s` across both HTTP and BitTorrent transfers.

### 5. Background Service, Notification Controls & Clean Exit
- **Persistent Foreground Control Notification:** While the app is open or transfers are active, a non-dismissible notification displays real-time active/paused counts and transfer speeds.
- **Quick Notification Actions:** Control all downloads directly from the notification shade using **`Start All`**, **`Stop All`**, and **`Exit`**.
- **Complete App Exit:** Using **Exit** cleanly stops active transfers, preserves paused states in the database, shuts down the BitTorrent session and foreground service, and closes the app—even when tasks are paused.

### 6. Adaptive Ribbon Workspace, Telemetry & Personalization
- **Ribbon Toolbar (`Download`, `Queue`, `View`):** Desktop-inspired collapsible and pinnable ribbon with auto-hide support, multi-select batch operations, status filters (`All`, `Active`, `Paused`, `Completed`, `Failed`), sorting, live search, queue export (`.txt` / clipboard), and **List / Grid** layouts.
- **Live Speed Monitor & Resource Usage:** Real-time 8-second moving-average download/upload chart (sampled every 0.5s) plus live App & System monitors for **RAM**, **CPU**, **GPU**, **Network**, **Storage**, and **Battery**.
- **Themes, Accents & Bilingual UI:** Supports **System**, **Light**, and **Dark** themes with 8 accent colors, full **English** and **Persian (فارسی)** interfaces with RTL support, and flexible save-folder selection via Android Storage Access Framework (SAF).

---

## Technical Details & Developer Info
- **Application ID:** `com.hoorband.xdownloader`
- **Minimum Android:** Android 8.0 (API 26) | **Target SDK:** 36
- **Tech Stack:** Kotlin, Jetpack Compose (Material 3), Room, OkHttp, jlibtorrent, Kotlin Coroutines & Flow
- **Multi-ABI Builds:** GitHub Actions workflow builds `arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`, and `universal` APKs alongside an `.aab` bundle.
- **Developer:** **Hoorband**
  - Website: [https://hoorband.com](https://hoorband.com)
  - Email: `info@hoorband.com`

---

<a id="xdownloader-persian"></a>

# معرفی xDownloader (فارسی)

**xDownloader** یک مدیریت دانلود پیشرفته برای اندروید است که توسط **Hoorband** توسعه داده شده و برای دانلود سریع، پایدار و کنترل‌شده فایل‌ها از طریق **HTTP/HTTPS** و همچنین **تورنت (`.torrent`) و لینک مگنت (`Magnet`)** طراحی شده است. این برنامه با زبان کاتلین و رابط کاربری Jetpack Compose ساخته شده و ترکیبی از موتور دانلود چندبخشی، مدیریت هوشمند خطاهای شبکه و گواهی امنیتی، کنترل دقیق صف، نمودارهای زنده مصرف منابع و پشتیبانی کامل از **زبان فارسی و انگلیسی** را در اختیار کاربر قرار می‌دهد.

---

## امکانات و قابلیت‌های برنامه

### ۱. موتور دانلود چندسگمنتی HTTP/HTTPS
- **تقسیم دانلود (۱ تا ۳۲ بخش هم‌زمان):** فایل‌های دارای پشتیبانی `Range` را به چند بخش موازی تقسیم می‌کند تا از حداکثر سرعت اینترنت استفاده شود؛ در صورت عدم پشتیبانی سرور، به‌صورت خودکار دانلود تک‌جریانی انجام می‌دهد.
- **قابلیت ادامه دانلود (Resume):** بخش‌های دانلودشده و هدرهای `ETag` و `Last-Modified` را بررسی می‌کند تا فایل‌های متوقف یا مکث‌شده بدون دانلود مجدد از ابتدا، ادامه پیدا کنند.
- **افزودن گروهی لینک‌ها:** امکان وارد کردن هم‌زمان چندین لینک مستقیم، لینک مگنت و فایل `.torrent` در یک کادر، چسباندن سریع از کلیپ‌بورد و انتخاب فایل تورنت از حافظه دستگاه.

### ۲. پشتیبانی کامل از BitTorrent و Magnet
- **دریافت پیش‌نمایش و انتخاب فایل‌های تورنت:** قبل از افزودن به صف، اطلاعات و فایل‌های داخل تورنت یا مگنت را واکشی می‌کند تا بتوانید دقیقاً فایل‌های مورد نظر خود را انتخاب و دانلود کنید.
- **مدیریت کامل تورنت:** شامل بررسی مجدد سلامت فایل‌ها (**Force Recheck**)، ویرایش ترکرها (**Edit Trackers**)، شروع یا توقف سید (**Seeding**) پس از تکمیل و تغییر محل ذخیره‌سازی.

### ۳. مدیریت هوشمند امنیت شبکه، گواهی SSL و احراز هویت
برخلاف دانلودرهایی که با کوچک‌ترین خطای سرور دانلود را متوقف می‌کنند، xDownloader با تعامل شفاف با کاربر مشکل را برطرف می‌کند:
- **تکمیل خودکار زنجیره گواهی (AIA):** اگر سرور گواهی میانی SSL را ارسال نکرده باشد، برنامه به‌طور خودکار آن را واکشی کرده و با مخزن امن سیستم‌عامل اندروید اعتبارسنجی می‌کند.
- **هشدار تعاملی گواهی SSL نامعتبر:** در صورت برخورد با گواهی تاییدنشده یا Self-Signed، جزئیات گواهی (صادرکننده، علت و اثر انگشت SHA-256) به شما نمایش داده می‌شود تا تنها در صورت اعتماد و تایید شما، دانلود ادامه یابد.
- **هشدار تغییر مسیر ناامن (HTTPS → HTTP):** اگر سرور در حین ریدایرکت شما را از مسیر رمزنگاری‌شده HTTPS به مسیر غیررمزنگاری‌شده HTTP هدایت کند، پیش از ادامه از شما تایید می‌گیرد.
- **پشتیبانی از یوزرنیم و پسورد سایت/پروکسی (HTTP Basic & Digest):** در صورت دریافت خطای `401` یا `407`، پنجره ورود نام کاربری و رمز عبور باز می‌شود تا بدون شکست خوردن دانلود، احراز هویت انجام شود.

### ۴. کنترل صف، زمان‌بندی و محدودیت سرعت
- **کنترل تعداد دانلودهای هم‌زمان (۱ تا ۳۲ مورد):** دقیقاً مطابق تنظیمات کاربر عمل کرده و دانلودهای اضافی را در صف نگه می‌دارد تا با پایان هر مورد، مورد بعدی خودکار شروع شود. همچنین گزینه **شروع اجباری (Force Start)** برای عبور از محدودیت صف در دسترس است.
- **چرخه کلیک ساده (`شروع ↔ توقف`) و مکث دستی (`Pause`):** کلیک روی دکمه سریع هر دانلود فقط بین **شروع** و **توقف** جابه‌جا می‌شود و حالت **مکث (Pause)** منحصراً زمانی فعال می‌گردد که کاربر خود آن را از منوی آیتم، نوار ریبون یا جزئیات انتخاب کند.
- **محدودیت شبکه:** امکان انتخاب بین **همه شبکه‌ها** یا **فقط Wi-Fi** برای جلوگیری از مصرف اینترنت سیم‌کارت.
- **زمان‌بندی (Scheduler):** تعیین بازه زمانی شروع و پایان جهت اجرای خودکار دانلودها در ساعات دلخواه.
- **محدودکننده سرعت (Speed Limiter):** تعیین سقف مجزا برای سرعت **دانلود** و **آپلود** بر حسب `KB/s` یا `MB/s` برای تمام دانلودهای HTTP و تورنت.

### ۵. سرویس پس‌زمینه، نوتیفیکیشن کنترلی و خروج کامل
- **نوتیفیکیشن ماندگار در زمان باز بودن برنامه:** هنگام باز بودن برنامه یا فعال بودن دانلودها، نوتیفیکیشن پایدار (غیرقابل حذف با کشیدن انگشت) وضعیت دانلودهای فعال/مکث‌شده و سرعت لحظه‌ای را نمایش می‌دهد.
- **دکمه‌های کنترل مستقیم از نوار اعلان:** دسترسی سریع به **`Start All`** (شروع همه)، **`Stop All`** (توقف همه) و **`Exit`** (خروج) بدون نیاز به باز کردن برنامه.
- **خروج واقعی و کامل از برنامه:** با زدن دکمه **خروج (Exit)** در منو یا نوتیفیکیشن، حتی اگر دانلودهایی در حالت مکث (Pause) باشند، سرویس پس‌زمینه و موتور تورنت به‌طور کامل متوقف شده و برنامه کاملاً بسته می‌شود.

### ۶. رابط کاربری ریبون، نمودارهای زنده و شخصی‌سازی
- **نوار ابزار ریبون (دانلود، صف، نمایش):** نوار فرمان جمع‌شونده و قابل سنجاق شدن با قابلیت مخفی‌سازی خودکار، عملیات گروهی روی آیتم‌های انتخاب‌شده، فیلتر وضعیت (همه، فعال، متوقف، تکمیل‌شده، ناموفق)، مرتب‌سازی، جستجوی زنده، خروجی گرفتن از لیست صف (`.txt` / کلیپ‌بورد) و نمایش **لیستی یا شبکه‌ای (List / Grid)**.
- **نمودار سرعت و پایش منابع (Resource Usage):** نمودار میانگین متحرک ۸ ثانیه‌ای سرعت دانلود و آپلود (نمونه‌برداری هر ۰.۵ ثانیه) به همراه نمایش لحظه‌ای مصرف **RAM، CPU، GPU، شبکه، حافظه ذخیره‌سازی و باتری**.
- **تم روشن/تیره، رنگ تاکیدی و رابط دوزبانه:** پشتیبانی از تم‌های **سیستم، روشن و تیره** همراه با ۸ رنگ تاکیدی، تغییر آنی بین زبان **فارسی (راست‌به‌چپ با فونت وزیرمتن)** و **انگلیسی**، و انتخاب آزادانه پوشه ذخیره‌سازی با پشتیبانی کامل از Android SAF.

---

## مشخصات فنی و اطلاعات توسعه‌دهنده
- **شناسه برنامه (Package ID):** `com.hoorband.xdownloader`
- **حداقل نسخه اندروید:** اندروید ۸.۰ (API 26) | **Target SDK:** 36
- **فناوری‌ها:** Kotlin، Jetpack Compose (Material 3)، Room، OkHttp، jlibtorrent، Coroutines و Flow
- **خروجی‌های خودکار گیت‌هاب:** ساخت خودکار APK برای معماری‌های `arm64-v8a`، `armeabi-v7a`، `x86_64`، `x86`، نسخه `universal` و فایل `.aab`
- **توسعه‌دهنده:** **Hoorband**
  - وب‌سایت: [https://hoorband.com](https://hoorband.com)
  - ایمیل: `info@hoorband.com`
