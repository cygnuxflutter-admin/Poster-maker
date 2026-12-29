## 1. Executive Summary (મુખ્ય સારાંશ)

**એક વાક્યમાં:** નવા version નો ads code મોટા ભાગે બરાબર છે, પણ અમુક ad placements AdMob/Play ની policy સાથે ટકરાય છે, editor માં user નું કામ ખોવાય છે, અને ઉપલબ્ધ data પ્રમાણે ₹2,000/day નો ખર્ચ હાલ પાછો આવતો નથી.

### સૌથી મહત્વની 7 વાતો

1. **Marketing recovery:** જૂના live version માં ₹3,547.53 ખર્ચ સામે Google Ads ના users થી ₹343.6 આવ્યા, એટલે **ROAS લગભગ 9.7%**. 40% ના D1 target થી આ ઘણું દૂર છે.
2. **40% D1 ROAS પણ પૂરતું નથી:** જૂના data માં users પાછા આવીને પહેલા દિવસની આવકમાં ફક્ત 20–24% ઉમેરે છે. આ જ વર્તન રહે તો ₹800 વધીને આશરે ₹960–₹990 થાય, ₹2,000 નહીં.
3. **Onboarding માં 3 interstitial (Critical):** "Continue" દબાવ્યા પછી અને આગળની screen ખુલે તે પહેલાં ad આવે છે. Google Play ની policy આ જ પ્રકારના ઉદાહરણને મનાઈમાં ગણાવે છે.
4. **Search માં દરેક tap/back પર interstitial (Critical):** live config માં `search.count = 1` છે. AdMob નો નિયમ દર 2 user actions પર વધુમાં વધુ 1 interstitial નો છે.
5. **Editor timer નું "Exit" poster ખોવડાવે છે (Critical):** save કે confirmation વગર editor બંધ થાય છે.
6. **Saved design ફરી edit થઈ શકતી નથી (High):** app design ને database માં save કરે છે, પણ તેને ખોલતી screen સુધી પહોંચવાનો રસ્તો નથી. Retention માટે આ સૌથી મોટી તક છે.
7. **24-hour Access Pass ખરેખર "pass" નથી (High):** unlock ફક્ત એક template કે એક background માટે છે, આખી app માટે નહીં.

### એક નજરમાં સ્થિતિ

| વિસ્તાર | સ્થિતિ | ટૂંકું કારણ |
|---|---|---|
| Ad loading, cache, duplicate રોકવું | કામ કરે છે | એક સમયે એક જ interstitial request, expiry અને double-tap સુરક્ષા છે |
| Consent (UMP) | આંશિક | AdMob consent ની રાહ જુએ છે, પણ પછીથી consent બદલવાનું બટન નથી |
| Interstitial placement | Policy risk | Onboarding, Search, active tab, અને rewarded પછી તરત ad |
| App Open | આંશિક | ચાલે છે, પણ cooldown ફક્ત 2 સેકન્ડ છે અને interstitial થી અંતર નથી |
| Rewarded | આંશિક | Reward સાચા સમયે મળે છે, પણ "Exit" નું વર્તન ખોટું છે |
| Access Pass | અધૂરું | આખી app નો 24-hour pass code માં નથી |
| Saved design re-edit | તૂટેલું | `MailER_MyDesignActivity` ને app માંથી કોઈ ખોલતું નથી |
| Festival notification | તૂટેલું | Notification આવે છે, પણ tap કરતાં સાચી screen ખૂલતી નથી |
| Analytics | આંશિક | Duplicate events, `template_id = 0`, અને `access_pass_activated` ખૂટે છે |
| વેડફાતી આવક | App Open | મળેલી ads માંથી ફક્ત 34.2% દેખાઈ (જૂનો version) |

### આ report કેવી રીતે વાંચવો

- **Code-verified** = નવા version નો code વાંચીને ખાતરી કરેલું.
- **Runtime-verified** = ફોન કે emulator પર ચાલતું જોયેલું.
- **સંભવિત** = code જોતાં શક્ય લાગે છે, પણ ચલાવીને ખાતરી કરી નથી.
- Code audit **નવા version 6.8 (51)** નો છે, જેમાં હજી commit ન થયેલા ફેરફારો પણ સામેલ છે.
- પૈસા અને users ના આંકડા **જૂના live version** ના છે (1–14 December 2026). નવા version નો live data હજી નથી, એટલે આ આંકડા ફક્ત સરખામણીનો આધાર (baseline) છે.
- US$ ને ₹ માં ફેરવવા **₹88 = $1 ધારેલું** છે.

**આ audit દરમિયાન source code, Firebase Remote Config, AdMob કે Google Ads માં કોઈ ફેરફાર કર્યો નથી, અને કંઈ commit કે push કર્યું નથી.**

## 2. હાલની Poster Maker Ad Strategy

### Paid અને Organic ની ઓળખ

- App Play Install Referrer વાંચે છે (`MailER_InstallReferrerHelper.java`, method `classifyReferrer`).
- Google Ads ના `gclid` જેવા સંકેત મળે તો **paid** → `postermaker_paid` config.
- Organic અથવા અજાણ્યો user → `postermaker` config.
- Referrer 2 સેકન્ડમાં ન મળે તો પહેલી session organic ગણાય છે. મોડો જવાબ save થાય છે અને આગલી launch થી લાગુ પડે છે.

### Live Remote Config ની મુખ્ય values

| Setting | Organic | Paid |
|---|---|---|
| Interstitial કેટલા clicks પછી | 4 | 2 |
| Interstitial cooldown | 0 સેકન્ડ (બંધ) | 0 સેકન્ડ (બંધ) |
| Hourly cap | 4 | 7 (daily cap જેટલો જ, એટલે અસર વગરનો) |
| Daily cap | 7 | 7 |
| Search interstitial count | 1 | 1 |
| Splash App Open | ચાલુ, 4 સેકન્ડ | ચાલુ, 4 સેકન્ડ |
| Return App Open cooldown | 2 સેકન્ડ | 2 સેકન્ડ |
| Onboarding interstitial | 3 screens પર ચાલુ | 3 screens પર ચાલુ |
| Onboarding native | 3 screens પર ચાલુ | 3 screens પર ચાલુ |
| Grid native | પહેલો 6 પછી, પછી દર 6 | પહેલો 6 પછી, પછી દર 6 |
| Editor reward timer | 4 મિનિટ | 4 મિનિટ |
| Premium template | દર 4 પછી 1, unlock 24 કલાક | દર 4 પછી 1, unlock 24 કલાક |
| Free download / free save | 0 / 2 | 0 / 1 |
| Reward ad timeout | 10 સેકન્ડ | 10 સેકન્ડ |

*આ values 14 December ના config snapshot (template v149) ની છે.*

### નવા user ને કેટલી full-screen ads દેખાઈ શકે?

બધી ads load થાય એમ માનીને code પરથી ગણતરી:

| તબક્કો | Organic | Paid |
|---|---|---|
| Splash App Open | 1 | 1 |
| Onboarding interstitial | 3 | 3 |
| **પહેલી વાર Home સુધી** | **4** | **4** |
| Home પર category tap | 0 | 0 |
| Free template "Edit" | 0 | 1 |
| **Editor ખૂલે ત્યાં સુધી** | **4** | **5** |

**અર્થ:** user પહેલું poster બનાવે તે પહેલાં જ 4 થી 5 full-screen ads આવી શકે છે. જૂના version માં 328 `first_open` સામે 143 `onboarding_complete` હતા, એટલે **આશરે 44%**. ધ્યાન રાખો: આ property માં બીજી app (TART) નો data પણ ભળેલો છે, અને ઘટાડાનું કારણ ads જ છે એવું આ data સાબિત કરતો નથી.

## 3. First, Second અને Third User Strategy

### હાલની સ્થિતિ (code-verified)

**પહેલી, બીજી અને ત્રીજી મુલાકાત માટે અલગ ad logic code માં નથી.** `MailER_RatingManager.java` (line 63–68) home launch count રાખે છે, પણ તે ફક્ત rating dialog માટે વપરાય છે. Onboarding એક જ વાર આવે છે, એ સિવાય પહેલા અને વીસમા દિવસના user ને સરખી ads દેખાય છે.

### ભલામણ કરેલી strategy

| User | Ads | ધ્યેય |
|---|---|---|
| **પહેલી મુલાકાત** | Splash App Open 1 (loading screen પર જ), onboarding native, home banner, grid native. Onboarding માં interstitial નહીં. પહેલું poster save થાય ત્યાં સુધી interstitial નહીં | પહેલું poster સફળતાથી બને |
| **બીજી મુલાકાત** | સામાન્ય caps, App Open, native અને banner. Interstitial ફક્ત સ્વાભાવિક વિરામ પર | બીજું poster બને, notification ની ટેવ પડે |
| **ત્રીજી અને પછી** | હાલની strategy જ, cooldown સાથે. Rewarded નો ફાયદો સમજાવવો (24-hour pass) | નિયમિત ઉપયોગ અને સ્થિર આવક |
| **Paid user** | Organic જેટલી જ અથવા ઓછી રોકટોક, A/B test થી નક્કી | CPI પાછી આવે તેટલો સમય user ટકે |
| **Organic user** | હાલનો `count = 4` બરાબર છે | સારી reviews અને લાંબો ઉપયોગ |
| **Rewarded જોનાર user** | Rewarded પછી થોડો સમય interstitial અને App Open નહીં | ad જોવાનો ફાયદો લાગે |
| **Access Pass user** | Pass દરમિયાન timer, premium unlock, undo/reset gates નહીં. Banner અને native ચાલુ રહી શકે | Pass ની સાચી કિંમત |

