<?php
declare(strict_types=1);

session_start([
    'cookie_httponly' => true,
    'cookie_samesite' => 'Lax',
]);

define('DATA_DIR', __DIR__ . '/data');
define('UPLOADS_DIR', __DIR__ . '/uploads');
define('CONFIG_FILE', DATA_DIR . '/config.json');
define('AUTH_FILE', DATA_DIR . '/auth.php');

if (!is_dir(DATA_DIR)) @mkdir(DATA_DIR, 0755, true);
if (!is_dir(UPLOADS_DIR)) @mkdir(UPLOADS_DIR, 0755, true);

function e(string $s): string { return htmlspecialchars($s, ENT_QUOTES, 'UTF-8'); }

function sky_base_url(): string {
    $https = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off')
        || (($_SERVER['HTTP_X_FORWARDED_PROTO'] ?? '') === 'https')
        || ((int)($_SERVER['SERVER_PORT'] ?? 80) === 443);
    $scheme = $https ? 'https' : 'http';
    $host = $_SERVER['HTTP_HOST'] ?? 'localhost';
    $dir = rtrim(str_replace('\\', '/', dirname($_SERVER['SCRIPT_NAME'] ?? '/')), '/');
    return $scheme . '://' . $host . ($dir === '' ? '' : $dir);
}

function sky_load_auth(): array {
    if (!is_file(AUTH_FILE)) {
        $default = [
            'username' => 'admin',
            'password_hash' => password_hash('SkyAdmin@2026', PASSWORD_DEFAULT),
            'is_default' => true,
        ];
        sky_save_auth($default);
        return $default;
    }
    $lines = file(AUTH_FILE, FILE_IGNORE_NEW_LINES);
    if (!$lines || count($lines) < 2) return ['username' => 'admin', 'password_hash' => '', 'is_default' => false];
    $decoded = json_decode($lines[1], true);
    return is_array($decoded) ? $decoded : ['username' => 'admin', 'password_hash' => '', 'is_default' => false];
}

function sky_save_auth(array $auth): void {
    $payload = "<?php exit; ?>\n" . json_encode($auth, JSON_UNESCAPED_SLASHES) . "\n";
    file_put_contents(AUTH_FILE, $payload, LOCK_EX);
}

function sky_load_config(): array {
    $defaults = [
        'launcherName' => 'SKY LAUNCHER',
        'shortName' => 'SKY',
        'clientName' => 'SKY Client',
        'tagline' => 'Minecraft: Java Edition on Android',
        'ownerName' => 'SKY LAUNCHER Team',
        'ownerRole' => 'Developer / Owner',
        'ownerUrl' => '',
        'coOwnerName' => '',
        'coOwnerRole' => 'Co-owner',
        'coOwnerUrl' => '',
        'primaryAccentHex' => '#15dbed',
        'secondaryAccentHex' => '#7DEEFF',
        'onAccentHex' => '#031F24',
        'websiteUrl' => '',
        'discordInviteUrl' => '',
        'githubRepo' => 'marufjod/SKY-Launcher',
        'modpacksCatalogUrl' => '',
        'modpacksBaseUrl' => '',
        'defaultServerName' => '',
        'defaultServerAddress' => '',
        'discordEnabled' => true,
        'discordAppId' => '1587471556597121157',
        'discordUseCustomIdInGame' => true,
        'discordLargeImage' => 'https://raw.githubusercontent.com/marufjod/SKY-Launcher/main/app_pojavlauncher/src/main/res/drawable-nodpi/sky_app_logo.png',
        'discordSmallImage' => '',
        'discordLargeText' => 'SKY LAUNCHER',
        'discordLauncherDetails' => 'In the launcher',
        'discordButton1Label' => 'SKY LAUNCHER',
        'discordButton1Url' => '',
        'discordButton2Label' => 'Join Discord',
        'discordButton2Url' => '',
        'discordClickableLinks' => true,
        'announcementEnabled' => false,
        'announcementText' => '',
        'announcementUrl' => '',
        'launchVoiceEnabled' => false,
        'loadingStyle' => 'glow_pulse',
        'loadingTitle' => 'SKY LAUNCHER',
        'loadingSubtitle' => 'Minecraft: Java Edition on Android',
        'loadingBgHex' => '#000000',
        'loadingAccentHex' => '#15dbed',
        'loadingDurationMs' => 1650,
        'loadingMediaUrl' => '',
        'youtubeHomeUrl' => 'https://music.youtube.com',
        'latestVersion' => '1.0.0',
        'updateDownloadUrl' => '',
        'updateNotes' => '',
        'hiddenSkinIds' => [],
        'skins' => [],
        'hiddenWallpaperIds' => [],
        'wallpapers' => [],
        'clients' => [],
        'pinnedServers' => [],
        'remoteConfigUrl' => '',
    ];
    if (!is_file(CONFIG_FILE)) return $defaults;
    $raw = json_decode((string)file_get_contents(CONFIG_FILE), true);
    return is_array($raw) ? array_merge($defaults, $raw) : $defaults;
}

