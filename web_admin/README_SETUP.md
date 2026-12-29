# SKY LAUNCHER — PHP Website Admin Panel Setup

No MySQL database required! Everything saves cleanly in `data/config.json` and uploaded files go inside `uploads/`.

## 1. Upload to Your Hosting (cPanel / Shared PHP 7.4+ / 8.x)
1. Upload all files inside `web_admin/` to your website folder (for example `public_html/` or `public_html/sky/`).
2. Make sure `data/` and `uploads/` are **writable** (`755` or `775`).
3. Visit `https://yourdomain.com/admin.php` (or `https://yourdomain.com/sky/admin.php`).

## 2. Default Login (CHANGE IMMEDIATELY!)
- **Username:** `admin`
- **Password:** `SkyAdmin@2026`

Open the **Security & Backup** tab immediately after login and set your own strong password.

## 3. Connect With SKY LAUNCHER APK
1. Copy your **API URL** shown at the top of the Admin Panel (example: `https://yourdomain.com/api.php`).
2. Send that URL so it can be baked into `app_pojavlauncher/src/main/assets/sky_config.json` (`"remoteConfigUrl": "https://yourdomain.com/api.php"`) and rebuilt into the APK.
3. After that, every change you save in `admin.php` syncs to every player automatically (on app open/resume and every ~45–60 seconds while open, with cache-busting):
   - Branding, Name, Colors (`#15dbed`) & Announcement Banner
   - Discord Rich Presence ON/OFF, App ID, Logo upload/URL, Details & Buttons (with live preview)
   - Add/Remove Skins & Hide/Restore built-in skins
   - Add/Remove Wallpapers & Hide/Restore built-in wallpapers
   - Loading/Splash animation style, colors, text, image or MP4 video
   - Add/Remove Clients (icon + modpack `.zip`/`.mrpack` upload or URL)
   - Pin Multiplayer Servers (always #1 on top in Minecraft Multiplayer)
   - Default YouTube Music URL & APK Update Checker

## Security Notes
- `data/.htaccess` blocks direct web access to `config.json` and `auth.php` (and `auth.php` starts with `<?php exit; ?>`).
- `uploads/.htaccess` disables PHP/script execution inside `uploads/`.
- If your server uses **Nginx**, add `location ~ ^/(data)/ { deny all; }` and disable PHP execution under `/uploads/`.
