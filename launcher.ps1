param(
   [string]$Nickname = "",
   [ValidatePattern('^[A-Za-z0-9_-]*$')]
   [string]$Instance = ""
)

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
Add-Type -AssemblyName System.IO.Compression.FileSystem

trap {
   Write-Host ("Error: " + $_.Exception.Message)
   exit 1
}

$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$Runtime = Join-Path ([Environment]::GetFolderPath("ApplicationData")) ".minecraft/Templar"
$JavaDir = Join-Path $Runtime "java"
$JavaExe = Join-Path $JavaDir "bin/java.exe"
$SharedGameDir = Join-Path $Runtime "game"
$GameDir = if ([string]::IsNullOrWhiteSpace($Instance)) { $SharedGameDir } else { Join-Path $Runtime ("instances/" + $Instance) }
$NewInstance = ($GameDir -ne $SharedGameDir) -and (-not (Test-Path -LiteralPath $GameDir))
$AssetsDir = Join-Path $SharedGameDir "assets"
$LibrariesDir = Join-Path $SharedGameDir "libraries"
$VersionsDir = Join-Path $SharedGameDir "versions"
$CacheDir = Join-Path $Runtime "cache"
$JavaArchive = Join-Path $CacheDir "temurin25.zip"
$NativesDir = Join-Path $GameDir "natives"
$LocalMods = Join-Path $Root "launcher/mods"
$ClientJar = Join-Path $Root "launcher/client/templar.jar"

function Log([string]$Message) {
   Write-Host $Message
}

function Ensure-Dir([string]$Path) {
   if (-not (Test-Path -LiteralPath $Path)) {
      New-Item -ItemType Directory -Force -Path $Path | Out-Null
   }
}

function Get-FileDigest([string]$Path, [ValidateSet("SHA1", "SHA256")][string]$Algorithm = "SHA1") {
   $hasher = if ($Algorithm -eq "SHA256") {
      [Security.Cryptography.SHA256]::Create()
   } else {
      [Security.Cryptography.SHA1]::Create()
   }
   $stream = $null
   try {
      $stream = [IO.File]::OpenRead($Path)
      return [BitConverter]::ToString($hasher.ComputeHash($stream)).Replace("-", "").ToLowerInvariant()
   } finally {
      if ($null -ne $stream) { $stream.Dispose() }
      $hasher.Dispose()
   }
}

function Download-File([string]$Url, [string]$Path, [string]$Sha1 = "", [switch]$Quiet) {
   if (Test-Path -LiteralPath $Path) {
      if ([string]::IsNullOrWhiteSpace($Sha1)) { return }
      $have = Get-FileDigest -Path $Path -Algorithm SHA1
      if ($have -eq $Sha1.ToLowerInvariant()) { return }
   }

   Ensure-Dir (Split-Path -Parent $Path)
   if (-not $Quiet) { Log ("Downloading: " + [IO.Path]::GetFileName($Path)) }
   $part = $Path + ".part"

   for ($attempt = 1; $attempt -le 4; $attempt++) {
      try {
         if (Test-Path -LiteralPath $part) { Remove-Item -LiteralPath $part -Force }
         Invoke-WebRequest -UseBasicParsing -Uri $Url -OutFile $part -TimeoutSec 600
         if (Test-Path -LiteralPath $Path) { Remove-Item -LiteralPath $Path -Force }
         Move-Item -LiteralPath $part -Destination $Path -Force
         if (-not [string]::IsNullOrWhiteSpace($Sha1)) {
            $got = Get-FileDigest -Path $Path -Algorithm SHA1
            if ($got -ne $Sha1.ToLowerInvariant()) {
               Remove-Item -LiteralPath $Path -Force
               throw "Checksum mismatch: $([IO.Path]::GetFileName($Path))"
            }
         }
         return
      } catch {
         if (Test-Path -LiteralPath $part) { Remove-Item -LiteralPath $part -Force -ErrorAction SilentlyContinue }
         if ($attempt -ge 4) { throw ("Download failed: " + $Url + " :: " + $_.Exception.Message) }
         Start-Sleep -Seconds (2 * $attempt)
      }
   }
}

function Get-CachedJson([string]$Path, [string]$Url) {
   if (-not (Test-Path -LiteralPath $Path)) {
      Download-File -Url $Url -Path $Path
   }
   return (Get-Content -LiteralPath $Path -Raw | ConvertFrom-Json)
}

