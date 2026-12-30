param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$ApiKey = ""
)

$ErrorActionPreference = "Stop"
$headers = @{}
if ($ApiKey) {
    $headers["X-API-Key"] = $ApiKey
}

Write-Host "1. Checking /actuator/health..." -ForegroundColor Cyan
$health = Invoke-RestMethod -Uri "$BaseUrl/actuator/health" -Method Get
Write-Host "   Status: $($health.status)"

Write-Host "2. Checking /api/v1/repositories/octocat/Hello-World..." -ForegroundColor Cyan
$repo = Invoke-RestMethod -Uri "$BaseUrl/api/v1/repositories/octocat/Hello-World" -Headers $headers -Method Get
Write-Host "   Repo: $($repo.fullName), Files: $($repo.fileCount)"

Write-Host "3. Indexing octocat/Hello-World (without embeddings for fast smoke test)..." -ForegroundColor Cyan
$indexBody = @{ maxFiles = 5; generateEmbeddings = $false } | ConvertTo-Json
$indexed = Invoke-RestMethod -Uri "$BaseUrl/api/v1/repositories/octocat/Hello-World/index" -Headers $headers -Method Post -ContentType "application/json" -Body $indexBody
Write-Host "   Files processed: $($indexed.filesProcessed), Chunks stored: $($indexed.chunksStored)"

Write-Host "4. Checking /api/v1/repositories/octocat/Hello-World/status..." -ForegroundColor Cyan
$status = Invoke-RestMethod -Uri "$BaseUrl/api/v1/repositories/octocat/Hello-World/status" -Headers $headers -Method Get
Write-Host "   Chunk count: $($status.chunkCount)"

Write-Host "Smoke test PASSED!" -ForegroundColor Green
