# Run while FixitApplication is running. Creates dummy data, so use it only locally.
$base = "http://localhost:8080/api"
$AdminPassword = "admin12345"

function Api($method, $path, $token, $body) {
    $p = @{ Method = $method; Uri = "$base$path" }
    if ($token) { $p.Headers = @{ Authorization = "Bearer $token" } }
    if ($body) { $p.Body = ($body | ConvertTo-Json); $p.ContentType = "application/json" }
    $script:last = "$method $path  sent: $($p.Body)"
    $r = Invoke-RestMethod @p
    return $r
}
$script:failed = 0
function Check($name, $ok) {
    if (-not $ok) { $script:failed++ }
    if ($ok) { Write-Host "PASS  $name" -ForegroundColor Green }
    else { Write-Host "FAIL  $name" -ForegroundColor Red }
}
function Refused($name, $code, [scriptblock]$action) {
    try { & $action | Out-Null; Check $name $false }
    catch { Check $name ($_.Exception.Response.StatusCode.value__ -eq $code) }
}
function NewUser($role) {
    $n = Get-Random -Minimum 10000000 -Maximum 99999999
    $body = @{ name = "$role $n"; email = "t$n@test.com"; phone = "90$n"; password = "password123"
               role = $role; trade = "PLUMBER"; area = "Test Area"; city = "Pune" }
    $s = Api Post "/auth/register" $null $body
    return $s
}

