param([Parameter(Mandatory=$true)][int]$GameProcessId, [Parameter(Mandatory=$true)][string]$Command)
$ErrorActionPreference = 'Stop'
$game = Get-Process -Id $GameProcessId -ErrorAction Stop
if ($game.MainWindowTitle -notlike 'Minecraft*') { throw 'The target is not a Minecraft window.' }
$details = Get-CimInstance Win32_Process -Filter "ProcessId = $GameProcessId"
if ($details.CommandLine -notlike '*winter-review-20261206*') { throw 'Commands are restricted to the isolated winter review instance.' }
Add-Type @'
using System;
using System.Runtime.InteropServices;
public static class WinterReviewInput {
    [DllImport("user32.dll")] public static extern bool PostMessage(IntPtr hWnd, uint msg, IntPtr wParam, IntPtr lParam);
    [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr hWnd);
    public static void Key(IntPtr window, int key) {
        PostMessage(window, 0x100, (IntPtr)key, (IntPtr)1);
        PostMessage(window, 0x101, (IntPtr)key, (IntPtr)0xC0000001);
    }
}
'@
[void][WinterReviewInput]::SetForegroundWindow($game.MainWindowHandle)
[WinterReviewInput]::Key($game.MainWindowHandle, 84)
Start-Sleep -Milliseconds 250
foreach ($character in $Command.ToCharArray()) {
    [void][WinterReviewInput]::PostMessage($game.MainWindowHandle, 0x102, [IntPtr][int]$character, [IntPtr]1)
}
Start-Sleep -Milliseconds 150
[WinterReviewInput]::Key($game.MainWindowHandle, 13)
Write-Output "Sent to isolated review: $Command"
