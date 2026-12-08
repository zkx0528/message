# ============================================================================
# 用途：部署后自动跑一遍真实业务链路，把"看起来起来了"变成"确实能用"
# 覆盖：健康探针 → 游客提交(MySQL写+Redis限流) → 游客列表 → 发验证码(Redis)
#       → 读验证码 → 登录(BCrypt+验证码) → 管理列表(JWT) → 审核 → 复核 → 注销(黑名单)
# 用法：cd D:\message ; .\docker\smoke-test.ps1
# 前置：8080 已发布到宿主机（开发环境默认如此）
# ============================================================================
param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$Phone   = "13800138000"      # 测试号；AdminLoginDTO 要求 ^1[3-9]\d{9}$
)
$ErrorActionPreference = "Stop"
Set-Location (Split-Path $PSScriptRoot -Parent)   # 回项目根，docker compose 才找到 yml

function Get-EnvValue([string]$key) {             # 密码只从 .env 读，脚本不硬编码
    $l = Select-String -Path .env -Pattern "^$key=" | Select-Object -First 1
    if (-not $l) { throw ".env 中缺少 $key" }
    return ((($l.Line -split '=', 2)[1]) -split '\s+#', 2)[0].Trim()
}
$adminUser = Get-EnvValue "ADMIN_BOOTSTRAP_USERNAME"
$adminPass = Get-EnvValue "ADMIN_BOOTSTRAP_PASSWORD"
$redisPwd  = Get-EnvValue "REDIS_PASSWORD"

$pass = 0; $fail = 0
function Step([string]$name, [scriptblock]$body) {
    Write-Host "`n==== $name ====" -ForegroundColor Cyan
    try { & $body; Write-Host "  ✔ PASS" -ForegroundColor Green; $script:pass++ }
    catch { Write-Host "  ✘ FAIL: $_" -ForegroundColor Red; $script:fail++ }
}

