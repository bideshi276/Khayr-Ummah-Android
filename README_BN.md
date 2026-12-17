# Khayr Ummah Android App

Kotlin + Jetpack Compose Android app for the Khayr Ummah Fund.

## এখন যুক্ত করা হয়েছে
- Google Apps Script API URL যুক্ত করা হয়েছে (read-only aggregate API)
- প্রতি ৬০ সেকেন্ডে API sync
- Offline cache: সর্বশেষ সফল JSON data ফোনে থাকে; নেট না থাকলে সেটাই দেখায়
- Home dashboard: collection, expense, balance, monthly summary
- Online banner image এবং banner click URL Settings sheet থেকে নিয়ন্ত্রণ
- Monthly report PDF export/share
- Fingerprint অথবা ফোনের device PIN/password দিয়ে lock/unlock
- Dark mode toggle
- Branded splash screen
- About/contact link API Settings থেকে পড়া
- GitHub Actions দিয়ে Debug APK build

## Google Sheet structure
`Transactions` tab columns:
`Date | Type | Amount (BDT) | Note | Verified`

শুধু `Verified` কলামে `Yes` থাকলে API-তে সেই লেনদেন গণনা হবে। Type হবে `Collection` অথবা `Expense`। API কোনো transaction row, note বা donor details ফেরত দেয় না; শুধু aggregate totals এবং মাসিক summary ফেরত দেয়।

`Settings` tab-এ `Setting` এবং `Value` কলামে এই key-গুলো ব্যবহার করা যায়:
- `Currency`
- `Ad Image URL`
- `Ad Click URL`
- `About Text`
- `Contact URL`

ব্যানার URL অবশ্যই HTTPS image URL হওয়া ভালো।

## API
Apps Script Web App URL `app/build.gradle.kts`-এর `SHEETS_API_URL`-এ বসানো আছে। API response-এ `ok: true` থাকতে হবে। Sheet-কে public share করার দরকার নেই; Apps Script deployment-এর access policy-তে API read access অনুমোদিত হতে হবে। API-তে শুধু প্রয়োজনীয় মোট হিসাব প্রকাশ পায়।

## Build
GitHub repository-তে project push করে Actions → Build Khayr Ummah APK → Run workflow। Artifact থেকে `app-debug.apk` পাওয়া যাবে।

## Build verification
এই working environment-এ Gradle executable / Android SDK নেই, তাই এখানে APK compile পরীক্ষা করা যায়নি। GitHub Actions build সফল হয়েছে কিনা Artifact পাওয়ার আগে নিশ্চিত করতে হবে।
