# Eclipse Studio — Security & Release

Last updated: 2026-12-21. This document records the disposition of the
2026-12-21 security audit, what is fixed in code, and the exact Firebase
console steps that only a human with console access can do. **Nothing in
this document claims the hardened Firestore rules below are deployed, or
that App Check is registered/enforced** — see "Console state" for what
was verified, and when.

## Verified database binding (audit claim corrected)

The audit said the client does not read `firestore_database_id`. That is
stale. On `main` (verified 2026-12-21):

- `EclipseRepository.kt` constructs Firestore with
  `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))`.
- `app/src/main/res/values/firebase_applet_config.xml` sets
  `firestore_database_id` to `ifund-agent-builder`.
- `firebase.json` targets the same database:
  `"firestore": [{ "database": "ifund-agent-builder", "rules": "firestore.rules" }]`.

Client string = `firebase.json` = **`ifund-agent-builder`**. There is no
`(default)` database in the project (console-verified 2026-12-21).

## Console state (verified read-only 2026-12-21 01:16–01:20 PT, project `interplanetaryfund`)

- **Firestore:** only database is `ifund-agent-builder` (Enterprise,
  us-west1, free tier); no `(default)`.
- **Deployed rules — fixed 2026-12-21 01:20 PT:** until then the deployed
  rules (latest Nov 28, 2026 11:30 AM, timezone not shown) were *not* the
  repo rules: a wildcard `match /{document=**}` with
  `allow read, write: if request.auth != null` — any signed-in (including
  anonymous) user could read/write every document. By the audit's own
  criteria that **was a counting finding** (cross-uid read/write). The
  current owner-only repo rules were deployed to `ifund-agent-builder`
  via the Firebase console at 01:20 PT, readback-verified (owner-only
  `users/{uid}/campaigns|assets`, default-deny, old wildcard gone), and
  the Rules Playground confirmed an unauthenticated get is denied.
  Deploying them broke no known live caller: the database was empty on
  Dec 20, IFund web has no Firestore caller (its library is the copy of
  record), and Eclipse standalone has no `google-services.json` yet.
  **The hardened rules in this change still need one redeploy after
  merge** (same console route: Firestore → `ifund-agent-builder` →
  Rules → paste `firestore.rules` → Publish → readback). Until that
  redeploy, the deployed rules are the previous owner-only version —
  safe, just without the format/list hardening below.
- **App Check:** no app is registered and there is no Play Integrity
  registration. Existing Firebase apps: Android `Interplanetaryfund.com`
  (package name literally `Interplanetaryfund.com`, no SHA
  fingerprints), Web `agent-platform-app-builder`, Web
  `Interplanetaryfund`. **No Android app for
  `com.aistudio.eclipsestudio.kzvqmr` exists yet.** Enforcement:
  Firestore *Unenforced*, Authentication (PREVIEW) *Unenforced*,
  AI Logic *Basic-Enforced* despite no registered app (so AI calls from
  an unregistered build may be rejected — that is a console state, not
  something code can fix).

## Audit disposition

Using the audit's own "when a finding counts" criteria (cross-uid
access, schema/immutability bypass, privilege escalation, boundary
crossing — self-data oddities don't count):

