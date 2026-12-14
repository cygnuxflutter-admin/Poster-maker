# Poster Maker: Bug Fix Implementation Report

**Date:** 14 Dec 2026  **Branch:** detached HEAD at `1e43244`  **Status:** not committed (all changes are in the working copy)
**Build:** `:app:assembleDebug` passes (exit 0). The Java compile passed after each group of fixes.
**Backups taken before any edit:** `git diff` patch and copies of the 36 untracked files, kept in the session scratchpad.

---

## 1. Issues found and fixed

| # | Area | Issue | Severity | Fixed |
|---|------|-------|----------|-------|
| A1 | Ads – App Open | App Open could show right after the user tapped an ad (returning from the advertiser) | **Policy risk** | ✅ |
| A2 | Ads – App Open | App Open could show on return from the gallery, camera, share sheet, Play Store, browser or settings | **Policy risk** | ✅ |
| A3 | Ads – App Open | The wait for window focus retried forever | Medium | ✅ |
| A4 | Ads – Interstitial | A cached interstitial could be shown while the app/activity was in background (stopped) | **Policy risk** | ✅ |
| A5 | Ads – Interstitial | The 5.5 s wait timer could fire twice, so the next screen opened twice and the lock was released twice | High | ✅ |
| A6 | Ads – Interstitial | When no load could start, the user waited the full 5.5 s for nothing | Medium | ✅ |
| A7 | Ads – Native | `ad_clicked` was sent to Firebase twice per click | Medium (bad data) | ✅ |
| A8 | Ads – Native | A grid ad taken from the cache was shown empty (it was cached before being filled) | Medium | ✅ |
| A9 | Ads – Native | Native ads were never destroyed when a screen or fragment closed (memory leak) | Medium | ✅ |
| A10 | Ads – Native | An ad that loaded after its screen closed was kept alive | Low | ✅ |
| A11 | Ads – Native | A failed ad slot stayed failed after switching subcategory | Low | ✅ |
| A12 | Ads – Consent | Ads were requested before the user's GDPR/UMP consent was collected | **Policy risk** | ✅ |
| R1 | Remote Config | Built-in defaults were parsed on every launch, overwriting the last good config until the fetch finished | High | ✅ |
| R2 | Remote Config | After a failed fetch, a user whose paid/organic type changed kept the other segment's settings | High | ✅ |
| R3 | Remote Config | The real-time update listener was added again on every splash, so updates applied multiple times | Medium | ✅ |
| R4 | Remote Config | The master JSON was re-parsed on every single setting read, with a log line on each read | Medium (performance) | ✅ |
| R5 | Attribution | An install-referrer result that arrived after the 2 s timeout was lost, so the user stayed "unknown" | Medium | ✅ |
| C1 | Category | One bad poster record dropped its whole category | High | ✅ |
| C2 | Category | Duplicate posters/backgrounds were shown inside a category | Low | ✅ |
| C3 | Category | The Liked Templates screen reset the category to 0 when liking | Medium | ✅ |
| C4 | Category | Like and open actions could act on the wrong poster after the list changed (stale position) | Medium | ✅ |
| C5 | Backgrounds | The Pro filter inserted an empty "More" page, so every later category opened one page off | High | ✅ |
| C6 | Backgrounds | Page listeners stacked up on each refresh | Medium | ✅ |
| B1 | Crash | `mode` extra could be null in Background Selection → crash | High | ✅ |
| B2 | Crash | Camera result with a null file → crash (3 screens) | High | ✅ |
| B3 | Crash | No camera app or a camera policy block → crash (3 places) | Medium | ✅ |
| B4 | Crash | Undo/redo read the editor's views from a background thread → random crashes | High | ✅ |
| B5 | Share | After editing, the old saved image file was shared instead of the edited one | High | ✅ |
| B6 | Business profile | Uploaded logo from the gallery was corrupted (data-URI prefix decoded as Base64) | High | ✅ |
| B7 | Downloads | Template/background downloads ignored the timeouts, and a half-downloaded file was reused forever | High | ✅ |
| B8 | Home | All Home actions required the **camera** permission; users who denied it were stuck | High | ✅ |
| B9 | Ad-blocker check | Any network error counted as an "ad blocker", showing a dialog whose only exit closes the app | High | ✅ |
| B10 | Rating | Only 4–5 star users were sent to Google Play (review gating, against Play policy) | **Policy risk** | ✅ |
| B11 | Analytics | Undo/redo reward acceptance was logged as `editor_download_reward` | Low (bad data) | ✅ |
| B12 | Leaks | A new Volley request queue (5 threads each, never stopped) was created for every request (20 places) | Medium | ✅ |
| B13 | Leaks | 22 database methods never closed their cursor | Medium | ✅ |

