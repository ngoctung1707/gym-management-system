# Thu ket noi that: VNPay sandbox, Gemini, email (T0-08). Chi dung ky tu ASCII de chay dung tren PowerShell 5.1.
# Chay o thu muc bat ky:
#   powershell -ExecutionPolicy Bypass -File .\scripts\thu-ket-noi.ps1 -Phan email
# -Phan: email, gemini, vnpay hoac tatca. Khong in gia tri nao doc tu .env.
param(
    [ValidateSet("tatca", "email", "gemini", "vnpay")][string]$Phan = "tatca",
    [string]$EnvFile = "",
    [switch]$KhongHoi
)

$root = Split-Path -Parent $PSScriptRoot
if (-not $EnvFile) { $EnvFile = Join-Path $root ".env" }
if (-not (Test-Path $EnvFile)) { Write-Host "Khong thay file .env"; exit 1 }

$names = "VNPAY_TMN_CODE", "VNPAY_HASH_SECRET", "VNPAY_RETURN_URL", "VNPAY_QUERY_URL", "GEMINI_API_KEY", "GEMINI_MODEL",
    "MAIL_HOST", "MAIL_PORT", "MAIL_USERNAME", "MAIL_PASSWORD", "MAIL_FROM"
$cfg = @{ MAIL_PORT = "587"; BACKEND_PORT = "8080"; WEB_PORT = "3000"
    VNPAY_QUERY_URL = "https://sandbox.vnpayment.vn/merchant_webapi/api/transaction" }
foreach ($line in Get-Content $EnvFile -Encoding UTF8) {
    if ($line -match '^\s*([A-Z0-9_]+)\s*=(.*)$') {
        $name = $Matches[1]
        $value = $Matches[2].Trim()
        if ($value -match '^"(.*)"' -or $value -match "^'(.*)'") { $value = $Matches[1] }
        else { $value = ($value -replace '\s+#.*$', '').Trim() }
        if (($names -contains $name -or "BACKEND_PORT", "WEB_PORT" -contains $name) -and $value) { $cfg[$name] = $value }
    }
}

$script:ok = $true
$touched = @()

function Set-LiveVariable([string]$Name, [string]$Value) {
    [Environment]::SetEnvironmentVariable($Name, $Value, "Process")
    $script:touched += $Name
}

# Tra ve $true khi du bien; thieu thi ghi "bo qua".
function Test-Configured([string]$Title, [string[]]$Required) {
    $missing = @($Required | Where-Object { -not $cfg[$_] })
    if ($missing.Count -gt 0) {
        Write-Host ("$Title" + ": BO QUA, thieu " + ($missing -join ", "))
        return $false
    }
    return $true
}

# Chi hien dong co [live]. Tra ve $true khi Maven bao dat.
function Invoke-LiveTest([string]$TestClass) {
    Push-Location (Join-Path $root "backend")
    try {
        & .\mvnw.cmd -B -ntp test -Plive "-Dtest=$TestClass" | ForEach-Object {
            if ($_ -match '\[live\] (.*)$') { Write-Host ("  " + $Matches[1]) }
            elseif ($_ -match 'COMPILATION ERROR|Could not resolve') { Write-Host "  Maven khong bien dich duoc" }
        }
        return ($LASTEXITCODE -eq 0)
    } finally { Pop-Location }
}

function Test-Email {
    Write-Host "== Email =="
    if (-not (Test-Configured "Email" @("MAIL_HOST", "MAIL_USERNAME", "MAIL_PASSWORD", "MAIL_FROM"))) { return }
    $to = Read-Host "Gui thu toi dia chi nao (Enter de bo qua)"
    if (-not $to) { Write-Host "Email: BO QUA, khong nhap nguoi nhan"; return }
    Set-LiveVariable "LIVE_MAIL_TO" $to.Trim()
    if (Invoke-LiveTest "SmtpEmailSenderLiveTests") { Write-Host "Hay mo hop thu (ca muc Spam) xem da nhan duoc chua." }
    else { $script:ok = $false }
}

function Test-Gemini {
    Write-Host "== Gemini =="
    if (-not (Test-Configured "Gemini" @("GEMINI_API_KEY", "GEMINI_MODEL"))) { return }
    Write-Host "Goi thu mot lan, roi do 8 lan voi du lieu co that. Thuong mat vai phut, dung tat cua so..."
    if (-not (Invoke-LiveTest "GeminiClientLiveTests,GeminiAiPlanAdapterLiveTests")) { $script:ok = $false }
}