**મહત્વનું:** આ માટે મુલાકાત ગણતી નાની counter જોઈશે. તમે અગાઉ નવી advertising segmentation system ન ઉમેરવાનું કહ્યું હતું, એટલે આ ભાગ **તમારી અલગ મંજૂરી વગર કરવાનો નથી**.

## 4. Paid vs Organic Monetization

### શું બરાબર છે

- Paid અને Organic ના config અલગ જ રહે છે, ભળતા નથી (code-verified).
- Segment session ની વચ્ચે બદલાતો નથી.
- Segment મોટા ભાગે પહેલી ad request પહેલાં નક્કી થાય છે.
- `acquisition_type` user property Firebase માં જાય છે, એટલે paid અને organic ની સરખામણી ભવિષ્યમાં શક્ય છે.

### શું વિચારવા જેવું છે

1. **Paid user ને બમણી વાર interstitial:** paid માં દર 2 clicks, organic માં દર 4. Paid user મોંઘો છે (જૂના data માં સરેરાશ ₹17.74 પ્રતિ install), અને જલદી જતો રહે તો ખર્ચ પાછો આવવાની તક ઘટે છે.
2. **Paid ની hourly cap 7 = daily cap 7:** એક જ કલાકમાં આખા દિવસની ads આવી શકે છે.
3. **Paid માં free save 1, organic માં 2:** paid user ને વહેલી રોકટોક મળે છે.
4. **Meta/Facebook ના paid users "paid" ગણાતા નથી:** `utm_source=facebook&utm_medium=cpc` ને code "unknown" ગણે છે, એટલે organic config મળે છે. Facebook પર ads ચલાવો તો જ આ મહત્વનું છે.

**ભલામણ:** "Paid user ને વધુ ads જોઈએ" એ ધારણા ચકાસો. Paid ની `interstitial.count` ને 3 અથવા 4 કરીને 2 અઠવાડિયા A/B test કરો. જૂના data માં paid અને organic ની AdMob આવક અલગ મળતી નથી, એટલે હાલ કઈ setting સારી છે તે **સાબિત થઈ શકતું નથી**.

## 5. AdMob Code ની સંપૂર્ણ ચકાસણી

| Format | Code નું પરિણામ | Runtime પરિણામ |
|---|---|---|
| App Open | Request પહેલાં consent, 4 કલાકની expiry, બીજી ad ઉપર નથી આવતી, force update વખતે નથી આવતી | પાછા ફરવા પરની ad ફોન પર ચકાસી. Splash ad લાંબો સમય ખુલ્લી રહે તે કેસ બાકી |
| Interstitial | એક સમયે એક જ request, 55 મિનિટની expiry, caps ad દેખાય ત્યારે જ ગણાય | Preload, show અને counter reset ફોન પર ચકાસ્યા |
| Rewarded | Reward ફક્ત `onUserEarnedReward` થી મળે છે. Load ન થાય તો user ને મફતમાં આગળ જવા દે છે | આ audit દરમિયાન ફરી ચલાવ્યું નથી |
| Native (grid) | Scroll કરીને પાછા આવતાં ફરી request નથી થતી | છેલ્લી session માં કુલ 7 ad cache hits જોયા |
| Native (onboarding) | Ad ન મળે તો ખાલી box રહેતું નથી | નિષ્ફળતાનો કેસ emulator પર ચકાસ્યો, સફળતાનો બાકી |
| Banner | Pause, resume અને destroy બરાબર | અલગથી પૂરી ચકાસણી બાકી |

**Debug build** માં test ad IDs અને **release build** માં સાચા IDs વપરાય છે (code-verified).

છેલ્લી ફોન session માં test ads સાથે **14 requests, 14 loads, 7 cache hits, 0 crash** હતા. Test ads સહેલાઈથી મળે છે, એટલે આ live match rate ની ખાતરી નથી.

### Remote Config vs Java code

| Config key | Code માં શું થાય છે | પરિણામ |
|---|---|---|
| `create.interstitial.click_interval` | વંચાય છે અને save થાય છે, પણ ક્યાંય વપરાતું નથી | **અસર વગરનું.** Firebase માં બદલશો તો કંઈ નહીં થાય |
| `editor.reward_timer` (2 મિનિટ) | Root `reward_timer` (4 મિનિટ) તેને દબાવી દે છે | 4 મિનિટ જ લાગુ, તમારી સૂચના મુજબ |
| `premium_config.dialog_native_ad = false` | `reward_dialog.native_ad = true` પહેલાં વંચાય છે | Dialog માં native ad દેખાય જ છે |
| `templates` / `backgrounds` ની `banner_ad.ad_id` | `banner.ad_id` તેને બદલી નાખે છે | અલગ banner ID અસર નહીં કરે |
| `premium_config.*.interstitial_ad_id` | Global interstitial ID જ વપરાય છે | અસર વગરનું |
| `splash.fallback_interstitial` | App Open ચાલુ હોય ત્યારે fallback load થતું નથી | હાલની setting માં લગભગ ક્યારેય નહીં દેખાય |
| `editor.exit_dialog_native` | Image source, Reset અને Delete dialog પણ આ જ key થી ચાલે છે | એક બંધ કરશો તો બધાં બંધ |
| કોઈ પણ `ad_id` ખાલી મૂકવું | Code અંદર રાખેલો ID વાપરી લે છે | Ad બંધ કરવા `enabled: false` જ વાપરો |
| કોઈ key config માંથી કાઢી નાખવી | ઘણી keys ની જૂની value ફોનમાં રહે છે | Key કાઢવાને બદલે `enabled: false` કરો |

## 6. Ad Request અને Show Rate Analysis

### જૂના live version નો સાચો AdMob data (1–14 December 2026)

| Format | Earnings | Requests | Match rate | Impressions | Show rate | CTR | eCPM |
|---|---|---|---|---|---|---|---|
| Interstitial | $2.60 | 1,031 | 94.2% | 865 | 89.1% | 12.72% | $3.01 |
| Native | $0.61 | 2,103 | 74.3% | 1,193 | 76.4% | 1.59% | $0.51 |
| App Open | $0.54 | 533 | 91.0% | 166 | **34.2%** | 12.65% | $3.25 |
| Rewarded | $0.39 | 184 | 100% | 158 | 85.9% | 6.33% | $2.47 |
| Banner | $0.22 | 1,131 | 60.7% | 615 | 89.7% | 1.30% | $0.36 |
| **કુલ** | **$4.36** | **4,982** | **78.0%** | **2,997** | **77.1%** | **5.61%** | **$1.45** |

### આ આંકડા શું કહે છે

- **App Open સૌથી વધુ વેડફાય છે.** 91% requests ને ad મળે છે, પણ તેમાંથી ફક્ત 34.2% દેખાય છે. સરેરાશ load સમય 6.5 સેકન્ડ છે, જ્યારે splash timer 4 સેકન્ડનો છે (વધુમાં વધુ 1.5 સેકન્ડની વધારાની રાહ).
- **Interstitial આવકનો આશરે 60% ભાગ** આપે છે. Ad serving બંધ થાય તો સૌથી મોટી આવક જાય, એટલે તેનું policy risk પહેલાં ઉકેલવું.
- **Interstitial અને App Open નો આશરે 12.7% CTR ઊંચો લાગે છે.** આ accidental clicks નો સંકેત **હોઈ શકે**, પણ આ data થી સાબિત થતું નથી.
- **Banner ની match rate 60.7%** છે. તેનું કારણ code માંથી નક્કી થતું નથી. AdMob mediation અને floor settings જોવાં પડે.

### નવા version માં show rate શું ઘટાડે છે (code-verified)

1. App background માં જાય ત્યારે App Open request થાય છે, user પાછો ન આવે તો પણ (`MailER_AppOpenManager.onAppBackgrounded`, line 740).
2. Paid user ના પહેલા click પર જ interstitial load થાય છે. User ત્યાં અટકે તો ad વેડફાય.
3. Splash ની મોડી આવેલી App Open ad 4 કલાક સચવાય છે અને આગલી વખતે વપરાય છે. આ **સારું** છે.
4. Native ad તૈયાર થાય તે જ ક્ષણે loading screen બંધ થઈ શકે છે, એટલે ad બહુ ટૂંકા સમય માટે દેખાય.

**નવા version ની show rate કેટલી થશે તે હજી કહી શકાય નહીં.** Release પછી ઓછામાં ઓછા 7 દિવસના AdMob data થી ખબર પડશે.

## 7. CPM અને Revenue Optimization

### દેશ પ્રમાણે eCPM (જૂનો data)

| દેશ | eCPM |
|---|---|
| UK | $6.94 |
| South Africa | $2.94 |
| Ghana | $1.77 |
| Kenya | $1.70 |
| India | $0.89 |
| Nigeria | $0.78 |

ઓછી impressions વાળા દેશોની eCPM બહુ બદલાતી રહે છે. આ 14 દિવસના આંકડા પરથી મોટો નિર્ણય ન લો.

### Policy-safe રસ્તાઓ (કોઈ ગેરંટી વગર)