function Test-Allowed($Library) {
   if ($null -eq $Library.rules -or @($Library.rules).Count -eq 0) { return $true }
   $allowed = $false
   foreach ($rule in @($Library.rules)) {
      $match = $true
      if ($null -ne $rule.os) {
         if ($rule.os.name -and $rule.os.name -ne "windows") { $match = $false }
         if ($rule.os.arch -and $rule.os.arch -ne "x86_64") { $match = $false }
      }
      if ($match) { $allowed = ($rule.action -eq "allow") }
   }
   return $allowed
}

function Expand-Natives([string]$Jar) {
   if (-not (Test-Path -LiteralPath $Jar)) { return }
   $zip = [System.IO.Compression.ZipFile]::OpenRead($Jar)
   try {
      foreach ($entry in $zip.Entries) {
         if ([IO.Path]::GetExtension($entry.Name) -eq ".dll") {
            $target = Join-Path $NativesDir $entry.Name
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $target, $true)
         }
      }
   } finally {
      $zip.Dispose()
   }
}

function Get-MavenPath([string]$Name) {
   $p = $Name.Split(":")
   $classifier = ""
   if ($p.Count -gt 3) { $classifier = "-" + $p[3] }
   return ($p[0].Replace(".", "/") + "/" + $p[1] + "/" + $p[2] + "/" + $p[1] + "-" + $p[2] + $classifier + ".jar")
}

$script:classpath = New-Object System.Collections.Generic.List[string]
$script:classpathSeen = @{}

function Add-Classpath([string]$Path) {
   if ((Test-Path -LiteralPath $Path) -and -not $script:classpathSeen.ContainsKey($Path)) {
      $script:classpathSeen[$Path] = $true
      $script:classpath.Add($Path) | Out-Null
   }
}

Ensure-Dir $Runtime
Ensure-Dir $GameDir
if ($NewInstance) {
   # Copy preferences once. Each client keeps its own mods, native DLLs, logs and writable config.
   foreach ($relative in @("options.txt", "servers.dat", "config", "Templar/config", "Templar/friends.json")) {
      $source = Join-Path $SharedGameDir $relative
      if (Test-Path -LiteralPath $source) {
         $destination = Join-Path $GameDir $relative
         Ensure-Dir (Split-Path -Parent $destination)
         Copy-Item -LiteralPath $source -Destination $destination -Recurse -Force
      }
   }
   Log ("Separate instance: " + $GameDir)
}
Ensure-Dir $CacheDir
Ensure-Dir $NativesDir
Ensure-Dir (Join-Path $GameDir "mods")
Ensure-Dir (Join-Path $GameDir "resourcepacks")
Ensure-Dir $AssetsDir

$props = @{}
$propsPath = Join-Path $Root "gradle.properties"
if (Test-Path -LiteralPath $propsPath) {
   foreach ($line in Get-Content -LiteralPath $propsPath) {
      $idx = $line.IndexOf("=")
      if ($idx -gt 0 -and -not $line.TrimStart().StartsWith("#")) {
         $props[$line.Substring(0, $idx).Trim()] = $line.Substring($idx + 1).Trim()
      }
   }
}
$Mc = if ($props["minecraft_version"]) { $props["minecraft_version"] } else { "26.2" }
$Loader = if ($props["loader_version"]) { $props["loader_version"] } else { "0.19.5" }

if (-not (Test-Path -LiteralPath $JavaExe)) {
   if (-not (Test-Path -LiteralPath $JavaArchive)) {
      Log "Downloading Java 25 (Adoptium Temurin)..."
      Download-File -Url "https://api.adoptium.net/v3/binary/latest/25/ga/windows/x64/jdk/hotspot/normal/eclipse" -Path $JavaArchive -Quiet
   }
   $javaTmp = Join-Path $CacheDir "java-extract"
   if (Test-Path -LiteralPath $javaTmp) { Remove-Item -LiteralPath $javaTmp -Recurse -Force }
   Ensure-Dir $javaTmp
   Expand-Archive -LiteralPath $JavaArchive -DestinationPath $javaTmp -Force
   $javaCandidates = @(Get-ChildItem -LiteralPath $javaTmp -Recurse -File -Filter "java.exe" | Where-Object { $_.Directory.Name -eq "bin" })
   if ($javaCandidates.Count -eq 0) { throw "bin/java.exe not found in Java archive" }
   $jdkRoot = Split-Path -Parent (Split-Path -Parent $javaCandidates[0].FullName)
   if (Test-Path -LiteralPath $JavaDir) { Remove-Item -LiteralPath $JavaDir -Recurse -Force }
   Move-Item -LiteralPath $jdkRoot -Destination $JavaDir
   Remove-Item -LiteralPath $javaTmp -Recurse -Force -ErrorAction SilentlyContinue
}
Remove-Item -LiteralPath $JavaArchive -Force -ErrorAction SilentlyContinue