---

## 2. Files and classes modified (39 files: 37 changed, 2 new)

**New:** `adManager/MailER_ConsentGate.java`, `utils/MailER_VolleyQueue.java`

**Ad management:** `MailER_AppOpenManager`, `MailER_InterstitialAdManager`, `MailER_NativeAdUtil`, `MailER_LoadAds`, `MailER_RewardVideoManager`

**Config and attribution:** `MailER_SplashScreen`, `MailER_PreferenceClass`, `MailER_InstallReferrerHelper`

**Lists and categories:** `MailER_PosterGroupChildAdapter`, `MailER_BackgroundChildAdapter`, `MailER_TemplateFragment`, `MailER_BackgroundFragment`, `MailER_GetTemplateData`, `MailER_GetBgData`, `MailER_BGSelectionController`

**Screens:** `MailER_PosterEditActivity`, `MailER_PosterMainActivity`, `MailER_BackgroundSelectionActivity`, `MailER_CreateActivity`, `MailER_AllBackgroundsActivity`, `MailER_LikedBackgroundsActivity`, `MailER_LikedTemplatesActivity`, `MailER_BusinessProfileActivity`

**Utilities:** `MailER_DlBgAsync`, `MailER_DlTemplateAsync`, `MailER_AdBlockerDetector`, `MailER_RatingManager`, `MailER_DatabaseHandler`, `MailER_MaterialDialogUtils`

**Shared request queue only (one-line change each):** `MailER_CustomCategoryActivity`, `MailER_SearchActivity`, `MailER_TemplatePreviewActivity`, `MailER_TemplateSelectionActivity`, `MailER_TemplateSelectionController`, `MailER_MakeItYoursCategoryActivity`, `MailER_MakeItYoursPosterActivity`, `MailER_AppCacheManager`

No layouts, no Gradle dependencies, no manifest entries and no Remote Config keys were added or removed.

---

## 3. How each fix works (short)

- **App Open guards (A1, A2):** `showAdIfAvailable` and the background-suppression check now skip App Open if the user tapped an ad in the last 60 s or left for an external app in the last 120 s. Every external intent (Play Store ×2, browser, app settings, rating) now calls `notifyExternalActionStarted()` first.
- **Focus wait (A3):** at most 5 retries, with the counter reset on each show and on foreground.
- **Interstitial (A4–A6):** before showing a cached ad, `canShowOnScreenNow()` checks that both the process and the activity are at least STARTED. If not, the ad is **kept** for next time and the flow continues. The wait timeout uses a token, so only one timeout or callback can finish a wait. If `loadAd()` cannot start a load, the wait ends immediately.
- **Native (A7–A11):** the duplicate `trackAdClicked` was removed (the click is still counted once). A grid ad is filled before it is cached. `destroyAds()` runs in `onDestroy`/`onDestroyView` of every grid screen. A late ad is destroyed if its screen is gone. Failed slots are cleared when the subcategory changes.
- **Consent (A12):** the new `MailER_ConsentGate` uses Google UMP: the consent form is gathered on the splash **before** attribution and ads. App Open, interstitial, native, banner and rewarded requests are skipped while `canRequestAds()` is false. Rewarded falls back to granting the reward, the same path as its existing timeout. If UMP itself errors, ads are allowed, as before.
- **Remote Config (R1–R4):**
  - Defaults are parsed only if no good config has ever been applied (`rc_last_applied_ok`).
  - The segment that was applied is stored (`rc_last_applied_segment`). If a fetch fails and the user's segment has changed, the cached config is re-applied for the correct segment.
  - The real-time listener is registered once (the previous registration is removed) and removed in `onDestroy`.
  - The parsed JSON is cached by its raw string, so readers no longer re-parse it every time.
