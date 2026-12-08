param([switch]$Once, [string]$Control = '', [double]$PositionSeconds = 0.0)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
# TEMPLAR_CONTROL_OPTIONS
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)

Add-Type -AssemblyName System.Runtime.WindowsRuntime

$script:managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType=WindowsRuntime]
$script:mediaPropertiesType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType=WindowsRuntime]
$script:randomAccessStreamType = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage, ContentType=WindowsRuntime]
$script:streamInterface = [Windows.Storage.Streams.IRandomAccessStream, Windows.Storage, ContentType=WindowsRuntime]
$script:asTaskMethod = [System.WindowsRuntimeSystemExtensions].GetMethods() |
    Where-Object { $_.Name -eq 'AsTask' -and $_.IsGenericMethodDefinition -and $_.GetGenericArguments().Count -eq 1 -and $_.GetParameters().Count -eq 1 } |
    Select-Object -First 1
$script:lastTrackKey = $null
$script:lastWasActive = $false
$script:lastArtwork = ''
$script:nextArtworkRead = [DateTime]::MinValue

function Wait-WinRT {
    param([object]$Operation, [System.Type]$ResultType)
    $task = $script:asTaskMethod.MakeGenericMethod($ResultType).Invoke($null, @($Operation))
    return $task.GetAwaiter().GetResult()
}

function Write-State {
    param([object]$State)
    [Console]::Out.WriteLine((ConvertTo-Json -InputObject $State -Compress -Depth 3))
    [Console]::Out.Flush()
}

function Get-SourceLabel {
    param([string]$AppId)
    $value = if ($null -eq $AppId) { '' } else { $AppId.ToLowerInvariant() }
    if ($value -match 'spotify') { return 'Spotify' }
    if ($value -match 'yandex.*music|music.*yandex') { return 'Яндекс Музыка' }
    if ($value -match 'youtube') { return 'YouTube' }
    if ($value -match 'msedge|microsoftedge') { return 'Microsoft Edge' }
    if ($value -match 'chrome') { return 'Google Chrome' }
    if ($value -match 'firefox') { return 'Firefox' }
    if ($value -match 'brave') { return 'Brave' }
    if ($value -match 'opera') { return 'Opera' }
    if ($value -match 'yandex') { return 'Яндекс Браузер' }
    if ([string]::IsNullOrWhiteSpace($AppId)) { return 'Медиа' }
    $label = ($AppId -split '[!\\/]')[0]
    if ($label.Length -gt 28) { $label = $label.Substring(0, 28) }
    return $label
}

function Get-AlbumArt {
    param([object]$Thumbnail)
    if ($null -eq $Thumbnail) { return '' }
    $stream = $null
    $reader = $null
    try {
        $stream = Wait-WinRT $Thumbnail.OpenReadAsync() $script:randomAccessStreamType
        $size = [uint64]$script:streamInterface.GetProperty('Size').GetValue($stream)
        if ($size -eq 0 -or $size -gt 8388608) { return '' }
        $inputStream = $script:streamInterface.GetMethod('GetInputStreamAt').Invoke($stream, @([uint64]0))
        $reader = [Windows.Storage.Streams.DataReader, Windows.Storage, ContentType=WindowsRuntime]::new($inputStream)
        [void](Wait-WinRT $reader.LoadAsync([uint32]$size) ([uint32]))
        $bytes = New-Object byte[] ([int]$size)
        $reader.ReadBytes($bytes)
        return [Convert]::ToBase64String($bytes)
    } catch {
        return ''
    } finally {
        if ($null -ne $reader) { $reader.Dispose() }
        if ($null -ne $stream) { [void][System.IDisposable].GetMethod('Dispose').Invoke($stream, @()) }
    }
}

try {
    $request = $script:managerType::RequestAsync()
    $manager = Wait-WinRT $request $script:managerType
} catch {
    [Console]::Error.WriteLine('GSMTC unavailable: ' + $_.Exception.Message)
    exit 1
}

