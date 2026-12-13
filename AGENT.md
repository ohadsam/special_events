# Special Events – Agent Memory
**Last updated:** v0.24.0 (next: batch 15 polish)
Read order: CLAUDE.md → docs/PLAN.md → STRUCTURE.md → the batch's section in docs/SPEC.md.

## Recently done
- v0.32.0: in-app update (Settings -> Updates; `latest` release now has stable `SpecialEvents.apk`, `.sha256`, `version.json`) and the read-only public provider for ClockWise (`docs/PUBLIC_API.md`). Not verifiable here (device): installer prompt, permission dialog for READ_UPCOMING, provider read from ClockWise.
- Bootstrap: dev setup (CI workflows, ktlint/detekt config, editorconfig) and reusable skills `android-native-dev` + `release-checklist` copied from the Tehilim_Daily / ExtendedFileManager practice.

- v0.1.0 (batch 0): app shell + CI green. Unverified on a device: visuals/RTL of the shell, launcher icon look, edge-to-edge insets.
- Search (SPEC S17, batch 4b) added after the owner's request: text + date ranges + filters + refine-in-results + Hebrew natural-language queries.

- v0.2.0 (batch 1): calendar core. Parsha/festival/Hebrew-date logic is verified against pyluach goldens (2000–2100). Modern Israeli days (Yom HaShoah/Zikaron/Atzmaut/Yerushalayim), Omer, special Shabbatot (Shekalim/Zachor/…), Purim Meshulash, zmanim goldens are NOT done.

- v0.3.0 (batch 2): Room v1 (events, tags, event_tags) + DataStore settings + `EventTimeline`. Other tables (reminders, recipients, templates, checklist, sent-log) are added with their batch + a migration. Occurrence cache table deferred: timeline is computed in memory; add the table only if profiling on thousands of events needs it. DAO behaviour is covered by androidTest `EventRepositoryTest` (runs in ui-tests.yml, compile-checked in CI).
- CI commits `app/schemas` automatically when Room's schema changes (bot commit with [skip ci]) — `git pull --rebase` before the next push.

- v0.4.0 (batch 3): core UI. The FAB opens the full editor (no separate quick-add sheet yet — the editor only needs type, name, date). Not verifiable here (needs a device): layout/RTL look of cards and editor, Material DatePicker in Hebrew locale, keyboard/IME behaviour. ViewModels have no unit tests yet (logic lives in tested pure helpers); add Turbine/fake-container tests when the first ViewModel bug appears.

- v0.5.0 (batch 4): calendar views. Not verifiable here (device): pinch-zoom feel/conflicts with scrolling, cell density at 200% font scale, RTL arrow direction, month-cell text clipping. Modern Israeli days and Omer are not in the overlay yet.

- v0.5.5 (batch 4b): advanced search. Natural-language parser covers the phrases in `SearchSuggestions` and the cases in `SearchTest`; unknown words fall back to a text step. The engine only searches occurrences (default window: next 365 days; a date-range chip changes it). Not verifiable here: keyboard/IME search action behaviour, chip layout in RTL.

- v0.6.0 (batch 5): reminder engine. DB is v2 (migration SQL guarded by `MigrationSchemaTest` against the committed schema JSON). New events get the type defaults automatically; rule editing UI is batch 6. Reminders older than 12 h at the moment of a re-plan (device off) are dropped. NOT verifiable here (needs a device): alarm delivery in Doze, exact-alarm permission flow, channel sound/vibration, snooze across Shabbat, notification text layout.

- v0.7.0: reminder editor + suggestions. Global editable defaults per type are NOT built (reset uses `ReminderDefaults`); suggestions cannot be dismissed permanently yet. Not verifiable here: system tone picker result handling, TimePicker look in RTL.