1. **મુખ્ય placements માટે અલગ ad unit બનાવો.** હાલ એક format ના બધાં placements એક જ ID વાપરે છે. તેથી AdMob માં ખબર પડતી નથી કે editor exit native વધુ કમાય છે કે grid native. Section 5 ની "અસર વગરની" ID keys પહેલાં સુધારવી પડે.
2. **Rewarded ની સંખ્યા વધારો, ફરજ પાડીને નહીં.** Rewarded નો eCPM ($2.47) interstitial ની નજીક છે અને user પોતે પસંદ કરે છે. સાચો 24-hour pass તેનું સારું કારણ બની શકે.
3. **App Open ની show rate સુધારો.** Request વધાર્યા વગર વધુ impressions મળી શકે.
4. **Mediation:** Meta adapter code માં છે, પણ `facebook_app_id` ખાલી છે. AdMob console માં mediation ચાલુ છે કે નહીં તે મેં જોયું નથી.
5. **Floor price:** દેશ પ્રમાણે નાના test થી શરૂ કરો. ઊંચો floor match rate ઘટાડે છે.
6. **વધુ value વાળા દેશોમાં marketing:** CPI અને LTV બન્ને સાથે જોઈને જ નક્કી કરો.

**હું કોઈ ચોક્કસ CPM કે આવકનું વચન આપતો નથી.**

## 8. Poster Editor Ad Experience

### શું સારું છે

- હાલના config માં editor માં કામ કરતી વખતે **interstitial આવતી નથી** (code-verified).
- Undo અને બદલાયેલા poster નું ફરી save બરાબર છે (undo background અને effect ને આવરી લેતું નથી).
- Screen બંધ થાય ત્યારે timer અને dialogs સાફ થાય છે.

### શું તકલીફ આપે છે

| સ્થિતિ | શું થાય છે | Issue |
|---|---|---|
| 4 મિનિટ પછી timer dialog | Text લખતાં કે ખસેડતાં વચ્ચે આવી શકે. "Exit" કે Back દબાવતાં poster ખોવાય | C3 |
| Gallery થી photo લઈને પાછા | App Open ad આવી શકે (`suppress_on_intent = false`, `gallery_cooldown = 0`) | H5 |
| Save પછી નવો ફેરફાર, પછી Back | અમુક ફેરફારો (drag, delete, photo, background, effect) "unsaved" ગણાતા નથી. ચેતવણી વગર બંધ થાય | H3 |
| Android app ને memory માંથી કાઢે | Poster નો કોઈ draft નથી. શરૂઆતથી બનાવવું પડે | H3 |
| Exit dialog માં ad ન મળે | Loading નું shimmer સતત ચાલતું રહે | M3 |
| Saved template ફરી ખોલવી | શક્ય નથી | H1 |

### એક poster download કરવા કેટલી rewarded ads?

| સ્થિતિ | ઓછામાં ઓછી rewarded ads |
|---|---|
| Free template | 1 (download) |
| Premium template | 3 (ખોલવા, edit કરવા, download) |
| દર 4 મિનિટ સતત editing | +1 |
| Free undo કે reset પૂરા થયા પછી | +1 |

Premium માં એ જ template માટે **બે વાર** ad માંગવામાં આવે છે: પહેલાં ખોલવા (`MailER_TemplateSelectionActivity`, line 403), પછી edit કરવા (`MailER_TemplatePreviewActivity`, line 900–908).

## 9. Reward Timer અને 24-Hour Access Pass Audit

### Reward Timer (4 મિનિટ)

| ચકાસણી | પરિણામ |
|---|---|
| 4 મિનિટ લાગુ પડે છે? | હા. Root `reward_timer` જીતે છે (`MailER_EditorRewardTimerManager`, line 82) |
| Ad પૂરી જોયા પછી editing ચાલુ રહે? | હા, અને timer ફરી 4 મિનિટથી શરૂ થાય |
| Ad ન મળે, offline હોય કે 10 સેકન્ડ timeout થાય? | User ને મફતમાં આગળ જવા દે છે. આ યોગ્ય છે |
| App background માં જાય? | Timer બંધ થઈને ફરી **પૂરી 4 મિનિટ** થી શરૂ થાય છે |
| "Exit" કે Back? | **Poster save થયા વગર editor બંધ** (line 270–285) |
| "Watch Ad" બટન | Ad પહેલેથી load થતી હોય તો `showRewardVideoAd` જવાબ આપ્યા વગર પાછું ફરે છે (line 199), એટલે બટન બંધ જ રહી શકે |

**ભલામણ:** 4 મિનિટ એમ જ રાખો. ફક્ત "Exit" દબાવતાં પહેલાં design આપોઆપ save કરો અથવા હાલનો "leave" confirmation dialog બતાવો.

### 24-Hour Access Pass

**સ્પષ્ટ જવાબ: આખી app નો 24-hour pass code માં નથી.** `MailER_PreferenceClass.java` (line 925–960) દરેક template/background નો અલગ સમય save કરે છે, જેમ કે `poster_unlock_time_<id>`.

| શું unlock થાય? | Rewarded ad પછી |
|---|---|
| એ જ premium template ખોલવી | હા, 24 કલાક |
| એ જ premium template edit કરવી | અલગ ad, અલગ 24 કલાક |
| બીજી premium template | ના |
| Editor timer | ના |
| Download / Save | ના |
| Undo / Reset | ના |
| Interstitial ઓછી થવી | ના |

બીજી ખામીઓ:

- Dialog માં **"Use Template(One Time)"** લખેલું છે, જ્યારે unlock 24 કલાકનું છે. User ને ફાયદો ઓછો દેખાય છે.
- Unlock કરેલી template ફરી ખોલતાં "open" unlock નો સમય શરૂઆતથી ગણાય છે, એટલે તે લંબાતું રહે છે (`MailER_TemplatePreviewActivity`, line 226–228).
- ફોનની તારીખ પાછળ કરવાથી unlock લંબાય છે (line 942). નાનું જોખમ છે, તેના માટે server બનાવવાની જરૂર નથી.

## 10. Screen-Wise Ad Placement Analysis

"અપેક્ષિત આવક" ફક્ત સરખામણી માટેનો મારો અંદાજ છે. Placement પ્રમાણે સાચો data ઉપલબ્ધ નથી, એટલે રકમ લખી નથી.

| Screen | Format | Placement | Request ક્યારે | Show ક્યારે | Frequency limit | Ad-free? | અપેક્ષિત આવક | UX risk |
|---|---|---|---|---|---|---|---|---|
| Splash | App Open | Loading screen પર | Consent + config પછી | Load થાય ત્યારે, home પહેલાં | Launch દીઠ 1 | ના | મધ્યમ | ઓછો |
| Onboarding 1–3 | Native | નીચે, બટનથી દૂર | Screen ખૂલે ત્યારે | Load થાય ત્યારે | Screen દીઠ 1 | Interstitial થી મુક્ત | ઓછી | ઓછો |
| App loading | Native | નીચે | Screen ખૂલે ત્યારે | Load થાય ત્યારે | 1 | App Open પછી તરત હોય તો મુક્ત | ઓછી | મધ્યમ |
| Home | Adaptive banner | નીચે | Screen ખૂલે ત્યારે | Load થાય ત્યારે | 1 banner | ના | ઓછી | ઓછો |
| Search | Interstitial | Results પછીની screen બદલાતાં | Count-1 પર | ઓછામાં ઓછા 3 actions પછી | Global caps | લખતી વખતે હા | ઓછી | હાલ વધુ |
| Templates / Backgrounds | Native + banner | દર 6 items પછી | Item દેખાય ત્યારે | Load થાય ત્યારે | દર 6 items | ના | મધ્યમ | ઓછો |
| Template preview | Compact native | Preview નીચે, બટનથી દૂર | Screen ખૂલે ત્યારે | Load થાય ત્યારે | 1 | ના | મધ્યમ | ઓછો |
| Premium unlock | Rewarded | સ્પષ્ટ dialog પછી | User હા પાડે પછી | Load થયા પછી | 24 કલાકમાં template દીઠ 1 | - | મધ્યમ | ઓછો |
| Create | Banner | નીચે | Screen ખૂલે ત્યારે | Load થાય ત્યારે | 1 | ના | ઓછી | ઓછો |
| **Poster Editor** | ફક્ત reward timer | Dialog | User હા પાડે પછી | Load થયા પછી | 4 મિનિટ | **Editing દરમિયાન હા** | મધ્યમ | બીજી ad મૂકો તો ઘણો વધુ |
| Editor exit dialog | Native | Dialog માં | Dialog ખૂલે ત્યારે | Load થાય ત્યારે | Dialog દીઠ 1 | ના | મધ્યમ | ઓછો |
| Download | Rewarded | સ્પષ્ટ dialog પછી | User હા પાડે પછી | Load થયા પછી | હાલના config મુજબ | - | વધુ | મધ્યમ |
| Share / Result | Banner, અથવા પાછા જતાં interstitial | Poster તૈયાર થયા પછી | Count-1 પર | **સૌથી સ્વાભાવિક વિરામ** | Global caps + cooldown | Rewarded પછી તરત હા | વધુ | ઓછો |
| My Creations | Banner | નીચે | Screen ખૂલે ત્યારે | Load થાય ત્યારે | 1 | ના | ઓછી | ઓછો |
| Settings | કોઈ નહીં | - | - | - | - | હા | - | - |
| App exit dialog | Native | Dialog માં | Dialog ખૂલે ત્યારે | Load થાય ત્યારે | 1 | Interstitial થી મુક્ત | ઓછી | ઓછો |
| App માં પાછા ફરતાં | App Open | Full screen | Background જતાં | પાછા ફરતાં | 5 મિનિટથી શરૂ કરી test | Gallery, camera, share, ad click પછી હા | મધ્યમ | હાલ વધુ |

