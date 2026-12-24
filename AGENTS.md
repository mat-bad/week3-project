# ExpenseSplit workshop

ExpenseSplit is a Kotlin Android app built with Jetpack Compose and Material 3. The supplied Home screen creates and opens groups. Each group opens on its Receipt view, and the Add Expense form records members and expenses for that same group.

## Commands

Run from the repository root. Package / application ID: `com.mse.expensesplit`.

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew installDebug
adb shell am start -n com.mse.expensesplit/.MainActivity
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. `installDebug` needs a connected emulator or Android device. If the SDK location is missing, create the uncommitted `local.properties` with `sdk.dir=/path/to/Android/Sdk` or set `ANDROID_HOME`. For setup or build failures, read [SETUP.md](SETUP.md).

## File map

| File | Role |
|---|---|
| `MainActivity.kt` | `ExpenseSplitTheme`, `NavHost`: `"home"` → `"group/{groupId}"`, passes `onBack` to the group screen |
| `data/GroupStore.kt` | In-memory `SnapshotStateList<Group>`; `createGroup`, `groupById`, `addMember`, `addExpense`, `removeExpense` |
| `data/SettlementCalculator.kt` | **Locked**: `Member`, `Expense`, `Balance`, `Transfer`, `calculateBalances`, `calculateTransfers` |
| `ui/components/Buttons.kt` | **Locked**: `PrimaryButton`, `SecondaryButton` |
| `ui/components/Inputs.kt` | **Locked**: `TextInput`, `NumberInput`, `SelectInput`, `TextSelectInput` |
| `ui/theme/` | **Locked**: `Color.kt`, `Dimens.kt`, `Type.kt`, `Theme.kt` (`ExpenseSplitTheme`) |
| `ui/screens/HomeScreen.kt` | Supplied Home list, `GroupRow`, create-group dialog; dialog uses `surfaceVariant` so it stays visible in dark theme |
| `ui/screens/GroupScreen.kt` | **In scope**: member entry, Add Expense form, validation, Receipt |
| `ui/screens/ExpenseForm.kt` | **In scope**: pure form input/error data classes and validation rules |
| `docs/DesignMapping.md` | Figma ↔ Compose component/token mapping |
| `app/src/test/.../SettlementCalculatorTest.kt` | 7 starter unit tests for the calculator |
| `app/src/test/.../ExpenseFormTest.kt` | Unit tests for member-name and expense validation |

## Scope and locked starter code

- **In scope:** `ui/screens/GroupScreen.kt`, `ui/screens/ExpenseForm.kt`, `MainActivity.kt` (only to pass `onBack`), `HomeScreen.kt` (only the dialog contrast fix), `app/src/test/java/com/mse/expensesplit/ExpenseFormTest.kt`, and this `AGENTS.md`.
- **Do not touch:** `data/SettlementCalculator.kt`, `ui/components/Buttons.kt`, `ui/components/Inputs.kt`, and all files in `ui/theme/`. Compose their APIs in screen code instead; field errors, error outlines, and participant checkboxes are composed locally in `GroupScreen.kt`.

## Conventions

- Colors, typography, spacing, sizes, and shapes come only from `MaterialTheme.colorScheme`, `MaterialTheme.typography`, `MaterialTheme.shapes`, and `Dimens` — no raw dp, hex colors, or hardcoded text styles.
- Reuse `TextInput`, `NumberInput`, `SelectInput`, `PrimaryButton`, `SecondaryButton`, and the `Surface`/`ListItem` pattern of `GroupRow`.
- No second settlement calculation: shares and transfers come from `SettlementCalculator.calculateTransfers(members, expenses)`, resolving IDs to member names. Total = sum of `expense.amount`.
- All form state (title, amount, payer, participants, member name, error flags) uses `rememberSaveable` scoped to `groupId`; saved members and expenses live in `GroupStore`.
- Only save an `Expense` when every field is valid: non-blank title, positive whole-toman amount representable as a `Long` whose addition cannot overflow the receipt total, payer in `group.members`, and at least one participant in `group.members`.
- The payer may be excluded from the participant list; at least one distinct participant is required.