function sky_save_config(array $cfg): bool {
    $json = json_encode($cfg, JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
    return file_put_contents(CONFIG_FILE, $json, LOCK_EX) !== false;
}

function sky_hex(string $raw, string $fallback): string {
    $v = trim($raw);
    return preg_match('/^#[0-9a-fA-F]{6}$/', $v) ? strtolower($v) : $fallback;
}

function sky_auto_on_accent(string $hex): string {
    $h = ltrim($hex, '#');
    if (strlen($h) !== 6) return '#031f24';
    $r = hexdec(substr($h, 0, 2)) / 255;
    $g = hexdec(substr($h, 2, 2)) / 255;
    $b = hexdec(substr($h, 4, 2)) / 255;
    $lum = 0.2126 * $r + 0.7152 * $g + 0.0722 * $b;
    return $lum > 0.45 ? '#031f24' : '#ffffff';
}

function sky_safe_upload(string $field, array $allowedExts, array $allowedMimes, int $maxBytes, string $prefix): ?string {
    if (empty($_FILES[$field]) || !is_array($_FILES[$field])) return null;
    $f = $_FILES[$field];
    if (($f['error'] ?? UPLOAD_ERR_NO_FILE) === UPLOAD_ERR_NO_FILE) return null;
    if (($f['error'] ?? UPLOAD_ERR_OK) !== UPLOAD_ERR_OK) {
        throw new RuntimeException('Upload failed (error code ' . (int)$f['error'] . ').');
    }
    if (($f['size'] ?? 0) <= 0 || ($f['size'] ?? 0) > $maxBytes) {
        throw new RuntimeException('Uploaded file exceeds maximum allowed size (' . round($maxBytes / 1048576, 1) . ' MB).');
    }
    $orig = (string)($f['name'] ?? '');
    $ext = strtolower(pathinfo($orig, PATHINFO_EXTENSION));
    if (!in_array($ext, $allowedExts, true)) {
        throw new RuntimeException('Invalid file type .' . $ext . '. Allowed: ' . implode(', ', $allowedExts));
    }
    if (function_exists('finfo_open') && !empty($allowedMimes)) {
        $finfo = finfo_open(FILEINFO_MIME_TYPE);
        $mime = $finfo ? (string)finfo_file($finfo, $f['tmp_name']) : '';
        if ($finfo) finfo_close($finfo);
        if ($mime !== '' && !in_array($mime, $allowedMimes, true)) {
            throw new RuntimeException('File MIME type rejected: ' . $mime);
        }
    }
    $name = $prefix . '_' . bin2hex(random_bytes(8)) . '.' . $ext;
    $dest = UPLOADS_DIR . '/' . $name;
    if (!move_uploaded_file($f['tmp_name'], $dest)) {
        throw new RuntimeException('Could not save uploaded file. Check uploads/ folder permissions.');
    }
    return 'uploads/' . $name;
}

function sky_delete_local_upload(string $relPath): void {
    $clean = trim($relPath);
    if (strpos($clean, 'uploads/') !== 0) return;
    $file = UPLOADS_DIR . '/' . basename($clean);
    if (is_file($file)) @unlink($file);
}

function sky_preview_url(string $val): string {
    $v = trim($val);
    if ($v === '') return '';
    if (preg_match('#^https?://#i', $v)) return $v;
    if (strpos($v, 'uploads/') === 0) return $v;
    return '';
}

function sky_csrf(): string {
    if (empty($_SESSION['sky_csrf'])) $_SESSION['sky_csrf'] = bin2hex(random_bytes(24));
    return (string)$_SESSION['sky_csrf'];
}

function sky_check_csrf(): void {
    $token = (string)($_POST['csrf'] ?? '');
    if ($token === '' || !hash_equals(sky_csrf(), $token)) {
        throw new RuntimeException('Invalid security token. Refresh the page and try again.');
    }
}

$BUILTIN_SKINS = [
    'notch' => 'Notch (Online Default)',
    'jeb_' => 'jeb_ (Online Default)',
    'dinnerbone' => 'Dinnerbone (Online Default)',
    'technoblade' => 'Technoblade (Online Default)',
    'dream' => 'Dream (Online Default)',
    'ph1lza' => 'Ph1LzA (Online Default)',
    'grian' => 'Grian (Online Default)',
    'mumbo' => 'Mumbo (Online Default)',
    'alex' => 'Alex (Online Default)',
    'default' => 'Default Steve (Offline)',
    'neon_blue' => 'Neon Blue (Offline)',
    'shadow' => 'Shadow (Offline)',
    'creeper_hoodie' => 'Creeper Hoodie (Offline)',
    'nether_warrior' => 'Nether Warrior (Offline)',
    'ender_knight' => 'Ender Knight (Offline)',
    'astrix' => 'Astrix (Offline)',
    'pastel_dream' => 'Pastel Dream (Offline)',
];

$BUILTIN_WALLPAPERS = [
    'wp_01_lush_caves' => 'Lush Glowberry Cave',
    'wp_02_cherry_blossom' => 'Cherry Blossom Grove',
    'wp_03_sunset_river' => 'Golden Sunset River',
    'wp_04_crystal_river' => 'Crystal River Forest',
    'wp_05_nether_fortress' => 'Nether Lava Cavern',
    'wp_06_the_end' => 'The End Obsidian Pillars',
    'wp_07_ocean_arch' => 'Sunlight Ocean Arch',
    'wp_08_moonlit_lake' => 'Moonlit Birch Lake',
    'wp_09_flower_meadow' => 'Sunrise Flower Meadow',
    'wp_10_spruce_mist' => 'Spruce Lake Morning Mist',
    'wp_11_cherry_bee' => 'Honeybee Cherry Canopy',
    'wp_12_snowy_valley' => 'Snowy Peaks & Cherry Valley',
    'wp_13_frozen_glacier' => 'Frozen Glacier Ridge',
    'wp_14_cozy_village' => 'Cozy Plains Village',
    'wp_15_end_portal' => 'End Portal Starfield',
    'wp_16_ocean_monument' => 'Deep Ocean Monument',
    'wp_17_night_clouds' => 'Starry Night River',
    'wp_18_crater_harbor' => 'Cherry Crater Village',
    'wp_19_sinkhole_falls' => 'Lush Sinkhole Waterfall',
    'wp_20_sakura_sunbeams' => 'Sakura Sunbeams',
    'wp_21_crimson_forest' => 'Crimson Forest Embers',
    'wp_22_amethyst_geode' => 'Amethyst Geode Lake',
    'wp_23_bamboo_dawn' => 'Bamboo Sunrise',
    'wp_24_badlands_canyon' => 'Badlands Canyon River',
    'wp_25_deep_dark' => 'Deep Dark Sculk City',
    'aerix_twilight' => 'Aerix Twilight',
];

$auth = sky_load_auth();
$flash = '';
$flashType = 'ok';
$loggedIn = !empty($_SESSION['sky_admin_user']);
$tab = (string)($_GET['tab'] ?? 'branding');
$validTabs = ['branding', 'discord', 'skins', 'wallpapers', 'loading', 'clients', 'servers', 'music', 'security'];
if (!in_array($tab, $validTabs, true)) $tab = 'branding';

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'POST') {
    $action = (string)($_POST['action'] ?? '');
    if ($action === 'login') {
        $u = trim((string)($_POST['username'] ?? ''));
        $p = (string)($_POST['password'] ?? '');
        if ($u === ($auth['username'] ?? 'admin') && !empty($auth['password_hash']) && password_verify($p, (string)$auth['password_hash'])) {
            session_regenerate_id(true);
            $_SESSION['sky_admin_user'] = $u;
            $loggedIn = true;
            $flash = 'Logged in successfully!';
        } else {
            $flash = 'Wrong username or password.';
            $flashType = 'err';
        }
    } elseif ($action === 'logout') {
        $_SESSION = [];
        session_destroy();
        header('Location: admin.php');
        exit;
    } elseif ($loggedIn) {
        try {
            sky_check_csrf();
            $cfg = sky_load_config();
            $tab = in_array((string)($_POST['tab'] ?? $tab), $validTabs, true) ? (string)($_POST['tab'] ?? $tab) : $tab;

            if ($action === 'save_branding') {
                $cfg['launcherName'] = trim((string)($_POST['launcherName'] ?? 'SKY LAUNCHER')) ?: 'SKY LAUNCHER';
                $cfg['shortName'] = trim((string)($_POST['shortName'] ?? 'SKY')) ?: 'SKY';
                $cfg['clientName'] = trim((string)($_POST['clientName'] ?? 'SKY Client')) ?: 'SKY Client';
                $cfg['tagline'] = trim((string)($_POST['tagline'] ?? ''));
                $cfg['ownerName'] = trim((string)($_POST['ownerName'] ?? ''));
                $cfg['ownerRole'] = trim((string)($_POST['ownerRole'] ?? 'Developer / Owner'));
                $cfg['coOwnerName'] = trim((string)($_POST['coOwnerName'] ?? ''));
                $cfg['coOwnerRole'] = trim((string)($_POST['coOwnerRole'] ?? 'Co-owner'));
                $primary = sky_hex((string)($_POST['primaryAccentHex'] ?? '#15dbed'), '#15dbed');
                $cfg['primaryAccentHex'] = $primary;
                $cfg['secondaryAccentHex'] = sky_hex((string)($_POST['secondaryAccentHex'] ?? '#7deeff'), '#7deeff');
                $cfg['onAccentHex'] = sky_auto_on_accent($primary);
                $cfg['websiteUrl'] = trim((string)($_POST['websiteUrl'] ?? ''));
                $cfg['discordInviteUrl'] = trim((string)($_POST['discordInviteUrl'] ?? ''));
                $cfg['announcementEnabled'] = !empty($_POST['announcementEnabled']);
                $cfg['announcementText'] = trim((string)($_POST['announcementText'] ?? ''));
                $cfg['announcementUrl'] = trim((string)($_POST['announcementUrl'] ?? ''));
                sky_save_config($cfg);
                $flash = 'Branding & colors saved! All launchers will sync automatically.';
            } elseif ($action === 'save_discord') {
                $cfg['discordEnabled'] = !empty($_POST['discordEnabled']);
                $cfg['discordAppId'] = preg_replace('/\D/', '', (string)($_POST['discordAppId'] ?? '1587471556597121157'));
                $cfg['discordUseCustomIdInGame'] = !empty($_POST['discordUseCustomIdInGame']);
                $cfg['discordClickableLinks'] = !empty($_POST['discordClickableLinks']);
                $cfg['discordLargeText'] = trim((string)($_POST['discordLargeText'] ?? 'SKY LAUNCHER'));
                $cfg['discordLauncherDetails'] = trim((string)($_POST['discordLauncherDetails'] ?? 'In the launcher'));
                $cfg['discordButton1Label'] = trim((string)($_POST['discordButton1Label'] ?? ''));
                $cfg['discordButton1Url'] = trim((string)($_POST['discordButton1Url'] ?? ''));
                $cfg['discordButton2Label'] = trim((string)($_POST['discordButton2Label'] ?? ''));
                $cfg['discordButton2Url'] = trim((string)($_POST['discordButton2Url'] ?? ''));
                $cfg['discordLargeImage'] = trim((string)($_POST['discordLargeImage'] ?? ''));
                $cfg['discordSmallImage'] = trim((string)($_POST['discordSmallImage'] ?? ''));
                $imgMime = ['image/png', 'image/jpeg', 'image/webp', 'image/gif'];
                if ($up = sky_safe_upload('discordLargeUpload', ['png', 'jpg', 'jpeg', 'webp', 'gif'], $imgMime, 4 * 1048576, 'discord_logo')) {
                    $cfg['discordLargeImage'] = $up;
                }
                if ($up2 = sky_safe_upload('discordSmallUpload', ['png', 'jpg', 'jpeg', 'webp', 'gif'], $imgMime, 2 * 1048576, 'discord_small')) {
                    $cfg['discordSmallImage'] = $up2;
                }
                sky_save_config($cfg);
                $flash = 'Discord Rich Presence settings saved for all players!';
            } elseif ($action === 'add_skin') {
                $name = trim((string)($_POST['skinName'] ?? ''));
                $model = (string)($_POST['modelType'] ?? 'Classic') === 'Slim' ? 'Slim' : 'Classic';
                $mcUser = preg_replace('/[^A-Za-z0-9_]/', '', (string)($_POST['mcUsername'] ?? ''));
                $skinUrl = trim((string)($_POST['skinUrl'] ?? ''));
                $avatarUrl = trim((string)($_POST['avatarUrl'] ?? ''));
                $uploaded = sky_safe_upload('skinFile', ['png'], ['image/png'], 2 * 1048576, 'skin');
                if ($uploaded) {
                    $skinUrl = $uploaded;
                    $avatarUrl = $uploaded;
                } elseif ($mcUser !== '' && $skinUrl === '') {
                    $skinUrl = "https://mc-heads.net/skin/$mcUser";
                    $avatarUrl = "https://mc-heads.net/avatar/$mcUser/64";
                    if ($name === '') $name = $mcUser;
                }
                if ($name === '' || $skinUrl === '') throw new RuntimeException('Provide a skin name and PNG upload, MC username, or URL.');
                $cfg['skins'][] = [
                    'id' => 'sk_' . bin2hex(random_bytes(5)),
                    'name' => mb_substr($name, 0, 40),
                    'modelType' => $model,
                    'isSlim' => $model === 'Slim',
                    'avatarUrl' => $avatarUrl !== '' ? $avatarUrl : $skinUrl,
                    'skinUrl' => $skinUrl,
                ];
                sky_save_config($cfg);
                $flash = "Skin '$name' added!";
            } elseif ($action === 'delete_skin') {
                $id = (string)($_POST['skinId'] ?? '');
                $next = [];
                foreach ($cfg['skins'] as $s) {
                    if (($s['id'] ?? '') === $id) {
                        sky_delete_local_upload((string)($s['skinUrl'] ?? ''));
                        sky_delete_local_upload((string)($s['avatarUrl'] ?? ''));
                        continue;
                    }
                    $next[] = $s;
                }
                $cfg['skins'] = $next;
                sky_save_config($cfg);
                $flash = 'Custom skin removed.';
            } elseif ($action === 'save_hidden_skins') {
                $hidden = [];
                $posted = $_POST['hiddenSkins'] ?? [];
                if (is_array($posted)) {
                    foreach ($posted as $k) {
                        $k = trim((string)$k);
                        if (isset($BUILTIN_SKINS[$k])) $hidden[] = $k;
                    }
                }
                $cfg['hiddenSkinIds'] = array_values(array_unique($hidden));
                sky_save_config($cfg);
                $flash = 'Built-in skins visibility updated!';
            } elseif ($action === 'add_wallpaper') {
                $title = trim((string)($_POST['wpTitle'] ?? ''));
                $subtitle = trim((string)($_POST['wpSubtitle'] ?? 'Official Wallpaper')) ?: 'Official Wallpaper';
                $wpAccent = sky_hex((string)($_POST['wpAccentHex'] ?? '#15dbed'), '#15dbed');
                $imgUrl = trim((string)($_POST['wpImageUrl'] ?? ''));
                $imgMime = ['image/png', 'image/jpeg', 'image/webp'];
                if ($up = sky_safe_upload('wpFile', ['png', 'jpg', 'jpeg', 'webp'], $imgMime, 8 * 1048576, 'wallpaper')) {
                    $imgUrl = $up;
                }
                if ($title === '' || $imgUrl === '') throw new RuntimeException('Provide a wallpaper title and upload an image or paste an https:// URL.');
                $cfg['wallpapers'][] = [
                    'id' => 'wp_' . bin2hex(random_bytes(5)),
                    'title' => mb_substr($title, 0, 64),
                    'subtitle' => mb_substr($subtitle, 0, 80),
                    'imageUrl' => $imgUrl,
                    'accentHex' => $wpAccent,
                ];
                sky_save_config($cfg);
                $flash = "Wallpaper '$title' added!";
            } elseif ($action === 'delete_wallpaper') {
                $id = (string)($_POST['wpId'] ?? '');
                $next = [];
                foreach ($cfg['wallpapers'] as $wp) {
                    if (($wp['id'] ?? '') === $id) {
                        sky_delete_local_upload((string)($wp['imageUrl'] ?? ''));
                        continue;
                    }
                    $next[] = $wp;
                }
                $cfg['wallpapers'] = $next;
                sky_save_config($cfg);
                $flash = 'Custom wallpaper removed.';
            } elseif ($action === 'save_hidden_wallpapers') {
                $hidden = [];
                $posted = $_POST['hiddenWallpapers'] ?? [];
                if (is_array($posted)) {
                    foreach ($posted as $k) {
                        $k = trim((string)$k);
                        if (isset($BUILTIN_WALLPAPERS[$k])) $hidden[] = $k;
                    }
                }
                $cfg['hiddenWallpaperIds'] = array_values(array_unique($hidden));
                sky_save_config($cfg);
                $flash = 'Built-in wallpapers visibility updated!';
            } elseif ($action === 'save_loading') {
                $allowedStyles = ['glow_pulse', 'ripple_rings', 'bounce_logo', 'minimal_bar', 'image', 'video'];
                $style = (string)($_POST['loadingStyle'] ?? 'glow_pulse');
                $cfg['loadingStyle'] = in_array($style, $allowedStyles, true) ? $style : 'glow_pulse';
                $cfg['loadingTitle'] = trim((string)($_POST['loadingTitle'] ?? 'SKY LAUNCHER'));
                $cfg['loadingSubtitle'] = trim((string)($_POST['loadingSubtitle'] ?? ''));
                $cfg['loadingBgHex'] = sky_hex((string)($_POST['loadingBgHex'] ?? '#000000'), '#000000');
                $cfg['loadingAccentHex'] = sky_hex((string)($_POST['loadingAccentHex'] ?? '#15dbed'), '#15dbed');
                $cfg['loadingDurationMs'] = max(700, min(8000, (int)($_POST['loadingDurationMs'] ?? 1650)));
                $cfg['loadingMediaUrl'] = trim((string)($_POST['loadingMediaUrl'] ?? ''));
                $mediaMime = ['image/png', 'image/jpeg', 'image/webp', 'image/gif', 'video/mp4', 'video/webm'];
                if ($up = sky_safe_upload('loadingMediaFile', ['png', 'jpg', 'jpeg', 'webp', 'gif', 'mp4', 'webm'], $mediaMime, 15 * 1048576, 'splash')) {
                    $cfg['loadingMediaUrl'] = $up;
                }
                sky_save_config($cfg);
                $flash = 'Loading / splash animation saved!';
            } elseif ($action === 'add_client') {
                $name = trim((string)($_POST['clientName'] ?? ''));
                $desc = trim((string)($_POST['clientDesc'] ?? ''));
                $mcVer = trim((string)($_POST['clientMcVersion'] ?? ''));
                $loader = trim((string)($_POST['clientLoader'] ?? 'Fabric')) ?: 'Fabric';
                $iconUrl = trim((string)($_POST['clientIconUrl'] ?? ''));
                $dlUrl = trim((string)($_POST['clientDownloadUrl'] ?? ''));
                if ($upIcon = sky_safe_upload('clientIconFile', ['png', 'jpg', 'jpeg', 'webp'], ['image/png', 'image/jpeg', 'image/webp'], 3 * 1048576, 'cicon')) {
                    $iconUrl = $upIcon;
                }
                if ($upZip = sky_safe_upload('clientArchiveFile', ['zip', 'mrpack'], ['application/zip', 'application/x-zip-compressed', 'application/octet-stream'], 120 * 1048576, 'client')) {
                    $dlUrl = $upZip;
                }
                if ($name === '' || $dlUrl === '') throw new RuntimeException('Provide a client name and a .zip/.mrpack upload or download URL.');
                $cfg['clients'][] = [
                    'id' => 'cl_' . bin2hex(random_bytes(5)),
                    'name' => mb_substr($name, 0, 64),
                    'description' => mb_substr($desc, 0, 240),
                    'mcVersion' => mb_substr($mcVer, 0, 24),
                    'loader' => mb_substr($loader, 0, 24),
                    'iconUrl' => $iconUrl,
                    'downloadUrl' => $dlUrl,
                    'enabled' => true,
                ];
                sky_save_config($cfg);
                $flash = "Client '$name' added!";
            } elseif ($action === 'delete_client') {
                $id = (string)($_POST['clientId'] ?? '');
                $next = [];
                foreach ($cfg['clients'] as $c) {
                    if (($c['id'] ?? '') === $id) {
                        sky_delete_local_upload((string)($c['iconUrl'] ?? ''));
                        sky_delete_local_upload((string)($c['downloadUrl'] ?? ''));
                        continue;
                    }
                    $next[] = $c;
                }
                $cfg['clients'] = $next;
                sky_save_config($cfg);
                $flash = 'Client removed.';
            } elseif ($action === 'toggle_client') {
                $id = (string)($_POST['clientId'] ?? '');
                foreach ($cfg['clients'] as &$c) {
                    if (($c['id'] ?? '') === $id) $c['enabled'] = empty($c['enabled']);
                }
                unset($c);
                sky_save_config($cfg);
                $flash = 'Client status updated.';
            } elseif ($action === 'add_server') {
                $name = trim((string)($_POST['serverName'] ?? ''));
                $address = trim((string)($_POST['serverAddress'] ?? ''));
                if ($address === '') throw new RuntimeException('Enter a valid Minecraft Java server IP or hostname.');
                $cfg['pinnedServers'][] = [
                    'name' => mb_substr($name ?: $address, 0, 80),
                    'address' => mb_substr($address, 0, 300),
                    'pinned' => !empty($_POST['serverPinned']),
                ];
                sky_save_config($cfg);
                $flash = "Server '$address' added! Pinned servers appear #1 on top in Minecraft Multiplayer.";
            } elseif ($action === 'delete_server') {
                $idx = (int)($_POST['serverIndex'] ?? -1);
                if (isset($cfg['pinnedServers'][$idx])) {
                    array_splice($cfg['pinnedServers'], $idx, 1);
                    sky_save_config($cfg);
                    $flash = 'Server removed.';
                }
            } elseif ($action === 'move_server_top') {
                $idx = (int)($_POST['serverIndex'] ?? -1);
                if ($idx > 0 && isset($cfg['pinnedServers'][$idx])) {
                    $item = $cfg['pinnedServers'][$idx];
                    $item['pinned'] = true;
                    array_splice($cfg['pinnedServers'], $idx, 1);
                    array_unshift($cfg['pinnedServers'], $item);
                    sky_save_config($cfg);
                    $flash = 'Server moved to #1 top position!';
                }
            } elseif ($action === 'toggle_server_pin') {
                $idx = (int)($_POST['serverIndex'] ?? -1);
                if (isset($cfg['pinnedServers'][$idx])) {
                    $cfg['pinnedServers'][$idx]['pinned'] = empty($cfg['pinnedServers'][$idx]['pinned']);
                    sky_save_config($cfg);
                    $flash = 'Server pin toggled.';
                }
            } elseif ($action === 'save_music_updates') {
                $cfg['youtubeHomeUrl'] = trim((string)($_POST['youtubeHomeUrl'] ?? 'https://music.youtube.com')) ?: 'https://music.youtube.com';
                $cfg['githubRepo'] = trim((string)($_POST['githubRepo'] ?? 'marufjod/SKY-Launcher'));
                $cfg['latestVersion'] = trim((string)($_POST['latestVersion'] ?? '1.0.0')) ?: '1.0.0';
                $cfg['updateDownloadUrl'] = trim((string)($_POST['updateDownloadUrl'] ?? ''));
                $cfg['updateNotes'] = trim((string)($_POST['updateNotes'] ?? ''));
                if ($upApk = sky_safe_upload('updateApkFile', ['apk'], ['application/vnd.android.package-archive', 'application/octet-stream', 'application/zip'], 180 * 1048576, 'sky_release')) {
                    $cfg['updateDownloadUrl'] = $upApk;
                }
                sky_save_config($cfg);
                $flash = 'Music & update settings saved!';
            } elseif ($action === 'change_password') {
                $cur = (string)($_POST['currentPassword'] ?? '');
                $newUser = trim((string)($_POST['newUsername'] ?? 'admin')) ?: 'admin';
                $newPw = (string)($_POST['newPassword'] ?? '');
                if (!password_verify($cur, (string)$auth['password_hash'])) {
                    throw new RuntimeException('Current password is incorrect.');
                }
                if (strlen($newPw) < 8) {
                    throw new RuntimeException('New password must be at least 8 characters.');
                }
                $auth = [
                    'username' => $newUser,
                    'password_hash' => password_hash($newPw, PASSWORD_DEFAULT),
                    'is_default' => false,
                ];
                sky_save_auth($auth);
                $_SESSION['sky_admin_user'] = $newUser;
                $flash = 'Admin credentials updated!';
            } elseif ($action === 'import_json') {
                $rawJson = (string)($_POST['importJson'] ?? '');
                $parsed = json_decode($rawJson, true);
                if (!is_array($parsed)) throw new RuntimeException('Invalid JSON format.');
                sky_save_config(array_merge(sky_load_config(), $parsed));
                $flash = 'Configuration JSON imported!';
            }
        } catch (Throwable $ex) {
            $flash = $ex->getMessage();
            $flashType = 'err';
        }
    }
}

