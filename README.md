# AI Airdrop Farmer (Phase 1 + Phase 2 + Phase 3)

**AI Airdrop Farmer** is a free, local-first Android application for discovering, analyzing, organizing, and tracking cryptocurrency airdrop farming campaigns with a **Crypto Intelligence Dashboard** UI.

- **Application ID**: `com.airdropfarmer.app`
- **Minimum SDK**: Android 9 (API 28)
- **Persistence**: Room SQLite (`version = 3`, non-destructive `MIGRATION_1_2` + `MIGRATION_2_3`) + DataStore Preferences (**Zero Firebase**)
- **Architecture**: MVVM + Repository Pattern + Hilt DI + Jetpack Compose + Material 3 + Retrofit + WorkManager

---

## Implemented Modules

### Phase 1 (Preserved Intact)
1. **Dashboard** — 8 KPI stats, Net Profit hero card + Compose `Canvas` chart, optional CoinGecko public market reference prices, quick check-in actions, active farming progress.
2. **Airdrop Hunter & Farming Manager** — Search, multi-facet filter, follow/active toggles, add/edit/delete projects, notes, official links.
3. **Hybrid Task Manager** — `AUTOMATIC`, `ASSISTED`, and `MANUAL` tasks with deadlines, status cycling, and completion tracking.
4. **Check-In Reminders** — `Daily`, `Weekly`, and `Custom` WorkManager schedules, Android notification channels, streak counts, and history log.
5. **Airdrop Result Tracker** — `ELIGIBLE`, `NOT_ELIGIBLE`, `PENDING`, `UNKNOWN` eligibility, token symbol, allocation, claim status, received amount, tx hash.
6. **Profit Tracker** — `GAS`, `BRIDGE`, `SWAP`, `OTHER` expense breakdown bar and live Net Profit calculation.
7. **Settings & Watch-Only Wallet Metadata** — Dark/Light theme, notification controls, `USD`/`EUR`/`IDR` currency switcher, JSON export, reset/restore, public watch-only wallet metadata.

### Phase 2: Social Scanner Engine
1. **Adapter Architecture (`AirdropSourceAdapter`)** — 8 modular adapters with connection status, error handling, rate-limit handling (`429` / `X-RateLimit-Remaining: 0`), and last scan timestamp:
   - `GitHubSourceAdapter`, `RedditSourceAdapter`, `WebsiteSourceAdapter`, `TelegramSourceAdapter`, `XSourceAdapter`, `DiscordSourceAdapter`, `GalxeSourceAdapter`, `ZealySourceAdapter`.
2. **Airdrop Detection Engine** — 12 default keywords + custom keywords, campaign classification, blockchain inference, and high-risk phishing detection.
3. **Duplicate Detection** — Project name normalization, domain matching, social account matching, URL canonicalization.
4. **Scanner Dashboard & Source Management** — `Start Scanner`, `Stop Scanner`, `Scan Now`, source status badges, platform/category filters, **`ADD TO FARMING`** integration, keyword editor, and periodic interval picker.
5. **Background Scanning & Notifications** — `SocialScannerWorker` via WorkManager (`NetworkType.CONNECTED`, minimum 15-minute interval).

### Phase 3: AI Airdrop Analyst & Scam Detection Engine
1. **Modular Engines** — `AirdropAnalyst`, `ProjectIntelligenceEngine`, `ProjectScoringEngine`, `ScamDetectionEngine`, `EvidenceCollector`, `RiskAssessmentEngine`, `FarmingRecommendationEngine`.
2. **Transparent 100-Point Scoring System**:
   - Project Reputation (15) + Developer Activity (15) + Funding & Investors (10) + Community Activity (10) + Blockchain Activity (15) + Reward Potential (15) + Transparency (10) + Security (10) = **100**
   - Missing evidence returns `null` (**`UNKNOWN`**) — never awarded a high score automatically. Overall score requires at least 35 weight points of real evidence.
3. **Scam & Phishing Detection** — Detects seed phrase/private key requests, drainer/approval prompts, unrealistic rewards, lookalike domains (Levenshtein edit distance + brand suffix matching), suspicious TLDs, URL shorteners, punycode homographs, non-HTTPS links, and missing official websites.
4. **Provider-Independent AI Architecture**:
   - `LocalAnalysisProvider` — Runs 100% on-device with zero API keys or internet required (guaranteed fallback).
   - `GeminiFreeProvider` — Optional user-supplied free-tier Gemini API key (`x-goog-api-key` header, 15s timeout, HTTP 429 quota cooldown).
   - `CloudflareFreeProvider` — Optional user-supplied `ACCOUNT_ID:API_TOKEN` for Cloudflare Workers AI free tier.
   - `AIProviderChain` — Preferred -> secondary external -> single retry on transient failures -> guaranteed fallback to `LocalAnalysisProvider`.