$savedEap = $ErrorActionPreference
$ErrorActionPreference = "Continue"
$javaText = (& $JavaExe -version 2>&1 | Out-String)
$ErrorActionPreference = $savedEap
if ($javaText -notmatch 'version "25') { throw ("Java 25 required, found: " + $javaText.Trim()) }
Log ("Java: " + $javaText.Split([char]10)[0].Trim())

$built = Join-Path $Root "build/libs/templar-run.jar"
$gradle = Join-Path $Root "gradlew.bat"
if ((Test-Path -LiteralPath $gradle) -and (Test-Path -LiteralPath (Join-Path $Root "src/client"))) {
   Log "Building client from current sources..."
   $env:JAVA_HOME = $JavaDir
   & $gradle --project-dir $Root build --console=plain
   if ($LASTEXITCODE -ne 0) { throw "Client build failed; the old client will not be launched" }
   if (-not (Test-Path -LiteralPath $built)) { throw "build/libs/templar-run.jar not found" }
}

if (Test-Path -LiteralPath $built) {
   Ensure-Dir (Split-Path -Parent $ClientJar)
   if ((-not (Test-Path -LiteralPath $ClientJar)) -or
       ((Get-FileDigest -Path $built -Algorithm SHA256) -ne (Get-FileDigest -Path $ClientJar -Algorithm SHA256))) {
      Copy-Item -LiteralPath $built -Destination $ClientJar -Force
      Log "Updated client from local build."
   }
}

if (-not (Test-Path -LiteralPath $ClientJar)) { throw "Client jar not found; restore the client sources or launcher/client/templar.jar" }

$manifest = Get-CachedJson (Join-Path $CacheDir "meta/manifest.json") "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
$versionEntry = @($manifest.versions) | Where-Object { $_.id -eq $Mc } | Select-Object -First 1
if ($null -eq $versionEntry) { throw "Minecraft $Mc not found in Mojang manifest" }
$versionJson = Get-CachedJson (Join-Path $CacheDir ("meta/" + $Mc + ".json")) $versionEntry.url
$fabricUrl = "https://meta.fabricmc.net/v2/versions/loader/$Mc/$Loader/profile/json"
$fabric = Get-CachedJson (Join-Path $CacheDir ("meta/fabric-" + $Mc + "-" + $Loader + ".json")) $fabricUrl

foreach ($lib in @($versionJson.libraries)) {
   if (-not (Test-Allowed $lib)) { continue }
   $artifact = $lib.downloads.artifact
   if ($null -ne $artifact) {
      $target = Join-Path $LibrariesDir $artifact.path
      Download-File -Url $artifact.url -Path $target -Sha1 $artifact.sha1
      Add-Classpath $target
      if ($lib.name -match ":natives-windows") { Expand-Natives $target }
   }
}

foreach ($lib in @($fabric.libraries)) {
   $base = $lib.url
   if ([string]::IsNullOrWhiteSpace($base)) { $base = "https://maven.fabricmc.net/" }
   $mavenPath = Get-MavenPath $lib.name
   $target = Join-Path $LibrariesDir $mavenPath
   Download-File -Url ($base.TrimEnd("/") + "/" + $mavenPath) -Path $target
   Add-Classpath $target
}

$clientInfo = $versionJson.downloads.client
$clientGameJar = Join-Path $VersionsDir ($Mc + "/" + $Mc + ".jar")
Download-File -Url $clientInfo.url -Path $clientGameJar -Sha1 $clientInfo.sha1
Add-Classpath $clientGameJar

