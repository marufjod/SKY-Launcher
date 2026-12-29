<?php
declare(strict_types=1);

/**
 * Public JSON API for SKY LAUNCHER Android app.
 * Automatically expands relative `uploads/...` paths to full HTTPS/HTTP URLs.
 */

header('Content-Type: application/json; charset=utf-8');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, OPTIONS');
header('Cache-Control: no-store, no-cache, must-revalidate, max-age=0');
header('Pragma: no-cache');
header('X-Content-Type-Options: nosniff');

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'OPTIONS') {
    http_response_code(204);
    exit;
}

$configPath = __DIR__ . '/data/config.json';
if (!is_file($configPath)) {
    http_response_code(500);
    echo json_encode(['error' => 'Config file missing'], JSON_UNESCAPED_SLASHES);
    exit;
}

$raw = file_get_contents($configPath);
$config = json_decode($raw ?: '{}', true);
if (!is_array($config)) {
    http_response_code(500);
    echo json_encode(['error' => 'Invalid config JSON'], JSON_UNESCAPED_SLASHES);
    exit;
}

function sky_base_url(): string {
    $https = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off')
        || (($_SERVER['HTTP_X_FORWARDED_PROTO'] ?? '') === 'https')
        || ((int)($_SERVER['SERVER_PORT'] ?? 80) === 443);
    $scheme = $https ? 'https' : 'http';
    $host = $_SERVER['HTTP_HOST'] ?? 'localhost';
    $dir = rtrim(str_replace('\\', '/', dirname($_SERVER['SCRIPT_NAME'] ?? '/')), '/');
    return $scheme . '://' . $host . ($dir === '' ? '' : $dir);
}

function sky_expand_url(string $value, string $baseUrl): string {
    $v = trim($value);
    if ($v === '') return '';
    if (preg_match('#^https?://#i', $v)) return $v;
    if (strpos($v, 'uploads/') === 0) {
        return $baseUrl . '/' . $v;
    }
    return $v;
}

$baseUrl = sky_base_url();

foreach (['discordLargeImage', 'discordSmallImage', 'loadingMediaUrl', 'updateDownloadUrl'] as $field) {
    if (isset($config[$field]) && is_string($config[$field])) {
        $config[$field] = sky_expand_url($config[$field], $baseUrl);
    }
}

if (isset($config['skins']) && is_array($config['skins'])) {
    foreach ($config['skins'] as &$skin) {
        if (!is_array($skin)) continue;
        if (isset($skin['avatarUrl']) && is_string($skin['avatarUrl'])) {
            $skin['avatarUrl'] = sky_expand_url($skin['avatarUrl'], $baseUrl);
        }
        if (isset($skin['skinUrl']) && is_string($skin['skinUrl'])) {
            $skin['skinUrl'] = sky_expand_url($skin['skinUrl'], $baseUrl);
        }
    }
    unset($skin);
}

if (isset($config['wallpapers']) && is_array($config['wallpapers'])) {
    foreach ($config['wallpapers'] as &$wp) {
        if (!is_array($wp)) continue;
        if (isset($wp['imageUrl']) && is_string($wp['imageUrl'])) {
            $wp['imageUrl'] = sky_expand_url($wp['imageUrl'], $baseUrl);
        }
    }
    unset($wp);
}

if (isset($config['clients']) && is_array($config['clients'])) {
    foreach ($config['clients'] as &$client) {
        if (!is_array($client)) continue;
        if (isset($client['iconUrl']) && is_string($client['iconUrl'])) {
            $client['iconUrl'] = sky_expand_url($client['iconUrl'], $baseUrl);
        }
        if (isset($client['downloadUrl']) && is_string($client['downloadUrl'])) {
            $client['downloadUrl'] = sky_expand_url($client['downloadUrl'], $baseUrl);
        }
    }
    unset($client);
}

// Keep API self-referencing URL accurate when fetched directly.
$config['remoteConfigUrl'] = $baseUrl . '/api.php';

echo json_encode($config, JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
