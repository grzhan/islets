# Run after building and installing with -PisletsQa=true. Never target the user's installation.
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string] $Serial,
    [string] $Adb = 'adb',
    [switch] $Online,
    [string] $PreviewDirectory
)
$ErrorActionPreference = 'Stop'
$package = 'dev.goldpulse.qa'
$runner = "$package/dev.goldpulse.WidgetCheck"
$target = & $Adb -s $Serial shell pm list instrumentation $package
if ($LASTEXITCODE -ne 0 -or "$target" -notlike "*$runner*") {
    throw 'Install the separate dev.goldpulse.qa APK first.'
}
function Invoke-WidgetTest {
    param([string] $Mode, [int] $First = 1, [int] $Last = 99)
    $result = & $Adb -s $Serial shell am instrument -w -e mode $Mode -e start $First -e end $Last $runner
    if ($LASTEXITCODE -ne 0 -or "$result" -notmatch 'status=PASS') {
        throw "Test $Mode failed. $result"
    }
    Write-Output "PASS  $Mode"
    if ($Mode -in @('clicks', 'export')) {
        & $Adb -s $Serial shell run-as $package cat files/qa/summary.txt
    }
}
foreach ($test in @('behavior', 'games', 'groups', 'railChecks', 'sky', 'gallery', 'media', 'audio', 'device', 'wxcheck', 'places', 'dials', 'tapecheck', 'clicks')) {
    Invoke-WidgetTest $test
}
Invoke-WidgetTest 'resets'
Invoke-WidgetTest 'news' 119 119
Invoke-WidgetTest 'clicks' 119 119
Invoke-WidgetTest 'clicks' 120 120
Invoke-WidgetTest 'tasks' 121 121
if ($Online) {
    Invoke-WidgetTest 'newsLive' 119 119
    Invoke-WidgetTest 'internet' 120 120
    Invoke-WidgetTest 'wxlive' 1 1
    Invoke-WidgetTest 'internet' 41 70
    Invoke-WidgetTest 'overview'
    foreach ($sample in @(1, 13, 25, 49)) { Invoke-WidgetTest 'tapelive' $sample $sample }
}
if ($PreviewDirectory) {
    $out = [IO.Path]::GetFullPath($PreviewDirectory)
    if (Test-Path -LiteralPath $out) { throw "Choose a new directory for the test output. $out already exists." }
    [void][IO.Directory]::CreateDirectory($out)
    Invoke-WidgetTest 'export' 1 119
    foreach ($theme in @('day','dark','day-empty','dark-empty')) {
        $zip = Join-Path $out "$theme.zip"
        $argsList = @('-s',$Serial,'exec-out','run-as',$package,'cat',"files/qa/$theme.zip")
        $info = [Diagnostics.ProcessStartInfo]::new()
        $info.FileName = $Adb
        $info.UseShellExecute = $false
        $info.CreateNoWindow = $true
        $info.RedirectStandardOutput = $true
        foreach ($arg in $argsList) { $info.ArgumentList.Add($arg) }
        $proc = [Diagnostics.Process]::Start($info)
        $stream = [IO.File]::Create($zip)
        try {
            $proc.StandardOutput.BaseStream.CopyTo($stream)
            $proc.WaitForExit()
            if ($proc.ExitCode -ne 0) { throw "Could not retrieve $theme" }
        } finally {
            $stream.Dispose()
            $proc.Dispose()
        }
        Expand-Archive -LiteralPath $zip -DestinationPath $out
        if (@(Get-ChildItem -LiteralPath (Join-Path $out $theme) -Filter '*.webp').Count -ne 97) {
            throw "Expected 97 images for $theme"
        }
    }
    & node (Join-Path $PSScriptRoot 'gallery.cjs') $out (Join-Path $out 'Islets-gallery.html')
    if ($LASTEXITCODE -ne 0) { throw 'Gallery generation failed.' }
}
