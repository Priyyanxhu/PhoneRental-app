<#
.SYNOPSIS
  Manage the project's local PostgreSQL instance (portable, no admin required).

.DESCRIPTION
  Downloads PostgreSQL on first use, initializes a data directory under
  %LOCALAPPDATA%\phone-rental, and starts/stops the server on port 5432.
  Run `npm run db:init` afterwards to create the phone_rental database and
  apply database/schema.sql.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File scripts/local-db.ps1 start

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File scripts/local-db.ps1 stop
#>
param(
    [ValidateSet('install', 'start', 'stop', 'status')]
    [string]$Action = 'status'
)

$ErrorActionPreference = 'Stop'

$Root = Join-Path $env:LOCALAPPDATA 'phone-rental'
$PgBin = Join-Path $Root 'pgsql\bin'
$DataDir = Join-Path $Root 'data'
$LogFile = Join-Path $Root 'pg.log'
$PgVersion = '16.15.0'

function Ensure-Installed {
    if (Test-Path (Join-Path $PgBin 'postgres.exe')) { return }
    Write-Host "Downloading portable PostgreSQL $PgVersion..."
    $downloads = Join-Path $Root 'downloads'
    $extract = Join-Path $Root 'extract'
    New-Item -ItemType Directory -Force -Path $downloads, $extract, (Join-Path $Root 'pgsql') | Out-Null
    $jar = Join-Path $downloads 'pg.jar'
    $url = "https://repo1.maven.org/maven2/io/zonky/test/postgres/embedded-postgres-binaries-windows-amd64/$PgVersion/embedded-postgres-binaries-windows-amd64-$PgVersion.jar"
    curl.exe -L --fail --silent --show-error -o $jar $url
    tar.exe -xf $jar -C $extract
    tar.exe -xf (Join-Path $extract 'postgres-windows-x86_64.txz') -C (Join-Path $Root 'pgsql')
}

function Ensure-Initialized {
    if (Test-Path (Join-Path $DataDir 'PG_VERSION')) { return }
    Write-Host 'Initializing PostgreSQL data directory...'
    & (Join-Path $PgBin 'initdb.exe') -D $DataDir -U postgres -A trust -E UTF8 --locale=C | Out-Null
}

switch ($Action) {
    'install' {
        Ensure-Installed
        Ensure-Initialized
        Write-Host "PostgreSQL is installed at $Root"
    }
    'start' {
        Ensure-Installed
        Ensure-Initialized
        & (Join-Path $PgBin 'pg_ctl.exe') -D $DataDir -l $LogFile -w start
        Write-Host 'PostgreSQL listening on 127.0.0.1:5432'
    }
    'stop' {
        & (Join-Path $PgBin 'pg_ctl.exe') -D $DataDir -m fast -w stop
    }
    'status' {
        & (Join-Path $PgBin 'pg_ctl.exe') -D $DataDir status
    }
}