| # | Finding | Disposition |
|---|---------|-------------|
| 1 | Deployed rules were authenticated-any-user wildcard (found in console verification, not in repo) | **Was counting (cross-uid). Fixed by deployment** 2026-12-21 01:20 PT (owner-only repo rules, readback + Playground verified). Hardened rules in this change await parent redeploy after merge. |
| 2 | Unrestricted outbound URL fetch with redirects (`EclipseAiService`) | **Fixed in code.** HTTPS only (http input upgraded, redirects never downgrade), no credentials, port 443 only, localhost/`.local`/`.internal`/single-label/numeric-encoded hosts rejected, every DNS answer must be a public address (loopback/private/link-local/CGNAT/documentation/multicast/reserved blocked, incl. IPv4-mapped IPv6 and NAT64), validating DNS so validated addresses are the connected addresses, manual redirects (max 3, every hop revalidated), html/text content-types only, stream-capped 48 KB read (previously the whole body was buffered before truncation). See `UrlSafety.kt` + `UrlSafetyTest`. |
| 3 | App Check enforcement unverified; release uses Play Integrity | **Console-unresolved.** Code installs Play Integrity in release, debug provider only under `BuildConfig.DEBUG`. No app is registered in the console (see checklist). Do not claim enforcement. |
| 4 | Rules deployment / database binding unverifiable from repo | **Resolved as above:** binding verified in code; deployed-rules gap found and fixed by deployment; hardened redeploy pending merge. |
| 5 | Debug App Check token via launch intent | **Defended (by design).** Extra is read only under `BuildConfig.DEBUG`; release builds ignore it and use Play Integrity. Unchanged. |
| 6 | Prompt injection via pasted text / fetched page | **By design, cheap defense added.** Extract prompt now delimits pasted/fetched text in `<untrusted_input>` tags with an explicit data-not-instructions instruction (closing-tag escape included); output remains schema-constrained and truncated on parse; pasted text capped at 24k chars; fetched metadata capped at 2k chars. Impact remains limited to the user's own draft. |
| 7 | Cloud/adb backup of private media (`allowBackup=true`, empty rules) | **Fixed in code.** `data_extraction_rules.xml` (cloud-backup + device-transfer) and `backup_rules.xml` (pre-API-31) exclude `eclipse_media/`, `share_cache/`, **all** shared preferences (covers the App Check debug secret and Firebase Auth state) and **all** databases (Firestore offline cache). `allowBackup` deliberately stays `true` so harmless state can restore; everything sensitive is excluded by rule. Tradeoff: private media does not transfer to a new device — re-import/re-generate. |
| 8 | `localFileName` from Firestore used to build a `File` path | **Fixed in code (defense in depth).** `MediaFileSafety.containedFile` only resolves plain basenames inside `eclipse_media/` (canonical-parent check, symlink escape rejected); traversal/absolute/separator names resolve to a non-existent sentinel so UI callers keep current behavior (no crash, share falls back to text, export reports not-found). Rules also require empty-or-safe-basename (below). |
| 9 | Rules permit any `raisedAmount` / `donationUrl` string | **`raisedAmount`: by design** (owner edits own campaign; unchanged). **`donationUrl`: fixed in rules + client** — empty or public https URL (dotted host, no credentials, no spaces/control). Client `sanitizeDonationUrl` upgrades `http://` → `https://` and drops `javascript:`/`data:`/credentialed values before saving, so valid campaigns keep working. Note: a pre-existing campaign stored with an `http://` URL under the old rules will need one full edit (which auto-upgrades it) before partial updates (e.g. progress-only) pass the new rules, because update validation checks the whole merged document. |
| 10 | `isValidStringList` checked only element 0 | **Fixed in rules.** Every element is type-checked by index (rules have no loops; exact index count per list size — checking past the maximum blows the 1000-expression evaluation limit, emulator-verified) and per-element length is capped via a `\x01`-join segment regex matching the client caps (talkingPoints/milestones 240, hashtags 60, scriptBeats 300, sharedPlatforms 40). List caps were sized to the rules expression limit (hashtags 20, scriptBeats 12, sharedPlatforms 8; client enforces the same) so maximum-size assets still validate — emulator regression test included. Mixed-type lists are denied at any position; emulator tests cover this. |
| 11 | No release minification | **Fixed in code.** `isMinifyEnabled = true`, `isShrinkResources = true`, ProGuard keeps for Firestore reflective models/enums (`com.example.data.model.**`, enum `values()`/`valueOf`); Firebase/Media3/Coil rely on their shipped consumer rules (blanket keeps made R8 OOM locally and defeat minification). Verified by running the R8 task (see Verification). |
| 12 | Hard-coded secrets (`firebase_applet_config`) | **Not a finding.** Those are public client identifiers. No server secret is in the repo; `.gitignore` now covers `*.jks`, `*.keystore`, `keystore.properties`, `.env*` (except `.env.example`). |

## Firebase console checklist (human steps — not done by code)

Do these in order. Nothing here was performed by the security-hardening
change itself.

1. **Create the Android app** in Firebase project `interplanetaryfund`:
   Add app → Android → package name `com.aistudio.eclipsestudio.kzvqmr`
   (exactly; the existing `Interplanetaryfund.com` Android app is a
   different, unrelated registration with no SHA fingerprints).
