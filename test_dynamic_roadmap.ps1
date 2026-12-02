$ErrorActionPreference = "Stop"

$baseUrl = if ($env:API_BASE_URL) { $env:API_BASE_URL } else { "http://localhost:8080" }
$randSuffix = (Get-Random -Minimum 10000 -Maximum 99999).ToString()
$username = "multi_test_" + $randSuffix
$email = "multi_" + $randSuffix + "@questdsa.com"
$password = if ($env:TEST_USER_PASSWORD) { $env:TEST_USER_PASSWORD } else { "TestPass_" + $randSuffix + "!" }
$fullName = "Multi Test User"

Write-Host "=== 1. Registering test user: $username ==="
$regBody = @{
    username = $username
    email = $email
    password = $password
    fullName = $fullName
} | ConvertTo-Json

$regResp = Invoke-RestMethod -Uri "$baseUrl/api/auth/register" -Method Post -ContentType "application/json" -Body $regBody
Write-Host "Registered user ID: $($regResp.data.id)"

Write-Host "=== 2. Logging in to get token ==="
$loginBody = @{
    usernameOrEmail = $username
    password = $password
} | ConvertTo-Json

$loginResp = Invoke-RestMethod -Uri "$baseUrl/api/auth/login" -Method Post -ContentType "application/json" -Body $loginBody
$token = $loginResp.data.accessToken
$headers = @{
    "Authorization" = "Bearer $token"
    "Content-Type" = "application/json"
}
Write-Host "Login successful. Token acquired."

# Mark Question 1 as Done first to verify progress preservation
Write-Host "`n=== 3. Solving Question 1 to test progress preservation ==="
$statusBody = @{ status = "DONE" } | ConvertTo-Json
$progResp = Invoke-RestMethod -Uri "$baseUrl/api/progress/1/status" -Method Patch -Headers $headers -Body $statusBody
Write-Host "Question 1 status set to: $($progResp.data.status)"

$durations = @(15, 30, 45, 60, 90, 75)
$results = @()

foreach ($dur in $durations) {
    Write-Host "`n--------------------------------------------------"
    Write-Host "Testing Duration: $dur Days"
    Write-Host "--------------------------------------------------"

    # 1. Create/Activate Roadmap
    $createBody = @{
        name = "Personalized $dur-Day Test Plan"
        durationDays = $dur
        startDate = (Get-Date).ToString("yyyy-MM-dd")
    } | ConvertTo-Json

    $roadmapResp = Invoke-RestMethod -Uri "$baseUrl/api/roadmap" -Method Post -Headers $headers -Body $createBody
    $roadmap = $roadmapResp.data
    if ($roadmap.durationDays -ne $dur) {
        throw "Failed: expected durationDays $dur, got $($roadmap.durationDays)"
    }
    Write-Host "Roadmap created: ID $($roadmap.id), Duration: $($roadmap.durationDays) days, TotalQuestions: $($roadmap.totalQuestions)"

    # Verify completed questions preserved in roadmap
    if ($roadmap.completedQuestions -ne 1) {
        throw "Failed: completedQuestions in roadmap is $($roadmap.completedQuestions), expected 1"
    }

    # 2. Query /api/challenge/days
    $daysResp = Invoke-RestMethod -Uri "$baseUrl/api/challenge/days" -Method Get -Headers $headers
    $days = $daysResp.data
    $dayCount = $days.Count
    if ($dayCount -ne $dur) {
        throw "Failed: /api/challenge/days returned $dayCount days, expected $dur"
    }

    $allQIds = @()
    $minDaily = 9999
    $maxDaily = 0
    foreach ($d in $days) {
        $qCount = $d.questions.Count
        if ($qCount -lt $minDaily) { $minDaily = $qCount }
        if ($qCount -gt $maxDaily) { $maxDaily = $qCount }
        foreach ($q in $d.questions) {
            $allQIds += $q.questionId
        }
    }

    $totalScheduled = $allQIds.Count
    $uniqueCount = ($allQIds | Sort-Object -Unique).Count

    Write-Host "Day count in challenge/days: $dayCount (Expected: $dur)"
    Write-Host "Total scheduled questions: $totalScheduled (Expected: 403)"
    Write-Host "Unique scheduled questions: $uniqueCount (Expected: 403)"
    Write-Host "Daily question range: $minDaily to $maxDaily questions/day"

    if ($totalScheduled -ne 403) {
        throw "Failed: Total questions scheduled $totalScheduled != 403"
    }
    if ($uniqueCount -ne 403) {
        throw "Failed: Duplicate or missing questions! Unique count is $uniqueCount != 403"
    }

    # 3. Query /api/challenge/today
    $todayResp = Invoke-RestMethod -Uri "$baseUrl/api/challenge/today" -Method Get -Headers $headers
    $today = $todayResp.data
    Write-Host "Today assignment: currentDayNumber=$($today.currentDayNumber), message='$($today.message)', targetQuestionsCount=$($today.day.questions.Count)"
    
    if ($today.currentDayNumber -ne 1) {
        throw "Failed: currentDayNumber is $($today.currentDayNumber), expected 1"
    }
    if ($today.day.dayNumber -ne 1) {
        throw "Failed: today.day.dayNumber is $($today.day.dayNumber), expected 1"
    }
    if ($today.message -notlike "*$dur-Day Personalized Roadmap*") {
        throw "Failed: today message does not mention $dur-Day Personalized Roadmap: '$($today.message)'"
    }

    # 4. Query /api/challenge (overview)
    $overviewResp = Invoke-RestMethod -Uri "$baseUrl/api/challenge" -Method Get -Headers $headers
    $overview = $overviewResp.data
    Write-Host "Challenge Overview: totalDays=$($overview.totalDays), totalQuestions=$($overview.totalQuestions), completedQuestions=$($overview.completedQuestions)"
    if ($overview.totalDays -ne $dur) {
        throw "Failed: overview totalDays is $($overview.totalDays), expected $dur"
    }
    if ($overview.completedQuestions -ne 1) {
        throw "Failed: overview completedQuestions is $($overview.completedQuestions), expected 1"
    }

    $results += [PSCustomObject]@{
        Duration = "$dur Days"
        DayCount = $dayCount
        TotalScheduled = $totalScheduled
        UniqueQuestions = $uniqueCount
        MinDaily = $minDaily
        MaxDaily = $maxDaily
        TodayDay = "Day $($today.currentDayNumber) of $dur"
        TodayCount = $today.day.questions.Count
        CompletedPreserved = "$($overview.completedQuestions)/$($overview.totalQuestions)"
        Status = "PASS"
    }
}

Write-Host "`n=========================================================================================================="
Write-Host "=== MULTI-DURATION DYNAMIC ROADMAP TEST SUMMARY ==="
Write-Host "=========================================================================================================="
$results | Format-Table -AutoSize