## 11. User Retention અને Repeat Poster Creation

### શું ખબર છે અને શું નથી

- Poster Maker ની **D1, D3, D7, D14, D30 retention ઉપલબ્ધ નથી**. જે retention file મળી તે બીજી app (RTO) ની હતી, એટલે વાપરી નથી.
- જૂના version માં 14 દિવસમાં 328 `first_open` અને 208 `app_remove` events હતા. આ બન્ને એક જ users ના છે એવું માની લેવું ખોટું ગણાય.
- 1,162 users ને notification મળી, 39 users એ ખોલી (**આશરે 3.4%**), અને 568 users એ હટાવી. Property માં બીજી app નો data પણ છે.

### Retention તોડતી code ની ખામીઓ

1. **Notification ખોટી જગ્યાએ લઈ જાય છે.** Festival notification પર tap કરતાં category ને બદલે Home ખૂલે છે (H2).
2. **Saved design ફરી ખૂલતી નથી** (H1).
3. **Onboarding માં પૂછેલી પસંદગી વપરાતી નથી.** વ્યવસાય અને રસ save થાય છે, પણ કોઈ screen તેને વાંચતી નથી (M5).
4. **સ્થાનિક festival reminder નથી.** 12 કલાકનું job ફક્ત config અને app icon બદલે છે.
5. **Offline હોય ત્યારે** બંધ ન થતું "No internet" dialog save કરેલા posters પણ રોકી દે છે (code-verified; ફોન test માં આ સ્થિતિ આવી નહોતી).

### દિવસ પ્રમાણે ભલામણ

| દિવસ | શું કરવું | Ad નિયમ |
|---|---|---|
| **D0** | પહેલું poster ઝડપથી બને. પસંદગી પ્રમાણે templates પહેલાં બતાવો | પહેલા poster સુધી interstitial નહીં |
| **D1** | "ગઈકાલનું poster આગળ બનાવો" (re-edit ચાલુ થયા પછી) | સામાન્ય caps |
| **D3** | User ના વ્યવસાયની નવી 3–5 templates ની notification | સામાન્ય caps |
| **D7** | નજીકના festival ના posters, સીધી category ખૂલે | 24-hour pass નો પરિચય |
| **D14** | "તમારા business નું offer poster અપડેટ કરો" | સામાન્ય caps |
| **D30** | આવતા મહિનાના festivals ની યાદી | સામાન્ય caps |

### Notification ના નિયમો (spam નહીં)

- અઠવાડિયામાં વધુમાં વધુ 2–3. Festival ના અઠવાડિયામાં દિવસની વધુમાં વધુ 1.
- સવારનો સમય test કરો. રાત્રે નહીં.
- પ્રકાર બદલતા રહો: festival reminder, નવી templates, business update, રોજની પ્રેરણા.
- દરેક notification સીધી તે જ category કે template ખોલે.
- 3 notifications સતત ન ખોલે તો આવર્તન ઘટાડો.
- Permission પહેલી screen પર તરત નહીં, પણ **પહેલું poster save થયા પછી** કારણ સાથે માંગો.

## 12. Firebase Analytics Verification

| માંગેલો event | App માં ખરેખર | સ્થિતિ |
|---|---|---|
| first_open | Firebase આપોઆપ | બરાબર |
| session_start | Firebase આપોઆપ | બરાબર |
| app_open | અલગ event નથી | નથી. `session_start` વાપરી શકાય |
| template_viewed | `template_preview` | આંશિક. ફક્ત screen ખૂલે ત્યારે, swipe કરતાં નહીં |
| template_selected | `poster_selected` | આંશિક. Background માં સાચા ID ને બદલે position જાય છે |
| editor_opened | `editor_opened` | **બે વાર**. Preview અને Editor બન્નેમાં, બીજી વાર ID 0 સાથે |
| poster_created | નજીકનું: `poster_edit_completed` | આંશિક. Download સાથે જ આવે છે |
| poster_saved | અલગ event નથી | **ખૂટે છે** |
| poster_downloaded | `poster_downloaded` | આંશિક. `template_id` 0 આવે છે |
| poster_shared | `poster_shared` અને `poster_share` | **બે વાર** |
| reward_ad_started | `ad_shown` (format = rewarded) | ચાલે |
| reward_ad_completed | `ad_reward_earned` | બરાબર |
| access_pass_activated | નથી | **ખૂટે છે** |
| ad_requested | `ad_request` | બરાબર |
| ad_loaded | `ad_loaded` | Timeout પછી load થયેલી rewarded માં નથી આવતું |
| ad_failed | `ad_load_failed` | Interstitial માં **બે વાર** |
| ad_shown | `ad_shown` | ફક્ત full-screen ads |
| ad_impression | `ad_impression` | Paid event માંથી, value સાથે |
| ad_clicked | `ad_clicked` | બરાબર |
| ad_revenue | `ad_impression` ની અંદર value અને currency | ગણતરી સાચી (micros ÷ 1,000,000) |

### ad_shown અને ad_impression માં ફરક

- **ad_shown:** app કહે છે કે full-screen ad ખૂલી. આ app નો પોતાનો event છે.
- **ad_impression:** Google ની ad SDK એ impression ની અંદાજિત value આપી. **આવક માટે આ જ વાપરો.**
- બન્નેની સંખ્યા સરખી ન હોય તે સામાન્ય છે, કારણ કે banner અને native માટે `ad_shown` મોકલાતું જ નથી.

### શું AdMob ની આવક Firebase સાથે સરખાવી શકાય?

**અંદાજ માટે હા, હિસાબ માટે ના.** 1–14 December માં AdMob $4.36 અને Firebase $4.717 બતાવે છે, એટલે Firebase આશરે 8% વધુ. ચુકવણી માટે હંમેશાં **AdMob** નો આંકડો સાચો ગણો.

**સંભવિત double counting:** Firebase અને AdMob link કરેલા હોય તો `ad_impression` આપોઆપ આવે છે, અને app પણ એ જ નામે મોકલે છે (`MailER_AnalyticsManager.trackAdRevenue`, line 507). જૂના data માં Firebase ના 3,955 `ad_impression` અને AdMob ની 2,997 impressions છે. પણ property માં બીજી app ભળેલી છે, એટલે આ સાબિતી નથી.

**કેવી રીતે ચકાસવું:** GA4 માં `ad_impression` ને `precision_type` parameter થી અલગ પાડો. App ના પોતાના events માં તે હોય છે. તે વગરના events પણ દેખાય તો double counting ની શક્યતા મજબૂત છે, અને Google Ads ને વધારે પડતી value મળતી હોઈ શકે.

## 13. Android Java Code Issues

| ID | Issue | File | Priority |
|---|---|---|---|
| J1 | Logs release build માં પણ જાય છે. તેમાં આખું Remote Config, referrer અને business નું નામ/ફોન આવે છે | `MailER_BusinessProfileActivity` (396), `MyApplication` (244) | High |
| J2 | `AsyncTask` non-static છે, screen બંધ થયા પછી memory પકડી રાખી શકે | `MailER_PosterEditActivity` (2906) અને બીજા | Medium |
| J3 | Poster નું ચિત્ર main thread પર બે વાર બને છે, અને OutOfMemoryError પકડાતી નથી | `MailER_PosterEditActivity` (2926–2930) | Medium |
| J4 | Branding posters ની native ads destroy થતી નથી | `MailER_AutoPosterAdapter` | Medium |
| J5 | Grid native cache screen બંધ થાય ત્યાં સુધી વધતી રહે છે | `MailER_NativeAdUtil` (1155) | Medium |
| J6 | જૂની ad નો નિષ્ફળ જવાબ બીજી ad ની જગ્યા સંકેલી શકે | `MailER_NativeAdUtil.onAdFailed` (1190) | Medium |
| J7 | Banner નિષ્ફળ જાય તો AdView કાઢી નંખાય છે. Auto-refresh નિષ્ફળ જાય તો ચાલતું banner પણ ગાયબ થઈ શકે (સંભવિત) | `MailER_LoadAds.onAdFailedToLoad` (506–538) | Medium |
| J8 | `minifyEnabled false`: app મોટી રહે છે અને code વાંચવો સહેલો રહે છે | `app/build.gradle` | Low |
| J9 | OneSignal નું version range છે, અલગ build માં અલગ version આવી શકે | `app/build.gradle` | Low |
| J10 | Signing ની files (`jks/Password.txt`, `jks/Untitled`) git માં છે | `jks/` | High |

**J1–J10 ની અસર અને ઉકેલ:**

