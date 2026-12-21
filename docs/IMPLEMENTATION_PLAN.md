# Eclipse Studio — Implementation Plan (Corrected Constraints & AI Routing)

Corrected 2026-12-20 at Mikki's direction. This version supersedes the AI-routing and constraint statements in the original plan. Product/UX/design content from the original (dark-eclipse theme, Orbit Hub, Post Studio, Image/Video/Audio tabs, platform presets, library/publish handoff, adaptive navigation) stands unless corrected below.

## What Eclipse is

Eclipse Studio is BOTH:
1. The generation studio inside Interplanetary Fund (interplanetaryfund.com), and
2. A standalone Android app, built from the exact full code of the private Google Play Creator app (to be added to a private GitHub repo by Mikki), with the IFund features below added.

Canonical money/campaign backend is IFund (Supabase + PayPal, signed ledger). Eclipse never becomes a second fundraising backend.

## Corrected AI routing — image generation (critical)

Verified facts (2026-12-20):
- `gemini-nano-banana-2.1` free-tier API limits on Mikki's key are **0 requests/minute and 0 requests/day** (screenshot evidence). It is not "used up"; it is not offered free via API. Nano Banana is free only inside Google's own apps; API use is paid.
- IFund's Firebase project was downgraded Blaze → Spark ($0) at Mikki's direction. **No paid enablement, no Blaze upgrade, no card** without Mikki's explicit decision.
- Model catalog presence ≠ free quota. The key's catalog lists image/TTS/text models, but quota must be proven per model by a real call before any "free" claim.

Therefore the original plan statements "Generate visuals with Gemini (gemini-nano-banana-2.1)" as the default image route, and "image generation requires the Firebase Blaze plan" as an acceptable fallback, are **removed**. Corrected routing:

1. **Default image generation: IFund free generation route.** Standalone Eclipse calls the authenticated IFund Eclipse generation API; inside-IFund Eclipse uses the same server route. Current proven provider: Cloudflare Workers AI flux (signed-in generation PASS 2026-12-20). A good-free-agent evaluation (Pollinations / Hugging Face / Workers AI, live-verified quotas + commercial terms) is running; the winner becomes default with the other as fallback.
2. **Honest labelling:** every generated asset shows provider/model provenance. "IFund-generated" only when true. Quota/limit errors surface plainly with the fallback route offered — never a dead end, never retry-hammering a limit-0 model.
3. **Gemini image models are optional BYOK only:** a user may connect their own Gemini key (encrypted vault, masked) knowing image quota may require their own billing; labelled quota/card honestly before use. Platform key is never used for paid image calls.
4. **Imported/template media always available** with full editing, regardless of generation availability.
5. **No API keys in the Android app.** Platform generation goes through the IFund server route (member JWT, plan quota: Free/Premium/Unlimited AI allowances). Firebase AI Logic, if used client-side, is limited to verified-free text/prompt-assist behind App Check; it is not the image route.

## Corrected AI routing — text and TTS

- Original claim "Gemini text copy and TTS require no billing plan" is **unverified as stated**. Corrected: Gemini text (`gemini-4-hydrogen`, failover `gemini-3.5-flash-lite`; both exist in the key catalog) and TTS (`gemini-3.1-flash-tts-preview`, also in catalog) are used **free-tier quota permitting**, proven by live calls, with plain quota errors and failover. `gemini-flash-lite-latest` text generation is already proven on the free key (2026-12-20).
- Voice presets Selene/Orion remain browser/device narration presets with samples; MeloTTS/server narration limits disclosed honestly where they apply.

## Corrected constraints