- **Attribution (R5):** a referrer that arrives late is saved as "pending" and adopted on the next launch. Paid/organic is still resolved once and kept permanently, exactly as before.
- **Categories (C1–C6):** each poster is parsed inside its own try/catch. Duplicates within a category are skipped by id. Click handlers read the item at click time (`getBindingAdapterPosition`). The Pro filter no longer injects a "More" page; the tab strip already adds the More **tab** itself. Only one page listener is kept.
- **Crashes (B1–B4):** null checks; camera launches wrapped in try/catch with a toast. Undo/redo now copies the editor state on the main thread (`snapshotEditorChildren()`), and the background task only writes that copy to the database.
- **Share (B5):** the save task compares the current bitmap with the last saved one and saves again whenever they differ.
- **Logo (B6):** the `data:image/...;base64,` prefix is removed before decoding. File-path logos are also read correctly.
- **Downloads (B7):** data is read from the connection that has the timeouts, written to `*.part`, and renamed only when complete. Empty files are downloaded again.
- **Home permission (B8):** Home navigation needs only storage permission on Android 12 and below, and nothing on 13+. The camera is still requested by each screen right before it opens the camera.
- **Ad blocker (B9):** a sinkholed address (0.0.0.0/loopback) still counts as blocked immediately. A DNS or connection failure counts only if **both** ad hosts fail in **two** rounds while the internet itself works. Timeouts are treated as a bad network, not an ad blocker. The feature is still switched by `ad_blocker_detection_enabled`.
- **Rating (B10):** 1–3 star users still send their private feedback, then are also taken to Google Play. The button text is now "Submit & Rate on Google Play".
- **Leaks (B12, B13):** one app-wide Volley queue; `cursor.close()` before every `db.close()` in the 22 methods.

---

## 4. Paid / organic strategy: confirmation

**Unchanged.** Specifically:
- Key selection is the same: paid → `postermaker_paid` → `app_ad_config_paid`; organic/unknown → `postermaker_organic` → `app_ad_config_organic`; fallback `postermaker` → `app_ad_config`.
- The paid and organic JSONs were **not merged, renamed or restructured**. `resolveUserSpecificJson` returns the same result; it is only cached now.
- Precedence is the same: standalone RC keys still override the segment JSON for **both** segments equally (this is existing behaviour, not contamination).
- The attribution rule is the same: unknown is retried; paid/organic is decided once and kept. The only addition is that a late referrer result is no longer thrown away.
- No ad placement was added, and no frequency, interval or cooldown value was raised.

---

## 5. Remote Config backward compatibility

- **No existing key was removed or renamed.** All ~376 values written by the splash are written the same way.
- **No new Remote Config key was required.** The two new **local** preferences (`rc_last_applied_ok`, `rc_last_applied_segment`) and `attribution_pending_type` are device-only bookkeeping, not RC keys.
- **Missing or invalid values:** invalid master JSON gives a null cached root, and readers fall back to their existing defaults. A failed parse does not mark the config as applied, so the next launch retries cleanly. Nothing crashes, and nothing switches ads on.
- **Intentional non-RC exception:** the ad-click (60 s) and external-intent (120 s) App Open guards are fixed constants (`SAFETY_SUPPRESS_ON_AD_CLICK_RETURN`, `SAFETY_SUPPRESS_ON_INTENT_RETURN`). They are AdMob policy guards that should never be switched off remotely, and they can only **reduce** ad shows.

---

## 6. Duplicate-request fixes
A5 (double timeout), A6 (dead wait), A7 (double click event), A8 (cache shown empty, which forced a reload), A10/A11 (late or stale slots), R3 (listener applied repeatedly), plus the existing per-position cache and throttle in `MailER_NativeAdUtil`, which were kept. Native requests are not made for collapsed containers without consent (`collapseWithoutRequest`).

## 7. Click-prevention fixes
A1 (no App Open within 60 s of an ad click), A2 (no App Open within 120 s of the gallery, camera, share, Play Store, browser or settings), A4 (no interstitial while stopped), and the double-count fix A7. No artificial click paths exist or were added.

## 8. Category / subcategory ad changes
- Native slots per subcategory still use the existing `null`-slot layout from `MailER_GridBatchHelper`. **No new keys were added:** the current interval keys already control density, and per-subcategory keys were not genuinely needed.
- On a subcategory switch, failed slots are reset so the new list can fill its ads. Ads are destroyed when the screen closes.