- v0.8.0: contacts + photos. Contact picker copies name/phone/email/photo once (no permission); import needs READ_CONTACTS at runtime. Photos are copied into files/photos (512px JPEG) and removed when replaced/deleted. Not verifiable here (device): picker/permission flows, photo EXIF rotation, import with real address books (date formats vary by account).

- v0.9.0: greetings (one-tap send). WhatsApp has NO silent-send API, so greeting prompts open the message ready and the user taps Send; the greeting history is confirmed by the user on return. Not verifiable here (device): wa.me/WhatsApp Business hand-off, mail/SMS compose with Hebrew text, notification tap routing to the greeting screen. Owner decisions still open: true auto-send via WhatsApp Business API / SMTP (see SPEC Appendix A.2).

- v0.10.0: batch 8b: voice greeting, song ideas, auto-SMS. Unverified on device: MediaRecorder on real mics, WhatsApp jid deep-link (undocumented extra, falls back to chooser), SMS multipart send, permission dialogs. Rule editor has no template chooser yet (uses best match).

- v0.11.0: batch 9: checklist + gift tracker. Unverified on device: layout at 200% font, Undo snackbar. Widget checkbox interaction comes with batch 10 (reuse ChecklistRepository.setDone).

- v0.12.0: batch 10: widgets. Unverified on device (Glance cannot be previewed here): look at min/max sizes, dark mode, RTL in the month grid, config activity flow, tick-box tap latency. Hebrew date does not roll at sunset.

- v0.13.0: batch 11: backup/export/import/share. Not done: scheduled folder backup (needs WorkManager - row 11c), CSV import with column mapping, photos in backups, settings in backups. Unverified on device: SAF pickers, .sevents VIEW filter matching in different file managers, share sheet, APK share installability.

- v0.14.0: batch 12: calendar sync (one-way import + one-way export to a local calendar). Not done: two-way sync, per-calendar export to Google account, incremental updates, Hebrew-date import. Unverified on device: local calendar visibility in Google Calendar app on various OEMs, permission flow, large calendars.

- v0.15.0: batch V1: views. Not done: saved views (named), group by owner group (after G1), unified single view-switcher screen (Upcoming and Calendar remain two tabs), Hebrew-month picker. Unverified on device: swipe vs scroll conflicts, long-press menu, bottom sheet at 200% font.

- v0.16.0: batch G1: groups. Not done: group photo and font/card styling (needs the card design of S1/P1), sharing a single group/template as its own file (backup covers it), reordering groups, recipients queue UI (T2). Unverified on device: editor layout at 200% font, emoji entry.

- v0.17.0: batch E1: free-text dates. Not done: English input, relative phrases ("לפני שבועיים"), parsing names/relations out of the same sentence (e.g. "אמא של דנה נולדה ב..."), speech input. Unverified on device: field layout, RTL punctuation (maqaf/geresh typed from phone keyboards).

- v0.18.0: batch H1: help system. Not done: help buttons on Search/Templates/Import/Logs screens, per-field info (i) buttons, first-run walkthrough (batch 15), English texts. Update the matching HelpTopic text whenever a screen changes (release-checklist step 5).

- v0.19.0: batch T1: greeting templates v2. Not done: formatting of text typed by hand in the message (only placeholder styles), SMS stays plain by nature, sharing one template as its own file (backup covers it), template reorder. Unverified on device: EXTRA_HTML_TEXT in different mail apps, WhatsApp markers around RTL text.

- v0.20.0: batch T2: multi-recipient sending. Honest limits: WhatsApp and e-mail still need one tap per recipient (no silent API) - only SMS is automatic; WhatsApp Business Cloud API / SMTP remain an owner decision (SPEC S18.7). Unverified on device: SMS to many numbers (carrier throttling), recipient list at 200% font.

- v0.21.0: batch S1: sharing. Not done: person card as an IMAGE (comes with P1 print/visuals), sender name in the file, QR code/link sharing, in-app sharing history. Unverified on device: ACTION_SEND with application/octet-stream to WhatsApp and file managers keeping the .sevents name; VIEW intent for received files.