1. **Donation page generation is a first-class flow, not just campaign records.** Smart Import (pasted text or the user's other page URL) and Manual Builder create a reviewable **IFund donation page draft** (title, story, cover, goal, settings) in the canonical IFund backend. Human authorization before publishing; owner-permission rules for other people's campaigns; no fabricated facts/beneficiaries; extraction shows provenance.
2. **All generated content links to the user's IFund/Eclipse donation page.** Every generated post/image/video/audio asset carries the donation-page link/CTA (overlay, caption, share text, checklist item "CTA link included"). If the user has no donation page yet, the flow creates one in-flow instead of dead-ending. Never fabricated campaign IDs; platform-support donations stay separate.
3. **Feed added.** The original plan has no feed. Add a Facebook/TikTok-style vertical mobile feed destination (Campaigns, Create, Studio, Feed, Library): generated content + campaigns, real like/comment/share/donate actions, donate routes to the content owner's donation page, few words + action button, guests browse / actions need account.
4. **Data ownership corrected.** Campaigns, donation pages, donations, ledger: Supabase (canonical). Firestore: Eclipse drafts, copy packs, library metadata, publishing status only (per-UID rules as planned), synced/mirrored to IFund where the asset is published to the feed. Heavy binaries: app-private + MediaStore export on device; IFund R2 for published/feed media.
5. **Play distribution constraint stated honestly.** The Play Creator app is private-only (personal library) and Google bars financial-services apps in Creator; native share handoff does not cure that. Public standalone distribution needs a full Play Console account ($25, separate Google account) and financial-app policy compliance. Until then Eclipse standalone is private/testing distribution; inside-IFund Eclipse is the public surface.
6. **Auth:** Google Sign-In (Credential Manager) for standalone, linked to the user's IFund account; inside-IFund uses IFund session. App Check on Android uses Play Integrity (not reCAPTCHA) in release.
7. **Sharing honesty:** targeted intents + clipboard caption is the route (no fake "Posted!"), but some platforms drop pre-filled captions — the pre-flight checklist and copy-caption step cover that; status Draft → Ready → Shared is user-confirmed.
8. **Plan quotas apply:** generation allowances follow IFund tiers (Free 15 AI/week, Premium 50 AI/month, Unlimited fair-use 200/day); Eclipse surfaces remaining allowance plainly. No separate Eclipse billing.
9. **Exact-code rule:** standalone Eclipse starts from the Play Store app code exactly in full (private GitHub repo), preserving its design/behavior, then adds the IFund features. No rebuild-from-guesswork.

## What stands from the original plan

Dark-eclipse visual identity and palette, Space Grotesk/Plus Jakarta Sans/JetBrains Mono, Orbit Hub eclipse progress hero, Post Studio angles/tones, 10 platform optimization presets with safe zones and character limits, Image Studio filters/adjustments/overlays, dual-mode Video/Reel Studio with real on-device MP4 (Media3), Audio Studio TTS/record/import, filterable Library with detail/publish checklist, zero-permission Photo Picker, RECORD_AUDIO only on record tap, adaptive NavigationBar/NavigationRail, 48dp targets, edge-to-edge.

## OFFICIAL PLAN — decided 2026-12-20 (owner delegation)

After limits/capabilities verification, Mikki delegated: "Once you know the limits of everything and can make an educated informed decision, decide on the official plan."

Verification summary: Workers AI 10,000 Neurons/day shared pool, over-limit fails never bills; klein ~104 Neurons/image (~95/day), schnell ~173 (~57/day), Apache 2.0, no watermark. Pollinations watermarked/licence unclear — out. Hugging Face free credits none — out. Nano Banana free API limit 0 — BYOK-only. Gemini text free, exact per-project limits unpublished; hydrogen 503 observed, 3.5-flash-lite live-proven. Gemini TTS live-proven free 2026-12-20, shuts down Jan 30, 2027.

- **Image:** Workers AI FLUX.2 klein 4B primary, FLUX.1 schnell fallback on model error only; label every asset.
- **Text:** Gemini pinned only — primary `gemini-3.5-flash-lite`, `gemini-4-hydrogen` failover (short timeout); non-sensitive content only; "free-tier quota permitting" until exact limits read.
- **Voice:** Selene/Orion device presets + record/import base; Gemini TTS optional.
- **Video:** Media3 on-device assembly; self-hosted Wan2.2-TI2V-5B (≥24GB VRAM) + concierge for detailed AI video.
- **Architecture:** authenticated IFund server routes, plan quotas, honest labels, no keys in apps, BYOK optional.

## Status update — 2026-12-20 evening PT (generation agent decisions folded in)

### Extracted app code — uploaded, verified
- `interplanetarysister/EclipseStudio` exists on GitHub (created 2026-12-20 15:52 UTC, initial project commit 15:53 UTC): **81 files, ~7.8 MB** cloned and counted 2026-12-20 17:51 PT — full Android project (Kotlin app, EclipseAiService, Firebase repository/AppCheck helper, media engines, Studio/Campaigns/Create/Library/Feed-adjacent UI, firestore.rules, gradle wrapper). This is the exact-code base for standalone Eclipse.
- ⚠️ **Repo is currently PUBLIC, not private.** Exact-code rule assumed private. Making it private is Mikki's settings tap (repo Settings → Danger Zone → Change visibility) or explicit direction to flip it; no visibility change made by agent.
- Connected Google Drive search (eclipse/studio/extracted/full-text/zip/recent) found **no Eclipse files** — nothing left to upload from Drive. Phone-only files, if any beyond what was saved to GitHub, are unreachable from here; share/upload the zip in chat to add them.
- Workspace goal `goals/eclipse-studio-standalone-app/` exists, empty of extracted files.

### Inside-IFund Eclipse — shipped/live (verified)
- Gemini provider PRs #624/#625 live: server status/key/generate, member BYOK encrypted vault masked, platform key from Cloudflare `Gemini_api_key`, text/prompt-assist signed-in proof PASS. Image honesty PRs #627/#629/#632: FLUX.2 klein 4B primary + schnell fallback, status enabled:true, Gemini image BYOK-only blocked on platform key with honest copy.
- Firebase: project `interplanetaryfund` downgraded Blaze → **Spark $0** at Mikki's direction, AI Logic Gemini Developer API enabled, Firestore `ifund-agent-builder` accessible, Dec cost $0. App Check secret saved in Cloudflare (`Firebase_appcheck_secret`); **App Check provider still unregistered in Firebase console** — client AI Logic calls gated until registered. Saved-creations seam config-inlined at build; Firestore writes gated on Auth/App Check bridge; IFund library remains copy of record.
- Generation decisions stand: images Workers AI free route labelled; Nano Banana free API limit 0, BYOK-only; Gemini text pinned `gemini-3.5-flash-lite` primary / `gemini-4-hydrogen` failover, no aliases; Gemini TTS preview shutdown **Jan 30, 2027**, quota permitting; no paid enablement without Mikki's explicit decision.

### Agent generation frontend — audit + repairs
- Full frontend audit 2026-12-20 (55 live probes, zero dead routes): connections broadly healthy. P0+P1 repairs built/tested locally (video-studio setServerKey crash, outline-fallback disclosure, stale-copy sweep, CampaignWorkspace field AI/cover generation/upload, transmission AI draft assist, in-studio prompt assist, receipt Use/Apply, concierge job list/cancel) — **shipping pending Mikki's worktree go-ahead + GitHub approval tap** at time of writing; not claimed live until merged/deployed/verified.
- Macaly MCP agent tools live: 339-tool catalog, per-tool permissions; Notion connected Dec 20 (read `search` on), Todoist connect pending Google verification. Member agents ADOPT-only (Notion/Todoist), write/destructive queue-approved, money tools never registered.

### Unverified / next
- Standalone app build/run from repo code (no Android SDK verification yet), App Check registration, Firestore saved-creation writes E2E, Gemini BYOK image/TTS signed-in paths, Todoist connect completion, repo visibility decision.

### Standalone slice — 2026-12-20 late PT (compile repair + honest gating)

- **Model order fixed in code:** `EclipseAiService` primary is now
  `gemini-3.5-flash-lite` (live-proven free-tier), failover
  `gemini-4-hydrogen` with a short timeout. The extracted code had them
  reversed.
- **Nano Banana gated, never presented as free:** `generateImage` /
  `editImage` no longer call `gemini-nano-banana-2.1` (free-tier API limit
  0/min and 0/day, verified 2026-12-20). They return an honest message:
  BYOK-only in IFund, not enabled in standalone Eclipse yet, no API key is
  asked for in the app, and free generation is in IFund Eclipse (Workers AI
  route) with import back here. Image Studio copy says the same; photo
  import, campaign cover, filters, and overlays are unaffected.
- **App Check: reCAPTCHA → Play Integrity (release).** reCAPTCHA is the web
  provider and shipped in the extracted AI Studio code by default; Android
  release now installs `PlayIntegrityAppCheckProviderFactory` (debug still
  uses the debug provider) and the `recaptcha_site_key` resource is removed.
  Console step still owed by Mikki (not done by code): register Play
  Integrity for the Android app in Firebase console → App Check, and
  distribute through Google Play for verdicts to pass. Until then, enforced
  Firebase services may reject release App Check tokens.
- **Firestore database name corrected (code-only):**
  `firestore_database_id` and `firebase.json` now use `ifund-agent-builder`
  instead of the AI Studio applet database id. No console change was made;
  rules deployment to that database is a separate, Mikki-approved step.
- **Compile repair:** `default_web_client_id` is generated from
  `app/google-services.json`, which is not in this repo (Firebase console
  artifact). Auth now looks it up by name and reports the missing
  configuration honestly instead of failing the build; adding the real
  `google-services.json` restores Google Sign-In with no code change.
- **Build:** JDK 21 + Android SDK platform 37.0 / build-tools 36.0.0
  bootstrapped at $0 in the build VM; `:app:compileDebugKotlin` passes
  (3 deprecation warnings). Repo visibility was not changed (still public;
  Mikki's decision).
