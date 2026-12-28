<div align="center">

[English](README.md) · [فارسی](README.fa.md) · [中文](README.zh.md) · [Русский](README.ru.md)

<img src="docs/brand/vesper.svg" width="120" alt="Vesper VPS logo" />

# Vesper VPS

**مدیر بومی SSH و VPS برای اندروید — ناوگان سرور، ترمینال، SFTP، تونل و گاوصندوق رمزنگاری‌شده اطلاعات ورود، بدون حساب کاربری و بدون ابر.**

[![Latest release](https://img.shields.io/github/v/release/frank-vpl/Vesper-VPS?style=for-the-badge&label=Latest%20release&color=101719)](https://github.com/frank-vpl/Vesper-VPS/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/frank-vpl/Vesper-VPS/total?style=for-the-badge&label=Downloads&color=73E2BE)](https://github.com/frank-vpl/Vesper-VPS/releases)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3ddc84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/frank-vpl/Vesper-VPS/releases/latest)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge)](LICENSE)

[![Stars](https://img.shields.io/github/stars/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/stargazers)
[![Forks](https://img.shields.io/github/forks/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/forks)
[![Issues](https://img.shields.io/github/issues/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/issues)
[![Last commit](https://img.shields.io/github/last-commit/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/commits)

[Download](https://github.com/frank-vpl/Vesper-VPS/releases/latest) · [Getting started](docs/Getting-Started.md) · [Documentation](docs/README.md) · [Changelog](CHANGELOG.md) · [Discussions](https://github.com/frank-vpl/Vesper-VPS/discussions)

</div>

---

## نکات برجسته

- **ناوگان سرور در اولویت** — هاست‌ها با جست‌وجو، علاقه‌مندی، گروه‌های قابل ضربه و انتخاب‌گر جست‌وجوپذیر گروه در افزودن/ویرایش هاست، یادداشت، نشان سیستم‌عامل و تشخیص سریع نشانی SSH
- **جلسه‌های واقعی SSH** — چند جلسه هم‌زمان، ورود با رمز یا کلید و بررسی سخت‌گیرانه کلید هاست با تأیید اثر انگشت در اولین اتصال
- **ترمینال و SFTP** — ترمینال PTY با کلیدهای ویژه و اسنیپت، کنار مرور، آپلود و دانلود فایل با SFTP
- **گاوصندوق رمزنگاری‌شده** — اطلاعات ورود رمزنگاری‌شده روی دستگاه، ساخت کلید RSA-3072 و پشتیبان رمزنگاری‌شده با عبارت عبور
- **بدون حساب، تبلیغات، آنالیتیکس و ابر** — سرورها و رازهای شما روی دستگاه خودتان می‌مانند
- **8 زبان** — انگلیسی، فارسی و عربی با راست‌چین، چینی ساده‌شده، روسی، ترکی، آلمانی و فرانسوی

- **خواندن، انتخاب متن و Metrics** — انتخاب متن ترمینال با نگه‌داشتن و دسته‌های قابل تنظیم، اسکرول لبه‌ای و نوار ابزار شناور؛ خط‌های نرم‌پیچیده به‌صورت یک فرمان کپی می‌شوند. حالت Read ورودی را می‌بندد و جست‌وجو، انتخاب همه و رفتن به بالا/پایین دارد و با مداد به Edit برمی‌گردید. Metrics نسخه لینوکس، کرنل، معماری، آپتایم، CPU و فعالیت آن، بار، حافظه آزاد، swap، دیسک ریشه و شمارنده‌های شبکه را در یک درخواست نشان می‌دهد.
- **نشست، اسنیپت و تکمیل فرمان** — ادامه نشست با یک ضربه از Fleet، فیلتر گروهی و جست‌وجوی سرورها و اتصال سریع؛ اسنیپت فشرده قابل جست‌وجو در Toolkit و زیر ترمینال با Insert/Run؛ تکمیل فرمان از تاریخچه همان سرور نزدیک نشانگر (در Settings → Terminal قابل خاموش‌کردن و پیش‌فرض روشن)؛ خروج عادی پوسته با `exit`، `logout` یا Ctrl+D نشست را می‌بندد حتی اگر وضعیت خروج SSH بعد از EOF برسد و اتصال ازدست‌رفته همچنان می‌تواند دوباره تلاش کند.
- **ترمینال تمام‌صفحه** — ترمینال تمام‌صفحه با ورودی مستقیم، جابه‌جایی بین نشست‌ها، دو چیدمان کیبورد اضافه، جست‌وجو در خروجی، بررسی متن چسبانده‌شده و زوم با دو انگشت؛ با صفحه VT محدود، رنگ‌های ANSI، صفحه جایگزین، کلیدهای جهت برنامه و تغییر اندازه. Fleet، Toolkit قابل جست‌وجو، مسیر و جست‌وجوی پوشه در SFTP، پیش‌نمایش زنده ظاهر و هر 8 زبان پشتیبانی می‌شوند.
- **تم، کیبورد، رمز ذخیره‌شده و SFTP** — 43 تم ترمینال با پیش‌نمایش زنده، کیبورد اضافه کامل (F1 تا F12، Ctrl/Alt/Shift چسبان و نمادها)، اسنیپت‌های قابل ویرایش با Insert/Run، رمز ذخیره‌شده سرور داخل vault رمزنگاری‌شده با نام کاربری پیش‌فرض `root`، و پیشرفت آپلود/دانلود SFTP با درصد، حجم، سرعت، زمان باقی‌مانده و لغو؛ با نگه‌داشتن فایل یا پوشه راه دور می‌توان آن را کپی، منتقل، تغییرنام یا حذف کرد
- **پنهان‌کردن IP به‌صورت پیش‌فرض** — فهرست هاست و نشست نشانی‌ها را مثل `*****.89` می‌پوشاند و دکمه چشم دارد؛ فرم ویرایش و اتصال نشانی واقعی را نگه می‌دارند

## اسکرین‌شات‌ها

<div align="center">

<img src="docs/screenshots/fleet-dark.jpg" width="19%" alt="ناوگان در حالت تیره" />
<img src="docs/screenshots/terminal.jpg" width="19%" alt="ترمینال با neofetch" />
<img src="docs/screenshots/keyboard.jpg" width="19%" alt="کیبورد اضافه با F1 تا F12" />
<img src="docs/screenshots/metrics.jpg" width="19%" alt="متریک‌های سرور" />
<img src="docs/screenshots/files.jpg" width="19%" alt="مرورگر فایل SFTP" />

<img src="docs/screenshots/sessions-dark.jpg" width="19%" alt="ابزار نشست در حالت تیره" />
<img src="docs/screenshots/themes.jpg" width="19%" alt="انتخابگر تم ترمینال" />
<img src="docs/screenshots/terminal-light.jpg" width="19%" alt="ترمینال با تم روشن" />
<img src="docs/screenshots/terminal-dracula.jpg" width="19%" alt="ترمینال با تم Dracula" />
<img src="docs/screenshots/snippets.jpg" width="19%" alt="اسنیپت‌ها در Toolkit" />

<img src="docs/screenshots/credentials.jpg" width="19%" alt="اطلاعات ورود رمزنگاری‌شده" />
<img src="docs/screenshots/settings.jpg" width="19%" alt="تنظیمات امنیت، پنهان‌کردن IP و پشتیبان" />
<img src="docs/screenshots/fleet-light.jpg" width="19%" alt="ناوگان در حالت روشن" />
<img src="docs/screenshots/sessions-light.jpg" width="19%" alt="ابزار نشست در حالت روشن" />

</div>

> اسکرین‌شات‌های واقعی از اپ اندروید. نشانی سرورها و نام میزبان‌ها برای حریم خصوصی تار شده‌اند.

## معرفی

Vesper VPS یک اپ بومی با Kotlin و Jetpack Compose برای مدیریت ناوگان VPS خودتان از اندروید است. هاست اضافه کنید، با SSH وصل شوید، در ترمینال فرمان اجرا کنید، با SFTP فایل جابه‌جا کنید، سلامت سرور لینوکسی را هر وقت خواستید ببینید و فوروارد محلی TCP باز کنید؛ همه در یک رابط Material 3 برای گوشی‌های جمع‌وجور، تبلت‌ها و دستگاه‌های ضعیف‌تر.

## قابلیت‌ها

### ناوگان و اتصال

- ساخت، ویرایش و حذف هاست با جست‌وجو، علاقه‌مندی، گروه‌بندی، مرتب‌سازی اخیر، یادداشت و 24 نشان رنگی سیستم‌عامل
- اتصال سریع با پیست‌کردن فرمان یا نشانی SSH
- چند جلسه SSH با ورود رمز عبور یا کلید SSH
- تأیید اثر انگشت SHA-256 هاست در اولین اتصال و بررسی سخت‌گیرانه بعد از آن؛ کلید تغییرکرده مسدود می‌شود و هرگز بی‌صدا جایگزین نمی‌شود
- اتصال مجدد و تلاش دوباره صریح با backoff نمایی محدود و jitter

### ترمینال، فایل و تونل

- ترمینال PTY با خروجی جریانی UTF-8، اسکرول‌بک محدود، پردازش ANSI، کلیدهای Ctrl/Tab/Esc و جهت‌نما و فانکشن، ورودی پنهان و اسنیپت‌هایی که اول برای بازبینی درج می‌شوند
- مرور پوشه SFTP، ساخت پوشه، آپلود و دانلود با Storage Access Framework اندروید، بدون مجوز گسترده فایل
- سلامت لینوکس هنگام نیاز: uptime، فایل‌سیستم ریشه، حافظه، کرنل و load از راه SSH
- فوروارد محلی TCP روی 127.0.0.1، با امکان افزودن و حذف هنگام اتصال

### گاوصندوق، پشتیبان و حریم خصوصی

- رمزها و کلیدهای خصوصی قابل استفاده مجدد و رمزنگاری‌شده روی دستگاه، واردکردن فایل کلید و ساخت کلید RSA-3072 با کلید عمومی قابل کپی
- پشتیبان و بازیابی ZIP احرازشده و محافظت‌شده با عبارت عبور برای هاست‌ها، اطلاعات ورود، گروه‌ها و اسنیپت‌ها
- مدیریت هاست‌های شناخته‌شده، محافظت اختیاری از اسکرین‌شات و تاریخچه فعالیت محدود بدون لاگ فرمان‌ها
- بدون حساب، تبلیغات، آنالیتیکس، وب‌ویوی جاسازی‌شده و وابستگی ابری؛ پشتیبان ابری سیستم‌عامل غیرفعال است

### تجربه کاربری

- هویت بصری اصیل نعنایی/پترولی Material 3 با ظاهر روشن، تیره و سیستمی
- ناوبری پایینی در گوشی؛ ریل ناوبری و ناوگان دوپنله در تبلت‌های بزرگ
- 8 زبان رابط از جمله فارسی و عربی راست‌چین؛ نشانی و خروجی ترمینال چپ‌چین می‌مانند
- اعلان سرویس پیش‌زمینه برای جلسه‌های فعال، keepalive اختیاری و حالت کم‌مصرف

## دانلود

آخرین APK امضاشده را از [GitHub Releases](https://github.com/frank-vpl/Vesper-VPS/releases/latest) بگیرید. Vesper VPS به اندروید 6.0 (API 23) یا جدیدتر نیاز دارد. فقط یک APK یونیورسال برای همه معماری‌ها هست، چون اپ کتابخانه نیتیو ندارد.

| نسخه | برای چه کسی |
| --- | --- |
| **universal** | همه دستگاه‌های اندرویدی؛ تنها نسخه‌ای که لازم دارید |

> قبل از نصب، دانلود را با چک‌سام SHA-256 منتشرشده کنار هر ریلیز بررسی کنید.

## شروع کار

1. **دانلود و نصب** APK یونیورسال از [آخرین ریلیز](https://github.com/frank-vpl/Vesper-VPS/releases/latest).
2. **افزودن اطلاعات ورود** در Toolkit ← Credentials، یا استفاده از رمز/کلید موقت، و بعد افزودن هاست در Fleet.
3. **اتصال و بررسی** — در اولین اتصال، اثر انگشت SHA-256 هاست را مستقل با سرور یا ارائه‌دهنده خودتان مقایسه کنید و بعد بپذیرید.

## وضعیت پروژه

Vesper VPS در حال توسعه عمومی فعال است. ترمینال شبیه‌ساز کامل xterm نیست؛ پس برنامه‌های پیشرفته curses/TUI تضمین نمی‌شوند. اول با سرورهای غیرحیاتی تست کنید و مشکل‌ها را با نسخه اندروید و مدل دستگاه گزارش دهید.

## ساخت از سورس

نیازمندی‌ها: JDK 17، پلتفرم Android SDK 37 و Build Tools 36.0.0.

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

CI با GitHub Actions می‌سازد، تست می‌کند، امضا می‌کند و منتشر می‌کند؛ فایل `.github/workflows/android.yml` را ببینید.

## تکنولوژی‌ها

- **رابط کاربری** — Kotlin · Jetpack Compose · Material 3
- **SSH** — فورک mwiede JSch · SFTP · فوروارد محلی پورت
- **ذخیره‌سازی** — Android Keystore · گاوصندوق رمزنگاری‌شده AES-256-GCM
- **ساخت** — Gradle · GitHub Actions

## توسعه‌دهنده

**Hossein Pira** — Telegram [@h3dev](https://t.me/h3dev) · GitHub [@frank-vpl](https://github.com/frank-vpl) · h3dev.pira@gmail.com

## مجوز

Vesper VPS نرم‌افزار آزاد با [مجوز GNU General Public License v3.0](LICENSE) است. اجزای شخص ثالث و مجوزهایشان در [licenses/README.md](licenses/README.md) آمده‌اند.
