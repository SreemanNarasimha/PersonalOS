<#
  Sets the secret app settings on the Azure web app. Run it in your own PowerShell window; you type the values,
  they are never shown on screen, written to disk for longer than the call, or printed back.

    .\scripts\azure-set-secrets.ps1
#>
param(
	[string]$ResourceGroup = "sreeman-org",
	[string]$WebApp = "SreemanOS"
)

$az = (Get-Command az -ErrorAction SilentlyContinue).Source
if (-not $az) { $az = "C:\Program Files\Microsoft SDKs\Azure\CLI2\wbin\az.cmd" }

function Read-PlainSecret([string]$prompt) {
	$secure = Read-Host $prompt -AsSecureString
	$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
	try { [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
	finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
}

$dbPassword = Read-PlainSecret "Database password for SreeAdmin"
$adminEmail = Read-Host "Admin login email (becomes your dashboard login)"
$adminPassword = Read-PlainSecret "Admin dashboard password (at least 12 characters)"
$revalidate = Read-PlainSecret "Revalidate secret (long random string; use the same one in Vercel later)"

if ($adminPassword.Length -lt 12) { throw "Admin password must be at least 12 characters." }
if ($revalidate.Length -lt 16) { throw "Revalidate secret should be at least 16 characters." }

# A temp file avoids shell quoting problems with special characters; it is deleted straight after.
$tmp = Join-Path $env:TEMP ("appsettings-" + [guid]::NewGuid().ToString("N") + ".json")
try {
	$json = [ordered]@{
		SPRING_DATASOURCE_PASSWORD = $dbPassword
		ADMIN_EMAIL                = $adminEmail
		ADMIN_INITIAL_PASSWORD     = $adminPassword
		REVALIDATE_SECRET          = $revalidate
	} | ConvertTo-Json
	[IO.File]::WriteAllText($tmp, $json, (New-Object Text.UTF8Encoding($false)))
	& $az webapp config appsettings set -g $ResourceGroup -n $WebApp --settings "@$tmp" -o none
	if ($LASTEXITCODE -ne 0) { throw "az failed (exit $LASTEXITCODE)" }
	Write-Host "Done. The four secret settings are saved on $WebApp." -ForegroundColor Green
}
finally {
	if (Test-Path $tmp) { Remove-Item $tmp -Force }
}