| ID | આવક પર અસર | User પર અસર | ઉકેલ |
|---|---|---|---|
| J1 | નથી | ખાનગી માહિતીનું જોખમ | ફક્ત debug માં log કરો |
| J2, J3 | Export નિષ્ફળ જાય તો download reward પછી વિશ્વાસ તૂટે | ઓછી memory વાળા ફોનમાં અટકે કે crash થાય | Export પછી reference છોડો, OutOfMemoryError સંભાળો |
| J4, J5 | નથી | લાંબા scroll માં ફોન ધીમો પડે | Screen બંધ થતાં destroy, cache ની મર્યાદા |
| J6, J7 | થોડી impressions જાય | Ad ની જગ્યા અચાનક બદલાય | Holder નો tag તપાસો, refresh નિષ્ફળ જાય તો જૂનું banner રાખો |
| J8, J9 | નથી | App નું કદ | અલગ release માં, પૂરા testing સાથે |
| J10 | App ની સુરક્ષા | નકલી update નું જોખમ | નીચે જુઓ |

**J10 વિશે:** મેં આ files ખોલી નથી. Repository ની access જેની પાસે હોય તે આ files મેળવી શકે. Repository public છે કે private તે મેં ચકાસ્યું નથી. Password બદલો, files git માંથી કાઢો, અને Play App Signing ચાલુ છે કે નહીં તે Play Console માં જુઓ.

## 14. Google Play, SDK અને Policy Audit

### SDK ની સ્થિતિ (Google ના pages 15 December 2026 ના રોજ તપાસ્યા)

| વસ્તુ | App માં | Google નું કહેવું | શું કરવું |
|---|---|---|---|
| Google Mobile Ads SDK | 23.6.0 | 23.x **deprecated** છે (17 February 2026 થી). Ads હજી આવે છે. **Sunset 30 June 2027**, ત્યાર પછી ads બંધ થવાનું જોખમ | April 2027 સુધીમાં 24.x કે 25.x પર જાઓ |
| Target SDK | 36 | 31 August 2026 થી updates માટે API 36 જરૂરી | **બરાબર છે** |
| UMP (consent) | 3.1.0 | જરૂરી હોય ત્યાં privacy options નું બટન આપવું પડે | બટન ઉમેરો |

### Ad policy ની સરખામણી

| Placement | Google ના નિયમનો સાર | આપણી સ્થિતિ | જોખમ |
|---|---|---|---|
| Onboarding interstitial | Play: બટન દબાવ્યા પછી અને ધારેલું કામ થાય તે પહેલાં અચાનક full-screen ad નહીં | 3 વાર એવું જ થાય છે | Critical |
| Search interstitial | AdMob: દર 2 user actions પર વધુમાં વધુ 1, Back પણ ગણાય | દરેક action પર 1 નો પ્રયાસ | Critical |
| બીજી counted interstitial | Play નો ઉપરનો નિયમ | Tap પછી અને નવી screen પહેલાં જ આવે છે | High |
| Paid interstitial (count 2) | AdMob નો 2 actions નો નિયમ | બરાબર સીમા પર છે | High |
| Cooldown 0 | AdMob: એક interstitial બંધ થતાં તરત બીજી નહીં | Click count જ બચાવે છે. Search અને branding editor તેને ટાળે છે | High |
| App Open ની આસપાસ બીજી ad | AdMob: App Open ની તરત પહેલાં કે પછી ad ન મૂકો | Splash પછી onboarding/loading માં native આવે છે | Medium |
| Rewarded opt-in | User પોતે હા પાડે, અને ના પાડી શકે | Timer માં ના પાડતાં કામ ખોવાય છે | High |
| App exit | Exit પર interstitial નહીં | Exit dialog માં native છે, interstitial નથી | બરાબર |

**સમજવા જેવું:** "Tap → interstitial → નવી screen" ની રીત આખી app માં છે. તેને એકસાથે કાઢવાથી આવક પર મોટી અસર થાય, એટલે પહેલાં સૌથી જોખમી placements સુધારો, પછી ધીમે ધીમે interstitial ને poster પૂરું થયા પછીના વિરામ પર ખસેડો.

### બીજી બાબતો

- **Privacy options બટન નથી** (code-verified). EEA/UK ના users માટે જરૂરી બની શકે.
- OneSignal અને Meta SDK consent ની રાહ જોયા વગર શરૂ થાય છે (`MyApplication`, line 245 અને 281).
- **Ad blocker dialog** user ને app માંથી બહાર રાખે છે. ખરાબ reviews નું જોખમ છે. તેને બંધ કરી શકાય તેવી વિનંતીમાં ફેરવવું વધુ સારું.
- `uses-feature camera` માં `required="false"` નથી, એટલે camera વગરનાં devices ને Play માં app ન દેખાય.
- BLUETOOTH, CHANGE_WIFI_STATE, CHANGE_NETWORK_STATE અને INSTALL_SHORTCUT permissions નો code માં ઉપયોગ મળ્યો નથી.
- Native ads પર "Ad" label છે. આ બરાબર છે.

**"App 100% policy compliant છે" એવું હું કહેતો નથી.** Play Console નું Data safety form, policy warnings અને AdMob Policy Center મેં જોયાં નથી.

## 15. ₹2,000 Marketing Investment Recovery Model

### સાચા આંકડા (Verified, જૂનો version)

| આંકડો | કિંમત | ક્યાંથી |
|---|---|---|
| કુલ ખર્ચ | ₹3,547.53 | Google Ads |
| Installs | 200 | Google Ads |
| સરેરાશ CPI | ₹17.74 | ગણતરી |
| જૂનું campaign CPI | ₹12.29 (173 installs) | Google Ads |
| નવું campaign CPI | ₹52.66 (27 installs) | Google Ads |
| Google Ads users ની આવક | ₹343.6 (₹88 = $1 ના દરે) | Firebase (cross-network sessions) |
| **ખરેખર ROAS** | **9.7%** | ગણતરી |
| નવા cross-network user દીઠ આવક | ₹2.12 (162 users) | ગણતરી |
| Users પાછા આવીને ઉમેરેલી value | D7 સુધી +20%, D119 સુધી +24% | Firebase cohort (બે apps ભળેલી) |

### ધારેલા આંકડા (Assumed)

- નીચેનાં scenarios માં user દીઠ impressions, CPI નો સુધારો અને retention નો ફાયદો **મારી ધારણા** છે, ભવિષ્યવાણી નથી.
- eCPM જૂના data માંથી: interstitial ₹265, App Open ₹286, rewarded ₹217, native ₹45, banner ₹32.

### ₹800 પહેલા દિવસે કમાવા શું જોઈએ?

| CPI | ₹2,000 માં installs | D0 આવક/user (₹800 માટે) | Impressions/user | LTV/user (₹2,000 માટે) |
|---|---|---|---|---|
| ₹17.74 | 113 | ₹7.10 | 55 | ₹17.74 |
| ₹14.29 | 140 | ₹5.71 | 45 | ₹14.29 |
| ₹12.29 | 163 | ₹4.92 | 38 | ₹12.29 |

₹800 માટે આશરે **6,270 impressions**, બાકીના ₹1,200 માટે **9,400**, અને કુલ ₹2,000 માટે **15,670 impressions** જોઈએ (સરેરાશ eCPM ₹128 પર).

### ત્રણ scenarios (રોજ ₹2,000 ખર્ચ)

| | સાવચેત (Conservative) | મધ્યમ (Moderate) | આશાવાદી (Optimistic) |
|---|---|---|---|
| આધાર | હાલની સ્થિતિ જેવું | વધુ સારો અનુભવ, વધુ rewarded | બધું સુધરે + eCPM 20% વધે |
| CPI | ₹17.74 | ₹14.29 | ₹12.29 |
| Installs/day | 113 | 140 | 163 |
| Impressions/user (D0) | 13 | 17 | 23 |
| D0 ARPU | ₹1.75 | ₹2.03 | ₹3.20 |
| **પહેલા દિવસની આવક** | **₹197** | **₹284** | **₹520** |
| **D0 ROAS** | **9.9%** | **14.2%** | **26.0%** |
| Returning users નો ગુણક | 1.2× | 1.5× | 2.0× |
| LTV/user | ₹2.10 | ₹3.05 | ₹6.39 |
| Repeat users ની આવક | ₹40 | ₹142 | ₹520 |
| **કુલ આવક (cumulative)** | **₹237** | **₹426** | **₹1,040** |
| **Cumulative ROAS** | **11.8%** | **21.3%** | **52.0%** |
| ₹2,000 સામે ખોટ | ₹1,763 | ₹1,574 | ₹960 |
| Break-even માટે CPI | ₹2.10 સુધી | ₹3.05 સુધી | ₹6.39 સુધી |

**ત્રણેય scenarios માં ₹2,000 પાછા આવતા નથી.** ₹800 નો પહેલા દિવસનો target આશાવાદી scenario ની આવક કરતાં પણ 1.5 ગણો છે.

### Format પ્રમાણે ફાળો (પહેલો દિવસ)

| Format | સાવચેત | મધ્યમ | આશાવાદી |
|---|---|---|---|
| Interstitial | ₹119 | ₹148 | ₹233 |
| Native | ₹25 | ₹44 | ₹88 |
| App Open | ₹26 | ₹40 | ₹84 |
| Rewarded | ₹17 | ₹37 | ₹85 |
| Banner | ₹10 | ₹16 | ₹31 |

*રકમ નજીકના રૂપિયામાં છે, એટલે સરવાળામાં ₹1 નો ફરક આવી શકે. Interstitial ની આવકમાં onboarding ની ads પણ ગણાય છે, એટલે policy સુધારા પછી ટૂંકા ગાળામાં તે ઘટી શકે છે.*

