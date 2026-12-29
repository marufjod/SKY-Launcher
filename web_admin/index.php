<?php
declare(strict_types=1);

$configPath = __DIR__ . '/data/config.json';
$config = is_file($configPath) ? (json_decode(file_get_contents($configPath) ?: '{}', true) ?: []) : [];

function e(string $s): string { return htmlspecialchars($s, ENT_QUOTES, 'UTF-8'); }
function safe_url(string $u): string {
    $v = trim($u);
    if ($v === '') return '';
    if (preg_match('#^https?://#i', $v) || strpos($v, 'uploads/') === 0) return $v;
    return '';
}

$name = (string)($config['launcherName'] ?? 'SKY LAUNCHER');
$tagline = (string)($config['tagline'] ?? 'Minecraft: Java Edition on Android');
$accent = preg_match('/^#[0-9a-fA-F]{6}$/', (string)($config['primaryAccentHex'] ?? '')) ? (string)$config['primaryAccentHex'] : '#15dbed';
$onAccent = preg_match('/^#[0-9a-fA-F]{6}$/', (string)($config['onAccentHex'] ?? '')) ? (string)$config['onAccentHex'] : '#031f24';
$version = (string)($config['latestVersion'] ?? '1.0.0');
$displayVersion = preg_replace('/\.0$/', '', $version);
$logo = safe_url((string)($config['discordLargeImage'] ?? ''));
$repo = preg_replace('/[^A-Za-z0-9._\/-]/', '', (string)($config['githubRepo'] ?? 'marufjod/SKY-Launcher'));
$downloadUrl = safe_url((string)($config['updateDownloadUrl'] ?? ''));
if ($downloadUrl === '' && $repo !== '') {
    $downloadUrl = "https://github.com/$repo/releases/latest";
}
$discordUrl = safe_url((string)($config['discordInviteUrl'] ?? ''));
$annEnabled = !empty($config['announcementEnabled']);
$annText = (string)($config['announcementText'] ?? '');
$annUrl = safe_url((string)($config['announcementUrl'] ?? ''));
$pinnedServers = array_values(array_filter($config['pinnedServers'] ?? [], fn($s) => is_array($s) && !empty($s['pinned']) && !empty($s['address'])));
$clients = array_values(array_filter($config['clients'] ?? [], fn($c) => is_array($c) && !empty($c['enabled']) && !empty($c['name'])));
?>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><?= e($name) ?> — Official Website</title>
  <style>
    :root { --accent: <?= e($accent) ?>; --on-accent: <?= e($onAccent) ?>; --bg: #070c12; --card: #0e1620; --line: rgba(255,255,255,0.09); --text: #eef6fb; --muted: #8ea6b8; }
    * { box-sizing: border-box; }
    body { margin: 0; font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif; background: radial-gradient(circle at top right, color-mix(in srgb, var(--accent) 18%, transparent), transparent 45%), var(--bg); color: var(--text); min-height: 100vh; }
    .wrap { max-width: 980px; margin: 0 auto; padding: 24px 16px 56px; }
    header { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding-bottom: 20px; border-bottom: 1px solid var(--line); }
    .brand { display: flex; align-items: center; gap: 12px; font-weight: 800; letter-spacing: .04em; font-size: 18px; }
    .brand img { width: 42px; height: 42px; border-radius: 12px; object-fit: cover; border: 1px solid var(--accent); background: #000; }
    .nav-links { display: flex; gap: 10px; align-items: center; }
    .nav-links a { color: var(--muted); text-decoration: none; font-size: 13px; padding: 8px 12px; border-radius: 10px; border: 1px solid var(--line); }
    .nav-links a:hover { color: var(--text); border-color: var(--accent); }
    .banner { margin-top: 18px; background: color-mix(in srgb, var(--accent) 14%, var(--card)); border: 1px solid color-mix(in srgb, var(--accent) 45%, transparent); border-radius: 14px; padding: 12px 16px; display: flex; justify-content: space-between; align-items: center; gap: 12px; font-size: 14px; }
    .banner a { color: var(--accent); font-weight: 700; text-decoration: none; white-space: nowrap; }
    .hero { padding: 48px 0 32px; display: grid; grid-template-columns: 1.4fr 1fr; gap: 28px; align-items: center; }
    .pill { display: inline-block; padding: 5px 12px; border-radius: 999px; background: color-mix(in srgb, var(--accent) 16%, transparent); border: 1px solid color-mix(in srgb, var(--accent) 50%, transparent); color: var(--accent); font-size: 12px; font-weight: 700; letter-spacing: .06em; }
    h1 { font-size: clamp(30px, 5vw, 48px); margin: 14px 0 10px; line-height: 1.08; }
    .sub { color: var(--muted); font-size: 16px; line-height: 1.55; margin: 0 0 24px; }
    .cta-row { display: flex; flex-wrap: wrap; gap: 12px; }
    .btn { display: inline-flex; align-items: center; gap: 8px; padding: 13px 22px; border-radius: 12px; font-weight: 800; text-decoration: none; cursor: pointer; border: none; font-size: 14px; }
    .btn-primary { background: var(--accent); color: var(--on-accent); }
    .btn-ghost { background: var(--card); color: var(--text); border: 1px solid var(--line); }
    .hero-card { background: var(--card); border: 1px solid var(--line); border-radius: 20px; padding: 24px; text-align: center; }
    .hero-card img { width: 150px; height: 150px; border-radius: 26px; object-fit: cover; border: 2px solid var(--accent); box-shadow: 0 0 40px color-mix(in srgb, var(--accent) 30%, transparent); background: #000; }
    section { margin-top: 32px; }
    h2 { font-size: 19px; margin: 0 0 14px; }
    .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 14px; }
    .card { background: var(--card); border: 1px solid var(--line); border-radius: 16px; padding: 16px; display: flex; flex-direction: column; gap: 8px; }
    .card-row { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
    .server-ip { font-family: ui-monospace, monospace; font-size: 13px; color: var(--accent); background: rgba(0,0,0,0.35); padding: 7px 10px; border-radius: 8px; word-break: break-all; }
    .copy-btn { padding: 7px 12px; border-radius: 8px; border: 1px solid var(--accent); background: transparent; color: var(--accent); font-weight: 700; cursor: pointer; font-size: 12px; white-space: nowrap; }
    .client-head { display: flex; align-items: center; gap: 12px; }
    .client-head img { width: 46px; height: 46px; border-radius: 12px; object-fit: cover; border: 1px solid var(--accent); background: #000; }
    .muted { color: var(--muted); font-size: 13px; line-height: 1.45; }
    footer { margin-top: 48px; padding-top: 20px; border-top: 1px solid var(--line); color: var(--muted); font-size: 12px; display: flex; justify-content: space-between; flex-wrap: wrap; gap: 10px; }
    footer a { color: var(--muted); text-decoration: none; }
    @media (max-width: 720px) { .hero { grid-template-columns: 1fr; padding-top: 28px; } .hero-card { order: -1; } }
  </style>
</head>
<body>
  <div class="wrap">
    <header>
      <div class="brand">
        <?php if ($logo !== ''): ?><img src="<?= e($logo) ?>" alt="<?= e($name) ?>"><?php endif; ?>
        <span><?= e($name) ?></span>
      </div>
      <div class="nav-links">
        <?php if ($discordUrl !== ''): ?><a href="<?= e($discordUrl) ?>" target="_blank" rel="noopener">Discord</a><?php endif; ?>
        <a href="admin.php">Admin</a>
      </div>
    </header>

    <?php if ($annEnabled && $annText !== ''): ?>
      <div class="banner">
        <span><?= e($annText) ?></span>
        <?php if ($annUrl !== ''): ?><a href="<?= e($annUrl) ?>" target="_blank" rel="noopener">Open →</a><?php endif; ?>
      </div>
    <?php endif; ?>

    <div class="hero">
      <div>
        <span class="pill">VERSION <?= e($displayVersion) ?> · ANDROID</span>
        <h1><?= e($name) ?></h1>
        <p class="sub"><?= e($tagline) ?></p>
        <div class="cta-row">
          <?php if ($downloadUrl !== ''): ?>
            <a class="btn btn-primary" href="<?= e($downloadUrl) ?>" target="_blank" rel="noopener">Download APK</a>
          <?php endif; ?>
          <?php if ($discordUrl !== ''): ?>
            <a class="btn btn-ghost" href="<?= e($discordUrl) ?>" target="_blank" rel="noopener">Join Discord</a>
          <?php endif; ?>
        </div>
      </div>
      <div class="hero-card">
        <?php if ($logo !== ''): ?><img src="<?= e($logo) ?>" alt="<?= e($name) ?> Logo"><?php endif; ?>
        <p class="muted" style="margin-top:14px;">Built for Minecraft: Java Edition on mobile with custom skins, music, Discord Rich Presence &amp; live updates.</p>
      </div>
    </div>

    <?php if (!empty($pinnedServers)): ?>
      <section>
        <h2>Official Pinned Servers</h2>
        <div class="grid">
          <?php foreach ($pinnedServers as $srv): ?>
            <div class="card">
              <div class="card-row">
                <strong><?= e((string)($srv['name'] ?? $srv['address'])) ?></strong>
                <span class="pill" style="font-size:10px;padding:2px 8px;">PINNED</span>
              </div>
              <div class="card-row">
                <div class="server-ip" style="flex:1;"><?= e((string)$srv['address']) ?></div>
                <button class="copy-btn" type="button" data-copy="<?= e((string)$srv['address']) ?>">Copy IP</button>
              </div>
            </div>
          <?php endforeach; ?>
        </div>
      </section>
    <?php endif; ?>

    <?php if (!empty($clients)): ?>
      <section>
        <h2>Featured Clients</h2>
        <div class="grid">
          <?php foreach ($clients as $c):
            $cIcon = safe_url((string)($c['iconUrl'] ?? '')) ?: $logo;
            $cMeta = trim(((string)($c['mcVersion'] ?? '')) . ' ' . ((string)($c['loader'] ?? '')));
          ?>
            <div class="card">
              <div class="client-head">
                <?php if ($cIcon !== ''): ?><img src="<?= e($cIcon) ?>" alt="<?= e((string)$c['name']) ?>"><?php endif; ?>
                <div>
                  <strong><?= e((string)$c['name']) ?></strong>
                  <?php if ($cMeta !== ''): ?><div class="muted" style="color:var(--accent);font-size:12px;"><?= e($cMeta) ?></div><?php endif; ?>
                </div>
              </div>
              <?php if (!empty($c['description'])): ?><p class="muted" style="margin:0;"><?= e((string)$c['description']) ?></p><?php endif; ?>
            </div>
          <?php endforeach; ?>
        </div>
      </section>
    <?php endif; ?>

    <footer>
      <span>© <?= date('Y') ?> <?= e($name) ?></span>
      <span><a href="api.php">API Endpoint</a> · <a href="admin.php">Admin Login</a></span>
    </footer>
  </div>
  <script>
    document.querySelectorAll('[data-copy]').forEach(btn => {
      btn.addEventListener('click', () => {
        const text = btn.getAttribute('data-copy') || '';
        navigator.clipboard?.writeText(text).then(() => {
          const old = btn.textContent;
          btn.textContent = 'Copied!';
          setTimeout(() => btn.textContent = old, 1500);
        });
      });
    });
  </script>
</body>
</html>
