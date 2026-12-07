# SubHub Android Lab

Standalone Android UI experiments. This repository contains no production SubHub code, account data, secrets, networking, or production signing keys.

## Arabic diacritics experiment

Native Android TextView, tatweel + combining Unicode mark, 16–40 sp size, three fixed test geometries plus adjustable height, vertical padding, font padding, single-line mode, and system font families. Tap a mark to apply it to a sample letter.

Package: `com.artaq.subhublab`. No Android permissions are requested.

## Build

Open Actions → Build Android Lab APK → Run workflow on main. Download the SubHub-Lab-APK artifact, unzip and install app-debug.apk. This is a debug APK for testing only. A new runner may use a different debug signing key; uninstall the lab if Android refuses a later update. Never uninstall production SubHub for this purpose.
