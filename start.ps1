# Sets up what is missing, then starts CVanner on this computer.
# Run it from anywhere:  powershell -ExecutionPolicy Bypass -File start.ps1
param([pscredential]$Login)

$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$nlp = Join-Path $root 'nlp'
$backend = Join-Path $root 'backend'
$frontend = Join-Path $root 'frontend'

function Stop-Setup($message) {
    Write-Host $message -ForegroundColor Red
    exit 1
}

function Invoke-Step($folder, $program, $arguments) {
    Push-Location $folder
    try { & $program @arguments } finally { Pop-Location }
    if ($LASTEXITCODE -ne 0) { Stop-Setup "This failed: $program $arguments" }
}

function Test-Port($port) {
    # The site listens on the IPv6 address, the other parts on the IPv4 one
    foreach ($address in [Net.IPAddress]::Loopback, [Net.IPAddress]::IPv6Loopback) {
        $client = New-Object Net.Sockets.TcpClient $address.AddressFamily
        try { $client.Connect($address, $port); return $true } catch { } finally { $client.Dispose() }
    }
    $false
}

function Save-Login($login) {
    # In a .properties file a backslash starts a code, so special characters are written as codes
    $escape = {
        param($text)
        -join ($text.ToCharArray() | ForEach-Object {
            if ("$_" -match '[A-Za-z0-9]') { $_ } else { '\u{0:x4}' -f [int]$_ }
        })
    }
    $network = $login.GetNetworkCredential()
    Set-Content -Path $loginFile -Encoding ascii -Value @(
        '# Your own MySQL login. Git ignores this file.'
        "spring.datasource.username=$(& $escape $login.UserName)"
        "spring.datasource.password=$(& $escape $network.Password)"
    )
}

# What must be installed already
foreach ($tool in 'java', 'npm') {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { Stop-Setup "Install $tool first. The README lists the versions." }
}
if ("$(cmd /c 'java -version 2>&1')" -notmatch 'version "(\d+)' -or [int]$Matches[1] -lt 21) { Stop-Setup 'CVanner needs JDK 21 or later.' }
if (-not (Test-Port 3306)) { Stop-Setup 'MySQL is not running on port 3306. Start it, then run this again.' }
foreach ($port in 8090, 8081, 5173) {
    if (Test-Port $port) { Stop-Setup "Port $port is in use. Close the CVanner windows that are still open, then run this again." }
}

# MySQL login: asked once, kept in a file that Git ignores
$loginFile = Join-Path $backend 'local.properties'
if (-not $Login -and -not $env:SPRING_DATASOURCE_PASSWORD -and -not (Test-Path $loginFile)) {
    Write-Host 'Your MySQL login is saved in backend\local.properties on this computer only.'
    $user = Read-Host 'MySQL user (Enter for root)'
    if (-not $user) { $user = 'root' }
    $Login = New-Object pscredential $user, (Read-Host 'MySQL password' -AsSecureString)
}
if ($Login) { Save-Login $Login }

# Skill service: set up again only when its package list changes
$python = Join-Path $nlp '.venv\Scripts\python.exe'
$installed = Join-Path $nlp '.venv\installed.txt'
$wanted = (Get-FileHash (Join-Path $nlp 'requirements.txt')).Hash
if (-not (Test-Path $installed) -or (Get-Content $installed) -ne $wanted) {
    Write-Host 'Setting up the skill service. This happens once and takes a few minutes.'
    if (-not (Test-Path $python)) {
        if (-not (Get-Command py -ErrorAction SilentlyContinue)) { Stop-Setup 'Install Python 3.12 from python.org first.' }
        Invoke-Step $nlp 'py' @('-3.12', '-m', 'venv', '.venv')
    }
    Invoke-Step $nlp $python @('-m', 'pip', 'install', '--quiet', '--disable-pip-version-check', '-r', 'requirements.txt')
    Set-Content -Path $installed -Value $wanted
}
Invoke-Step $nlp $python @('scripts\fetch_model.py')
if (-not (Test-Path (Join-Path $frontend 'node_modules'))) { Invoke-Step $frontend 'npm.cmd' @('ci') }

# Each part gets its own window. Closing the window stops that part.
function Start-Part($title, $folder, $command) {
    Start-Process cmd.exe -WorkingDirectory $folder -ArgumentList "/k title CVanner $title && $command"
}

function Wait-Port($title, $port, $seconds) {
    Write-Host "Waiting for the $title..."
    $end = (Get-Date).AddSeconds($seconds)
    while (-not (Test-Port $port)) {
        if ((Get-Date) -gt $end) { Stop-Setup "The $title did not start. Its window shows why." }
        Start-Sleep -Seconds 1
    }
}

Start-Part 'skill service' $nlp '.venv\Scripts\python -m uvicorn app.main:app --port 8090'
Start-Part 'site' $frontend 'npm run dev -- --strictPort'
Start-Part 'backend' $backend '.\mvnw.cmd spring-boot:run'
Wait-Port 'skill service' 8090 300
Wait-Port 'site' 5173 60
Wait-Port 'backend' 8081 300
Write-Host 'CVanner is running at http://localhost:5173' -ForegroundColor Green