## 9. Lock / unlock verification
- **Premium:** `templates_premium_enabled` / `background_premium_enabled` (fallback `premium_enabled`), and the interval `templates_premium_interval` / `background_premium_interval` (fallback `PremiumPostCount`, default 3). A poster is premium when `j != 0 && j % interval == 0`, where `j` is the **server index**. This was not changed. The new duplicate filter skips by id and keeps `j`, so all other posters keep their lock status.
- **Unlocked:** `poster_unlock_time_<id>` + `getUnlockDurationMs` (−1 = permanent), read from Remote Config. **The lock is shown** only if `isProOpenPopupEnabled` is true. No rule is hard-coded, and there is no path that locks or unlocks everything.
- Liked Templates no longer overwrites the category id with 0.

## 10. Build and test results
- `:app:compileDebugJavaWithJavac`: passed (exit 0) after every group of fixes.
- `:app:assembleDebug`: passed (exit 0), producing `app/build/outputs/apk/debug/app-debug.apk`.
- All 39 changed files keep LF line endings (same as before).
- **Not run:** automated tests, because the project has no unit or instrumented tests for these areas. No device or emulator run.

## 11. Manual device tests still needed
1. **Consent:** test with an EEA device or VPN (or the UMP debug geography). The form shows once; with "Do not consent", no ad requests are made (check logcat), and the app still works.
2. **App Open:** tap a native ad, return → no App Open. Open the gallery, camera, share sheet or Play Store and return → no App Open. Wait more than 2 minutes in background → App Open allowed as per Remote Config.
3. **Interstitial:** press Home while an interstitial is loading → it must not appear over the launcher. Open the next screen once only.
4. **Splash:** slow network and airplane mode; the app must still open after the watchdog.
5. **Paid vs organic:** clear data; test with a paid referrer (`adb shell am broadcast` / Play test track) and organic. Check the `user_type` pref and that the matching config values apply.
6. **Remote Config:** publish a change and check the live update applies once. Publish invalid JSON → the app keeps the last good config.
7. **Categories:** switch subcategories fast; turn the Pro filter on and off in Backgrounds, then tap tabs and "More" → the correct page opens.
8. **Locks:** the premium pattern matches the interval; unlock by reward; check expiry after the RC duration; with the popup disabled, nothing is locked.
9. **Editor:** fast undo/redo while moving stickers (no crash); edit → share → edit → share (the new image is shared each time).
10. **Business profile:** upload a logo from the gallery and check it shows correctly after reload.
11. **Downloads:** turn off Wi-Fi mid-download, then retry → the poster or background loads correctly (no broken image).
12. **Permissions:** deny the camera → Home still works; the camera screen asks again when opened.
13. **Ad-blocker check:** a weak network → no ad-blocker dialog. Private DNS `dns.adguard.com` → the dialog shows.
14. **Rating:** a 2-star rating saves the feedback and opens Google Play.

---

## Items deliberately NOT changed (your decision)

| Item | Why left |
|---|---|
| Editor reward timer: editor JSON says 2 min, root says 4 min, and 4 min wins | Using 2 min would **increase** ad frequency. Decide in Remote Config. |
| Interstitial `cooldown_seconds: 0` / App Open cooldown 2 s | Remote Config values; raise them in the console if wanted. |
| `MobileAds.initialize` runs in `MyApplication` before consent | Requests are now gated. Moving init is safe but changes start-up order, so it needs device testing first. |
| `MakeItYours` adapter passes arguments in the wrong order | The screen is unreachable (dead code). |
| Duplicate analytics event names | Renaming would break existing Firebase reports. |
| `jks/` keystore and `Password.txt` committed in git | **Security:** rotate if the repo is ever shared, and remove from history. Not touched. |

---

## 12. Update: Remote Config check and phone test (Samsung SM-A325F, Android 13)

### Remote Config: are the 5 protections controlled by Remote Config?

