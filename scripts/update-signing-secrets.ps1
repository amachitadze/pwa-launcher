# Re-uploads the signing key secrets and starts a new APK build.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

$signing = Join-Path $HOME '.avma-signing'
function Assert-Ok($what) { if ($LASTEXITCODE -ne 0) { throw "$what failed" } }

gh secret set KEYSTORE_BASE64 --body ([Convert]::ToBase64String([IO.File]::ReadAllBytes((Join-Path $signing 'pwa-launcher-release.p12'))))
Assert-Ok 'Saving KEYSTORE_BASE64'
gh secret set STORE_PASSWORD --body ((Get-Content (Join-Path $signing 'pwa-launcher-password.txt') -Raw).Trim())
Assert-Ok 'Saving STORE_PASSWORD'

git push
Assert-Ok 'git push'
gh workflow run android.yml
Assert-Ok 'Starting the build'
Write-Host 'Build started.'