try {
    $web = Invoke-WebRequest -UseBasicParsing -Uri "$base/providers" -Headers @{ Origin = "http://localhost:5173" }
    Check "Browser access (CORS) is allowed" ($web.Headers["Access-Control-Allow-Origin"] -eq "http://localhost:5173")
    $pro = NewUser "PROVIDER"
    $cus = NewUser "CUSTOMER"
    $admin = Api Post "/auth/login" $null @{ email = "admin@fixit.local"; password = $AdminPassword }

    $public = Api Get "/providers"
    Check "Pending provider is hidden" (-not ($public | Where-Object name -eq $pro.name))

    Refused "Customer cannot open admin list" 403 { Api Get "/admin/providers" $cus.token }

    $pending = Api Get "/admin/providers" $admin.token
    $id = ($pending | Where-Object name -eq $pro.name).id
    Api Put "/admin/providers/${id}?status=VERIFIED" $admin.token | Out-Null

    $public = Api Get "/providers"
    $listed = $public | Where-Object name -eq $pro.name
    Check "Verified provider is listed" ($null -ne $listed)
    Check "Public listing has no phone" (-not $listed.phone)

    $service = Api Post "/services" $pro.token @{ name = "Tap repair"; price = 200; minutes = 60 }
    $start = (Get-Date).Date.AddDays(2).AddHours(10)
    foreach ($offset in 0, 30) {
        $when = $start.AddMinutes($offset).ToString("yyyy-MM-ddTHH:mm:ss")
        Api Post "/bookings" $cus.token @{ serviceId = $service.id; scheduledAt = $when; address = "Test address" } | Out-Null
    }

    $jobs = Api Get "/bookings" $pro.token
    $jobs = @($jobs | Sort-Object scheduledAt)
    Check "Phone hidden before accepting" (-not $jobs[0].phone)
    $first = "/bookings/$($jobs[0].id)"

    Api Put "${first}?status=ACCEPTED" $pro.token | Out-Null
    Refused "Overlapping job is refused" 409 { Api Put "/bookings/$($jobs[1].id)?status=ACCEPTED" $pro.token }
    Refused "Cannot review an unfinished job" 400 { Api Post "$first/review" $cus.token @{ stars = 5 } }

    Api Put "${first}?status=IN_PROGRESS" $pro.token | Out-Null
    Api Put "${first}?status=COMPLETED" $pro.token | Out-Null
    Api Post "$first/review" $cus.token @{ stars = 5; comment = "Good work" } | Out-Null
    Check "Review was posted" $true
    Refused "Second review is refused" 409 { Api Post "$first/review" $cus.token @{ stars = 1 } }

    $steps = Api Get "$first/history" $cus.token
    Check "Timeline has all four steps" (@($steps).Count -eq 4)

    Api Put "/services/$($service.id)" $pro.token @{ name = "Tap repair"; price = 250; minutes = 60; active = $false } | Out-Null
    $later = $start.AddDays(1).ToString("yyyy-MM-ddTHH:mm:ss")
    Refused "Inactive service cannot be booked" 400 { Api Post "/bookings" $cus.token @{ serviceId = $service.id; scheduledAt = $later; address = "Test address" } }
    $after = Api Get "/bookings" $pro.token
    Check "Old booking keeps its price" (@($after | Where-Object price -ne 200).Count -eq 0)
    Refused "Customer cannot edit a service" 403 { Api Put "/services/$($service.id)" $cus.token @{ name = "x"; price = 1; minutes = 60; active = $true } }

    Api Put "/profile" $pro.token @{ area = "New Area"; city = "Pune" } | Out-Null
    $public = Api Get "/providers"
    Check "Profile change shows publicly" (($public | Where-Object name -eq $pro.name).area -eq "New Area")

    Api Put "/services/$($service.id)" $pro.token @{ name = "Tap repair"; price = 250; minutes = 60; active = $true } | Out-Null
    $night = $start.AddDays(1).AddHours(10).ToString("yyyy-MM-ddTHH:mm:ss")
    Refused "Booking after closing time is refused" 400 { Api Post "/bookings" $cus.token @{ serviceId = $service.id; scheduledAt = $night; address = "Test address" } }
    $off = (([int]$start.AddDays(1).DayOfWeek + 6) % 7) + 1
    Api Put "/hours" $pro.token @{ days = @(1..7 | Where-Object { $_ -ne $off }); start = "09:00"; end = "18:00" } | Out-Null
    Refused "Booking on a day off is refused" 400 { Api Post "/bookings" $cus.token @{ serviceId = $service.id; scheduledAt = $later; address = "Test address" } }
    Refused "Closing before opening is refused" 400 { Api Put "/hours" $pro.token @{ days = @(1, 2); start = "18:00"; end = "09:00" } }

    Refused "Admin cannot set a provider back to pending" 400 { Api Put "/admin/providers/${id}?status=PENDING" $admin.token }
    $day = $start.ToString("yyyy-MM-dd")
    $slot = @{ serviceId = $service.id; scheduledAt = $start.AddHours(3).ToString("yyyy-MM-ddTHH:mm:ss"); address = "Test address" }
    Api Post "/blocked-dates" $pro.token @{ date = $day } | Out-Null
    Refused "Blocked date cannot be booked" 400 { Api Post "/bookings" $cus.token $slot }
    Api Delete "/blocked-dates/$day" $pro.token | Out-Null
    Api Post "/bookings" $cus.token $slot | Out-Null
    Check "Unblocked date can be booked" $true

    $me = Api Get "/account" $cus.token
    Refused "Wrong current password is refused" 400 { Api Put "/account/password" $cus.token @{ current = "nope12345"; next = "newpass123" } }
    Api Put "/account/password" $cus.token @{ current = "password123"; next = "newpass123" } | Out-Null
    $again = Api Post "/auth/login" $null @{ email = $me.email; password = "newpass123" }
    Check "New password works" ($null -ne $again.token)
    Api Put "/favourites/$id" $cus.token | Out-Null
    $saved = Api Get "/favourites" $cus.token
    Check "Favourite is saved" (@($saved) -contains $id)
    $slot.scheduledAt = $start.AddHours(5).ToString("yyyy-MM-ddTHH:mm:ss")
    Api Post "/bookings" $cus.token $slot | Out-Null
    $mine = Api Get "/bookings" $cus.token
    $cancelled = $mine | Sort-Object id -Descending | Select-Object -First 1
    Api Put "/bookings/$($cancelled.id)?status=CANCELLED&reason=Changed%20plans" $cus.token | Out-Null
    $mine = Api Get "/bookings" $cus.token
    Check "Cancellation reason is kept" (($mine | Where-Object id -eq $cancelled.id).cancelReason -eq "Changed plans")

    $alerts = Api Get "/notifications" $pro.token
    Check "Provider gets notifications" (@($alerts).Count -gt 0)
    $got = Api Get "/my/reviews" $pro.token
    $review = @($got)[0]
    Refused "Customer cannot reply to a review" 404 { Api Put "/reviews/$($review.id)/reply" $cus.token @{ reply = "x" } }
    Api Put "/reviews/$($review.id)/reply" $pro.token @{ reply = "Thank you" } | Out-Null
    $got = Api Get "/my/reviews" $cus.token
    Check "Customer sees the reply" (@($got)[0].reply -eq "Thank you")
    Api Put "/account" $cus.token @{ name = $me.name; phone = $me.phone; address = "12 Test Street" } | Out-Null
    $saved = Api Get "/account" $cus.token
    Check "Address is saved" ($saved.address -eq "12 Test Street")

    $job = @(Api Get "/bookings" $cus.token)[0]
    Api Post "/complaints" $cus.token @{ bookingId = $job.id; message = "Test complaint" } | Out-Null
    Refused "Customer cannot see all complaints" 403 { Api Get "/admin/complaints" $cus.token }
    $all = Api Get "/admin/complaints" $admin.token
    Api Put "/admin/complaints/$(@($all)[0].id)" $admin.token @{ response = "Looking into it" } | Out-Null
    $own = Api Get "/complaints" $cus.token
    Check "Complaint gets an admin reply" (@($own)[0].response -eq "Looking into it")

    if ($script:failed -eq 0) { Write-Host "ALL CHECKS PASSED" -ForegroundColor Green }
    else { Write-Host "$($script:failed) CHECK(S) FAILED" -ForegroundColor Red }
}
catch {
    Write-Host "Request: $script:last"
    Write-Host "Server said: $($_.ErrorDetails.Message)"
    Write-Host "STOPPED at line $($_.InvocationInfo.ScriptLineNumber): $($_.Exception.Message)" -ForegroundColor Red
}
