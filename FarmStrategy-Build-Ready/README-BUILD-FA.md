# FarmStrategy — راهنمای ساخت APK

## ساختار پروژه

- پوشه `FarmStrategy/` شامل پروژه Android و فایل‌های Gradle است.
- پوشه `.github/workflows/` در ریشه مخزن قرار دارد؛ GitHub Actions فقط Workflowهای این مسیر را به‌صورت خودکار شناسایی می‌کند.

## ساخت APK با GitHub Actions (پیشنهادی)

1. محتویات این ZIP را در ریشه مخزن GitHub قرار دهید؛ به‌طوری‌که `.github` و `FarmStrategy` هر دو مستقیماً در ریشه مخزن باشند.
2. تغییرات را روی شاخه `main` یا `master` commit و push کنید.
3. در GitHub وارد تب **Actions** شوید.
4. Workflow با نام **Build FarmStrategy APK** را انتخاب کنید. همچنین می‌توانید از **Run workflow** آن را دستی اجرا کنید.
5. پس از سبز شدن اجرای Build، از بخش **Artifacts** فایل `FarmStrategy-debug-apk` را دانلود کنید.
6. ZIP دانلودشده شامل `app-debug.apk` است.

## ساخت محلی در Windows / VS Code

پیش‌نیازها:
- JDK 17
- Android SDK و پلتفرم Android 34
- Gradle 8.5

در ترمینال PowerShell از ریشه مخزن اجرا کنید:

```powershell
cd .\FarmStrategy
gradle :app:assembleDebug
```

فایل خروجی:

```text
FarmStrategy/app/build/outputs/apk/debug/app-debug.apk
```

## مشخصات فعلی پروژه

- Android Gradle Plugin: `8.2.2`
- Kotlin Android Plugin: `1.9.22`
- Gradle مورد استفاده در CI: `8.5`
- compileSdk / targetSdk: `34`
- minSdk: `21`
- Java / Kotlin JVM target: `17`

## نکته درباره وضعیت تأیید

فایل ZIP ارسالی فاقد Gradle Wrapper (`gradlew`, `gradlew.bat` و پوشه `gradle/wrapper`) بود. در Workflow از Gradle نصب‌شده روی runner استفاده شده است؛ بنابراین برای Build ابری Wrapper لازم نیست. در این محیط Android SDK نصب نیست، پس APK در اینجا کامپایل و اجرا نشده است؛ موفقیت نهایی باید با اجرای GitHub Actions تأیید شود.