- v0.22.0: batch P1: printing. Not done: yearly wall calendar (12 pages) and week/day sheets, stickers/emoji pack, JS-based layouts (HTML+CSS was enough), saving PDFs without the print dialog. Unverified on device: print dialog from Compose WebView, A5 sizing on printers, card-as-PNG on devices where an off-screen WebView draws blank (falls back to a message), Hebrew fonts available on the device.

- v0.23.0: batch 14: security. Not done: encrypting the database at rest (SQLCipher + Keystore), BiometricPrompt with crypto binding, hiding widget content when locked, in-app dependency vulnerability scan (Dependabot PRs only). Unverified on device: the system confirm screen flow and the stop/start around it (authInProgress guard), FLAG_SECURE in recents, behaviour when the user removes the device lock while the setting is on (the setting is ignored, not enforced).

- v0.24.0: auto-backup to SAF folder (WorkManager, retention, status) and CSV import with column mapping (11c). Unverified on device: SAF folder write/prune, periodic worker.

- v0.25.0: polish part 1 (search help button, first-run welcome). Remaining in batch 15: a11y pass, Baseline Profile, emulator UI tests, signing/README.

- DECISION (owner, 2026-10-18): free WhatsApp/e-mail only → keep one-tap send per recipient + automatic SMS; do NOT build WhatsApp Business API / SMTP.

- v0.26.0: DECISIONS (owner, 2026-10-18): Adar II → plain Adar in common years (already so); 30 Cheshvan/Kislev → 1st of next month; Feb 29 → Mar 1 (new defaults, saved settings kept). New launcher icon. Greeting screen: event emoji palette + gallery photo sent with caption. Unverified on device: photo picker hand-off to WhatsApp.

- v0.27.0: yearly wall-calendar print (PrintKind.YEAR), emulator tests (AppRobot + SmokeTest, run via ui-tests.yml), help texts for print/greetings updated. Not generated: Baseline Profile (needs device/emulator generator).

- v0.28.0: full audit (3 read-only reviews) and fixes. Unverified on device: widget layouts after the Month exact-size change and CheckBox rows, app lock across rotation, reminders after the per-item error isolation. Deliberately not done: Undo for event delete, persisted snooze across reboot, settings split into sub-screens, 200%-font reflow of many button rows (FlowRow), lazy member lists.

- v0.29.0: snoozes persisted in ReminderState (re-armed in replan), widget midnight alarm re-armed from BootReceiver, FlowRow for button rows in editor/detail/recipients/voice. Still not done: Undo for event delete, settings sub-screens, remaining FlowRow spots (dialogs), lazy member lists, mail auto-send (owner: keep as is).

