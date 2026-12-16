$ErrorActionPreference = 'Stop'
$python = Join-Path $env:USERPROFILE '.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe'
if (-not (Test-Path -LiteralPath $python -PathType Leaf)) {
    $python = (Get-Command python.exe -ErrorAction Stop).Source
    if ($python -like '*\WindowsApps\*') { throw 'No se encontró un intérprete de Python compatible.' }
}
& $python -I -B -X utf8 (Join-Path $PSScriptRoot 'optimizer.py') @args
exit $LASTEXITCODE