### રોજની આવક અને cohorts

રોજ ₹2,000 ખર્ચતા રહો તો સમય જતાં રોજની કુલ આવક લગભગ **એક દિવસના installs × LTV** જેટલી થાય: સાવચેત ₹237, મધ્યમ ₹426, આશાવાદી ₹1,040. એટલે જૂના users ની આવક ભેગી થાય છે એ સાચું છે, પણ તે આ આંકડાથી આગળ વધતી નથી.

### ₹800 પછી બાકીના ₹1,200 માટે કેટલી retention જોઈએ?

પહેલા દિવસે ₹800 આવી જાય એમ માનીએ, તો returning users એ D0 ની **1.5 ગણી** આવક વધારાની આપવી પડે. જૂના data માં તેઓ 0.20–0.24 ગણી આપે છે.

| D1 | D7 | D30 | 30 દિવસમાં user દીઠ વધારાના active દિવસ | દરેક returning દિવસની આવક D0 ની કેટલી જોઈએ? |
|---|---|---|---|---|
| 10% | 2.3% | 0.8% | 0.60 | 250% (અવાસ્તવિક) |
| 15% | 4.2% | 1.6% | 1.07 | 140% (મુશ્કેલ) |
| 25% | 8.7% | 4.0% | 2.21 | 68% (શક્ય, પણ સખત) |
| 35% | 13.2% | 6.4% | 3.35 | 45% (ઘણી સારી retention જોઈએ) |

*આ retention curves ફક્ત ઉદાહરણ છે. તમારી app ની સાચી retention ઉપલબ્ધ નથી.*

### આવક એટલે નફો નથી

Ad ની આવકમાંથી marketing ઉપરાંત server, notifications, templates બનાવવાનો ખર્ચ, team અને tax બાદ થાય પછી જ નફો ગણાય.

### મારી સલાહ

1. નવા version ના D0 ARPU અને D7 આવક મપાય ત્યાં સુધી **ખર્ચ ₹2,000/day પર ન રાખો**. ₹300–₹500 રોજથી 2 અઠવાડિયા test કરો.
2. ₹52.66 CPI વાળા નવા campaign ની સમીક્ષા કરો. તેમાં ફક્ત 27 installs છે, એટલે data ઓછો છે.
3. ખર્ચ ત્યારે જ વધારો જ્યારે **D7 LTV ÷ CPI** સતત વધતું હોય.
4. ફક્ત ads થી આ CPI પર break-even મુશ્કેલ છે. ભવિષ્યમાં નાનું paid "Remove ads" plan વિચારી શકાય.

### કયો data ઉપલબ્ધ નથી

| Data | શા માટે નથી |
|---|---|
| DAU અને ARPDAU | AdMob export માં આ columns ખાલી છે |
| D1–D30 retention | મળેલી file બીજી app ની હતી |
| Paid vs Organic AdMob આવક | અલગ ad units કે Firebase cohort export નથી |
| Placement પ્રમાણે આવક | એક format નાં બધાં placements એક જ ad unit વાપરે છે |
| નવા version નો live data | Release પછી જ મળશે |

## 16. Current Problems (બધી સમસ્યાઓ વિગતે)

દરેક સમસ્યા નવા version ના code માંથી છે.

### C1. Onboarding ના દરેક "Continue" પર interstitial
- **Priority:** Critical
- **સમસ્યા:** 3 screens પર બટન દબાવતાં આગળની screen પહેલાં full-screen ad આવે છે. Caps અને cooldown પણ લાગુ પડતા નથી.
- **Code પુરાવો:** `showInterstitialAdWithOutCount(this, ...)` અને ad બંધ થાય પછી જ `proceedToNext()`
- **File / method:** `MailER_OnboardingActivity.java` → `showOnboardingInterstitialThenProceed()` (line 452)
- **શા માટે મહત્વનું:** Play ની policy બટન અને તેના પરિણામ વચ્ચે આવતી અચાનક ad ને મનાઈના ઉદાહરણમાં મૂકે છે.
- **આવક પર અસર:** કાઢવાથી onboarding પૂરું કરતા user દીઠ વધુમાં વધુ આશરે ₹0.80 ઘટે. સામે ad serving પર કાર્યવાહીનું જોખમ ઘટે.
- **User પર અસર:** પહેલી મિનિટમાં 3 અવરોધ. લોકો app છોડી દે તેવી શક્યતા.
- **ઉકેલ:** Firebase માં onboarding ના ત્રણેય interstitial ને `enabled: false` કરો. Native ચાલુ રાખો. Code બદલવાની જરૂર નથી.

### C2. Search માં દરેક action પર interstitial
- **Priority:** Critical
- **સમસ્યા:** `search.count = 1` હોવાથી દરેક category tap અને દરેક Back પર ad નો પ્રયાસ થાય છે.
- **Code પુરાવો:** `if (getSearchClickCount < targetInterval)` શરત 1 સાથે ક્યારેય રોકતી નથી.
- **File / method:** `MailER_InterstitialAdManager.java` → `showSearchAdIfAvailable()` (line 860–900); `MailER_SearchActivity.java` (line 85, 102, 476)
- **શા માટે મહત્વનું:** AdMob ના "દર 2 actions પર વધુમાં વધુ 1" નિયમ સાથે ટકરાય છે.
- **આવક પર અસર:** ટૂંકા ગાળે થોડી ઓછી impressions. Daily cap આમેય 7 છે.
- **User પર અસર:** Template શોધવાનું જ હેરાન કરે છે.
- **ઉકેલ:** Firebase માં `search.count` ને 3 કે 4 કરો (code ની default 3 છે). Code બદલવાની જરૂર નથી.

### C3. Reward timer નું "Exit" poster ખોવડાવે છે
- **Priority:** Critical
- **સમસ્યા:** User ને ad ન જોવી હોય તો "Exit" કે Back દબાવે છે, અને આખું કામ save થયા વગર જાય છે.
- **Code પુરાવો:** `dismissDialog(); activity.finish();`
- **File / method:** `MailER_EditorRewardTimerManager.java` → `showRewardPromptDialog()` (line 270–285)
- **શા માટે મહત્વનું:** Rewarded ad સ્વેચ્છાની હોવી જોઈએ. ના પાડવાની સજા ન હોવી જોઈએ.
- **આવક પર અસર:** કામ ખોયેલો user download rewarded કે આગલી session ની આવક આપે તેવી શક્યતા ઓછી.
- **User પર અસર:** ખૂબ ખરાબ. 1-star review નું કારણ બની શકે.
- **ઉકેલ:** 4 મિનિટ એમ જ રાખો. Exit પહેલાં design ને draft તરીકે save કરો અથવા હાલનો leave confirmation બતાવો.

### H1. Saved design ફરી edit કરી શકાતી નથી
- **Priority:** High
- **સમસ્યા:** "Save Template" માટે ad જોવડાવીને "My Designs" માં save કહે છે, પણ My Designs screen સુધી પહોંચવાનો રસ્તો નથી.
- **Code પુરાવો:** `"Watch a short video to save your template design to My Designs!"`, પણ `MailER_MyDesignActivity` ને કોઈ code ખોલતું નથી.
- **File / method:** `MailER_PosterEditActivity.java` (line 1536, 2965–2989); `MailER_MyDesignActivity.java`
- **શા માટે મહત્વનું:** Reward સામે આપેલું વચન પૂરું થતું નથી. Business users ને એ જ poster વારંવાર બદલવું હોય છે.
- **આવક પર અસર:** Repeat users વધારવાની સૌથી મોટી તક.
- **User પર અસર:** દરેક વખતે શરૂઆતથી poster બનાવવું પડે.
- **ઉકેલ:** My Creations માં એક entry મૂકો જે હાલની screen ખોલે. નવી architecture ની જરૂર નથી. પહેલાં એ જૂની screen નું પૂરું testing જરૂરી.

### H2. Notification પર tap કરતાં સાચી screen ખૂલતી નથી
- **Priority:** High
- **સમસ્યા:** Notification માં target screen હોય છે, પણ Splash તેને આગળ મોકલતું નથી.
- **Code પુરાવો:** `new Intent(MailER_SplashScreen.this, targetActivity)` extras વગર. Extras copy કરતું `createForwardIntent()` (line 9509) ક્યાંય વપરાતું નથી.
- **File / method:** `MailER_SplashScreen.java` → `launchTargetScreen()` (line 2067); `MailER_PosterMainActivity.java` → `handleNotificationIntent()` (line 2496)
- **શા માટે મહત્વનું:** Festival notification users ને વધારાના CPI વગર પાછા લાવે છે.
- **આવક પર અસર:** વધુ returning sessions ની તક.
- **User પર અસર:** Festival ની notification tap કરે અને Home દેખાય, એટલે મૂંઝવણ.
- **ઉકેલ:** Splash થી Home સુધી extras મોકલો. `cat_id` મોકલાય છે પણ વંચાતું નથી, તેને પણ જોડો. OneSignal click (`MyApplication`, line 248) માં પણ target વાંચો.