$cfg = sky_load_config();
$apiUrl = sky_base_url() . '/api.php';
$accent = sky_hex((string)($cfg['primaryAccentHex'] ?? '#15dbed'), '#15dbed');
$onAccent = sky_auto_on_accent($accent);
?>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><?= e((string)$cfg['launcherName']) ?> — Admin Panel</title>
  <style>
    :root { --accent: <?= e($accent) ?>; --on: <?= e($onAccent) ?>; --bg: #060b10; --panel: #0e1621; --panel2: #131e2c; --line: rgba(255,255,255,.1); --text: #edf6fb; --muted: #8ca4b8; --danger: #ff5b6e; }
    * { box-sizing: border-box; }
    body { margin: 0; font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif; background: var(--bg); color: var(--text); }
    .login-wrap { min-height: 100vh; display: grid; place-items: center; padding: 20px; background: radial-gradient(circle at top, color-mix(in srgb, var(--accent) 18%, transparent), transparent 50%); }
    .login-card { width: 100%; max-width: 390px; background: var(--panel); border: 1px solid var(--line); border-radius: 18px; padding: 28px; }
    .topbar { background: var(--panel); border-bottom: 1px solid var(--line); padding: 14px 18px; display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px; position: sticky; top: 0; z-index: 20; }
    .brand { display: flex; align-items: center; gap: 10px; font-weight: 800; }
    .dot { width: 11px; height: 11px; border-radius: 50%; background: var(--accent); box-shadow: 0 0 12px var(--accent); }
    .api-box { display: flex; align-items: center; gap: 8px; background: var(--bg); border: 1px solid var(--line); border-radius: 10px; padding: 5px 10px; font-size: 12px; color: var(--accent); max-width: 100%; overflow: hidden; }
    .api-box code { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    .wrap { max-width: 1120px; margin: 0 auto; padding: 18px 14px 60px; }
    .tabs { display: flex; flex-wrap: wrap; gap: 7px; margin-bottom: 16px; }
    .tabs a { text-decoration: none; color: var(--muted); background: var(--panel); border: 1px solid var(--line); padding: 9px 14px; border-radius: 10px; font-size: 13px; font-weight: 700; }
    .tabs a.active { background: var(--accent); color: var(--on); border-color: var(--accent); }
    .flash { padding: 12px 14px; border-radius: 12px; margin-bottom: 14px; font-size: 13px; font-weight: 600; background: rgba(21,219,237,.12); border: 1px solid var(--accent); color: var(--text); }
    .flash.err { background: rgba(255,91,110,.14); border-color: var(--danger); }
    .warn { padding: 10px 14px; border-radius: 12px; margin-bottom: 14px; font-size: 13px; background: rgba(245,158,11,.15); border: 1px solid #f59e0b; color: #fde68a; }
    .card { background: var(--panel); border: 1px solid var(--line); border-radius: 16px; padding: 18px; margin-bottom: 16px; }
    .card h2 { margin: 0 0 12px; font-size: 16px; }
    .grid2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 12px; }
    .grid3 { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: 10px; }
    label { display: block; font-size: 12px; color: var(--muted); margin-bottom: 5px; font-weight: 600; }
    input[type=text], input[type=url], input[type=number], input[type=password], select, textarea { width: 100%; padding: 10px 12px; border-radius: 10px; border: 1px solid var(--line); background: var(--bg); color: var(--text); font-size: 14px; }
    input[type=color] { width: 100%; height: 42px; padding: 3px; border-radius: 10px; border: 1px solid var(--line); background: var(--bg); }
    input[type=file] { width: 100%; font-size: 12px; color: var(--muted); }
    textarea { min-height: 90px; resize: vertical; }
    .check { display: flex; align-items: center; gap: 9px; padding: 10px 12px; background: var(--panel2); border-radius: 10px; border: 1px solid var(--line); cursor: pointer; font-size: 13px; font-weight: 600; color: var(--text); }
    .check input { width: 17px; height: 17px; accent-color: var(--accent); }
    .btn { border: none; border-radius: 10px; padding: 10px 16px; font-weight: 800; cursor: pointer; font-size: 13px; background: var(--accent); color: var(--on); text-decoration: none; display: inline-flex; align-items: center; gap: 6px; }
    .btn-ghost { background: var(--panel2); color: var(--text); border: 1px solid var(--line); }
    .btn-danger { background: rgba(255,91,110,.18); color: #ff8e9b; border: 1px solid rgba(255,91,110,.5); }
    .btn-sm { padding: 6px 10px; font-size: 12px; border-radius: 8px; }
    .item { background: var(--panel2); border: 1px solid var(--line); border-radius: 12px; padding: 12px; display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap; }
    .item img.thumb { width: 46px; height: 46px; border-radius: 10px; object-fit: cover; background: #000; border: 1px solid var(--line); }
    .item img.wpthumb { width: 92px; height: 52px; border-radius: 8px; object-fit: cover; background: #000; border: 1px solid var(--line); }
    .discord-preview { background: #1e1f22; border-radius: 12px; padding: 14px; border: 1px solid rgba(255,255,255,.08); max-width: 380px; }
    .discord-preview .dp-row { display: flex; gap: 12px; align-items: center; }
    .discord-preview img { width: 64px; height: 64px; border-radius: 10px; object-fit: cover; background: #000; }
    .muted { color: var(--muted); font-size: 12px; }
    .pill { font-size: 10px; font-weight: 800; padding: 2px 8px; border-radius: 999px; background: color-mix(in srgb, var(--accent) 20%, transparent); color: var(--accent); }
    .row { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; }
  </style>
</head>
<body>
<?php if (!$loggedIn): ?>
  <div class="login-wrap">
    <form class="login-card" method="post">
      <input type="hidden" name="action" value="login">
      <div class="brand" style="font-size:20px;margin-bottom:6px;"><span class="dot"></span> <?= e((string)$cfg['launcherName']) ?></div>
      <p class="muted" style="margin:0 0 18px;">Web Admin Panel — control Discord, skins, wallpapers, clients, splash &amp; pinned servers.</p>
      <?php if ($flash): ?><div class="flash <?= $flashType === 'err' ? 'err' : '' ?>"><?= e($flash) ?></div><?php endif; ?>
      <div style="margin-bottom:12px;"><label>Username</label><input type="text" name="username" required autocomplete="username"></div>
      <div style="margin-bottom:18px;"><label>Password</label><input type="password" name="password" required autocomplete="current-password"></div>
      <button class="btn" style="width:100%;justify-content:center;" type="submit">Sign In</button>
      <p class="muted" style="margin:14px 0 0;text-align:center;">Default: <code>admin</code> / <code>SkyAdmin@2026</code> (change right after login)</p>
    </form>
  </div>
<?php else: ?>
  <div class="topbar">
    <div class="brand"><span class="dot"></span> <?= e((string)$cfg['launcherName']) ?> <span class="pill">ADMIN</span></div>
    <div class="row">
      <div class="api-box"><span>API:</span><code id="apiUrl"><?= e($apiUrl) ?></code><button type="button" class="btn btn-sm btn-ghost" onclick="navigator.clipboard?.writeText(document.getElementById('apiUrl').textContent);this.textContent='Copied';setTimeout(()=>this.textContent='Copy',1200)">Copy</button></div>
      <a class="btn btn-ghost btn-sm" href="index.php" target="_blank">Website</a>
      <form method="post" style="margin:0;"><input type="hidden" name="action" value="logout"><button class="btn btn-danger btn-sm" type="submit">Logout</button></form>
    </div>
  </div>

  <div class="wrap">
    <?php if (!empty($auth['is_default'])): ?>
      <div class="warn">Security warning: You are still using the default password (<code>SkyAdmin@2026</code>). Change it immediately in the <strong>Security &amp; Backup</strong> tab.</div>
    <?php endif; ?>
    <?php if ($flash): ?><div class="flash <?= $flashType === 'err' ? 'err' : '' ?>"><?= e($flash) ?></div><?php endif; ?>

    <nav class="tabs">
      <?php
      $tabLabels = [
        'branding' => 'Branding & Colors',
        'discord' => 'Discord RPC',
        'skins' => 'Skins',
        'wallpapers' => 'Wallpapers',
        'loading' => 'Loading Screen',
        'clients' => 'Clients',
        'servers' => 'Pinned Servers',
        'music' => 'Music & Updates',
        'security' => 'Security & Backup',
      ];
      foreach ($tabLabels as $k => $lbl): ?>
        <a href="?tab=<?= e($k) ?>" class="<?= $tab === $k ? 'active' : '' ?>"><?= e($lbl) ?></a>
      <?php endforeach; ?>
    </nav>

    <?php if ($tab === 'branding'): ?>
      <form class="card" method="post">
        <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
        <input type="hidden" name="action" value="save_branding">
        <input type="hidden" name="tab" value="branding">
        <h2>Branding, Theme Colors &amp; Banner</h2>
        <div class="grid2">
          <div><label>Launcher Name</label><input type="text" name="launcherName" value="<?= e((string)$cfg['launcherName']) ?>"></div>
          <div><label>Short Name</label><input type="text" name="shortName" value="<?= e((string)$cfg['shortName']) ?>"></div>
          <div><label>Client Name</label><input type="text" name="clientName" value="<?= e((string)$cfg['clientName']) ?>"></div>
          <div><label>Tagline</label><input type="text" name="tagline" value="<?= e((string)$cfg['tagline']) ?>"></div>
          <div><label>Primary Accent Color</label><input type="color" name="primaryAccentHex" value="<?= e($accent) ?>"></div>
          <div><label>Secondary Accent Color</label><input type="color" name="secondaryAccentHex" value="<?= e(sky_hex((string)$cfg['secondaryAccentHex'], '#7deeff')) ?>"></div>
          <div><label>Owner Name</label><input type="text" name="ownerName" value="<?= e((string)$cfg['ownerName']) ?>"></div>
          <div><label>Owner Role</label><input type="text" name="ownerRole" value="<?= e((string)$cfg['ownerRole']) ?>"></div>
          <div><label>Co-Owner Name (optional)</label><input type="text" name="coOwnerName" value="<?= e((string)$cfg['coOwnerName']) ?>"></div>
          <div><label>Co-Owner Role</label><input type="text" name="coOwnerRole" value="<?= e((string)$cfg['coOwnerRole']) ?>"></div>
          <div><label>Website URL</label><input type="url" name="websiteUrl" value="<?= e((string)$cfg['websiteUrl']) ?>" placeholder="https://yourdomain.com"></div>
          <div><label>Discord Invite URL</label><input type="url" name="discordInviteUrl" value="<?= e((string)$cfg['discordInviteUrl']) ?>" placeholder="https://discord.gg/..."></div>
        </div>
        <div style="margin-top:14px;">
          <label class="check"><input type="checkbox" name="announcementEnabled" value="1" <?= !empty($cfg['announcementEnabled']) ? 'checked' : '' ?>> Show Announcement Banner inside Launcher &amp; Website</label>
        </div>
        <div class="grid2" style="margin-top:10px;">
          <div><label>Announcement Text</label><input type="text" name="announcementText" value="<?= e((string)$cfg['announcementText']) ?>"></div>
          <div><label>Announcement Link (optional)</label><input type="url" name="announcementUrl" value="<?= e((string)$cfg['announcementUrl']) ?>"></div>
        </div>
        <div style="margin-top:16px;"><button class="btn" type="submit">Save &amp; Sync to Everyone</button></div>
      </form>

    <?php elseif ($tab === 'discord'): ?>
      <form class="card" method="post" enctype="multipart/form-data">
        <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
        <input type="hidden" name="action" value="save_discord">
        <input type="hidden" name="tab" value="discord">
        <h2>Discord Rich Presence (Admin-Only Control)</h2>
        <p class="muted" style="margin:0 0 12px;">Players cannot turn this on/off inside the app — everything here controls every player's Discord Playing card.</p>
        <div class="discord-preview" style="margin-bottom:14px;">
          <div class="muted" style="font-weight:800;letter-spacing:.04em;margin-bottom:8px;">PLAYING A GAME</div>
          <div class="dp-row">
            <img src="<?= e(sky_preview_url((string)$cfg['discordLargeImage'])) ?>" alt="Logo" onerror="this.style.opacity=.2">
            <div>
              <div style="font-weight:800;"><?= e((string)$cfg['launcherName']) ?></div>
              <div class="muted"><?= e((string)$cfg['discordLauncherDetails']) ?></div>
              <div class="muted" style="color:#43b581;">00:42 elapsed</div>
            </div>
          </div>
        </div>
        <div class="grid2" style="margin-bottom:12px;">
          <label class="check"><input type="checkbox" name="discordEnabled" value="1" <?= !empty($cfg['discordEnabled']) ? 'checked' : '' ?>> Enable Discord Rich Presence</label>
          <label class="check"><input type="checkbox" name="discordUseCustomIdInGame" value="1" <?= !empty($cfg['discordUseCustomIdInGame']) ? 'checked' : '' ?>> Show <?= e((string)$cfg['launcherName']) ?> in-game too</label>
          <label class="check"><input type="checkbox" name="discordClickableLinks" value="1" <?= !empty($cfg['discordClickableLinks']) ? 'checked' : '' ?>> Enable clickable buttons &amp; links</label>
        </div>
        <div class="grid2">
          <div><label>Discord Application ID</label><input type="text" name="discordAppId" value="<?= e((string)$cfg['discordAppId']) ?>"></div>
          <div><label>Launcher Details Text</label><input type="text" name="discordLauncherDetails" value="<?= e((string)$cfg['discordLauncherDetails']) ?>"></div>
          <div><label>Large Image URL (direct HTTPS PNG)</label><input type="text" name="discordLargeImage" value="<?= e((string)$cfg['discordLargeImage']) ?>"></div>
          <div><label>Or Upload New Discord Logo PNG</label><input type="file" name="discordLargeUpload" accept=".png,.jpg,.jpeg,.webp,.gif"></div>
          <div><label>Small Badge URL (optional)</label><input type="text" name="discordSmallImage" value="<?= e((string)$cfg['discordSmallImage']) ?>"></div>
          <div><label>Or Upload Small Badge Image</label><input type="file" name="discordSmallUpload" accept=".png,.jpg,.jpeg,.webp,.gif"></div>
          <div><label>Logo Hover Text</label><input type="text" name="discordLargeText" value="<?= e((string)$cfg['discordLargeText']) ?>"></div>
          <div></div>
          <div><label>Button 1 Label</label><input type="text" name="discordButton1Label" value="<?= e((string)$cfg['discordButton1Label']) ?>"></div>
          <div><label>Button 1 URL</label><input type="url" name="discordButton1Url" value="<?= e((string)$cfg['discordButton1Url']) ?>"></div>
          <div><label>Button 2 Label</label><input type="text" name="discordButton2Label" value="<?= e((string)$cfg['discordButton2Label']) ?>"></div>
          <div><label>Button 2 URL</label><input type="url" name="discordButton2Url" value="<?= e((string)$cfg['discordButton2Url']) ?>"></div>
        </div>
        <div style="margin-top:16px;"><button class="btn" type="submit">Save Discord Settings</button></div>
      </form>

    <?php elseif ($tab === 'skins'): ?>
      <form class="card" method="post" enctype="multipart/form-data">
        <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
        <input type="hidden" name="action" value="add_skin">
        <input type="hidden" name="tab" value="skins">
        <h2>Add Custom Skin</h2>
        <div class="grid2">
          <div><label>Skin Display Name</label><input type="text" name="skinName" placeholder="Sky Knight"></div>
          <div><label>Model Type</label><select name="modelType"><option value="Classic">Classic (Wide)</option><option value="Slim">Slim (Alex)</option></select></div>
          <div><label>Upload Skin .PNG</label><input type="file" name="skinFile" accept=".png"></div>
          <div><label>Or Minecraft Username (auto fetch)</label><input type="text" name="mcUsername" placeholder="Technoblade"></div>
          <div><label>Or Direct Skin PNG URL</label><input type="url" name="skinUrl" placeholder="https://..."></div>
          <div><label>Custom Avatar URL (optional)</label><input type="url" name="avatarUrl"></div>
        </div>
        <div style="margin-top:14px;"><button class="btn" type="submit">Add Skin</button></div>
      </form>

      <div class="card">
        <h2>Added Skins (<?= count($cfg['skins']) ?>)</h2>
        <?php if (empty($cfg['skins'])): ?><p class="muted">No custom skins added yet.</p><?php else: ?>
          <div style="display:flex;flex-direction:column;gap:8px;">
            <?php foreach ($cfg['skins'] as $s): ?>
              <div class="item">
                <div class="row">
                  <img class="thumb" src="<?= e(sky_preview_url((string)($s['avatarUrl'] ?? $s['skinUrl'] ?? ''))) ?>" alt="">
                  <div><strong><?= e((string)$s['name']) ?></strong><div class="muted"><?= e((string)($s['modelType'] ?? 'Classic')) ?></div></div>
                </div>
                <form method="post"><input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>"><input type="hidden" name="action" value="delete_skin"><input type="hidden" name="tab" value="skins"><input type="hidden" name="skinId" value="<?= e((string)$s['id']) ?>"><button class="btn btn-danger btn-sm" type="submit">Remove</button></form>
              </div>
            <?php endforeach; ?>
          </div>
        <?php endif; ?>
      </div>

      <form class="card" method="post">
        <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
        <input type="hidden" name="action" value="save_hidden_skins">
        <input type="hidden" name="tab" value="skins">
        <h2>Hide Built-In Skins (Check to Hide)</h2>
        <div class="grid3">
          <?php $hiddenSkins = $cfg['hiddenSkinIds'] ?? []; foreach ($BUILTIN_SKINS as $sid => $slabel): ?>
            <label class="check"><input type="checkbox" name="hiddenSkins[]" value="<?= e($sid) ?>" <?= in_array($sid, $hiddenSkins, true) ? 'checked' : '' ?>> <?= e($slabel) ?></label>
          <?php endforeach; ?>
        </div>
        <div style="margin-top:14px;"><button class="btn" type="submit">Save Hidden Skins</button></div>
      </form>

    <?php elseif ($tab === 'wallpapers'): ?>
      <form class="card" method="post" enctype="multipart/form-data">
        <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
        <input type="hidden" name="action" value="add_wallpaper">
        <input type="hidden" name="tab" value="wallpapers">
        <h2>Add Custom Wallpaper</h2>
        <div class="grid2">
          <div><label>Wallpaper Title</label><input type="text" name="wpTitle" placeholder="Sky Cyan City" required></div>
          <div><label>Subtitle / Biome</label><input type="text" name="wpSubtitle" value="Official SKY Wallpaper"></div>
          <div><label>Upload Image (PNG/JPG/WebP, max 8 MB)</label><input type="file" name="wpFile" accept=".png,.jpg,.jpeg,.webp"></div>
          <div><label>Or Direct Image HTTPS URL</label><input type="url" name="wpImageUrl" placeholder="https://..."></div>
          <div><label>Matching Accent Color</label><input type="color" name="wpAccentHex" value="<?= e($accent) ?>"></div>
        </div>
        <div style="margin-top:14px;"><button class="btn" type="submit">Add Wallpaper</button></div>
      </form>

      <div class="card">
        <h2>Added Wallpapers (<?= count($cfg['wallpapers']) ?>)</h2>
        <?php if (empty($cfg['wallpapers'])): ?><p class="muted">No custom wallpapers added yet.</p><?php else: ?>
          <div style="display:flex;flex-direction:column;gap:8px;">
            <?php foreach ($cfg['wallpapers'] as $wp): ?>
              <div class="item">
                <div class="row">
                  <img class="wpthumb" src="<?= e(sky_preview_url((string)($wp['imageUrl'] ?? ''))) ?>" alt="">
                  <div><strong><?= e((string)$wp['title']) ?></strong><div class="muted"><?= e((string)($wp['subtitle'] ?? '')) ?></div></div>
                </div>
                <form method="post"><input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>"><input type="hidden" name="action" value="delete_wallpaper"><input type="hidden" name="tab" value="wallpapers"><input type="hidden" name="wpId" value="<?= e((string)$wp['id']) ?>"><button class="btn btn-danger btn-sm" type="submit">Remove</button></form>
              </div>
            <?php endforeach; ?>
          </div>
        <?php endif; ?>
      </div>

      <form class="card" method="post">
        <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
        <input type="hidden" name="action" value="save_hidden_wallpapers">
        <input type="hidden" name="tab" value="wallpapers">
        <h2>Hide Built-In Wallpapers (Check to Hide)</h2>
        <div class="grid3">
          <?php $hiddenWps = $cfg['hiddenWallpaperIds'] ?? []; foreach ($BUILTIN_WALLPAPERS as $wid => $wlabel): ?>
            <label class="check"><input type="checkbox" name="hiddenWallpapers[]" value="<?= e($wid) ?>" <?= in_array($wid, $hiddenWps, true) ? 'checked' : '' ?>> <?= e($wlabel) ?></label>
          <?php endforeach; ?>
        </div>
        <div style="margin-top:14px;"><button class="btn" type="submit">Save Hidden Wallpapers</button></div>
      </form>

    <?php elseif ($tab === 'loading'): ?>
      <form class="card" method="post" enctype="multipart/form-data">
        <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
        <input type="hidden" name="action" value="save_loading">
        <input type="hidden" name="tab" value="loading">
        <h2>Loading / Splash Animation</h2>
        <div class="grid2">
          <div>
            <label>Animation Style</label>
            <select name="loadingStyle">
              <?php foreach (['glow_pulse' => 'Glow Pulse (Default)', 'ripple_rings' => 'Ripple Rings', 'bounce_logo' => 'Bounce Logo', 'minimal_bar' => 'Minimal Bar', 'image' => 'Custom Fullscreen Image', 'video' => 'Custom MP4/WebM Video'] as $val => $lbl): ?>
                <option value="<?= e($val) ?>" <?= ($cfg['loadingStyle'] ?? '') === $val ? 'selected' : '' ?>><?= e($lbl) ?></option>
              <?php endforeach; ?>
            </select>
          </div>
          <div><label>Duration (ms, 700–8000)</label><input type="number" name="loadingDurationMs" min="700" max="8000" value="<?= (int)($cfg['loadingDurationMs'] ?? 1650) ?>"></div>
          <div><label>Title Text</label><input type="text" name="loadingTitle" value="<?= e((string)$cfg['loadingTitle']) ?>"></div>
          <div><label>Subtitle Text</label><input type="text" name="loadingSubtitle" value="<?= e((string)$cfg['loadingSubtitle']) ?>"></div>
          <div><label>Background Color</label><input type="color" name="loadingBgHex" value="<?= e(sky_hex((string)$cfg['loadingBgHex'], '#000000')) ?>"></div>
          <div><label>Accent Color</label><input type="color" name="loadingAccentHex" value="<?= e(sky_hex((string)$cfg['loadingAccentHex'], $accent)) ?>"></div>
          <div><label>Image / Video URL (for image/video style)</label><input type="text" name="loadingMediaUrl" value="<?= e((string)$cfg['loadingMediaUrl']) ?>"></div>
          <div><label>Or Upload Image / MP4 Video (max 15 MB)</label><input type="file" name="loadingMediaFile" accept=".png,.jpg,.jpeg,.webp,.gif,.mp4,.webm"></div>
        </div>
        <div style="margin-top:16px;"><button class="btn" type="submit">Save Loading Screen</button></div>
      </form>

    <?php elseif ($tab === 'clients'): ?>
      <form class="card" method="post" enctype="multipart/form-data">
        <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
        <input type="hidden" name="action" value="add_client">
        <input type="hidden" name="tab" value="clients">
        <h2>Add Client</h2>
        <div class="grid2">
          <div><label>Client Name</label><input type="text" name="clientName" required placeholder="SKY PvP Client"></div>
          <div><label>Minecraft Version</label><input type="text" name="clientMcVersion" placeholder="1.21.4"></div>
          <div><label>Loader</label><input type="text" name="clientLoader" value="Fabric"></div>
          <div><label>Description</label><input type="text" name="clientDesc" placeholder="FPS boost + PvP mods"></div>
          <div><label>Icon URL (optional)</label><input type="url" name="clientIconUrl"></div>
          <div><label>Or Upload Client Icon</label><input type="file" name="clientIconFile" accept=".png,.jpg,.jpeg,.webp"></div>
          <div><label>Download URL (.zip / .mrpack)</label><input type="url" name="clientDownloadUrl" placeholder="https://..."></div>
          <div><label>Or Upload Pack (.zip / .mrpack)</label><input type="file" name="clientArchiveFile" accept=".zip,.mrpack"></div>
        </div>
        <div style="margin-top:14px;"><button class="btn" type="submit">Add Client</button></div>
      </form>

      <div class="card">
        <h2>Configured Clients (<?= count($cfg['clients']) ?>)</h2>
        <?php if (empty($cfg['clients'])): ?><p class="muted">No clients configured — the Clients tab inside the app shows an empty state (Fast Client removed).</p><?php else: ?>
          <div style="display:flex;flex-direction:column;gap:8px;">
            <?php foreach ($cfg['clients'] as $c): ?>
              <div class="item">
                <div class="row">
                  <img class="thumb" src="<?= e(sky_preview_url((string)($c['iconUrl'] ?? $cfg['discordLargeImage']))) ?>" alt="">
                  <div><strong><?= e((string)$c['name']) ?></strong> <?= empty($c['enabled']) ? '<span class="pill">HIDDEN</span>' : '' ?><div class="muted"><?= e(trim(($c['mcVersion'] ?? '') . ' · ' . ($c['loader'] ?? ''))) ?></div></div>
                </div>
                <div class="row">
                  <form method="post"><input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>"><input type="hidden" name="action" value="toggle_client"><input type="hidden" name="tab" value="clients"><input type="hidden" name="clientId" value="<?= e((string)$c['id']) ?>"><button class="btn btn-ghost btn-sm" type="submit"><?= empty($c['enabled']) ? 'Enable' : 'Disable' ?></button></form>
                  <form method="post"><input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>"><input type="hidden" name="action" value="delete_client"><input type="hidden" name="tab" value="clients"><input type="hidden" name="clientId" value="<?= e((string)$c['id']) ?>"><button class="btn btn-danger btn-sm" type="submit">Remove</button></form>
                </div>
              </div>
            <?php endforeach; ?>
          </div>
        <?php endif; ?>
      </div>

    <?php elseif ($tab === 'servers'): ?>
      <form class="card" method="post">
        <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
        <input type="hidden" name="action" value="add_server">
        <input type="hidden" name="tab" value="servers">
        <h2>Add Pinned Multiplayer Server</h2>
        <p class="muted" style="margin:0 0 12px;">Pinned servers automatically appear <strong>#1 at the top</strong> of every player's Minecraft Multiplayer list on every launch.</p>
        <div class="grid2">
          <div><label>Server Name</label><input type="text" name="serverName" placeholder="SKY Official SMP"></div>
          <div><label>Server IP / Address</label><input type="text" name="serverAddress" required placeholder="play.yourdomain.com:25565"></div>
        </div>
        <div style="margin-top:10px;"><label class="check"><input type="checkbox" name="serverPinned" value="1" checked> Pin to top of Multiplayer list</label></div>
        <div style="margin-top:14px;"><button class="btn" type="submit">Add Server</button></div>
      </form>

      <div class="card">
        <h2>Servers (<?= count($cfg['pinnedServers']) ?>)</h2>
        <?php if (empty($cfg['pinnedServers'])): ?><p class="muted">No pinned servers yet.</p><?php else: ?>
          <div style="display:flex;flex-direction:column;gap:8px;">
            <?php foreach ($cfg['pinnedServers'] as $i => $s): ?>
              <div class="item">
                <div><strong><?= e((string)$s['name']) ?></strong> <?= !empty($s['pinned']) ? '<span class="pill">PINNED #' . ($i + 1) . '</span>' : '' ?><div class="muted" style="font-family:monospace;"><?= e((string)$s['address']) ?></div></div>
                <div class="row">
                  <?php if ($i > 0): ?><form method="post"><input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>"><input type="hidden" name="action" value="move_server_top"><input type="hidden" name="tab" value="servers"><input type="hidden" name="serverIndex" value="<?= $i ?>"><button class="btn btn-ghost btn-sm" type="submit">Move #1</button></form><?php endif; ?>
                  <form method="post"><input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>"><input type="hidden" name="action" value="toggle_server_pin"><input type="hidden" name="tab" value="servers"><input type="hidden" name="serverIndex" value="<?= $i ?>"><button class="btn btn-ghost btn-sm" type="submit"><?= !empty($s['pinned']) ? 'Unpin' : 'Pin' ?></button></form>
                  <form method="post"><input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>"><input type="hidden" name="action" value="delete_server"><input type="hidden" name="tab" value="servers"><input type="hidden" name="serverIndex" value="<?= $i ?>"><button class="btn btn-danger btn-sm" type="submit">Remove</button></form>
                </div>
              </div>
            <?php endforeach; ?>
          </div>
        <?php endif; ?>
      </div>

    <?php elseif ($tab === 'music'): ?>
      <form class="card" method="post" enctype="multipart/form-data">
        <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
        <input type="hidden" name="action" value="save_music_updates">
        <input type="hidden" name="tab" value="music">
        <h2>YouTube Music &amp; App Updates</h2>
        <div class="grid2">
          <div><label>Default YouTube Music URL</label><input type="url" name="youtubeHomeUrl" value="<?= e((string)$cfg['youtubeHomeUrl']) ?>"></div>
          <div><label>GitHub Repo (owner/name)</label><input type="text" name="githubRepo" value="<?= e((string)$cfg['githubRepo']) ?>"></div>
          <div><label>Latest Version</label><input type="text" name="latestVersion" value="<?= e((string)$cfg['latestVersion']) ?>" placeholder="1.0.0"></div>
          <div><label>Direct APK Update URL (optional)</label><input type="url" name="updateDownloadUrl" value="<?= e((string)$cfg['updateDownloadUrl']) ?>"></div>
          <div><label>Or Upload New APK File</label><input type="file" name="updateApkFile" accept=".apk"></div>
        </div>
        <div style="margin-top:12px;"><label>Update Release Notes</label><textarea name="updateNotes"><?= e((string)$cfg['updateNotes']) ?></textarea></div>
        <div style="margin-top:16px;"><button class="btn" type="submit">Save Music &amp; Updates</button></div>
      </form>

    <?php elseif ($tab === 'security'): ?>
      <form class="card" method="post">
        <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
        <input type="hidden" name="action" value="change_password">
        <input type="hidden" name="tab" value="security">
        <h2>Change Admin Username / Password</h2>
        <div class="grid2">
          <div><label>Current Password</label><input type="password" name="currentPassword" required></div>
          <div><label>New Username</label><input type="text" name="newUsername" value="<?= e((string)($auth['username'] ?? 'admin')) ?>" required></div>
          <div><label>New Password (min 8 chars)</label><input type="password" name="newPassword" minlength="8" required></div>
        </div>
        <div style="margin-top:14px;"><button class="btn" type="submit">Update Login</button></div>
      </form>

      <div class="card">
        <h2>Export / Import Config JSON</h2>
        <p class="muted" style="margin:0 0 8px;">Backup your settings or copy them into another server.</p>
        <form method="post">
          <input type="hidden" name="csrf" value="<?= e(sky_csrf()) ?>">
          <input type="hidden" name="action" value="import_json">
          <input type="hidden" name="tab" value="security">
          <textarea name="importJson" style="min-height:180px;font-family:monospace;font-size:12px;"><?= e(json_encode($cfg, JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE) ?: '{}') ?></textarea>
          <div style="margin-top:10px;"><button class="btn" type="submit">Import / Overwrite JSON</button></div>
        </form>
      </div>
    <?php endif; ?>
  </div>
<?php endif; ?>
</body>
</html>
