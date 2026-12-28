# One-time setup: creates the private GitHub repository, stores the signing key as
# repository secrets and pushes main. Run it after "gh auth login".
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

$signing = Join-Path $HOME '.avma-signing'
$keystore = Join-Path $signing 'pwa-launcher-release.p12'
$passFile = Join-Path $signing 'pwa-launcher-password.txt'
if (-not (Test-Path $keystore) -or -not (Test-Path $passFile)) { throw "Signing key not found in $signing" }

function Assert-Ok($what) { if ($LASTEXITCODE -ne 0) { throw "$what failed" } }

gh auth status
Assert-Ok 'GitHub login check (run: gh auth login)'

gh repo create pwa-launcher --private --source . --remote origin
Assert-Ok 'Repository creation'

gh secret set KEYSTORE_BASE64 --body ([Convert]::ToBase64String([IO.File]::ReadAllBytes($keystore)))
Assert-Ok 'Saving KEYSTORE_BASE64'
gh secret set STORE_PASSWORD --body ((Get-Content $passFile -Raw).Trim())
Assert-Ok 'Saving STORE_PASSWORD'

git push -u origin main
Assert-Ok 'git push'

Write-Host ''
Write-Host 'Done. The APK build is running:'
gh workflow run android.yml
Assert-Ok 'Starting the build'
gh repo view --json url --jq .url