$assetId = $versionJson.assetIndex.id
$assetIndexPath = Join-Path $AssetsDir ("indexes/" + $assetId + ".json")
Download-File -Url $versionJson.assetIndex.url -Path $assetIndexPath -Sha1 $versionJson.assetIndex.sha1
$assetIndex = Get-Content -LiteralPath $assetIndexPath -Raw | ConvertFrom-Json
$assetObjects = @($assetIndex.objects.PSObject.Properties)
$assetDone = 0
foreach ($prop in $assetObjects) {
   $hash = $prop.Value.hash
   $size = [int64]$prop.Value.size
   $target = Join-Path $AssetsDir ("objects/" + $hash.Substring(0, 2) + "/" + $hash)
   if (-not (Test-Path -LiteralPath $target) -or (Get-Item -LiteralPath $target).Length -ne $size) {
      Download-File -Url ("https://resources.download.minecraft.net/" + $hash.Substring(0, 2) + "/" + $hash) -Path $target -Quiet
   }
   $assetDone++
   if ($assetDone % 500 -eq 0) { Log ("Assets: " + $assetDone + "/" + $assetObjects.Count) }
}

$modsDir = Join-Path $GameDir "mods"
Get-ChildItem -LiteralPath $modsDir -Filter "templar*.jar" -File -ErrorAction SilentlyContinue | Remove-Item -Force
# Remove older filenames only for third-party mods bundled with this client.
foreach ($pattern in @("BadOptimizations-*.jar", "sodium-fabric-*.jar", "sodium-extra-fabric-*.jar", "reeses-sodium-options-fabric-*.jar")) {
   Get-ChildItem -LiteralPath $modsDir -Filter $pattern -File -ErrorAction SilentlyContinue | Remove-Item -Force
}
Copy-Item -Path (Join-Path $LocalMods "*.jar") -Destination $modsDir -Force
Copy-Item -LiteralPath $ClientJar -Destination (Join-Path $modsDir "templar.jar") -Force
Log ("Mods: " + (@(Get-ChildItem -LiteralPath $modsDir -Filter "*.jar" -File).Count) + " files")

if (($Nickname -eq "") -and ($env:TEMPLAR_NICKNAME)) { $Nickname = $env:TEMPLAR_NICKNAME }
if ([string]::IsNullOrWhiteSpace($Nickname)) { $Nickname = "Player" }
$md5 = [Security.Cryptography.MD5]::Create()
$hash = $md5.ComputeHash([Text.Encoding]::UTF8.GetBytes("OfflinePlayer:" + $Nickname))
$hash[6] = [byte](($hash[6] -band 0x0f) -bor 0x30)
$hash[8] = [byte](($hash[8] -band 0x3f) -bor 0x80)
$hex = -join ($hash | ForEach-Object { $_.ToString("x2") })
$uuid = $hex.Substring(0,8) + "-" + $hex.Substring(8,4) + "-" + $hex.Substring(12,4) + "-" + $hex.Substring(16,4) + "-" + $hex.Substring(20,12)

$classpathString = ($script:classpath | Select-Object -Unique) -join ";"
$jvmArgs = @(
   "-Xmx3072M",
   "-XX:+UseZGC",
   "-XX:+UnlockDiagnosticVMOptions",
   "-XX:-UseBASE64Intrinsics",
   "-Djava.library.path=$NativesDir",
   "-Dfabric.gameJarPath=$clientGameJar",
   "-DFabricMcEmu=net.minecraft.client.main.Main",
   "--enable-native-access=ALL-UNNAMED",
   "-cp", $classpathString,
   $fabric.mainClass
)
$gameArgs = @(
   "--username", $Nickname,
   "--version", $fabric.id,
   "--gameDir", $GameDir,
   "--assetsDir", $AssetsDir,
   "--assetIndex", $assetId,
   "--uuid", $uuid,
   "--accessToken", "0",
   "--userType", "legacy",
   "--versionType", "release"
)
if ($env:TEMPLAR_QUICKPLAY) { $gameArgs += @("--quickPlaySingleplayer", $env:TEMPLAR_QUICKPLAY) }

Log ("Launching Minecraft " + $Mc + " (Fabric " + $Loader + "), nickname " + $Nickname)
$savedEap = $ErrorActionPreference
$ErrorActionPreference = "Continue"
Push-Location -LiteralPath $GameDir
try {
   & $JavaExe @jvmArgs @gameArgs
   $code = $LASTEXITCODE
} finally {
   Pop-Location
   $ErrorActionPreference = $savedEap
}
if ($code -ne 0) { Log ("Game exited with code " + $code) }
exit $code
