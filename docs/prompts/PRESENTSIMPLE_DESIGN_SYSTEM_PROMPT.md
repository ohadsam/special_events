# פרומפט ל-ChatGPT: מערכת עיצוב, אייקונים, איורים ואנימציות לאפליקציה PresentSimple (גרסה 2)

**מה זה:** פרומפט מפורט אחד, בשלבים, להדבקה בשיחה חדשה ב-ChatGPT (עם יצירת תמונות / Code Interpreter). הוא מבקש שדרוג משמעותי של המראה: שפת עיצוב, סט אייקונים מלא לממשק, איורים לכל מסך, תבניות תצוגה לדוגמה, ואנימציות (Lottie + SVG בשכבות + AVD לאנדרואיד). כל שלב נעצר וממתין ל-"continue".

**איך משתמשים:** מדביקים את הבלוק שבתוך ``` כמו שהוא. בודקים בעין את האיות של **PresentSimple** (P ו-S גדולות, בלי רווח) ואת הקריאות של האייקונים בגודל 24 פיקסלים. את ה-ZIP הסופי שולחים לי, ואני ממיר ל-vector drawables ולאנימציות Compose, ומחבר למסכים.

**השם:** גם בגרסה העברית השם והלוגו נשארים באנגלית (PresentSimple). כל הטקסטים שבאיורים נשארים מחוץ לתמונות (בלי כתוב בתוך האיור), כדי שאפשר יהיה לתרגם.

```
You are the lead product designer, icon designer, illustrator and motion designer for the Android app "PresentSimple". The app: one person (and family and friends) never miss birthdays, anniversaries, memorials and other special dates. It shows Hebrew and Gregorian dates together, sends reminders, and makes it one tap to send a warm greeting by WhatsApp, e-mail or SMS. It also prints cards and a designed year calendar with Shabbat, holiday and fast times. Audience: mostly non-technical adults on an Android phone, Hebrew-first (right-to-left) with English equal. Personality: warm, simple, celebratory - never childish, never corporate. The name plays on "present" = gift and "present" = this moment. The name stays in English (PresentSimple) in the Hebrew UI too; never put the name in Hebrew letters.

GOAL: a significantly better look and feel. Deliver a coherent DESIGN SYSTEM (tokens + rules), a COMPLETE ICON SET for the UI, ILLUSTRATIONS for every screen state, SCREEN MOCK-UPS as inspiration, and ANIMATIONS - all consistent with the existing brand symbol (a gift whose bow is the ribbon of a letter P, with a heart on a white rounded square).

BRAND BASE (keep, you may refine): indigo #4527A0, magenta #C2185B, amber #FFB300, white #FFFFFF, ink #1B1B1F, soft background #FCF9FF; dark background #14121A with lighter accents (indigo #7E57C2, magenta #F06292, amber #FFCA28). Gradient allowed only indigo -> magenta at 135 degrees. You may ADD a small supporting palette (max 6 colours, each with light and dark values and its contrast ratio against its background): one tint per event type (birthday, anniversary, memorial, bar/bat mitzvah, work, family, other), plus success, warning, error. Original work only: no copied logos, mascots, brand marks (do not draw the WhatsApp, Gmail or Google logos - use generic chat-bubble, envelope and calendar glyphs), no copyrighted fonts as art.