## Design

Figma design: <https://www.figma.com/community/file/1714242173389916229> (workshop frames `26:2` Add Expense, `26:99` Add Expense – Errors, `26:71` Receipt). Read [docs/DesignMapping.md](docs/DesignMapping.md) before changing UI.

Frames are 392 × 800 dp with 16 dp content padding on both sides.

**Add expense — `26:2`**
- Top bar 64: back arrow, `"Add expense"` (`titleLarge`, `OnSurface`).
- Group name: `titleMedium`, `OnSurfaceVariant`.
- `TextInput "Expense title"`, `NumberInput "Amount (tomans)"`, `SelectInput "Payer"`: full width, 56 high, 16 between fields.
- `"Split among"` (`titleMedium`), `"Split equally among selected members."` (`bodyMedium`, `OnSurfaceVariant`), then one row per member: checkbox + name (`bodyLarge`), rows 48 high.
- Row: `TextInput "Member name"` (remaining width), 8 gap, `SecondaryButton "Add member"`, vertically centred on the field.
- `PrimaryButton "Save expense"`, full width, 48 high, pinned to bottom with 16 padding.

**Error state — `26:99`**
- Invalid field: outline, label, and dropdown arrow in `Error`; message below in `labelMedium`, `Error`, indented 16 from field edge.
- Messages: `"Enter an expense title."` / `"Enter a whole amount greater than zero."` / `"Select who paid."` / `"Select at least one participant."` (not indented, checkboxes outlined in `Error`) / `"Enter a name to add a member."` Payer field shows `"Select a payer"` when empty.
- Show errors on submit and on "Add member"; clear a field's error as soon as it is corrected.

**Receipt — `26:71`**
- Top bar: back arrow, `"Receipt"`.
- Summary card: `SecondaryContainer`, corner 12, padding 16 — group name `titleMedium`, `"Total spent"` `bodyMedium` `OnSurfaceVariant`, `"<total> tomans"` `titleLarge`.
- 24 gap, `"Expenses"` `titleMedium`, 8 gap, one 64-high `SurfaceVariant` card per expense (corner 12, 12 horizontal padding, 8 between): title `titleMedium` and `"Paid by <name> · <n> participants"` `bodyMedium` `OnSurfaceVariant`, `"<amount> tomans"` `bodyMedium` `OnSurface` at end.
- 24 gap, `"Who pays whom"` `titleMedium`, `"Payments that settle all balances."` `bodyMedium` `OnSurfaceVariant`, 8 gap, one 44-high `SurfaceVariant` card per transfer: `"<from> pays <to>"` `bodyLarge`, `"<amount> tomans"` `bodyMedium` in `Primary`.
- `PrimaryButton "Add expense"` pinned to bottom, same place as in the form.
- Handle empty groups, no expenses, and zero transfers with a clear message instead of empty lists.

## Verification

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew installDebug
```

For the end-to-end check, create a group and add Sara, Ali, and Nima. Submit an incomplete expense and verify that the relevant fields show errors and the receipt stays empty. Then save a 90,000-toman taxi expense paid by Sara and shared by all three. The receipt should list the expense, show a total of 90,000 tomans, and show Ali and Nima each paying Sara 30,000 tomans.

## Submission

The demo video is required. Have the coding agent run the end-to-end check on an emulator or Android device and use ADB `screenrecord` to capture group creation, adding members, form validation, and the saved expense and transfers on the receipt.

Fork the [starter repository](https://github.com/AmirhosseinAghighi/week3-project) on GitHub. Keep the fork public and push the finished code and `AGENTS.md` to it.

Submit `Week3_{STUDENT_NUMBER}.zip` with `transcript.md` (the Markdown export of the OpenCode conversations for this exercise), `repo.txt` (the URL of the public fork), `app-debug.apk`, and `demo.mp4`.