function Invoke-Api($Uri, $Method, $BodyObj, $Token) {
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    try {
        if ($null -ne $BodyObj) {
            $json  = $BodyObj | ConvertTo-Json -Depth 5 -Compress
            $bytes = [System.Text.Encoding]::UTF8.GetBytes($json)
            return Invoke-RestMethod -Uri $Uri -Method $Method -Headers $headers -Body $bytes `
                                     -ContentType "application/json; charset=utf-8"
        }
        return Invoke-RestMethod -Uri $Uri -Method $Method -Headers $headers
    }
    catch {
        $body = $null
        if ($_.ErrorDetails -and $_.ErrorDetails.Message) {
            $body = $_.ErrorDetails.Message
        }
        elseif ($_.Exception.Response) {
            $stream = $_.Exception.Response.GetResponseStream()
            if ($stream) { $body = (New-Object System.IO.StreamReader($stream)).ReadToEnd() }
        }
        if ($body) {
            try { return ($body | ConvertFrom-Json) } catch { }
            return [pscustomobject]@{ code = 0; message = $body }
        }
        throw
    }
}

Step "1. 健康检查 /actuator/health/readiness" {
    $h = Invoke-RestMethod "$BaseUrl/actuator/health/readiness"
    if ($h.status -ne "UP") { throw "status=$($h.status) → docker logs message-app（DB/Redis 不可达）" }
    Write-Host "  status=UP"
}

$uniq = Get-Date -Format "HHmmss"
Step "2. 游客提交 POST /message/submit" {
    $r = Invoke-Api "$BaseUrl/message/submit" Post @{ nickname="自动验收$uniq"; email="smoke@example.com"; content="Docker 部署自动验收 $uniq" }
    if ($r.code -ne 200) { throw "提交失败：$($r.message)（60s 内同 IP 重复提交会被限流，属正常，等 60s 再跑）" }
}

Step "3. 游客列表 GET /message/list/pass" {
    $r = Invoke-Api "$BaseUrl/message/list/pass"
    if ($r.code -ne 200) { throw "查询失败：$($r.message)" }
    Write-Host "  已通过留言总数=$($r.data.total)（刚提交的是待审核，不该出现在这里）"
}

Step "4. 发送验证码 POST /admin/sms/send" {
    $r = Invoke-Api "$BaseUrl/admin/sms/send" Post @{ phone = $Phone }
    if ($r.code -ne 200) { throw "验证码发送失败：$($r.message)（一手机号一分钟只能发一次）" }
}

Step "5. 从 Redis 读验证码 sms:code:phone:$Phone" {
    $raw = docker compose exec -T redis redis-cli --no-auth-warning -a $redisPwd GET "sms:code:phone:$Phone"
    $script:smsCode = ($raw | Out-String).Trim().Trim('"')
    if ($smsCode -notmatch '^\d{6}$') { throw "没拿到 6 位验证码，原始值=[$raw] → 检查 Redis 连接与写入" }
    $ttl = docker compose exec -T redis redis-cli --no-auth-warning -a $redisPwd TTL "sms:code:phone:$Phone"
    Write-Host "  验证码=$smsCode  TTL=$($ttl|Out-String)"
}

Step "6. 管理员登录 POST /admin/login" {
    $r = Invoke-Api "$BaseUrl/admin/login" Post @{ username=$adminUser; password=$adminPass; phone=$Phone; smsCode=$smsCode }
    if ($r.code -ne 200 -or -not $r.data.token) { throw "登录失败：$($r.message)（admin 表未初始化/密码不对/被锁定5次）" }
    $script:token = $r.data.token
    Write-Host "  token=$($script:token.Substring(0,25))... username=$($r.data.username)"
}

$targetId = $null
Step "7. 管理列表 GET /message/list/all（带 Bearer）" {
    $r = Invoke-Api "$BaseUrl/message/list/all?status=0&pageNum=1&pageSize=10" Get $null $script:token
    if ($r.code -ne 200) { throw "被拒绝：$($r.message)（401→拦截器白名单或 JWT 密钥不匹配）" }
    if ($r.data.records.Count -eq 0) { throw "无待审核留言，检查第 2 步是否写入成功" }
    $script:targetId = $r.data.records[0].id
    Write-Host "  待审核 $($r.data.total) 条，取第一条 id=$targetId"
}

Step "8. 审核通过 POST /message/audit" {
    $r = Invoke-Api "$BaseUrl/message/audit" Post @{ id=$targetId; status=1 } $script:token
    if ($r.code -ne 200) { throw "审核失败：$($r.message)（已审核过的不能重复审核）" }
}

Step "9. 复核游客列表已包含该留言" {
    $r = Invoke-Api "$BaseUrl/message/list/pass" Get $null $null
    $hit = $r.data.records | Where-Object { $_.id -eq $targetId }
    if (-not $hit) { throw "审核通过后游客列表仍无 id=$targetId → 检查 status/deleted 字段" }
    Write-Host "  已可见：$($hit.content)"
}

Step "10. 注销 POST /admin/logout + 旧 token 应失效" {
    Invoke-Api "$BaseUrl/admin/logout" Post @{} $script:token | Out-Null
    $r = Invoke-Api "$BaseUrl/message/list/all" Get $null $script:token
    if ($r.code -eq 200) { throw "旧 token 仍可访问！黑名单未生效 → 检查 Redis key token:blacklist:* 与连通性" }
    Write-Host "  已按预期拒绝：$($r.message)"
    docker compose exec -T redis redis-cli --no-auth-warning -a $redisPwd --scan --pattern "token:black*" |
        ForEach-Object { if ($_) { Write-Host "  黑名单key: $_" } }
}

Write-Host "`n================ 验收结果 ================" -ForegroundColor Cyan
Write-Host "PASS=$pass FAIL=$fail" -ForegroundColor $(if ($fail -eq 0) { "Green" } else { "Red" })
if ($fail -gt 0) {
    Write-Host "排错入口：docker compose ps ; docker compose logs --since 5m message-app" -ForegroundColor Yellow
    exit 1
}
Write-Host "全部通过：MySQL(读写) + Redis(限流/验证码/黑名单) + JWT(签发/校验/注销) 均可用" -ForegroundColor Green