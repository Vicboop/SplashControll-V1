# SplashControll team portal

Read-only times for either one selected group or one selected athlete, protected by a coach-defined password. The Android app manages the team link in Settings > Link da equipa.

## Build and tests

Run from this directory with Node 24 or later:

- `node scripts/build.mjs`
- `node --test tests/security.test.mjs`
- `node scripts/validate-artifact.mjs`

The build embeds the HTML in a single Worker module. The only Firebase setting is the public project identifier in `worker/firebase-project.json`; no Firebase administrative credentials or team passwords are bundled.

## Access and storage

`/api/manage` requires the coach's Firebase bearer token. The server asks Firestore to validate access to the token subject's own profile and checks its coach role. Android uploads an explicit allowlist of names and time entries. Email, photographs, birth dates and health fields are excluded.

Team passwords use a per-team random salt and PBKDF2. Successful login issues an HttpOnly, Secure, SameSite cookie with an eight-hour session. Sessions are stored as token digests. Password rotation invalidates prior sessions. Disabling sharing removes the exported snapshot and blocks reads immediately. Login attempts are limited per team and IP using persistent database counters.

The coach must choose a group or one athlete on creation; creating a link for all athletes is no longer allowed. Group shares are filtered to current group membership on both Android and the server. Membership edits and group deletion trigger synchronization; missing/deleted/empty groups export no athletes. Existing broad links remain identified as legacy in the app until the coach replaces them with a chosen group. An individual share is filtered both before upload and on the server. Sync always uses the stored scope, ignoring client attempts to broaden it. Changing scope rotates the URL and invalidates all previous sessions; this replaces the single active link for that coach. If the selected athlete is deleted, the link returns an empty dataset.

The `DB` D1 binding and schema migrations are declared in `.openai/hosting.json` and `drizzle/`. Do not modify applied migration files; add a new migration.

Android synchronizes relevant time saves and edits through persistent, network-constrained WorkManager tasks, and refreshes on opening Home. Failed tasks retry automatically. Offline updates reach the portal after the next successful sync; the page shows the last synchronization date. Source data remains in Firebase. Race entries reflect the race records currently stored by the app; historical race attempts that were never stored cannot be recovered.

## Publication

Site identity is retained in `.openai/hosting.json`. The entry page is public with explicit owner approval; the data endpoints remain password-protected and management requires the coach Firebase token. No real team has been exported or password set during development.

Use the Sites source workflow to push the exact source and package the build before deployment. Credentials belong in session memory and hidden stdin only.

## Presentation

The responsive UI provides password entry, a summary of accessible athletes and times, training/race tabs, athlete/style/distance filters and numeric time/date sorting. Desktop results use a table; mobile results use stacked cards. No personal data is embedded in the page or stored in browser local storage. Client-rendered data uses textContent to prevent stored HTML injection.