| Protection | Controlled by | Status |
|---|---|---|
| No App Open after an ad click | `suppress_on_ad_click` / `show_on_ad_click` / `suppress_app_open_on_ad_click` | **Now fully Remote Config.** The earlier always-on override was removed. Foreground and background checks now read the same keys. A missing or invalid value = suppress (the safe default, same as the Splash). |
| No App Open after gallery / camera / share / Play Store | `suppress_on_intent` / `show_on_gallery_camera` / `suppress_app_open_on_intent` + `gallery_cooldown_seconds` | **Now fully Remote Config**, same rules as above |
| No interstitial while app is in background | Not a setting: a technical correctness check | Always on (it only stops an ad being shown to nobody) |
| Consent before ads | Google UMP / AdMob console "Privacy & messaging" | Not Remote Config. The form only appears where the law requires it. |
| Rating sends every rating to Google Play | `rating_dialog_enabled` still turns the dialog on/off | Only the behaviour after Submit changed |

**Your live config has `"suppress_on_intent": false` and `"suppress_on_ad_click": false`.** App Open will therefore still show after an ad click or a gallery/share return. Set both to `true` in Firebase to get the protection.

### All keys checked
- All 226 organic and 230 paid JSON keys are read by the code.
- The phone's live config is identical to the organic JSON you sent, and the stored values match it (premium interval 4, popups on, reward timer, interstitial caps, segment = organic).
- **Firebase has no `postermaker_organic` or `app_ad_config_organic` key.** Organic users get the general `postermaker` key, which works but is not organic-specific.
- `editor.reward_timer.minutes: 2` is ignored because root `reward_timer` (4 min) wins by design. They are duplicates; keep one.
- **Bug, not changed (your decision):** the App Open manager treats `force_update: true` as active without comparing versions. Your config says force update to 6.8, and users already on 6.8 have foreground App Open switched off. Every other screen compares versions correctly.

### New bugs found on the phone and fixed
| # | Bug | Fix |
|---|---|---|
| D1 | Editor: sticker images (e.g. the big "CHURCH" artwork) landed in the wrong place on some opens. Pre-existing; also present in the original build. | Stickers are now placed after the canvas resize is applied (it used to be a race) |
| D2 | Editor: small template lines were cut off or missing ("YOU ARE INVITED TO", "WWW.WEBSITENAM…", "…PS. JOM") | Auto-size configuration was overwritten by Android defaults (min 12sp). Now min 4dp |
| D3 | Editor: words split across lines ("CONFIDEN / CE") | Word-safe auto-size: shrinks a little more instead of splitting a word |

### Verified on the phone
App start (no crash), the Home slider, template grid native ads, lock badge every 4th poster, preview → editor, undo/redo (no crash), download with reward ad (watermark removed, edited image saved), rating dialog (2★ shows "Submit & Rate on Google Play"), share sheet return, Backgrounds Pro filter + "Plain" + "More → Food & Drink" (correct pages), Home works with camera permission revoked. **0 crashes, 0 ANRs** in the whole session.

### Not app bugs
- **Server is slow:** an 87 KB thumbnail took 12.5 s from cygnux.in. Opening a template takes 6–15 s, and some thumbnails time out. Use a CDN or image caching on the server.
- The download dialog has no "download with watermark" option (layout design); `ask_watermark_removal` only shows or hides that dialog.

---

## 13. Final round (your 5 instructions) and final test report

### What changed
| # | Item | Result |
|---|---|---|
| 1 | Business logo upload (Make It Yours) | Ignored, as you asked: the module is turned off in the app. |
| 2 | Editor reward timer | **Kept at 4 minutes.** Verified on the phone: `reward_timer_seconds = 240`. The root value is read last, so it always wins over `editor.reward_timer` (2). No code change. |
| 3a | Force update blocked foreground App Open for users already on 6.8 | **Fixed.** App Open now checks force update the same way as the Splash and Home: `update_available` AND `force_update` AND Firebase version **newer than** the installed version. Users on an older version are still blocked; users on the current version see App Open again. |
| 3b | Ads SDK initialized before consent | **Fixed.** `MobileAds.initialize` now runs only when UMP allows ads (immediately for returning / non-EEA users; right after the consent form for new EEA users). Ad requests were already gated. |
| 3c | Push (FCM / OneSignal) tokens printed to the log in release builds | **Fixed.** Now printed only in debug builds. |
| 3d | ~1,500 Firebase warnings "No value exists for postermaker_organic" | **Fixed.** Missing segment keys are now checked silently. Selection logic unchanged. |
| 4 | Organic users on simple `postermaker` | **Confirmed, no Firebase change needed.** Organic → `postermaker`; paid → `postermaker_paid`. Tested both on the phone. |

