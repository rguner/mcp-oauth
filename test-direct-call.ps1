# Test direct HTTP call with query parameter
$token = (Invoke-RestMethod -Uri "http://localhost:9000/token?username=testuser" -Method Post).token
Write-Host "Token: $token"
Write-Host ""
Write-Host "Testing query parameter auth:"
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8080/sse?access_token=$token" -Method Get -TimeoutSec 2
    Write-Host "Success: $($response.StatusCode)"
} catch {
    Write-Host "Failed: $($_.Exception.Message)"
    Write-Host "Status: $($_.Exception.Response.StatusCode.value__)"
}