- v0.30.0: widget shortcuts (tap a day in the month widget = new event on that date; "greeting" link on today's rows of the upcoming widget). Unverified on device: tap targets of 42 day cells, PendingIntent uniqueness of per-day routes.

- v0.30.1: EventUnavailable (spinner while loading, "event not found" when gone) on detail/reminders/checklist/greeting. EditorViewModel still turns a missing id into a new form (not changed).

- v0.31.0: UndoDelete (capture as one-event backup, restore via import MERGE, photo kept until the snackbar is gone - an app kill during the offer leaves one orphan photo file), DailySummary (WorkManager daily job, CANCEL_AND_REENQUEUE on each start/hour change; inexact by design), Settings accordion (one section open), confirm dialogs, permission-denied toasts. Unverified on device: Undo restoring groups/rules, summary timing under Doze, accordion with TalkBack.

- v0.33.0: main already had the in-app updater (another session, 0.32.0); a duplicate built in parallel was dropped. FIXED: INTERNET permission was missing, so every update check failed. Added: daily automatic check + prompt (settings autoUpdateCheck/lastUpdateCheckAt/dismissedUpdateVersion, container.settingsSection opens the "updates" accordion section), switch in Settings -> Updates, help text, emulator test. Unverified on device: the whole install flow, PackageInstaller result, unknown-sources prompt. The update check compares versionCode of the latest release, so every merge to main (even docs-only) counts as an update.

- v0.39.0: design pack 2 (ChatGPT, `docs/prompts/PRESENTSIMPLE_DESIGN_SYSTEM_PROMPT.md`): colours = `ui/theme/Theme.kt` from tokens.json (dark `primary` is the readable lavender, solid purple = `primaryContainer`); icons = `ui/common/AppIcons.kt` (generated once from the pack's outline SVGs, ImageVector builders, directional ones `autoMirror`; unmapped Material icons remain: Edit, Delete, History, Insights, MenuBook, PlayArrow, Stop, MusicNote, SwapHoriz, Remove, Check, Favorite, LocalFireDepartment); badges/illustrations = vector drawables (light in `drawable`, dark in `drawable-night`) converted with a one-off script; motion = Compose helpers in `ui/common/Motion.kt` following each `timing.json` (the pack's Lottie/AVD files were not used, no extra dependency). Not integrated: widget backgrounds, patterns, print frames/ornaments of the pack, splash AVD, gift-open/sync-ribbon/download-ring/switch-morph animations, the mock-ups (design reference only).
- v0.40.0: family tree. Links live in `person_links` (DB v13; PARENT from→to, SPOUSE/SAME stored smaller-id-first, optional `viaId` = the other parent); people exist only if linked (birthday/memorial/bar-mitzvah events; SAME links merge a birthday and its memorial). `domain/family` = pure Kotlin (`FamilyGraph`, `FamilyLayout`, `FamilyTreeSvg`, `Gedcom`); UI `ui/family` (Canvas pan/zoom, tap = sheet, focus + ALL/ANCESTORS/DESCENDANTS, search). Print = `PrintKind.TREE` (landscape SVG); share SVG/GEDCOM via FileProvider; links are in the backup (`links`). Limits: no PDF file written directly (print dialog → PDF), no photos in boxes, GEDCOM export only (no import), box text single calendar (sheet shows both).
- v0.46.0: on-screen tree photos/branch colours/candle, `RelativeDate`, group reorder (`GroupOrder`). Still open: fast times in reminders (would need a reminder not tied to an event), QR/link sharing, print week/day sheets, DB encryption, Hebrew-month picker, named saved views, sender name in share files, relation-in-sentence parsing, emoji/sticker pack.
- v0.45.0: several cities side by side (`CityTimes`, `AppSettings.timesPlaceIds`, `MultiChoiceRow`, `ui/calendar/DayTimes` replaces FastLines; `TimesLines` splits multi-line labels). Printed layout NOT visually verified (long lines in two columns may push the footer to an extra page). Candle-lighting minutes per city come from `Places` (Israeli cities 20, Jerusalem 40, diaspora 18).
- v0.44.0: tree print photos/branch colours (`BranchColors`)/memorial candle, gallery photo for cards, greeting history in transfer (`SentRecord`), English in `DateTextParser` and `NaturalSearch` (English month words need "in"/"month of" in search). On-screen tree and SVG share do not show photos/colours.
- v0.43.0: family book (`PrintKind.FAMILY_BOOK`, `PrintHtml.yearbook`) and fast-day times (`ZmanimHolyTimes.fastStart/fastEnd`, `TimesLines` fast line, `ui/calendar/FastLines`; Tisha B'Av shows only the end). Not in reminders. Next: tree photos/colours/deceased marking, gallery photo for cards, greeting history in transfer, English parsers.
- v0.42.0: direct PDF (`android/print/PdfWriter.kt` lives in package `android.print` on purpose; `PdfShare.share`, falls back to the print dialog) and GEDCOM import (`GedcomImport.parse`, `GedcomImporter.import`; only full Gregorian dates, dedup via `BackupPlanner.key`, links SAME/SPOUSE/PARENT). Next in plan: yearbook file, fast-day times, tree photos/colours, gallery photo for cards, greeting history in transfer, English parsers.
- v0.41.0: person cards. `people` table + `events.personId` (DB v14; no FK: `PeopleRepository` unlinks; `-1` = user removed it from a card, recognition skips it). `PeoplePlanner.plan` recognises by contact lookup URI then normalised name (only person types/personName; anniversaries etc. are linked by hand or by adding a date from the card). Card contact details fall back to the dates' own; saving a card propagates changed name/phone/email/contact/gender to its dates. vCard export/import in `domain/people/VCard`; backups carry `people` + `personId`. Complete transfer = `KIND_TRANSFER` (photos Base64 ≤ 8M chars, `TransferSettings` – app lock/folders/hide-content deliberately not carried). Not done: greeting history in transfer, people in share files (recognised by name on import), photo for a card from the gallery (only from a contact).
- v0.38.0: general search = `GlobalSearch` (pure) over entries built by `GlobalIndex` (settings with `section:`/`route:` targets, guide topics, templates), shown above the event results; list views = `DisplayMode` + `upcomingDisplay`/`upcomingCollapsed` settings, `GroupHeader` folds a group (state: `toggled` set vs the start-collapsed setting), `CompactRow`/`GridTile` in `ui/upcoming/EventRows.kt`; `NumberChip` always shows age/years (special style when `milestone != null`), `numberLabel` for non-Compose places; `EventEntity.showMitzvah` (DB v12, hand-written migration, schema JSON committed by CI, `MigrationSchemaV12Test` skips until it exists) shows "Bar Mitzvah: Shabbat <parsha> · date" on a boy's birthday card; print: `PrintKind.BOOK` = 12 `MonthSheet`s with `footer` lines from `TimesLines` (Shabbat portion + candle lighting + nightfall, holidays, fasts, Rosh Chodesh; times from `ZmanimHolyTimes` for the place in settings), `PrintViewModel.exportHtml` shares the page as .html. PDF = the system print dialog ("Save as PDF"); a direct PDF file would need the android.print package hack (not done). Fast-day start/end times (dawn) are not included. Unverified on a device: print pagination of the year book, tile layout at 200% font, folded-group state after rotation.
- v0.37.0: move to a new phone = a block at the top of `ui/backup/BackupScreen.kt` (strings `migrate_*`) reusing `prepareShare(ExportKind.BACKUP)` + the restore picker (`open`); no new code path, no new permission; the real two-phone hand-off is device-only.
- v0.36.0: brand leftovers integrated. Badges = `drawable/badge_*.xml` via `EventType.badgeRes()` shown by `EventAvatar(badge=...)` only when the event has no photo and no chosen icon; print frames = `domain/print/PrintFrames.kt` (inline SVG data URI, accent-coloured) used as the card background in `PrintHtml.card`; `AnimatedLogo` (3 layered drawables `logo_reveal_*`, night wordmark is white) in the welcome dialog; `SendCheck` (plane + drawn check) on the "already greeted" row. SVG -> VectorDrawable conversion was done with a one-off script (restricted subset: g/path/rect/circle, translate/scale, linear gradient). Unverified on a device: how the print frames paginate (min-height 92vh + 18mm padding on A4/A5) and the layer alignment of the animated logo.
- v0.35.0: display name PresentSimple in all locales (`app_name`, not translatable; the in-calendar title "אירועים מיוחדים" and the gcal headline stay Hebrew because stored entries are matched by them). English UI = `values-en/strings.xml` (950 strings, generated from c*.txt chunks; free-text date/search parsers are Hebrew-only, greeting templates are Hebrew; `{נמען}` token stays Hebrew) + `locales_config.xml` (per-app language on Android 13+). Year in review = `domain/review/YearReview.kt` (pure) + `ui/review/*`; gifts/budget per person already existed in the checklist (GIFT items), the review sums them. Two-way titles: `GcalPlanner.externalRenames` + `GcalTitles` (titles last written, in settings) + ContentObserver in `SpecialEventsApp.watchCalendarChanges`; calendar edit wins only when the app title is unchanged since the last write, otherwise the app wins. Baseline profile is hand-written (`app/src/main/baseline-prof.txt`), unverified on a device. `store-shots.yml` (manual) runs `StoreShotsTest` in Hebrew and pushes JPGs to branch `store-shots`.
- v0.34.0: Google Calendar sync (calsync/GoogleCalendarSync, domain/gcal/*: GcalTag, GcalPlanner, GcalMatcher; DB v11 events.calendarSync FOLLOW/ON/OFF). Entries are tagged `[SE1:TYPE:G|H:year|-:month:day:Y|O]` as the last description line. Gregorian yearly events = one RRULE entry; Hebrew / 29 Feb / one-time = per-occurrence entries (3 years ahead, topped up daily by GcalSyncWorker). Import review: ImportRow + MatchKind (NONE/EXACT/LIKELY/CONFLICT) -> CREATE/MERGE/IGNORE. Unverified on device: writing to a real Google account calendar, Google sync of the RRULE all-day entries, the review screen at 200% font, Hebrew-prefix name matching on real data. schemas/11.json was committed by CI and checked by hand against Migrations.ADD_EVENT_CALENDAR_SYNC (identical to Room's CREATE); MigrationSchemaV11Test now runs.

## Known issues / open items (need the owner)
- Brand: the name PresentSimple is applied (0.35.0). The logo/icon/illustration/animation assets still wait for the owner to run docs/prompts/PRESENTSIMPLE_BRAND_PROMPT.md in ChatGPT and send the ZIP; then integrate. Release signing key (owner decision): the CI already uses KEYSTORE_* secrets when present.
- Feature spec for "אירועים מיוחדים" not yet provided → fill `docs/SPEC.md`, then define batches in `docs/PLAN.md`.
- **Signing key:** `app/sideload.jks` (password in app/build.gradle.kts) is committed on purpose so every CI build updates in place; NOT a store key. Never change it after users installed the app.
- Lint (ktlint/detekt) is advisory (`ignoreFailures`); flip to enforcing once stable.
- Package name / app id `com.ohadsam.specialevents` is tentative.

## Not verifiable in the sandbox (needs a device)
Notification timing, permission flows, visuals, TalkBack.

## Owner decisions needed (defaults are active until confirmed — SPEC Appendix A.1)
- Adar in a leap year (born/yahrzeit in plain Adar): default Adar II. 30 Cheshvan/Kislev in a short month: default 29th (day before). 29 Feb in a common year: default 28 Feb.

## Ideas (v0.7.0)
- Dismiss a suggestion for good (remember its id); edit the per-type default rule sets in Settings; duplicate a rule to other events; bulk-apply a rule to all birthdays.

## Ideas (v0.8.0)
- Re-sync a linked contact (name/photo changed) on demand; import via vCard/CSV files; crop UI for photos; show contact photo in month cells; WhatsApp-style initials avatar when no photo.

## Ideas (v0.9.0)
- Greeting language per recipient; attach a picture/greeting card (batch 13); schedule a greeting for later; per-recipient default channel; group greetings (several recipients); remember the last template used per event.

## Ideas (v0.10.0)
- Template chooser per auto-send rule; delivery receipts (SmsManager sentIntent) to mark failures; WhatsApp Business API / SMTP for true auto-send (owner decision); trim/waveform for voice; share voice via email/SMS MMS; remember last song opened.

## Ideas (v0.11.0)
- Reorder items by drag; link a gift to a contact wish-list; remember last year's gift per person (avoid repeating); checklist items as reminders; shared checklist export with the event; gift ideas by relation/age/budget (from the backlog).

## Ideas (v0.12.0)
- Widget style options (transparency, theme, font size) like Tehilim Daily; widget filtered by tag/type; Hebrew date after sunset; birthdays-with-photo widget; lock-screen/Wear glance; resize-aware layouts (fewer rows when small); week-strip widget.

## Ideas (v0.13.0)
- Scheduled backup to a chosen folder (SAF + WorkManager) with N copies; CSV import with column mapping; include photos in a zip; include settings; share a single event as text/ICS from its screen; Android Auto Backup rules for the DB; compare-and-merge import (update changed events); backup reminder if none in 30 days.

## Ideas (v0.14.0)
- Two-way sync with external ids (needs a DB column); choose Google account calendar to write into; add alarms to exported entries; import only a date range; detect Hebrew-calendar events and set HEBREW basis; periodic refresh of the dedicated calendar via WorkManager.

## Ideas (v0.15.0)
- Named saved views; group-by owner group once G1 lands; Hebrew month/year picker; a today-centred infinite week strip; quick filter by upcoming N days; swipe between day/week in the Upcoming list; export the current view (feeds P1 print).

## Ideas (v0.16.0)
- Reorder groups by drag; group photo; per-group card font and background (with P1); import a group template shared by someone else (S1); group birthdays widget; default group by event type; auto-suggest a group from relation text.

## Ideas (v0.17.0)
- Voice dictation of the date; fill title/gender from the same sentence ("דנה, בת 46"); English month names; relative dates; show a mini month calendar with the parsed day highlighted; learn the user's habitual format.

## Ideas (v0.18.0)
- First-run walkthrough with coach marks; per-field info buttons (date rules, tzeit method); animated GIF/illustrations in the guide; help search from the settings screen; share a guide section; link from the notification permission banner to the right topic.

## Ideas (v0.19.0)
- Bold/italic buttons for free text in the greeting editor; per-recipient nickname placeholder ({כינוי}) stored on the event; template import from a shared .sevents; template of the day suggestion; greeting language per recipient.

## Ideas (v0.20.0)
- WhatsApp Business Cloud API / SMTP behind a settings opt-in (owner decision); schedule a send time spread to avoid carrier limits; delivery receipts (sentIntent) to show failed numbers; per-recipient nickname stored on the person; skip recipients who already greeted via another channel.

## Ideas (v0.21.0)
- Person card as a picture (P1); show sender name and message in the receive dialog; QR code for a single event; share to a family group chat with a recurring update; link a received event to its sender for later updates.

## Ideas (v0.22.0)
- Year wall calendar (12 pages); weekly planner; address labels/envelopes from contacts; card with a hand-drawn signature; sticker pack (needs the owner's choice); save PDF straight to a chosen folder via PdfDocument; QR code on the card linking to a message.

## Ideas (v0.23.0)
- Encrypted database (SQLCipher); BiometricPrompt (strong) with a Keystore key; lock the widgets' details; quick-lock button in the toolbar; app-lock grace period after a notification tap; panic wipe option; audit log of backups/exports.

## Ideas (v0.24.0)
- Backup-age reminder notification; Google-Contacts CSV preset; encrypted auto-backup (password stored via Keystore); restore from the auto-backup folder in one tap.

## Ideas (from batch 5)
- Yahrzeit candle reminder anchored to sunset (rule time = "N minutes before sunset") instead of a fixed 16:00; per-rule custom sound picker (profile `sound:<uri>` is already supported); quiet hours; "mark as greeted" action (batch 8); a daily digest notification option; reminders inheriting from tags.

## Ideas (from batch 4b)
- Voice search (system speech-to-text intent) into the same phrase box; search inside notes with highlights; "events with no reminder / no greeting sent this year" once those exist (batches 5, 8); export search results as CSV/print (batches 11, 13); pin a saved search as a home widget.

## Ideas (from batch 4)
- Day cells should expose a spoken summary (date + number of events) for TalkBack; week-number column; swipe left/right to change period; "dots instead of emoji" density setting; show Shabbat times in the week/day view; drag an event to another day.

## Ideas (from batch 3)
- Quick-add bottom sheet (name + type + date only) from the FAB; swipe actions on cards (archive / delete with Undo snackbar).
- Duplicate event; share event as text; photo/contact link (batch 7); unsaved-change draft restore after process death.
- Time zone aware "today" for travellers; list header showing today's Hebrew date and parasha.

## Ideas (from batch 1)
- Show "Shabbat Mevarchim", special Shabbatot and Omer day in the calendar overlay; modern Israeli holidays with their postponement rules (needs owner confirmation).
- "Birthday falls on Shabbat/Yom Tov" and "bar mitzvah Shabbat" badges in the upcoming list (data is ready).
- Hebrew-letter year/day formatting helper for cards (גרשיים) — `HebrewDate.format()` exists.

## Ideas (from batch 0)
- Dynamic-color / palette picker in Settings (theme already supports `dynamicColor`).
- Show "what's new" automatically once after an update.
- English UI: add `values-en`, then make layout direction follow the locale.
- v0.47.0: printable week sheet (`PrintKind.WEEK`); candle lighting 20 min in Israeli cities (Jerusalem 40, diaspora 18). Haifa's customary 30 not applied.
- v0.48.0: daily summary includes fast/candle/exit times (`DayTimes.forSummary`); fast times in per-event reminders is no longer open.
- v0.49.0: optional sender name in share files (`senderName`, `from` in the file, shown on import). Open: QR/link sharing, DB encryption, Hebrew-month picker, named saved views, relation-in-sentence parsing, speech input, emoji pack, widget locked-content hiding, people cards in share files.
- v0.50.0: Hebrew month/year in the calendar month picker. Open: QR/link sharing, DB encryption, named saved views, relation-in-sentence parsing, speech input, emoji pack, widget locked-content hiding, people cards in share files.
- v0.51.0: named saved views (`SavedViews`), person card in share files (`ShareField.PEOPLE`). Open: QR/link sharing (needs lib + camera), DB encryption (data-loss risk), relation-in-sentence parsing, speech input, emoji pack, widget locked-content hiding.
- v0.52.0: relation in a sentence (`RelationText`). Open: QR/link sharing, DB encryption, speech input, emoji pack, widget locked-content hiding (all need owner decision: library/permission/data risk).
- v0.53.0: family ties made easy (`LinkText` sentence+autocomplete, `LinkSuggester` co-parent/relation-text suggestions, suggestions sheet, ties on person card). Grandparents are derived from PARENT links, not stored. Open: QR/link sharing, DB encryption, speech input, emoji pack, widget locked-content hiding.
- v0.54.0: 144 stickers (webp 256px in `drawable-nodpi/stk_*`, ids in `domain/stickers/StickerData.kt`, art map `ui/stickers/StickerArtData.kt`, names in strings). Stored as `s:<id>` in `iconKey`; text places use `Stickers.iconText`. Never rename an id. Widgets/print/notifications show the emoji stand-in (could render pictures later). Open: QR/link sharing, DB encryption, speech input, widget locked-content hiding.
- v0.54.1: fix update check (`UpdateMath.validUrl` rejected GitHub signed redirect URLs >400 chars; now 2048, hosts unchanged); global search indexes all settings/section headers and gives each kind its own quota (`GlobalSearch`). Lesson: a URL-length cap must allow signed storage redirects.
- v0.55.0: discoverability — People bottom tab (TopLevel.PEOPLE) with a family-tree entry card; event card has a high "Family" section + overflow items; add-ties flow is one shared `TiesHost`/`TiesViewModel` (multi-tie via `MultiLinkText` commas or ticking). Open: QR/link sharing, DB encryption, speech input, widget locked-content hiding, sticker pictures in widgets/print.