Not changed on purpose: duplicate analytics event names (renaming would break your Firebase history), `jks/` keystore in git (security: rotate it), export resolution and dead code (no user-visible bug).

### Final test (Samsung SM-A325F, Android 13, debug build with Google test ads)
| Test | Result |
|---|---|
| Cold start → Splash App Open → Home | ✅ |
| Home → leave app → return: foreground App Open | ✅ shown (was blocked before by force update) |
| Organic user config | ✅ `postermaker (Remote Firebase)`, interstitial every 4, hourly cap 4 |
| Paid user config (user type switched to paid on the phone, then restored) | ✅ `postermaker_paid`, interstitial every 2, hourly cap 7 |
| Ads SDK init after consent check | ✅ logged "initialized after consent check" |
| Search → category → preview → editor (Wedding, Beauty, Bible Study templates) | ✅ layout matches preview, no split words |
| Editor back → "Unsaved Work" dialog → leave | ✅ |
| Backgrounds tab, Settings, Create → Colors → crop | ✅ |
| Home back → Exit dialog with native ad | ✅ |
| Earlier rounds: undo/redo, download + reward, rating, share return, Pro filter, camera permission off | ✅ |
| Crashes / ANRs during all tests | **0 / 0** |

### Your Firebase action (not code)
Set `foreground_app_open.suppress_on_ad_click` and `suppress_on_intent` to **true** in both `postermaker` and `postermaker_paid`. While they are `false`, App Open can appear right after an ad click or a gallery/share return.

---

## 14. Festival theme, AdMob and subcategory audit (round 3)

### Live Firebase configuration (what the app actually receives)
- `festival_schedule.enabled = false`, so the date schedule is **off**. The theme then comes from `festival_theme` inside the user's config.
- **Paid (`postermaker_paid`):** `festival_theme = {enabled: true, festival_key: christmas, app_icon: christmas}`, so paid users get the Christmas theme and Christmas launcher icon. Verified on the phone (theme prefs + enabled launcher alias).
- **Organic (`postermaker`):** no `festival_theme`, so organic users get the normal theme and icon. If you want Christmas for everyone, add the same `festival_theme` block to `postermaker` (or enable `festival_schedule`).
- Note: `screenshot_enabled: false` in paid blocks screenshots for paid users (intended setting).

### Fixes
| # | Area | Problem found | Fix |
|---|---|---|---|
| F1 | Festival icon | The launcher icon (activity-alias) was switched on *every* background, including a quick trip to Gallery/Camera/Share/an ad. Some launchers restart the app on a switch, so unsaved editor work could be lost. | Switch only on a real exit; temporary leaves are skipped (the next exit or the 12-hour job applies it). |
| F2 | Festival theme/icon | If `festival_schedule` was missing in Firebase, the app used a **hard-coded** schedule (Christmas 22–27 Dec, New Year, Valentine) and an old cached copy, so removing the key did not turn festivals off. | The built-in schedule is now only a first-launch fallback before any config has arrived; once Firebase has delivered a config, a missing key means "no schedule". |
| F3 | Splash UI | A **black strip** above the splash on notch phones (status bar hidden → notch area letterboxed). Visible on every theme. | Splash draws behind the notch (`SHORT_EDGES`). |
| F4 | Onboarding UI | Screen 1 started with **Valentine** text ("Valentine Special", "Trending Romance", "Romantic Valentine & Festival Posters") over a Christmas poster until the carousel moved. | Initial text now matches the first (Christmas) slide. |
| F5 | First-run | Camera permission was asked upfront in onboarding with no context. | Removed from onboarding; Create → Camera now asks at the moment of use (Background and Editor already did). |
| A1 | Native ads | A native ad that finished loading while the app was in the background (Gallery/Camera/Home) or after its dialog was closed was attached to an invisible view → no impression. | Such ads are parked and reused by the next visible screen (existing recovery buffer). |
| A2 | Interstitial | No expiry check: an ad older than 1 hour could be shown (fails / no impression). | Ads older than 55 min are discarded and the normal reload path runs. |
| A3 | Interstitial | Preload at count−1 was skipped forever if that click fell in a cooldown (count held at target−1) → every later show waited for a fresh load. | Preload triggers at `>= count−1` (same frequency; only timing). Also for Search. |
| A4 | Rewarded | A rewarded ad that loaded after the wait timeout was thrown away. | Kept for 55 min and used for the user's next reward request (no new request). |
| A5 | Banners | Banners were never paused/destroyed on most screens; screens in the back stack kept refreshing. | Central pause/resume/destroy for every screen's banner. |
| A6 | App Open | The "left for Gallery / ad click" timestamps were only cleared when an App Open ad was cached; otherwise they lingered and blocked the next preload for up to 2 min. | Cleared on every return. Also: the `foreground_app_open` setting now wins over a same-named root key. |
| S1 | Subcategories | A quick double tap on a Home chip opened the category **twice** (two screens, counter +2). | 1-second guard on chips; app-wide, a duplicate call from the same screen within 400 ms is dropped instead of navigating again. |
| S2 | Subcategories | A "More" tile from the API without `action_type` opened the first category. | Opens All Categories. |
| S3 | Subcategories | The same subcategory id sent twice by the API created two chips. | De-duplicated by id. |
| S4 | Templates | After the Pro toggle, a fake "More" page shifted every category after index 3 by one (opened the wrong/empty page); page listeners piled up. | Same fix as Backgrounds: no fake page, one listener. |
| S5 | Subcategory tabs | `wedding_card` vs `Wedding Card` gave two identical-looking tabs; "Event Invitation" went to Party. | Keys normalized; invitation matched before party. |
| U1 | Network errors | Offline poster open said "Something went wrong!!". | "Could not load this design. Please check your internet connection and try again." |