if ($Control -ne '') {
    try {
        $session = $manager.GetCurrentSession()
        if ($null -eq $session) { throw 'No active media session' }

        if ($Control -eq 'seek') {
            $timeline = $session.GetTimelineProperties()
            if ($null -eq $timeline) { throw 'The media session has no timeline' }
            $startSeconds = $timeline.StartTime.TotalSeconds
            $durationSeconds = [Math]::Max(0.0, $timeline.EndTime.TotalSeconds - $startSeconds)
            if ($durationSeconds -gt 0.0) {
                $PositionSeconds = [Math]::Min($PositionSeconds, $durationSeconds)
            }
            $targetTicks = [long]($timeline.StartTime.Ticks + $PositionSeconds * [TimeSpan]::TicksPerSecond)
            $succeeded = [bool](Wait-WinRT $session.TryChangePlaybackPositionAsync($targetTicks) ([bool]))
            if (-not $succeeded) { throw 'The media player rejected the seek request' }
        } elseif ($Control -eq 'stop') {
            $succeeded = [bool](Wait-WinRT $session.TryStopAsync() ([bool]))
            if (-not $succeeded) {
                $succeeded = [bool](Wait-WinRT $session.TryPauseAsync() ([bool]))
            }
            if (-not $succeeded) { throw 'The media player rejected the stop request' }
        } else {
            throw 'Unsupported media control'
        }
        exit 0
    } catch {
        [Console]::Error.WriteLine('GSMTC control failed: ' + $_.Exception.Message)
        exit 1
    }
}

while ($true) {
    try {
        $session = $manager.GetCurrentSession()
        if ($null -eq $session) {
            if ($script:lastWasActive -or $Once) {
                Write-State ([ordered]@{ active = $false })
                $script:lastWasActive = $false
                $script:lastTrackKey = $null
                $script:lastArtwork = ''
            }
            if ($Once) { break }
            Start-Sleep -Milliseconds 500
            continue
        }

        $playback = $session.GetPlaybackInfo()
        $status = if ($null -eq $playback) { '' } else { $playback.PlaybackStatus.ToString() }
        if ($status -ne 'Playing' -and $status -ne 'Paused' -and $status -ne 'Stopped') {
            if ($script:lastWasActive -or $Once) {
                Write-State ([ordered]@{ active = $false })
                $script:lastWasActive = $false
                $script:lastTrackKey = $null
                $script:lastArtwork = ''
            }
            if ($Once) { break }
            Start-Sleep -Milliseconds 500
            continue
        }

        $properties = Wait-WinRT $session.TryGetMediaPropertiesAsync() $script:mediaPropertiesType
        $appId = [string]$session.SourceAppUserModelId
        $source = Get-SourceLabel $appId
        $title = [string]$properties.Title
        $artist = [string]$properties.Artist
        $album = [string]$properties.AlbumTitle
        $trackKey = $appId + [char]31 + $title + [char]31 + $artist + [char]31 + $album
        $trackChanged = $trackKey -ne $script:lastTrackKey
        if ($trackChanged) { $script:lastArtwork = ''; $script:nextArtworkRead = [DateTime]::MinValue }
        $artChanged = $trackChanged
        $artBase64 = ''
        if ([DateTime]::UtcNow -ge $script:nextArtworkRead) {
            $candidate = Get-AlbumArt $properties.Thumbnail
            if ($candidate -ne '' -and $candidate -ne $script:lastArtwork) {
                $script:lastArtwork = $candidate
                $artChanged = $true
            }
            $script:nextArtworkRead = [DateTime]::UtcNow.AddSeconds(2)
        }
        if ($artChanged) { $artBase64 = $script:lastArtwork }
        $script:lastTrackKey = $trackKey

        $timeline = $session.GetTimelineProperties()
        $startSeconds = if ($null -eq $timeline) { 0.0 } else { $timeline.StartTime.TotalSeconds }
        $endSeconds = if ($null -eq $timeline) { 0.0 } else { $timeline.EndTime.TotalSeconds }
        $positionSeconds = if ($null -eq $timeline) { 0.0 } else { $timeline.Position.TotalSeconds - $startSeconds }
        $durationSeconds = [Math]::Max(0.0, $endSeconds - $startSeconds)
        $positionSeconds = [Math]::Max(0.0, [Math]::Min($positionSeconds, $durationSeconds))

        Write-State ([ordered]@{
            active = $true
            playing = ($status -eq 'Playing')
            source = $source
            appId = $appId
            title = $title
            artist = $artist
            trackKey = $trackKey
            position = $positionSeconds
            duration = $durationSeconds
            artChanged = $artChanged
            artBase64 = $artBase64
        })
        $script:lastWasActive = $true
        if ($Once) { break }
    } catch {
        if ($script:lastWasActive) {
            Write-State ([ordered]@{ active = $false })
            $script:lastWasActive = $false
            $script:lastTrackKey = $null
            $script:lastArtwork = ''
        }
        [Console]::Error.WriteLine('GSMTC poll failed: ' + $_.Exception.Message)
        if ($Once) { break }
    }
    if ($Once) { break }
    Start-Sleep -Milliseconds 500
}
