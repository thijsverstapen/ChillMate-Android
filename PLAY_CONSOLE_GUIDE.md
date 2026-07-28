# ChillMate — Play Console Upload Guide

Every step from this repo to a live Play Store listing, in order. Steps marked
⚠️ are the ones where a harm-reduction app can get rejected if answered
carelessly — read those twice.

---

## 1. One-time local preparation

### 1.1 Create your upload keystore (once, keep forever)

```bash
keytool -genkeypair -v \
  -keystore ~/chillmate-upload.jks \
  -alias chillmate \
  -keyalg RSA -keysize 2048 -validity 10000
```

- Store the keystore file and both passwords in a password manager.
- You will use **Play App Signing** (Google holds the app signing key; this
  keystore is only your *upload* key), so a lost upload key can be reset —
  but treat it as precious anyway.

### 1.2 Wire signing into the build

Create `keystore.properties` in the project root (**never commit it**):

```properties
storeFile=/Users/thijsverstappen/chillmate-upload.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=chillmate
keyPassword=YOUR_KEY_PASSWORD
```

Add to `app/build.gradle.kts` inside `android {}`:

```kotlin
signingConfigs {
    create("release") {
        val props = java.util.Properties()
        val f = rootProject.file("keystore.properties")
        if (f.exists()) {
            props.load(f.inputStream())
            storeFile = file(props["storeFile"] as String)
            storePassword = props["storePassword"] as String
            keyAlias = props["keyAlias"] as String
            keyPassword = props["keyPassword"] as String
        }
    }
}
```

and in `buildTypes.release`: `signingConfig = signingConfigs.getByName("release")`.
Add `keystore.properties` to `.gitignore`.

**Repeat the same `signingConfigs` block in `wear/build.gradle.kts`** — the
Wear OS companion is a second bundle signed with the same upload key.

### 1.3 Build the App Bundles

```bash
./gradlew bundleRelease            # phone: app/build/outputs/bundle/release/app-release.aab
./gradlew :wear:bundleRelease      # watch: wear/build/outputs/bundle/release/wear-release.aab
```

Also keep `app/build/outputs/mapping/release/mapping.txt` — you upload it with
every release so Play can deobfuscate crash reports (R8 minification is on;
the wear module produces its own `mapping.txt` too).

### 1.4 Version bumping (every subsequent release)

In `app/build.gradle.kts`: increment `versionCode` (integer, must always go up)
and set a human `versionName` (e.g. `"1.1"`). The wear module uses the range
`100000 + phone versionCode` (currently `100001`) so the two bundles never
collide — bump both together.

---

## 2. Play Console — app creation

1. https://play.google.com/console → **Create app**.
2. Name: **ChillMate** · Default language: **English (UK or US)** ·
   Type: **App** · **Free**.
3. Accept the declarations.

⚠️ **Use a developer account with some history if you have one.** Brand-new
personal accounts get 14-day closed testing requirements (12 testers) before
production access. Plan for that: recruit ~15 friends for the closed track
first if your account is new.

---

## 3. "Set up your app" checklist (Dashboard)

Work through Play's own checklist. Item by item:

### 3.1 Privacy policy ⚠️
- You must host a privacy policy at a public URL (GitHub Pages is fine).
- It must cover exactly what the app does: on-device storage, opt-in
  Google-encrypted Auto Backup, opt-in notifications, tap-only location use,
  photo access via the system picker, no analytics, no data sale, no third-party
  sharing, contact e-mail (chillmate@icloud.com), deletion (in-app "Delete all
  data") .
- The in-app Privacy Policy screen already says all of this — mirror it.

### 3.2 App access
- Select **All functionality is available without special access** —
  no login exists. If a reviewer asks how to get past onboarding, note in the
  instructions field: "Enter any name and an adult date of birth."

### 3.3 Ads
- **No, my app does not contain ads.**

### 3.4 Content rating questionnaire ⚠️ (the critical one)
- Category: **Utility / Productivity / Communication or Other** → choose
  "Reference, News, or Educational" if offered; otherwise Utility.
- **Drugs**: answer **Yes** to "references to illegal drugs" — the app contains
  drug information/references. Answer **No** to anything about *glamorizing*
  or *facilitating purchase* — it does neither.
- **Sex**: the app references sexual health (not sexual content/nudity). Answer
  the sexuality questions as references to sexual health information, no
  explicit content.
- Result will be high maturity ratings (PEGI 18 / ESRB Adult themes). That is
  correct and expected — do not shade answers downward; misrating is a
  suspension offense, and this app is genuinely 18+.

### 3.5 Target audience & content ⚠️
- Target age group: **18 and over only.** Never include any under-18 bracket.
- "Appeal to children" — No.

### 3.6 News app — No. · COVID-19 app — No.

### 3.7 Data safety form ⚠️ (fill exactly like this)

**Does your app collect or share user data?**
Play's definition: data leaving the device. Two things qualify:
- **Backups**: if the user enables the opt-in cloud backup, app data is
  transferred to Google, end-to-end encrypted. Google's own guidance treats
  E2E-encrypted Auto Backup as **not "collection"** (the developer can't read
  it) — you may answer **No collection** on that basis. The safest,
  most-transparent route many health apps take: answer **Yes**, declare the
  categories below as *collected, encrypted in transit, user can request
  deletion, optional, not shared*:
  - Health info (user-entered wellness logs)
  - Personal info (name)
  - Photos (user-chosen)
  - App activity (user-generated content)
- **Share**: **No** to all sharing. No third parties. No ads SDKs, no
  analytics (truthfully none exist in the code).
- **Security practices**: data encrypted in transit — Yes (backup path);
  users can request deletion — Yes (in-app delete-all + policy contact);
  independent security review — No.
- Location: only used ephemerally on a user tap, never stored off-device and
  never leaves the phone → does not need to be declared as collected, but if
  you declared backup categories, note coordinates can be saved into logs
  (declare **Location → approximate, optional, not shared** to be safe).

### 3.8 Government apps / Financial features — No / None.

### 3.9 Health apps declaration ⚠️
Play now asks whether the app is a "health app". Answer honestly: it is a
**wellness/lifestyle** app (self-logged wellbeing data), **not** a medical
device, does **not** connect to Health Connect, provides no diagnosis or
treatment. The in-app disclaimers ("not medical advice") support this.

---

## 4. Store listing

### 4.1 Texts (suggestions — adjust voice as you like)
- **App name (30 ch):** `ChillMate — private wellbeing`
- **Short description (80 ch):**
  `Private harm-reduction companion for adults. Logs, timers, aftercare. Offline.`
- **Full description**: describe reflection, safety planning, aftercare,
  private-by-design storage, opt-in encrypted backup, 18+, "not medical
  advice", official Dutch public-health sources.
  ⚠️ **Wording rules for approval:** never phrase anything as helping users
  *obtain, produce, or use* drugs "better/safely". Frame everything as
  *reduction of harm, reflection, honest logging, and connecting to
  professional help* — which is what the app actually does. Avoid the word
  "safely" next to substance names; prefer "safer" and "risk information".

### 4.2 Graphics
- App icon 512×512 PNG (export from `Icon-1024.png`).
- Feature graphic 1024×500.
- Phone screenshots: minimum 2, take 4–8 from a real device — Dashboard
  (score ring), Log night, Care tools, Privacy dashboard. **Use a demo
  profile, never real data.** With five languages, add localized screenshots
  later if you want (optional).
- Localized listings: you can add nl-NL, es-ES, de-DE, fr-FR listing texts —
  the app itself ships all five languages.

### 4.3 Categorization & contact
- Category: **Health & Fitness** (or Lifestyle — Health & Fitness matches the
  wellness declaration). Tags: wellness, lifestyle.
- Contact email: `chillmate@icloud.com`. Website optional.

---

## 5. In-app products (tip jar)

Monetize → **In-app products** → Create three products (all **consumable
behavior is handled by the app**, Play just needs the products):

| Product ID | Name | Suggested price |
|---|---|---|
| `tip_coffee` | Buy me a coffee | €3.00 |
| `tip_pizza` | Treat me to a pizza | €10.00 |
| `tip_generous` | Sponsor a feature | €25.00 |

⚠️ Prices must match the fallback strings hardcoded in `TipStore.kt` (€3 / €10 /
€25). Play's live price normally overrides them, but if the product query fails
the app shows the fallback — a mismatch means displaying a price you don't charge.

- IDs must match exactly (the app queries these three strings).
- Activate each product. Prices propagate per-country automatically.
- Products only work once the app is published to at least a testing track,
  and the tester account is licensed (Settings → License testing → add your
  Gmail) — expect "tips unavailable" until then; the app degrades gracefully.

## 6. App Actions (the "Hey Google" shortcuts)

- The AAB already ships `shortcuts.xml` with `OPEN_APP_FEATURE` capabilities.
- In Play Console → Advanced settings → **App Actions**, request a review of
  your `shortcuts.xml` (this is the gate Google puts where Siri has none).
- Until approved, the long-press launcher shortcuts still work; only the voice
  invocation waits on this.

## 7. Wear OS companion

The `:wear` module is a companion app (same package name, `standalone=false`
meta-data): score ring + tile, timer countdowns with redose answers,
start-a-timer, check-ins, and the emergency screen, synced over Bluetooth via
Play services (no internet, no Health Services).

1. Play Console → **Advanced settings → Form factors → Add form factor →
   Wear OS** and opt in. Wear releases get their own review against the Wear
   OS quality guidelines.
2. Upload `wear-release.aab` to the **Wear OS track** that appears on the
   release pages once the form factor is enabled — phone and wear bundles
   live side by side under the same app.
3. Store listing → add **Wear OS screenshots** (min 1, ideally 4; at least
   384×384, round). Take them on the Wear emulator with a demo profile:
   score ring, timers, check-in, tile.
4. ⚠️ Screenshot the *synced* state, not the "Open ChillMate on your phone to
   sync" placeholder — reviewers flag companion apps that look empty.
5. Data safety: nothing changes. The watch link is device-to-device Bluetooth
   through Play services, not an internet transfer, and the watch caches only
   the same self-logged snapshot the phone already holds.

## 8. Countries & pricing

- Add countries: start with **Netherlands, Belgium, Germany, France, Spain,
  UK** (the languages + directories the app ships) — or worldwide if you
  prefer; content is 18+-rated everywhere automatically.

## 8. Release flow

1. **Internal testing** first: Release → Testing → Internal testing →
   create release → upload `app-release.aab` → add your own email to testers →
   roll out. Install via the opt-in link on your phone.
2. **On-device shakedown** (this build has never run on hardware — test now):
   - fresh-install onboarding, incl. restore card
   - notifications: enable in Settings, check the evening check-in arrives
   - cloud backup: enable toggle → `adb shell bmgr backupnow com.bijthijs.chillmate`
     to force a pass → uninstall → reinstall from Play → data should return
   - biometric lock, FLAG_SECURE (screenshot should be blocked), photo
     backdrop, blur, widget, launcher shortcuts, Gemini refresh (Pixel only),
     tip purchase with a license-tester account
   - **watch** (paired Wear OS device or emulator): open the watch app →
     score/timers appear after opening the phone app once; start a timer from
     the wrist and see it on the phone; answer a redose nudge; toggle
     water/food and check the phone's aftercare screen; add the tile
   - run `./gradlew connectedDebugAndroidTest` against the device
3. **Closed testing** (required 14 days / 12 testers if your account is new).
4. **Production**: create release, upload the same AAB (or a bumped one),
   staged rollout 20% → 100%. Attach `mapping.txt` (Play usually pulls it from
   the bundle automatically; verify under App bundle explorer → Downloads).
5. Watch **Pre-launch report** (Play runs the app on ~10 devices): crashes
   found there block nothing but fix them before wide rollout.

## 9. Review-risk notes for this specific app ⚠️

- Play policy bans apps that **facilitate the sale or purchase of drugs**.
  ChillMate does not — but reviewers pattern-match. Two lines in the review
  notes field defuse most of it:
  > "ChillMate is an 18+ harm-reduction and sexual-health companion. It
  > contains only educational risk information sourced from Dutch public-health
  > institutions (Trimbos/Drugsinfo.nl), private self-logging, and referrals to
  > professional help. It does not enable buying, selling, or producing any
  > substance, and contains prominent 'not medical advice' disclaimers."
- If rejected under "Marijuana" or "Illegal activities" policy anyway, appeal
  with the above + screenshots of the emergency/help screens; harm-reduction
  information apps are permitted and precedents exist.
- The `USE_BIOMETRIC` / `POST_NOTIFICATIONS` / location permissions need no
  special declaration form; location is not background so no location
  permissions declaration is triggered.

## 10. After launch

- Every update: bump `versionCode`, `./gradlew bundleRelease`, upload to a
  track, roll out.
- Keep the four translated listings and the privacy policy in sync with any
  in-app privacy behavior change (especially if you ever touch backup scope).
- Native-speaker review of the NL/ES/DE/FR safety strings before wide rollout
  is strongly recommended — the interaction warnings are the most important
  text in the app.