Not changed (and why): Custom Category adapter rebuild (only reachable from the Make It Yours push target, which you asked to ignore); `create.interstitial.click_interval` is parsed but never used (wiring it would change module-wise frequency — your call); onboarding shows an interstitial on each Continue (3 in a row) — that is your onboarding config, flagged earlier as a policy risk; chip names are fixed-width with ellipsis (long future names are cut, not broken).

### Device test results (Samsung SM-A325F, Android 13, debug build, Google test ads)
| Test | Result |
|---|---|
| Paid user, live config | ✅ Christmas theme + Christmas launcher icon applied |
| Organic user, live config | ✅ Normal theme + default icon; icon switched back from Christmas on exit, app not restarted |
| Christmas / New Year / Valentine themes (test override, removed before commit) | ✅ Splash, Loading, Home header, particles, status bar, badges all correct; text readable; ads unaffected |
| Splash black strip | ✅ Fixed (before/after captured) |
| First-time user (data wiped, then restored from backup) | ✅ Splash → onboarding (notification prompt only) → Loading → Home, no crash |
| Returning user | ✅ |
| App Open: background → return | ✅ one ad, no extra request; banner not reloaded |
| Gallery return / ad-click (browser) return with suppression **true** (test override) | ✅ no App Open, no preload request |
| Same with your live values (**false**) | App Open shows — set both to `true` in Firebase to stop it |
| Interstitial count via Home chips | ✅ click 3 preloads, click 4 shows the preloaded ad instantly, counter resets to 1 |
| Triple-tap on a chip | ✅ one screen, one count |
| New subcategory tabs (Christmas: All / Wishes / Party) | ✅ filter correctly; do not count as ad clicks |
| Chip → category mapping (Festival→Christmas, Wedding→Wedding Anniversary) | ✅ by cat_id |
| Offline (this app's network blocked) | ✅ cached config + Home from cache; poster download shows a clear error; no crash |
| Create → Camera, permission granted / revoked | ✅ opens camera / asks at that moment |
| Ad requests in final session | 14 requests, 14 loaded, 7 cache reuses, **0 duplicates** |
| Crashes / ANRs | **0 / 0** |

Not covered: other physical devices/screen sizes (one phone available; layouts use sdp units). I did not change display size or Wi-Fi because the phone was also being used by another tool at the time. The real (non-test) ad show rate needs a few days of AdMob data after release.

### Your Firebase actions
1. `foreground_app_open.suppress_on_intent` and `suppress_on_ad_click` → `true` (both configs).
2. Decide whether organic users should get the Christmas theme (add `festival_theme` to `postermaker`).