### H3. Editor માં કામ ખોવાય તેવી બે સ્થિતિ
- **Priority:** High
- **સમસ્યા:** (a) Android app ને memory માંથી કાઢે તો draft નથી. (b) Save પછીના drag, delete, photo, background અને effect ફેરફારો "unsaved" ગણાતા નથી.
- **Code પુરાવો:** Activities માં `onSaveInstanceState` નથી. `isPosterSaved = false` ફક્ત `notifyUndoRedo()` માં થાય છે.
- **File / method:** `MailER_PosterEditActivity.java` (line 203, 502–503, 3010, 3023)
- **શા માટે મહત્વનું:** Gallery કે camera ખોલતાં ઓછી memory વાળો ફોન app બંધ કરી શકે છે.
- **આવક પર અસર:** અધૂરું poster એટલે download rewarded નહીં.
- **User પર અસર:** મહેનત ખોવાય.
- **ઉકેલ:** હાલની save પદ્ધતિ વાપરીને એક draft રાખો, અને એ ફેરફારોમાં પણ flag false કરો.

### H4. સાચો 24-Hour Access Pass નથી
- **Priority:** High
- **સમસ્યા:** Unlock ફક્ત એક item માટે છે, અને એ જ template માટે બે rewarded ads જોઈએ.
- **Code પુરાવો:** `"poster_unlock_time_" + postId` અને અલગ `"poster_edit_unlock_time_" + postId`
- **File / method:** `MailER_PreferenceClass.java` → `addUnlockedPoster()`, `addUnlockedEditPoster()` (line 925–960); `MailER_TemplatePreviewActivity.java` (line 900–908)
- **શા માટે મહત્વનું:** User ને ad જોવાનું પૂરતું કારણ મળતું નથી. જૂના data માં reward popup 33 વાર દેખાયું, 3 વાર સ્વીકારાયું અને 10 વાર બંધ કરાયું (sample બહુ નાનો છે).
- **આવક પર અસર:** Opt-in વધે તો rewarded આવક વધી શકે, પણ ખાતરી નથી.
- **User પર અસર:** એક જ વસ્તુ માટે ફરી ad.
- **ઉકેલ:** પહેલું પગલું: ખોલવાની ad પછી એ જ template નું edit પણ unlock કરો અને લખાણ "24 કલાક માટે Unlock" કરો. બીજું પગલું (તમારો business નિર્ણય): આખી app નો pass.

### H5. App Open ની ઉપરાઉપરી ads
- **Priority:** High
- **સમસ્યા:** પાછા ફરવાનો cooldown 2 સેકન્ડ છે. Gallery, camera, share કે ad click પછી પણ App Open આવી શકે. Interstitial પછી તરત પણ આવી શકે.
- **Code પુરાવો:** `INTERSTITIAL_CLASH_MS = 10000` છે અને `lastInterstitialShowTime` લખાય છે, પણ ક્યાંય ચકાસાતા નથી.
- **File / method:** `MailER_AppOpenManager.java` (line 54, 60, 264–342); `MailER_InterstitialAdManager.java` (line 498)
- **શા માટે મહત્વનું:** AdMob App Open ની તરત આગળ-પાછળ બીજી ad ન મૂકવા કહે છે.
- **આવક પર અસર:** Impressions થોડી ઘટી શકે.
- **User પર અસર:** Photo પસંદ કરીને પાછા આવતાં જ ad.
- **ઉકેલ:** Firebase: `suppress_on_intent: true`, `suppress_on_ad_click: true`, `cooldown_seconds` વધારો. Code: હાલના 10 સેકન્ડના variable ને ખરેખર ચકાસો.

### H6. Active tab પર tap કરતાં પણ interstitial
- **Priority:** High
- **સમસ્યા:** User Settings પર હોય અને Settings દબાવે તો કંઈ ખૂલતું નથી, પણ click ગણાય છે અને ad આવી શકે છે.
- **Code પુરાવો:** `showInterstitialAd(activity, () -> { if (activeTabId != R.id.tab_settings) ...`, એટલે શરત ad પછી તપાસાય છે.
- **File / method:** `MailER_BottomNavHelper.java` → `setupBottomNav()` (line 54–105)
- **શા માટે મહત્વનું:** કોઈ કામ વગર અચાનક ad.
- **આવક પર અસર:** નજીવી.
- **User પર અસર:** Ad જોઈ, કંઈ થયું નહીં.
- **ઉકેલ:** શરત ad પહેલાં મૂકો. 5 નાના ફેરફાર.

### H7. Branding poster માં rewarded પછી તરત interstitial
- **Priority:** High
- **સમસ્યા:** Download માટે rewarded જોયા પછી save પૂરું થતાં interstitial આવે છે, click count વગર.
- **Code પુરાવો:** `activity.getClass().getSimpleName().contains("PosterEdit")` હોય તો counter છોડી દે છે.
- **File / method:** `MailER_AutoPosterEditActivity.java` → `onPostExecute()` (line 903); `MailER_InterstitialAdManager.java` (line 676)
- **શા માટે મહત્વનું:** બે full-screen ads એકસાથે.
- **આવક પર અસર:** એક interstitial ઓછી.
- **User પર અસર:** Ad જોઈને મેળવેલા download પહેલાં ફરી ad.
- **ઉકેલ:** Rewarded પછી 60 સેકન્ડ interstitial ન બતાવો. *(તમે Business Logo Upload ને અવગણવા કહ્યું હતું. આ તેની બાજુનો ભાગ છે, એટલે તમારી મંજૂરી વગર હાથ નહીં લગાડું.)*

### H8. Interstitial cooldown 0 અને paid hourly cap અસર વગરની
- **Priority:** High
- **સમસ્યા:** બે interstitial વચ્ચે સમયનું અંતર નથી, અને paid user ને એક કલાકમાં 7 આવી શકે.
- **Code પુરાવો:** `if (cooldownSec <= 0) return false;`
- **File / method:** `MailER_InterstitialAdManager.java` → `isCooldownActive()` (line 229)
- **શા માટે મહત્વનું:** AdMob એક પછી તરત બીજી interstitial ની ના પાડે છે.
- **આવક પર અસર:** થોડી ઓછી impressions.
- **User પર અસર:** ઝડપથી browse કરતાં વારંવાર ads.
- **ઉકેલ:** Firebase: `cooldown_seconds: 60`, paid `hourly_cap: 4`. Code તૈયાર છે.

### H9. Analytics માં template ની ઓળખ ખોવાય છે
- **Priority:** High
- **સમસ્યા:** Editor ના events માં `template_id = 0` આવે છે. કઈ template થી download થાય છે તે ખબર પડતી નથી.
- **Code પુરાવો:** Editor `getIntExtra("template_id", 0)` વાંચે છે, પણ preview તે મોકલતું નથી.
- **File / method:** `MailER_PosterEditActivity.java` (line 396–398)
- **શા માટે મહત્વનું:** કઈ templates વધુ બનાવવી તે data થી નક્કી થઈ શકતું નથી.
- **આવક પર અસર:** પરોક્ષ.
- **User પર અસર:** નથી.
- **ઉકેલ:** Analytics માટે અલગ extra મોકલો. `template_id` ને સીધું ન વાપરો, કારણ કે saved design ના database માટે એ જ નામ વપરાય છે.

### H10. Privacy options નું બટન નથી
- **Priority:** High
- **સમસ્યા:** Consent આપ્યા પછી user તેને બદલી શકતો નથી.
- **Code પુરાવો:** આખા Java code માં `PrivacyOptions` શબ્દ નથી.
- **File / method:** `MailER_ConsentGate.java`, `MailER_SettingsActivity.java`
- **શા માટે મહત્વનું:** UMP ની જરૂરિયાત, ખાસ કરીને EEA/UK માટે.
- **આવક પર અસર:** એ દેશોની ads નું compliance risk ઘટે.
- **User પર અસર:** Privacy પર નિયંત્રણ.
- **ઉકેલ:** Settings માં એક row, જે જરૂરી હોય ત્યારે જ દેખાય.

### Medium અને Low સમસ્યાઓ

| ID | સમસ્યા અને પુરાવો | File / method | આવક અસર | UX અસર | ઉકેલ | Priority |
|---|---|---|---|---|---|---|
| M1 | Ad ન મળે તો પણ click counter 0 થઈ જાય છે (line 727) | `MailER_InterstitialAdManager.showAdIfAvailable` | થોડી impressions જાય | નથી | Ad દેખાય ત્યારે reset કરો | Medium |
| M2 | Timeout પછી load થયેલી rewarded ની આવક Firebase માં જતી નથી (line 293–300) | `MailER_RewardVideoManager` | AdMob માં મળે, Firebase માં નહીં | નથી | Cache કરતી વખતે paid listener મૂકો | Medium |
| M3 | Dialog native ન મળે તો shimmer અટકતું નથી | `MailER_PosterEditActivity` (2068–2076) | નથી | App અટકેલી લાગે | Firebase: `dialog_show_shimmer_on_fail: false` | Medium |
| M4 | Duplicate events: `editor_opened`, `poster_share`, `onboarding_complete`, `ad_load_failed` | `MailER_AnalyticsUtils` (45), `MailER_OnboardingActivity` (1396) | ખોટા નિર્ણય | નથી | એક જ event રાખો | Medium |
| M5 | Onboarding ની પસંદગી વપરાતી નથી (line 1376–1378) | `MailER_OnboardingActivity.finishOnboarding` | Retention ની તક | 3 screens નો ફાયદો નહીં | Home માં પસંદગી પ્રમાણે ક્રમ | Medium |
| M6 | "Watch Ad" બટન બંધ રહી શકે (line 199) | `MailER_RewardVideoManager.showRewardVideoAd` | Rewarded જાય | Dialog માં ફસાય | Listener ને જવાબ આપો | Medium |
| M7 | "Save Template" પણ આખું poster Gallery માં મૂકે છે, એટલે download gate ટળે (line 2948) | `saveTemplateAsync.doInBackground` | થોડી rewarded જાય | User ને ફાયદો | તમારો નિર્ણય | Medium |
| M8 | Consent form splash timer થી કપાઈ શકે (સંભવિત) | `MailER_SplashScreen.proceedNavigation` | EEA માં અસર | ગૂંચવણ | Form ખુલ્લું હોય ત્યારે રાહ જુઓ | Medium |
| M9 | Offline dialog save કરેલા posters પણ રોકે | `MyApplication.showNoInternetDialog` (384) | નથી | Offline ઉપયોગ નહીં | My Creations ને મુક્ત રાખો | Medium |
| L1 | Returning user ને Home સુધી આશરે 7–8.5 સેકન્ડ (ad વગર, code પરથી અંદાજ) | Splash + `MailER_AppLoadingActivity` | નથી | ધીમું લાગે | Loading screen ટૂંકી કરો | Low |
| L2 | `create.interstitial.click_interval` અસર વગરનું | `MailER_SplashScreen` (4807) | નથી | નથી | Key અવગણો અથવા જોડો | Low |
| L3 | Meta paid users organic config મેળવે છે | `classifyReferrer` (184) | ખોટો segment | નથી | Meta ads ચલાવો તો જ સુધારો | Low |

