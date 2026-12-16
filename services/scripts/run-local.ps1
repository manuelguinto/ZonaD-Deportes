param([switch]$WithEmulator)
$ErrorActionPreference = 'Stop'
Push-Location -LiteralPath (Split-Path -Parent $PSScriptRoot)
try {
    if ($WithEmulator) {
        firebase.cmd emulators:start --only firestore,auth --project demo-zonad
    } else {
        $env:SPRING_PROFILES_ACTIVE = 'local'
        $env:FIRESTORE_EMULATOR_HOST = '127.0.0.1:8081'
        $env:FIREBASE_AUTH_EMULATOR_HOST = '127.0.0.1:9099'
        $env:GCLOUD_PROJECT = 'demo-zonad'
        mvn.cmd -o spring-boot:run
    }
    if ($LASTEXITCODE -ne 0) { throw "Error de inicio local ($LASTEXITCODE)" }
} finally {
    Pop-Location
}
