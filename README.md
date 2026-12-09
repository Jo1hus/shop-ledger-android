# Shop Ledger for Android

A small offline inventory and sales notebook for retailers. Add a product, record stock arrivals and sales, then export the sales ledger to a spreadsheet. Prices use Bangladeshi taka (BDT) and are stored as integer paisa.

## Install

Download the APK under **Assets** on the [Releases page](https://github.com/Jo1hus/shop-ledger-android/releases). The preview requires Android 8.0 (API 26) or later. GitHub provides the APK and a SHA-256 checksum. The preview uses debug signing and is intended for evaluation. Keep independent records while evaluating the preview.

## Try it

1. Open **Inventory → Add product**. Enter Rice, 85.50 BDT, and 20 units.
2. Tap **Sell** and record 2 units. Inventory shows 18 units and **Sales** shows ৳171.00.
3. Tap **Restock** to add 10 units. Inventory shows 28 units.
4. Open **Sales → Export sales CSV** and choose a location. The CSV includes UTC timestamps, product, quantity, unit price and line totals.

Stock and entries stay on the device in SQLite. A sale and its stock deduction are saved in the same transaction. Sales retain the product name and unit price at the time of the sale. The app has no account, network permission, analytics or automatic cloud backup. Export regularly if you want a copy of your sales before reinstalling. CSV export covers sales and cannot restore inventory.

## Build and test

Use JDK 17, Gradle 8.2.1 and Android SDK Platform 34. Set `ANDROID_HOME` to the Android SDK.

```sh
gradle --no-daemon lintDebug assembleDebug
javac --release 17 -d /tmp/shop-ledger-tests src/main/java/io/github/jo1hus/shopledger/LedgerRules.java LedgerRulesTest.java
java -cp /tmp/shop-ledger-tests io.github.jo1hus.shopledger.LedgerRulesTest
```

Java sources follow the Android package layout under `src/main/java`. Gradle packages `launcher.png` as the launcher drawable.

[Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [Changelog](CHANGELOG.md) · [MIT License](LICENSE)