## 17. Recommended Changes (ભલામણ કરેલા ફેરફારો)

### ભાગ A: ફક્ત Firebase Remote Config (app release વગર)

આ ફેરફાર **તમારે જાતે Firebase Console માં** કરવાના છે. મેં live config બદલ્યું નથી.

| Key | હાલ | ભલામણ | Issue |
|---|---|---|---|
| Onboarding 1–3 interstitial `enabled` | true | false | C1 |
| `search.count` | 1 | 3 અથવા 4 | C2 |
| `interstitial.cooldown_seconds` | 0 | 60 | H8 |
| Paid `interstitial.hourly_cap` | 7 | 4 | H8 |
| `foreground_app_open.suppress_on_intent` | false | true | H5 |
| `foreground_app_open.suppress_on_ad_click` | false | true | H5 |
| `foreground_app_open.cooldown_seconds` | 2 | 300 થી શરૂ, પછી data જોઈને | H5 |
| `dialog_show_shimmer_on_fail` | true | false | M3 |
| Paid `interstitial.count` | 2 | 3 (A/B test) | Section 4 |

**સાવધાની:** આ config જૂના live version ને પણ અસર કરી શકે છે. બદલતાં પહેલાં હાલનું template save કરી રાખો, જેથી પાછું લાવી શકાય. આમાંથી કોઈ ફેરફાર ads ની સંખ્યા વધારતો નથી.

### ભાગ B: નાના code fixes

1. Timer "Exit" પહેલાં save/confirmation (C3)
2. Active tab ની શરત (H6)
3. Notification target આગળ મોકલવું (H2)
4. App Open અને interstitial વચ્ચે 10 સેકન્ડનું અંતર (H5)
5. `isPosterSaved` અને draft (H3)
6. Privacy options બટન (H10)
7. Analytics: template ID, duplicates, `access_pass_activated`, `poster_saved`, late rewarded (H9, M2, M4)
8. "Watch Ad" બટનનો જવાબ (M6) અને release logs (J1)

### ભાગ C: Feature કામ

1. My Designs ને app માં જોડવું (H1)
2. એક rewarded થી એ જ template નું open + edit, 24 કલાક (H4)
3. Onboarding ની પસંદગી પ્રમાણે Home (M5)
4. Placement પ્રમાણે અલગ ad units (section 7)

### શું બદલવું નહીં

- 4 મિનિટનો timer, Paid/Organic JSON ની રચના, premium lock નો ક્રમ.
- Interstitial નું preload, caps ની ગણતરી અને double-tap સુરક્ષા.
- Rewarded load ન થાય ત્યારે મફત access.
- Consent પછી જ AdMob શરૂ કરવાની રીત.
- Grid native નું no-fill માં જગ્યા સંકેલવું.
- Editing વખતે interstitial ન રાખવી.

## 18. Priority-Wise Implementation Plan

| તબક્કો | કામ | કોણ કરે | સફળતા કેવી રીતે માપવી |
|---|---|---|---|
| **1. તરત** | ભાગ A ના Remote Config ફેરફારો | તમે (Firebase Console) | Onboarding માં interstitial નહીં, Search માં દર action પર નહીં |
| **2. Release પહેલાં** | C3, H6, H2, H5, H3, M6 + ફોન testing | Code | Exit પછી કામ સચવાય, notification સાચી screen ખોલે |
| **3. Release પહેલાં** | Analytics સુધારા, privacy બટન, logs | Code + GA4 ચકાસણી | `template_id` 0 ન હોય, events એક જ વાર |
| **4. Release** | Staged rollout 20% → 50% → 100% | તમે (Play Console) | Crash-free users ઘટે નહીં |
| **5. પછીના 14 દિવસ** | Baseline માપવું, ખર્ચ ₹300–₹500 રોજ | તમે | D0 ARPU, D1/D7 retention, App Open show rate |
| **6. ત્યાર બાદ** | My Designs, Access Pass, personalization | Code | Repeat poster users વધે |
| **7. April 2027 સુધીમાં** | Mobile Ads SDK 23 → 24/25 | Code | 30 June 2027 sunset પહેલાં |

### Release પહેલાં બાકી રહેલા ફોન tests

અગાઉના ફેરફારોના આ tests **હજી થયા નથી**, કારણ કે ફોન બીજી app માટે વપરાતો હતો:

- Splash App Open 20+ સેકન્ડ ખુલ્લી રાખવી. Onboarding ad બંધ થયા પછી જ ખૂલવું જોઈએ.
- Onboarding native સફળતાથી દેખાય ત્યારે box નું માપ.
- Back બટન કાઢેલી 6 screens અને My Creations નું bottom navigation.
- બીજાં Android versions અને નાની screen વાળા ફોન.

### Release પછી જોવાના આંકડા

1. D0 ARPU = નવા users ની D0 આવક ÷ નવા users
2. D1, D3, D7 retention (GA4, ફક્ત આ app નો filter)
3. D7 LTV ÷ CPI
4. App Open show rate (baseline 34.2%)
5. Interstitial CTR (baseline 12.72%)
6. `editor_opened` → `poster_downloaded` નો દર
7. `app_remove` અને AdMob Policy Center

## 19. Final Verdict (અંતિમ નિર્ણય)

| પ્રશ્ન | જવાબ |
|---|---|
| Ads નો code કામ કરે છે? | **હા, મોટા ભાગે.** Loading, cache, caps અને reward ની મુખ્ય રચના સારી છે |
| Ad placement policy-safe છે? | **ના, હજી નહીં.** Onboarding અને Search પહેલાં સુધારો |
| Editor નો અનુભવ સારો છે? | **આંશિક.** Interstitial નથી, પણ timer નું Exit કામ ખોવડાવે છે |
| 24-hour Access Pass કામ કરે છે? | **ફક્ત એક template/background માટે** |
| Analytics પર ભરોસો કરાય? | **આંશિક.** આવકનો અંદાજ મળે છે, પણ template નો data નહીં |
| ₹2,000 પાછા આવે છે? | **ઉપલબ્ધ data પ્રમાણે ના.** જૂના version માં 9.7% ROAS |
| ₹800 પહેલા દિવસે શક્ય છે? | હાલના CPI પર user દીઠ ₹7.10 જોઈએ. જૂના version માં 14 દિવસની કુલ આવક user દીઠ ₹2.12 હતી |
| Release કરી શકાય? | **Critical સુધારા અને બાકીના ફોન tests પછી** |

**મારો નિર્ણય:** વધુ ads મૂકવાથી આ પ્રશ્ન ઉકેલાશે નહીં. સાચો ક્રમ આ છે: પહેલાં policy risk કાઢો, પછી user નું કામ ખોવાતું અટકાવો, પછી saved designs અને સાચી festival notifications થી users ને પાછા લાવો, અને નવા data થી પુરવાર થાય ત્યારે જ marketing નો ખર્ચ વધારો.

**આ ફક્ત report છે. તમારી સ્પષ્ટ મંજૂરી વગર કોઈ code કે setting બદલાશે નહીં.**

### Google ના સ્ત્રોત

- [Mobile Ads SDK deprecation](https://developers.google.com/admob/android/deprecation)
- [Google Play Ads policy](https://support.google.com/googleplay/android-developer/answer/9857753)
- [Better Ads Experiences](https://support.google.com/googleplay/android-developer/answer/12271244)
- [AdMob: Disallowed interstitial implementations](https://support.google.com/admob/answer/6201362)
- [AdMob: App open ad guidance](https://support.google.com/admob/answer/9341964)
- [AdMob: Rewarded policies](https://support.google.com/admob/answer/7313578)
- [UMP SDK: Privacy options](https://developers.google.com/admob/android/privacy)
- [Firebase: Measure ad revenue](https://firebase.google.com/docs/analytics/measure-ad-revenue)
- [Target API level](https://support.google.com/googleplay/android-developer/answer/11926878)