function Test-Vnpay {
    Write-Host "== VNPay =="
    if (-not (Test-Configured "VNPay" @("VNPAY_TMN_CODE", "VNPAY_HASH_SECRET", "VNPAY_RETURN_URL"))) { return }
    Write-Host "Kiem tra truoc khi thu:"
    Write-Host "  1. Backend da chay ban moi nhat va healthy: docker compose up --build -d"
    Write-Host "  2. ngrok dang chay o cua so khac: ngrok http $($cfg['WEB_PORT'])"
    Write-Host "  3. Ten mien ngrok trung voi IPN URL da khai voi VNPay: https://<ten mien>/api/payments/vnpay/ipn"
    if (-not $KhongHoi) {
        if ((Read-Host "Da dung ca ba dieu? (c/k)") -ne "c") { Write-Host "VNPay: BO QUA, chua san sang"; return }
    }
    $ref = "TEST" + (Get-Date).ToString("yyyyMMddHHmmss")
    $urlFile = [IO.Path]::GetTempFileName()
    try {
        # Hoi ket qua hong thi van thu thanh toan va IPN: hai viec nay khong phu thuoc nhau.
        if (-not (Invoke-LiveTest "VnpayQueryLiveTests")) {
            Write-Host "  VNPAY hoi ket qua: CHUA DAT. Doi soat khi mat IPN se khong chay duoc. Van thu tiep thanh toan va IPN."
            Write-Host "  Ma 99 la loi phia VNPay sandbox; ma 97 la sai VNPAY_HASH_SECRET. May chu dat o VNPAY_QUERY_URL."
            $script:ok = $false
        }
        Set-LiveVariable "LIVE_BACKEND_URL" "http://127.0.0.1:$($cfg['BACKEND_PORT'])"
        Set-LiveVariable "LIVE_VNPAY_URL_FILE" $urlFile
        Set-LiveVariable "LIVE_VNPAY_REF" $ref
        $passed = Invoke-LiveTest "VnpayGatewayLiveTests"
        $url = Get-Content $urlFile -Raw
        if (-not $passed -or -not $url) {
            Write-Host "VNPay: CHUA DAT o buoc chuan bi, khong mo trang thanh toan."
            $script:ok = $false
            return
        }
        if ($KhongHoi) { Write-Host "VNPay: CHUA THU thanh toan (chay voi -KhongHoi)"; return }
        Write-Host "Mo trang thanh toan 10.000 dong, ma giao dich $ref. Tra xong thi trang quay ve hien nut mo ung dung: khong can bam."
        Start-Process $url.Trim()
        [void](Read-Host "Thanh toan xong thi cho vai giay roi bam Enter")
        Push-Location $root
        try { $lines = @(docker compose logs backend --no-color --since 30m) } finally { Pop-Location }
        $found = @($lines | Where-Object { $_ -match "IPN VNPay" -and $_ -match $ref })
        if ($found.Count -gt 0) {
            $result = ""
            if ($found[0] -match 'vnp_ResponseCode (\w+), vnp_TransactionStatus (\w+)') {
                $result = ", vnp_ResponseCode $($Matches[1]), vnp_TransactionStatus $($Matches[2])"
            }
            Write-Host "  VNPAY IPN: DAT, backend da nhan IPN dung chu ky cua $ref$result"
        } else {
            Write-Host "  VNPAY IPN: CHUA DAT, log cua backend khong co IPN dung chu ky cua $ref"
            Write-Host "  Xem ngrok tai http://127.0.0.1:4040 : khong co yeu cau nao thi IPN URL khai voi VNPay chua dung."
            $script:ok = $false
        }
    } finally { Remove-Item $urlFile -ErrorAction SilentlyContinue }
}

try {
    foreach ($name in $names) { if ($cfg[$name]) { Set-LiveVariable $name $cfg[$name] } }
    Write-Host ("Bat dau luc " + (Get-Date).ToString("dd/MM/yyyy HH:mm"))
    if ($Phan -eq "tatca" -or $Phan -eq "email") { Test-Email }
    if ($Phan -eq "tatca" -or $Phan -eq "gemini") { Test-Gemini }
    if ($Phan -eq "tatca" -or $Phan -eq "vnpay") { Test-Vnpay }
} finally {
    foreach ($name in $touched) { [Environment]::SetEnvironmentVariable($name, $null, "Process") }
}
if (-not $script:ok) { exit 1 }
