# CellPaste

## Build
- Android Studio: open this folder (JDK 17). If asked, use Gradle 8.7. No wrapper jar is included.
- GitHub: push to a repository, open Actions > Build APK, download the artifact.

## Use
1. Choose an .xlsx file and the starting row.
2. Enable CellPaste under Accessibility. For sideloaded apps on Android 13+, you may first need App info > menu > Allow restricted settings.
3. Start resets to column B of the starting row. Next copies a cell. Next Row moves down.
4. Long-press Settings, tap the target positions, press Save taps. Turn Auto ON. Keep the panel clear of those positions.

## Layout
- MainActivity: file and settings
- OverlayService: panel, taps, paste
- Xlsx: reader (reads sheet1.xml; dates and formatted numbers show raw values)
- Store: saved state
- Soft, Sounds: UI style and audio

## Not yet included
Dark mode, tap profiles and import/export, editing single tap points, panel resize and opacity, backup/restore, charts and other showcase widgets, Hilt/MVVM layers.
