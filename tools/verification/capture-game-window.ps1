param([string]$Output = "$PSScriptRoot/game-startup.png", [int]$GameProcessId = 0)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
Add-Type @'
using System;
using System.Runtime.InteropServices;
public static class TemplarWindowCapture {
    [StructLayout(LayoutKind.Sequential)]
    public struct Rect { public int Left, Top, Right, Bottom; }
    [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr window, out Rect rect);
    [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr window, IntPtr context, uint flags);
}
'@
$game = if ($GameProcessId -gt 0) { Get-Process -Id $GameProcessId -ErrorAction Stop } else {
    Get-Process -Name java,javaw -ErrorAction SilentlyContinue |
        Where-Object { $_.MainWindowTitle -like 'Minecraft*26.2*' } | Select-Object -First 1
}
if ($null -eq $game) { throw 'No Minecraft 26.2 window is open.' }
$rect = New-Object TemplarWindowCapture+Rect
[void][TemplarWindowCapture]::GetWindowRect($game.MainWindowHandle, [ref]$rect)
$bitmap = New-Object System.Drawing.Bitmap(($rect.Right - $rect.Left), ($rect.Bottom - $rect.Top))
$graphics = [System.Drawing.Graphics]::FromImage($bitmap)
$context = $graphics.GetHdc()
try {
    if (-not [TemplarWindowCapture]::PrintWindow($game.MainWindowHandle, $context, 2)) {
        throw 'The game window could not be captured.'
    }
} finally {
    $graphics.ReleaseHdc($context)
    $graphics.Dispose()
}
try {
    $bitmap.Save($Output, [System.Drawing.Imaging.ImageFormat]::Png)
    Write-Output $Output
} finally {
    $bitmap.Dispose()
}