STYLE: flat vector, soft rounded geometry, round caps and joins, generous empty space, no photo-realism, no tiny details (nothing thinner than 1.5 units on a 24 grid or 6% of an illustration's width). Light and dark must both look intentional. Everything must work mirrored for right-to-left: list explicitly which icons MIRROR in RTL (arrows, back/forward, send plane, list indents, undo/redo) and which must NOT (clock, check mark, search handle side, logo, calendar, music, bell).

STAGE 1 - DESIGN SYSTEM (one sheet + a JSON file):
 - Colour tokens (light + dark) with names, hex and contrast ratios (text >= 4.5:1, large text/icons >= 3:1).
 - Typography scale proposal using only fonts that ship with Android or are free (OFL): name the fonts, sizes in sp, weights, line heights; Hebrew and Latin must pair well; every size must still work at 200% font scale.
 - Shape: corner radii (small/medium/large/full), elevation levels (flat tonal preferred), spacing scale on a 4dp grid, minimum touch target 48dp.
 - Component skins described and drawn: event card (3 display modes: full card, compact line, tile), number chip (age / years) in normal and SPECIAL variants (round birthday, jubilee, silver/gold anniversary, first yahrzeit - with a star/sparkle treatment), countdown pill (normal, today, past), group header with expand/collapse chevron, filter chip, FAB, bottom navigation (3 tabs), top app bar, bottom sheet, dialog, switch, snackbar with undo.
 - Output: design-system.png (a clean overview), tokens.json, and a short written rationale in the chat (not inside the images). Wait for me to answer "continue" or give corrections.

STAGE 2 - UI ICON SET (SVG, 24x24 viewBox, designed on a 24 grid with 2-unit rounded strokes, live area 20x20; each icon in OUTLINE (stroke only, 'currentColor' equivalent: single colour #000000, no fills except where a counter needs it) and FILLED variants; plus a DUOTONE variant for the 12 hero icons marked *):
 Navigation and bars: upcoming*, calendar*, settings*, search, view-options (sliders), help, add, back, close, more, share, print, export, import, backup, restore, sync, refresh, filter, sort, expand-all, collapse-all, chevron-up, chevron-down, chevron-start, chevron-end.
 Display modes: cards, compact-list, tiles-grid, months, weeks, timeline.
 Calendar views: agenda, day, week, month, year, jump-to-date, today.
 Event types (also as 64x64 round duotone badges): birthday* (cake), anniversary* (two rings), memorial* (calm memorial candle), bar-bat-mitzvah* (scroll and star), family* (house with heart), work* (briefcase), custom* (star), gift, party-popper.
 People and groups: person, couple, family-group, friends, colleagues, children, parents, partner, contact-link, tag.
 Reminders and channels: bell, bell-off, alarm, reminder-before, reminder-after, notification, chat-bubble (generic, for WhatsApp-like), envelope (e-mail), sms-bubble, voice-message, send-plane, check-sent, greeted, copy, link.
 Jewish calendar: shabbat-candles, havdalah-braided-candle, holiday-star, fast-day, rosh-chodesh-moon, torah-scroll, parsha-book, sunrise, sunset, location-pin.
 Status: milestone-star, sparkle, overdue, lock, lock-open, shield, eye, eye-off, warning, error, success, info, download, update-available, install, cloud-sync, calendar-sync.
 Settings sections: appearance, language, calendar-mode, date-rules, reminders, greetings, security, backup, updates, groups, templates, logs, reset.
 Name files ic_<area>_<name>_<outline|filled|duotone>.svg. One preview sheet per area, light and dark. Wait for "continue".

STAGE 3 - ILLUSTRATIONS (SVG, no text inside, light + dark where marked, same visual family as the logo; every illustration must also read in greyscale):
 Empty/idle states (240x200, light+dark): no-events, no-search-results, nothing-this-month, no-groups, no-templates, no-history, all-done, offline, error-generic.
 Success states (240x200): greeting-sent (gift box opening), backup-saved, restore-done, update-installed, import-done.
 Permission explainers (320x200, light+dark): notifications, exact-alarms, calendar, contacts, sms, battery.
 Onboarding (320x240 x 5, light+dark): two calendars one date, smart reminders, one-tap greeting, groups and lists, print and share.
 Year in review (360x240): hero illustration with confetti and a gift; plus 4 small stat-card illustrations (events, busiest month, greetings sent, gifts).
 Update flow (240x200): new-version-available, downloading, ready-to-install.
 Widgets (4 backgrounds, 320x160, light+dark): upcoming list, event + checklist, today's date, mini month.
 Patterns (tile 128x128, light+dark, seamless): subtle confetti pattern, ribbon pattern.
 Print (A5 portrait 148x210, no text, printable on light paper): the three card frames (classic, festive, minimal) in 3 accent colours each; a calendar-page header band; 12 month-header ornaments (one per Gregorian month, small, consistent).

STAGE 4 - SCREEN MOCK-UPS (PNG 1080x2400 + the same as SVG with live text converted to outlines; inspiration only): upcoming list in 3 display modes (cards, compact, tiles) with groups by month collapsed/expanded; event details; month calendar; greeting screen; year in review; settings (accordion); print preview of the designed year book page; search with "general results" (events + settings + guide + templates) in light and dark. Use invented Hebrew names only (e.g. Dana Levi, Ron and Michal). Show an 18-star "special age" chip and a normal age chip side by side.

STAGE 5 - ANIMATIONS. For each deliver: (A) a layered SVG whose moving parts are separate <g> groups with clear ids; (B) a timing table (element, property: from -> to, start ms, duration ms, easing); (C) a Lottie JSON if you can produce one with code (otherwise say so, do not fake it); (D) where possible an Android AnimatedVectorDrawable (<animated-vector> + the <vector>), using ONLY translate, rotate, scale, alpha, trimPath and pathData morphs between paths with identical command structure. All loops calm (no flashing faster than 3 per second); a still frame must look good (reduced-motion users). List:
 1 splash-logo (<= 1000 ms, for the Android 12 animated splash icon: gift lid lifts, ribbon settles, heart appears)
 2 logo-reveal (1200 ms, once)  3 confetti-burst (1500 ms, 24 pieces)  4 heart-pulse (1000 ms loop)  5 candle-glow (3000 ms loop, respectful)
 6 bell-ring (800 ms)  7 send-check (600 ms: plane flies off, check draws)  8 gift-open (900 ms: lid pops, sparkle, heart rises - for "greeting sent")
 9 page-flip (500 ms)  10 chevron-fold (200 ms rotate 180 for group expand/collapse, plus a height-change guideline)
 11 list-item-enter (stagger 40 ms, 220 ms each, translate 12dp + fade)  12 shared-avatar-to-detail (spec only: container transform, 300 ms)
 13 today-pill-pulse (1600 ms loop, very subtle)  14 special-age-shine (1200 ms once, a diagonal sheen across the milestone chip)
 15 fab-press (120 ms squash)  16 switch-morph (160 ms)  17 snackbar-undo (200 ms)
 18 sync-ribbon (1200 ms loop: a ribbon winds around a calendar)  19 download-ring (progress ring with a small plane, determinate + indeterminate)
 20 unlock (500 ms: padlock opens into a heart)  21 count-up (spec only: how numbers count up in the year in review, 800 ms, ease-out)
 22 onboarding-page-transition (spec: 280 ms horizontal slide + parallax of the illustration at 0.6x)  23 empty-state-idle (3 s loop, gentle float of the main object)
 24 error-shake (300 ms, 3 oscillations, 6dp)

TECHNICAL CONTRACT (files are converted by a script to Android vector drawables and checked): SVG 1.1 with only <svg>, <g>, <path>, <rect>, <circle>, <ellipse>, <line>, <polygon>, <polyline>, <linearGradient>, <stop>, <clipPath>, <defs>. NO <text>, <tspan>, <image>, <filter>, <style>, <mask>, <pattern>, blend modes, scripts or external references; ALL lettering outlined into <path>. Always give viewBox; unique ids prefixed with the file name; coordinates with at most 2 decimals; each SVG under 20 KB (icons under 2 KB). Gradients only linear, only indigo -> magenta, objectBoundingBox or userSpace in plain numbers. If you cannot satisfy a rule, say so and give the closest alternative. For every icon and illustration give a one-line English description suitable as an accessibility label.
ACCESSIBILITY: nothing relies on colour alone; contrast ratios as listed; icons readable at 24 px and at 18 px; illustrations readable in greyscale.

DELIVERY: work stage by stage and STOP after each ("wait for continue"). At the end of each stage list file names, sizes in KB, colours used, and confirm that no <text>/<image>/<filter> appears in any SVG and that "PresentSimple" (capital P and S, no space) is spelled correctly wherever it appears. At the end of Stage 5 put everything in ONE ZIP: design-system/, icons/ (outline, filled, duotone), illustrations/, mockups/, animations/ (svg, timing tables, lottie, avd), previews/ (contact sheets on light and dark), and a manifest.tsv listing every file with its size.
Reply "ready" and start with Stage 1.
```

## מה אני עושה עם התוצרים
1. טוקנים (צבע, צורה, מרווחים, טיפוגרפיה) -> `ui/theme`.
2. אייקונים -> `res/drawable/ic_*.xml` והחלפת אייקוני Material במסכים (דרך סקריפט ההמרה).
3. איורים -> מצבי "ריק", הצלחה, הרשאות, עדכון, כניסה ראשונה, סיכום שנתי, וידג'טים, מסגרות הדפסה.
4. אנימציות -> Compose (Animatable) או AnimatedVectorDrawable; כיבוד "הסרת אנימציות" של המערכת.
5. מסכי הדוגמה משמשים כיעד עיצוב (לא כקוד).
