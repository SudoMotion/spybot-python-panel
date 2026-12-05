<?php
/**
 * Bomber Health Check Endpoint
 * Tests connectivity to OTP API endpoints in BM.json
 * Usage: POST to include/bomber_health_check.php with device_id parameter
 */
require_once __DIR__ . '/db.php';
require_once __DIR__ . '/session_check.php';
require_once __DIR__ . '/child_auth_helper.php';

header("Content-Type: application/json");

$auth = requireAdminSession($conn);
$isSuperAdmin = !empty($auth['is_superadmin']);

if (!$isSuperAdmin) {
    http_response_code(403);
    echo json_encode(["success" => false, "error" => "Permission denied: Admin only"]);
    exit;
}

// Load BM.json
$bmPath = __DIR__ . '/../../BM.json';
if (!file_exists($bmPath)) {
    $bmPath = realpath(__DIR__ . '/../../BM.json');
}
if (!$bmPath || !file_exists($bmPath)) {
    echo json_encode(["success" => false, "error" => "BM.json not found at: " . __DIR__ . '/../../BM.json']);
    exit;
}

$bmData = json_decode(file_get_contents($bmPath), true);
if (!is_array($bmData) || empty($bmData)) {
    echo json_encode(["success" => false, "error" => "BM.json is empty or invalid"]);
    exit;
}

// Test a single number
$testNumber = "9876543210";
$encodedNumber = base64_encode($testNumber);

$results = [];
$successCount = 0;
$failCount = 0;

foreach ($bmData as $index => $entry) {
    if (!isset($entry['url'], $entry['method'])) {
        $results[] = [
            "index" => $index,
            "name" => $entry['name'] ?? 'Unknown',
            "status" => "skipped",
            "error" => "Missing url or method"
        ];
        continue;
    }

    $url = str_replace(['{phone}', '{encoded_phone}'], [$testNumber, $encodedNumber], $entry['url']);
    $method = strtoupper($entry['method']);
    $headers = [];

    if (!empty($entry['headers']) && is_array($entry['headers'])) {
        foreach ($entry['headers'] as $k => $v) {
            $headers[] = "$k: $v";
        }
    }
    $headers[] = "User-Agent: Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Mobile Safari/537.36";

    $randIp = mt_rand(103, 182) . '.' . mt_rand(10, 250) . '.' . mt_rand(10, 250) . '.' . mt_rand(2, 254);
    $headers[] = "X-Forwarded-For: $randIp";
    $headers[] = "Client-IP: $randIp";

    $payload = null;
    if (isset($entry['data']) && $entry['data'] !== null) {
        $dataStr = (string)$entry['data'];
        $dataStr = str_replace(['{phone}', '{encoded_phone}'], [$testNumber, $encodedNumber], $dataStr);
        $payload = $dataStr;
    }

    $ch = curl_init();
    curl_setopt($ch, CURLOPT_URL, $url);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_TIMEOUT, 15);
    curl_setopt($ch, CURLOPT_CONNECTTIMEOUT, 10);
    curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, false);
    curl_setopt($ch, CURLOPT_SSL_VERIFYHOST, 0);
    curl_setopt($ch, CURLOPT_FOLLOWLOCATION, true);
    curl_setopt($ch, CURLOPT_MAXREDIRS, 3);
    curl_setopt($ch, CURLOPT_ENCODING, '');
    curl_setopt($ch, CURLOPT_TCP_KEEPALIVE, true);
    curl_setopt($ch, CURLOPT_TCP_KEEPIDLE, 5);
    curl_setopt($ch, CURLOPT_TCP_KEEPINTVL, 5);

    if ($method === 'POST') {
        curl_setopt($ch, CURLOPT_POST, true);
        if ($payload !== null) {
            curl_setopt($ch, CURLOPT_POSTFIELDS, $payload);
        }
    } elseif ($method === 'GET') {
        curl_setopt($ch, CURLOPT_HTTPGET, true);
    } else {
        curl_setopt($ch, CURLOPT_CUSTOMREQUEST, $method);
        if ($payload !== null) {
            curl_setopt($ch, CURLOPT_POSTFIELDS, $payload);
        }
    }

    if (!empty($headers)) {
        curl_setopt($ch, CURLOPT_HTTPHEADER, $headers);
    }

    $startTime = microtime(true);
    $response = curl_exec($ch);
    $duration = round((microtime(true) - $startTime) * 1000);

    $curlErrno = curl_errno($ch);
    $curlError = curl_error($ch);
    $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    $effectiveUrl = curl_getinfo($ch, CURLINFO_EFFECTIVE_URL);
    curl_close($ch);

    if ($curlErrno === 0 && $httpCode < 400) {
        $status = "success";
        $successCount++;
    } else {
        $status = "failed";
        $failCount++;
    }

    $results[] = [
        "index" => $index,
        "name" => $entry['name'] ?? 'Unknown',
        "url" => $url,
        "method" => $method,
        "status" => $status,
        "http_code" => $httpCode,
        "duration_ms" => $duration,
        "curl_errno" => $curlErrno,
        "curl_error" => $curlError,
        "effective_url" => $effectiveUrl,
        "response_preview" => $response ? substr($response, 0, 200) : null
    ];
}

echo json_encode([
    "success" => true,
    "summary" => [
        "total" => count($bmData),
        "success" => $successCount,
        "failed" => $failCount,
        "success_rate" => count($bmData) > 0 ? round(($successCount / count($bmData)) * 100, 1) : 0
    ],
    "environment" => [
        "php_version" => PHP_VERSION,
        "php_sapi" => php_sapi_name(),
        "curl_version" => curl_version()['version'] ?? 'unknown',
        "disable_functions" => ini_get('disable_functions'),
        "memory_limit" => ini_get('memory_limit'),
        "max_execution_time" => ini_get('max_execution_time'),
        "is_live" => !in_array($_SERVER['REMOTE_ADDR'] ?? '', ['127.0.0.1', '::1']) && !str_contains($_SERVER['HTTP_HOST'] ?? '', 'localhost')
    ],
    "results" => $results
], JSON_PRETTY_PRINT | JSON_UNESCAPED_UNICODE);