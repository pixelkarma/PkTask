# PkTask

Keep quick tasks and longer projects together on Android. Check off a task to clear it, or open a project to manage its checklist, notes and files.

By **pixelkarma** · [Download Android APK](https://github.com/pixelkarma/PkTask/releases/latest) · [License](LICENSE.md)

## First use

Choose a default color in Settings. When adding or editing a category, pick a category color to override the default. Clear the override with the × beside the color name. The theme follows the selected category in light and dark mode.

Choose Personal or Work at the top. Overview, Tasks, Projects and search only show items in that category. In Settings, tap + beside Categories to add one, tap a category to edit it, or swipe a row to see removal options. To move a task, edit its title and select a category. Choose a project’s category from the dropdown when creating it. The category is read-only when editing a project.

Tap + beside Search and choose New task or New project. Enter a name, choose the category and tap Add at the bottom or press Done. Tap a task title to edit it.

Tap a project’s arrow to check off steps in the list. Tap its title to open the full project. Press Done after each new step to keep entering steps. Notes expand and save as you type. Link documents under Files. Open the top-right menu to rename or finish the project. Undo briefly restores an item after completion.

When removing a category, you can move its items to another category or permanently delete them along with their steps, notes and file links. Keep at least one category.

Tasks and notes stay on this device. Attachments link to documents in their original locations. Removing a link or finishing a project leaves the original file intact.

## Building

Use Java 17 and Android SDK 35. Run `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` to build and check the app.

Run `./sign.sh` with `ANDROID_HOME` set to build a signed APK. Keep the release keystore and password in `~/.android/pktask-release` or set `PKTASK_KEY_DIR` to their directory. Back up both files securely outside Git.
