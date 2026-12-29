# SKY LAUNCHER — Admin Panel & Customization Guide

## 1. Admin Panel Kivabe Khulben?
App open kore ei 2 tar je kono ekta korun:
1. **Settings → About → `Admin Panel (PIN Protected)`** button e tap korun.
2. Athoba **About** screen e **SKY LAUNCHER logo / version card** e **5 bar tap** korun.

- **Default PIN:** `2026`
- Unlock korar por **Section 7: Change Admin PIN** theke oboshshoi nijer PIN set kore **Save & Apply Live** din!

---

## 2. Admin Panel Theke Ki Ki Change Korte Parben? (Live, Instant!)
1. **Theme Colors:**
   - Primary Accent Hex (default: `#15dbed`) + preset chips + live swatch preview
   - Secondary Hex & Button Text Hex (automatic high-contrast dark/white!)
2. **Branding & Team:**
   - Launcher Name (`SKY LAUNCHER`), Short Name (`SKY`), Client Name (`SKY Client`), Tagline
   - Owner / Co-Owner Name, Role, Website URL
3. **Discord Rich Presence:**
   - **Application ID:** `1587471556597121157`
   - **Show SKY LAUNCHER while playing in-game:** ON rakhle game khelleo **"Playing SKY LAUNCHER"** dekhabe. OFF korle Discord er verified **"Minecraft"** game profile dekhabe.
   - **Large Image:** Discord Developer Portal → Rich Presence → Art Assets e logo upload kore tar key naam din (default: `logo`), athoba direct `https://...png` URL din.
   - Custom Button 1 & Button 2 label + URL.
4. **Links, Updates & Default Server:**
   - Website URL, Discord Invite URL
   - **GitHub Repo (`username/SKY-Launcher`)** — in-app update checker ar modpack catalog er jonno
   - Optional Default Server Name & IP (blank rakhle kono server auto-add hobe na!)
5. **Home Announcement Banner:**
   - ON kore message (+ optional click URL) dile Home screen er upore `#15dbed` banner show korbe!

---

## 3. SOB User-der Jonno Change Kora (APK Rebuild Chara!)
Admin Panel e je change koren, oita sudhu **apnar phone** e save hoy. **Shob user er app e** ekshathe change push korte:

1. Admin Panel e shob edit sesh kore niche **`Copy JSON`** button e tap korun.
2. Browser e [GitHub Gist](https://gist.github.com) open korun (free!).
3. File er naam din `sky_config.json`, copied JSON ta paste korun, ar **"Create public gist"** click korun.
4. Gist er **`Raw`** button e click kore exact URL ta copy korun (commit hash **chara** URL nile always latest version pabe, e.g. `https://gist.githubusercontent.com/<user>/<id>/raw/sky_config.json`).
5. Ei URL ta **ekbar** boshiye din:
   - Source code er [`app_pojavlauncher/src/main/assets/sky_config.json`](app_pojavlauncher/src/main/assets/sky_config.json) er `"remoteConfigUrl"` field e (tarpor APK build korben), AR
   - Test korte Admin Panel er Section 6 e URL boshiye **`Sync Now`** tap korun.
6. Erpor jokhon-i notun color, naam, Discord ID, banner ba link change korte chan — shudhu GitHub Gist er `sky_config.json` **Edit** korun! Shob user er launcher automatic sync hoye jabe (30 min interval e ba app restart e).

> **Security Tip:** In-app PIN shudhu casual user theke UI hide kore. Remote config change korar ashol security hocche **apnar GitHub account** — tai nijer GitHub account e 2FA on rakhun.

---

## 4. Discord Developer Portal Setup (Last Step)
1. [Discord Developer Portal](https://discord.com/developers/applications) e giye App ID `1587471556597121157` open korun.
2. **General Information → Name** = `SKY LAUNCHER` (eta-i `"Playing SKY LAUNCHER"` hishebe dekhabe).
3. **Rich Presence → Art Assets → Add Image(s)** e apnar logo upload korun, naam din **`logo`**, ar **Save Changes** korun.

---

## 5. GitHub Actions Diye APK Build Korar Niyom
1. GitHub e ekta notun repo banan (e.g. `SKY-Launcher`).
2. Ei `SKY-Launcher` folder/zip er shob file repo te push/upload korun.
3. GitHub repo → **Actions** tab → **`Build SKY LAUNCHER APK`** → **Run workflow** click korun.
4. Build sesh hole niche **Artifacts** theke download korun:
   - **`SKY-LAUNCHER-full-apk`** (Java 8 runtime shoho — recommended!)
   - **`SKY-LAUNCHER-noruntime-apk`** (chhoto size)

---

## 6. Kono 3 Ta Jinish APK Rebuild Chara Change Kora Jay Na?
Android OS er rule onujayi sudhu ei 3 ta change korte notun APK build korte hoy:
1. Home screen er **app icon** (`mipmap-*` / `drawable-nodpi/app_logo.jpg`)
2. Home screen er **app label** (`app_pojavlauncher/build.gradle` + `res/values*/strings.xml`)
3. Android **package ID** (`com.skylauncher.app` in `app_pojavlauncher/build.gradle`)

Baki **shob kichu** (`sky_config.json`, colors, Discord RPC, buttons, links, team, banner, update repo) Admin Panel ba Remote JSON diye instant change korte parben!

---

## 7. Note About Optional Socials Chat Backend
`SocialBackend.kt` ebong `AuthType.java` te ekhono upstream Supabase backend URL ache (Microsoft/Offline account login e kono effect nai). Apni nijeder Socials chat server chalate chaile future e nijer free Supabase project create kore `supabase/*.sql` run kore URL ta replace korte parben.
