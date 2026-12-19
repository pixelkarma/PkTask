# PkTask

Keep quick tasks and longer projects together on Android. Check off a task to clear it, or open a project to manage its checklist, notes and files.

By **pixelkarma** · [Download Android APK](https://github.com/pixelkarma/PkTask/releases/latest) · [License](LICENSE.md)

## First use

Tap a swatch at the top of Settings or open Primary color to choose Mint, Sky, Lavender, Rose, Amber or Slate. The selection applies across all categories and follows the system light or dark theme.

Choose Personal or Work at the top. Overview, Tasks, Projects and search only show items in that category. Open Settings to add, rename or remove categories. To move a task, edit its title and select a category. For projects, select the category on the project page.

Tap Task or Project, type a title, then tap Add or press Done. Tap a task title to edit it.

Tap a project’s arrow to check off steps in the list. Tap its title to open the full project. Press Done after each new step to keep entering steps. Notes expand and save as you type. You can also link files, rename the project or finish it from this page. Undo briefly restores an item after completion.

When removing a category, you can move its items to another category or permanently delete them along with their steps, notes and file links. Keep at least one category.

Tasks and notes stay on this device. Attachments link to documents in their original locations. Removing a link or finishing a project leaves the original file intact.

## Building

Use Java 17 and Android SDK 35. Run `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` to build and check the app.

Run `./sign.sh` with `ANDROID_HOME` set to build a signed APK. Keep the release keystore and password in `~/.android/pktask-release` or set `PKTASK_KEY_DIR` to their directory. Back up both files securely outside Git.
