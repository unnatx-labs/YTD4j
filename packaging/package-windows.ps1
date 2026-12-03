<#
.SYNOPSIS
    Builds a self-contained Windows distribution of YTD4j using jlink + jpackage.
.DESCRIPTION
    Supports building an MSI installer (-Type msi), EXE installer (-Type exe),
    portable app-image (-Type app-image), portable ZIP (-Type portable-zip),
    or both MSI + portable ZIP (-Type all).
.EXAMPLE
    .\packaging\package-windows.ps1 -Type portable-zip
    .\packaging\package-windows.ps1 -Type all -Version 0.1.0
#>
[CmdletBinding()]
param(
    [ValidateSet("msi", "exe", "app-image", "portable-zip", "all")]
    [string]$Type = "portable-zip",

    [string]$Version = "",

    [switch]$SkipBuild
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
Push-Location $RepoRoot

try {
    function Resolve-JdkTool([string]$ToolName) {
        if ($env:JAVA_HOME) {
            $candidate = Join-Path $env:JAVA_HOME "bin\$ToolName.exe"
            if (Test-Path $candidate) { return $candidate }
        }
        $cmd = Get-Command $ToolName -ErrorAction SilentlyContinue
        if ($cmd) { return $cmd.Source }

        # Fallback: locate alongside java.exe or common JDK install roots
        $javaCmd = Get-Command java -ErrorAction SilentlyContinue
        if ($javaCmd) {
            $javaDir = Split-Path -Parent $javaCmd.Source
            $candidate = Join-Path $javaDir "$ToolName.exe"
            if (Test-Path $candidate) { return $candidate }
        }
        $jdkRoots = Get-ChildItem "C:\Program Files\Java" -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending
        foreach ($dir in $jdkRoots) {
            $candidate = Join-Path $dir.FullName "bin\$ToolName.exe"
            if (Test-Path $candidate) { return $candidate }
        }
        throw "Unable to locate $ToolName.exe. Please install JDK 21+ and set JAVA_HOME."
    }

    $Jlink = Resolve-JdkTool "jlink"
    $Jpackage = Resolve-JdkTool "jpackage"

    # Extract version from pom.xml if not explicitly passed
    [xml]$Pom = Get-Content (Join-Path $RepoRoot "pom.xml")
    $PomVersion = $Pom.project.version
    if ([string]::IsNullOrWhiteSpace($Version)) {
        $Version = $PomVersion
    }

    # jpackage --app-version requires numeric MAJOR.MINOR.PATCH (no -SNAPSHOT / -rc.1)
    $AppVersion = ($Version -replace '-.*$', '')
    if ($AppVersion -notmatch '^\d+\.\d+\.\d+$') {
        throw "Invalid numeric version derived from '$Version': '$AppVersion'"
    }

    if (-not $SkipBuild) {
        Write-Host "==> Building and staging JARs with Maven (-Pdist)..." -ForegroundColor Cyan
        & mvn --batch-mode --no-transfer-progress -Pdist -DskipTests package
        if ($LASTEXITCODE -ne 0) { throw "Maven build failed." }
    }

    $InputDir = Join-Path $RepoRoot "target\jpackage-input"
    $MainJarItem = Get-ChildItem $InputDir -Filter "ytd4j-*.jar" | Select-Object -First 1
    if (-not $MainJarItem) {
        throw "Main JAR ytd4j-*.jar not found in $InputDir. Run without -SkipBuild first."
    }

    $Modules = (Get-Content (Join-Path $PSScriptRoot "jlink-modules.txt") -Raw).Trim()
    $RuntimeDir = Join-Path $RepoRoot "target\runtime-image"
    $DistDir = Join-Path $RepoRoot "target\dist"
    $AppImageStage = Join-Path $DistDir "stage"
    $IconPath = Join-Path $PSScriptRoot "icons\ytd4j.ico"
    $LicensePath = Join-Path $RepoRoot "LICENSE"
    $UpgradeUuid = "7f9c4b2e-8a31-4d56-9c10-2e6f8a1b4d90"

    if (Test-Path $RuntimeDir) { Remove-Item $RuntimeDir -Recurse -Force }
    if (Test-Path $AppImageStage) { Remove-Item $AppImageStage -Recurse -Force }
    New-Item -ItemType Directory -Path $DistDir -Force | Out-Null

    Write-Host "==> Building trimmed Java runtime with jlink..." -ForegroundColor Cyan
    & $Jlink `
        --add-modules $Modules `
        --strip-debug `
        --no-man-pages `
        --no-header-files `
        --compress=zip-6 `
        --output $RuntimeDir
    if ($LASTEXITCODE -ne 0) { throw "jlink failed." }

    $CommonArgs = @(
        "--name", "YTD4j",
        "--app-version", $AppVersion,
        "--vendor", "unnatx-labs",
        "--copyright", "Copyright (c) unnatx-labs",
        "--description", "Cross-platform YouTube video and playlist downloader wrapping yt-dlp and ffmpeg",
        "--input", $InputDir,
        "--main-jar", $MainJarItem.Name,
        "--main-class", "com.unnatxlabs.ytd4j.Ytd4jApplication",
        "--runtime-image", $RuntimeDir,
        "--icon", $IconPath,
        "--java-options", "-XX:+UseG1GC",
        "--java-options", "-Dflatlaf.useWindowDecorations=true"
    )

    if ($Type -in @("app-image", "portable-zip", "all")) {
        Write-Host "==> Creating Windows native app-image..." -ForegroundColor Cyan
        New-Item -ItemType Directory -Path $AppImageStage -Force | Out-Null
        & $Jpackage --type app-image --dest $AppImageStage @CommonArgs
        if ($LASTEXITCODE -ne 0) { throw "jpackage app-image failed." }

        if ($Type -in @("portable-zip", "all")) {
            $ZipName = "YTD4j-$Version-windows-x64-portable.zip"
            $ZipPath = Join-Path $DistDir $ZipName
            if (Test-Path $ZipPath) { Remove-Item $ZipPath -Force }
            Write-Host "==> Archiving portable ZIP: $ZipName" -ForegroundColor Cyan
            Compress-Archive -Path (Join-Path $AppImageStage "YTD4j") -DestinationPath $ZipPath -CompressionLevel Optimal
            Write-Host "    Created: $ZipPath" -ForegroundColor Green
        }
    }

    if ($Type -in @("msi", "exe", "all")) {
        $InstallerType = if ($Type -eq "exe") { "exe" } else { "msi" }
        Write-Host "==> Creating Windows $InstallerType installer..." -ForegroundColor Cyan

        # Ensure WiX v3 bin directory is on PATH if installed in standard locations
        foreach ($WixBin in @("C:\Program Files (x86)\WiX Toolset v3.14\bin", "C:\Program Files (x86)\WiX Toolset v3.11\bin")) {
            if ((Test-Path $WixBin) -and ($env:Path -notlike "*$WixBin*")) {
                $env:Path = "$WixBin;$env:Path"
            }
        }

        $InstallerTempOut = Join-Path $DistDir "installer-out"
        if (Test-Path $InstallerTempOut) { Remove-Item $InstallerTempOut -Recurse -Force }
        New-Item -ItemType Directory -Path $InstallerTempOut -Force | Out-Null

        & $Jpackage `
            --type $InstallerType `
            --dest $InstallerTempOut `
            @CommonArgs `
            --license-file $LicensePath `
            --win-dir-chooser `
            --win-menu `
            --win-menu-group "YTD4j" `
            --win-shortcut `
            --win-shortcut-prompt `
            --win-per-user-install `
            --win-upgrade-uuid $UpgradeUuid
        if ($LASTEXITCODE -ne 0) { throw "jpackage $InstallerType failed. Ensure WiX Toolset is installed." }

        $BuiltInstaller = Get-ChildItem $InstallerTempOut -Filter "*.$InstallerType" | Select-Object -First 1
        if (-not $BuiltInstaller) {
            throw "Expected .$InstallerType installer was not found in $InstallerTempOut."
        }
        $FinalInstallerName = "YTD4j-$Version-windows-x64.$InstallerType"
        $FinalInstallerPath = Join-Path $DistDir $FinalInstallerName
        Move-Item $BuiltInstaller.FullName $FinalInstallerPath -Force
        Remove-Item $InstallerTempOut -Recurse -Force
        Write-Host "    Created: $FinalInstallerPath" -ForegroundColor Green
    }

    Write-Host "==> Windows packaging complete!" -ForegroundColor Green
}
finally {
    Pop-Location
}
