# SubHub Android Lab

Standalone Android UI experiments. This repository contains no production SubHub code, account data, secrets, networking, or production signing keys.

## Arabic diacritics experiment

Native Android TextView, tatweel + combining Unicode mark, 16–40 sp size, three fixed test geometries plus adjustable height, vertical padding, font padding, single-line mode, and system font families. Tap a mark to apply it to a sample letter.

Package: `com.artaq.subhublab`. No Android permissions are requested.

## Build

Open Actions → Build Android Lab APK → Run workflow on main. Download the SubHub-Lab-APK artifact, unzip and install app-debug.apk. This is a debug APK for testing only. A new runner may use a different debug signing key; uninstall the lab if Android refuses a later update. Never uninstall production SubHub for this purpose.

## Unified editor experiment (1.12)

A separate screen reuses the public lab's native text and letter editor. Tap the mock video caption or a sample subtitle row to open the same editor. Test word selection, local sample dictionary variants, editing, deletion, symbols, music, ordering, and rotation. Sample cues are in-memory/instance state, not production projects. The original three experiments remain available. No production source is copied into this public repository.

## Lab 1.13
Smart delete tab: delete selected text, remove paired marks, or remove Arabic diacritics. Separate names review experiment with marked candidates, similarity hints, explicit selections and preview before replacement. The old editor is kept for comparison. All data is local sample data; no production code or accounts are included.
