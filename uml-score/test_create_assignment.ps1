$headers = @{
    "Content-Type" = "application/json"
}

$body = @{
    name = "Test Assignment from Script"
    type = "usecase"
    questionText = "This is a test assignment created via script."
    items = @(
        @{
            title = "Test Rule 1"
            suggestion = "Suggestion 1"
            scoring = "Scoring 1"
        },
        @{
            title = "Test Rule 2"
            suggestion = "Suggestion 2"
            scoring = "Scoring 2"
        }
    )
} | ConvertTo-Json -Depth 5

try {
    $response = Invoke-RestMethod -Uri "http://localhost:8080/api/assignments" -Method Post -Headers $headers -Body $body
    Write-Host "Response:"
    $response | ConvertTo-Json
} catch {
    Write-Host "Error Status:" $_.Exception.Response.StatusCode
    $stream = $_.Exception.Response.GetResponseStream()
    $reader = New-Object System.IO.StreamReader($stream)
    $responseBody = $reader.ReadToEnd()
    Write-Host "Error Body:" $responseBody
}
