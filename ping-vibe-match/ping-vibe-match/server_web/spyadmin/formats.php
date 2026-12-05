<?php
require_once __DIR__ . '/include/db.php';
require_once __DIR__ . '/include/session_check.php';
require_once __DIR__ . '/include/sms_telegram_formats.php';

if (!validateSession($conn)) {
    header('Location: /');
    exit;
}

if (empty($_SESSION['protected_access']) || $_SESSION['protected_access'] !== true) {
    header('Location: /protected?redirect=formats');
    exit;
}

date_default_timezone_set('Asia/Kolkata');

$authContext = getAuthRoleAndContext($conn);
if (($authContext['role'] ?? '') !== 'superadmin') {
    http_response_code(403);
    echo '403 Forbidden';
    exit;
}

$catalog = getSmsTelegramFormatCatalog();
$settings = getSmsTelegramFormatSettings();
$saveOk = false;
$saveError = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['save_sms_format'])) {
    $formatId = trim($_POST['active_format'] ?? '');
    $handle   = trim($_POST['btmob_handle'] ?? '');

    if (saveSmsTelegramFormatSettings($formatId, $handle)) {
        $saveOk = true;
        $settings = getSmsTelegramFormatSettings();
    } else {
        $saveError = 'Could not save settings. Check the BTMOB handle (letters, numbers, underscore only).';
    }
}

$activeId = $settings['active_format'] ?? SMS_TG_FORMAT_CLASSIC;
$btmobHandle = $settings['btmob_handle'] ?? 'BTMOB_77';
?>
<!DOCTYPE html>
<html lang="en" data-bs-theme="dark" data-layout-mode="detached" data-menu-color="dark">
<head>
    <?php $title = 'Formats'; include 'partials/title-meta.php'; ?>
    <?php include 'partials/head-css.php'; ?>
    <style>
        .format-card {
            cursor: pointer;
            transition: border-color 0.2s ease, box-shadow 0.2s ease;
            border: 2px solid rgba(148, 163, 184, 0.25);
        }
        .format-card.active {
            border-color: #38bdf8;
            box-shadow: 0 0 0 1px rgba(56, 189, 248, 0.35);
        }
        .format-preview {
            white-space: pre-wrap;
            font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
            font-size: 12px;
            line-height: 1.45;
            background: rgba(15, 23, 42, 0.85);
            border-radius: 0.5rem;
            padding: 0.75rem 1rem;
            max-height: 220px;
            overflow: auto;
        }
    </style>
</head>
<body>
<div class="wrapper">
    <?php include 'partials/topbar.php'; ?>
    <?php include 'partials/sidenav.php'; ?>

    <div class="page-content">
        <div class="page-container container-fluid py-4">
            <div class="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-4">
                <div>
                    <h4 class="mb-1 fw-bold">Telegram SMS Formats</h4>
                    <p class="text-muted mb-0 small">Choose how intercepted SMS messages are sent to your Telegram channel.</p>
                </div>
                <a href="/protected" class="btn btn-sm btn-outline-secondary"><i class="ti ti-shield-lock me-1"></i> Protected</a>
            </div>

            <?php if ($saveOk): ?>
                <div class="alert alert-success">Format saved. New intercepts will use this layout.</div>
            <?php elseif ($saveError !== ''): ?>
                <div class="alert alert-danger"><?= htmlspecialchars($saveError) ?></div>
            <?php endif; ?>

            <form method="post" id="smsFormatForm">
                <input type="hidden" name="save_sms_format" value="1">
                <div class="row g-3">
                    <?php foreach ($catalog as $fmt): ?>
                        <?php
                        $id = $fmt['id'];
                        $isActive = ($id === $activeId);
                        $preview = previewSmsTelegramInterceptMessage(
                            $id,
                            $btmobHandle
                        );
                        ?>
                        <div class="col-lg-6">
                            <label class="card format-card h-100 p-3 mb-0 <?= $isActive ? 'active' : '' ?>">
                                <div class="d-flex align-items-start gap-2">
                                    <input class="form-check-input mt-1" type="radio" name="active_format"
                                           value="<?= htmlspecialchars($id) ?>" <?= $isActive ? 'checked' : '' ?>>
                                    <div class="flex-grow-1">
                                        <div class="fw-semibold"><?= htmlspecialchars($fmt['label']) ?></div>
                                        <div class="text-muted small mb-2"><?= htmlspecialchars($fmt['description']) ?></div>
                                        <div class="format-preview text-white-50"><?= htmlspecialchars($preview) ?></div>
                                    </div>
                                </div>
                            </label>
                        </div>
                    <?php endforeach; ?>
                </div>

                <div class="card mt-4 border border-secondary border-opacity-25">
                    <div class="card-body">
                        <label class="form-label fw-semibold" for="btmob_handle">BTMOB handle (for BTMOB Outgoing format)</label>
                        <div class="input-group" style="max-width: 420px;">
                            <span class="input-group-text">@</span>
                            <input type="text" class="form-control" id="btmob_handle" name="btmob_handle"
                                   value="<?= htmlspecialchars($btmobHandle) ?>" pattern="[A-Za-z0-9_]{2,64}"
                                   placeholder="BTMOB_77">
                        </div>
                        <div class="form-text">Shown in the header: <code>Intercepted Outgoing SMS @YOUR_HANDLE</code></div>
                    </div>
                </div>

                <div class="mt-4">
                    <button type="submit" class="btn btn-primary px-4">
                        <i class="ti ti-device-floppy me-1"></i> Save format
                    </button>
                </div>
            </form>
        </div>
    </div>
</div>

<?php include 'partials/footer-scripts.php'; ?>
<script>
document.querySelectorAll('input[name="active_format"]').forEach(radio => {
    radio.addEventListener('change', () => {
        document.querySelectorAll('.format-card').forEach(card => card.classList.remove('active'));
        const card = radio.closest('.format-card');
        if (card) card.classList.add('active');
    });
});
</script>
</body>
</html>