2. **Add SHA fingerprints** to that new app: SHA-256 (and SHA-1) from
   both the release upload keystore and the debug keystore
   (`keytool -list -v -keystore <path> -alias <alias>`). Play Integrity
   and Google Sign-In both need these.
3. **Download `google-services.json`** for the new app and place it at
   `app/google-services.json` (the build currently warns and continues
   without it via `MissingGoogleServicesStrategy.WARN`; a real release
   needs the real file). Treat it as a public client identifier, but
   still don't paste its contents into chat.
4. **Redeploy the hardened rules** after this change merges: Firestore →
   database `ifund-agent-builder` → Rules → replace with the repo
   `firestore.rules` → Publish → read back and confirm the Rules tab
   matches the repo file, then Rules Playground: unauthenticated get
   denied, owner get allowed, cross-user get denied. (Alternative once
   Firebase CLI is authenticated on a trusted machine:
   `firebase deploy --only firestore:rules` — `firebase.json` already
   targets `ifund-agent-builder` only. Never deploy rules to any other
   database.)
5. **Register App Check / Play Integrity:** App Check → the new Android
   app → Play Integrity → register. The app must be distributed through
   Google Play (at least an internal-testing track) for Play Integrity
   verdicts to pass in release builds.
6. **Debug tokens:** for debug builds, register the App Check debug
   token (Firebase console → App Check → app → Manage debug tokens).
   The launch-intent debug-token path only works in `BuildConfig.DEBUG`
   builds; never ship a debug token in a release.
7. **Enable enforcement last, one service at a time:** only after (a) a
   debug build with a registered debug token and (b) a Play-distributed
   release build both show verified App Check requests in the console
   metrics. Then enforce Firestore, then Authentication; AI Logic is
   already Basic-Enforced — confirm verified AI requests appear once
   the app is registered, and monitor for rejected-request spikes after
   each enforcement change. If legitimate requests are rejected, unenforce
   that service first and debug second.
8. **Monitor:** App Check metrics (verified vs unverified), Firestore
   usage/rules errors, and AI Logic quota after registration/enforcement.

## Release signing & building (no CI assumption)

GitHub Actions is **not** assumed usable for this project (billing lock);
build and sign locally.

- Release signing reads env vars `KEYSTORE_PATH` (default
  `<repo>/my-upload-key.jks`), `STORE_PASSWORD`, `KEY_PASSWORD`, alias
  `upload` (`app/build.gradle.kts`). The keystore and passwords must
  never be committed (`.gitignore` covers `*.jks`/`*.keystore`/`.env*`)
  or pasted into chat; keep the keystore in the password manager /
  offline backup — losing it means losing the ability to update the
  Play listing.
- No release keystore exists in the repo and none was created by this
  change. `assembleRelease` will fail at signing until Mikki supplies
  the real upload keystore + passwords via env vars on the build
  machine. R8 minification itself is verified independently
  (`:app:minifyReleaseWithR8`), which needs no signing secrets.
- Debug builds use `debug.keystore` at the repo root (gitignored,
  standard `androiddebugkey`/`android` credentials). If it's missing on
  a fresh clone, generate a local one — it is not a secret:
  `keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"`
- Local build route ($0 toolchain): JDK 21 + Android SDK + Gradle
  9.3.1, `sdk.dir` in `local.properties` (gitignored). Commands:
  `:app:testDebugUnitTest`, `:app:assembleDebug`,
  `:app:minifyReleaseWithR8`.

## Firestore rules tests

`firestore.test.js` (node:test + `@firebase/rules-unit-testing`) runs
against the local Firestore emulator on `127.0.0.1:8085`
(`firebase.json`), project `demo-no-project` — it never touches the
live project. It covers owner/cross-user/unauthenticated access,
mixed-type and over-long string lists, `donationUrl` format
(`javascript:`/`data:`/`http:`/credentialed denied, https + empty
allowed), and `localFileName` format (`../` denied, safe basename
allowed). See `package.json` for the `test:rules` script; the emulator
needs a local JDK (firebase-tools 14.x works with JDK 21; 16.x needs
Java 25+). In sandboxed/IPv6-broken environments the emulator may need
`JAVA_TOOL_OPTIONS="-Djava.net.preferIPv4Stack=true"` or data requests
fail even though the emulator reports ready.