5. **Analyst UI & Comparison**:
   - **Analyst Dashboard** — KPI counts (analyzed, high/medium priority, high risk, dangerous, unknown), AI provider strip, batch analyze new discoveries, quick Hunter triggers.
   - **Analysis Detail** — 100-pt score / `UNKNOWN`, 8 weighted factor cards, risk findings, verified vs unverified evidence, missing info panel, historical analyses, guarded external URLs.
   - **Project Comparison** — Side-by-side table comparing up to **5 projects** across 11 dimensions.
   - **AI Provider Settings** — Preferred provider selector, `Auto-Analyze New Discoveries` toggle, Keystore-encrypted key storage, quota cooldown visibility.
6. **Background Analysis & Risk Alerts** — `ProjectAnalysisWorker` + `AnalysisScheduler` triggered automatically after Social Scanner finds new projects (when enabled), posting high-priority notifications on `airdrop_risk_alerts` for `HIGH_RISK` and `DANGEROUS` findings.

---

## Honest Limitations & Safety Notice

- **Zero Warnings != Guaranteed Safe**: Automated heuristic rules cannot inspect off-chain intent or guarantee smart contract safety.
- **No Fabricated Facts**: Never invents funding, investors, developer identities, partnerships, or token allocations. Missing data is explicitly labeled `UNKNOWN`.
- **Android Background Limits**: WorkManager periodic tasks respect OS battery/doze policies and do not guarantee 24/7 uninterrupted real-time scanning.

---

## Official API Configuration Guide

Configure credentials in-app (never hardcoded in source code):
- **Social Scanner Sources**: *Social Scanner -> Tune (Source Management)*
- **Optional Free AI Keys**: *AI Analyst -> Tune (AI Provider Settings)*

| Service | Credential | Storage |
| --- | --- | --- |
| **Local Rule Engine** | None required | Runs on-device |
| **Gemini (Free Tier)** | Optional Gemini API key | Android Keystore (AES-256-GCM) |
| **Cloudflare AI (Free)** | Optional `ACCOUNT_ID:API_TOKEN` | Android Keystore (AES-256-GCM) |

---

## Security Model

- **Android Keystore Encryption**: All Phase 2 API/bot tokens and Phase 3 AI keys are encrypted with `AES/GCM/NoPadding` using a key stored in `AndroidKeyStore` (`SecureCredentialStore`). No plaintext tokens in Room SQLite, DataStore, or logs.
- **OkHttp Logging Disabled (`Level.NONE`)**: Prevents API keys, Authorization headers, and bot tokens from appearing in logcat.
- **Prompt Sanitization**: `PromptSanitizer` redacts 64-hex private-key-like strings and seed-phrase patterns before any external AI prompt leaves the device.
- **Guarded External Links**: `SafeUrlWarningDialog` checks `UrlValidator.isSafePublicUrl()` and `ScamDetectionEngine.isSuspiciousUrl()` before opening external links from Hunter, Scanner, and Analysis Detail.
- **No Passwords or Private Keys**: Never requests user passwords, seed phrases, or wallet private keys; never auto-signs or auto-approves wallet allowances.

---

## Testing & Build

```bash
./gradlew test
./gradlew :app:assembleDebug
```

Includes JVM & Robolectric unit tests for:
- `FormattersTest`
- `AirdropDatabaseTest` (Room CRUD & cascade deletes)
- `ScannerEngineTest` (keywords, classification, risk, deduplication, URL validator)
- `ScannerAdaptersTest` (`NOT_CONFIGURED` behavior, HTTP `403`/`429` rate limits, network errors, header parsing)
- `AnalystScoringAndRiskTest` (100-pt weights, missing evidence `UNKNOWN`, scam/lookalike detection, suspicious URLs, risk & recommendation levels)
- `AIProviderChainTest` (primary success, quota cooldown skip, retry once, guaranteed local fallback, prompt sanitization)
- `ExampleRobolectricTest`
