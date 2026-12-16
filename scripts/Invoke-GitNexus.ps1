[CmdletBinding()]
param(
    [Parameter(Position = 0, ValueFromRemainingArguments = $true)]
    [string[]] $GitNexusArguments = @('status')
)

$ErrorActionPreference = 'Stop'
$gitExecutable = (Get-Command git.exe -ErrorAction Stop).Source
$gitExecutableDirectory = Split-Path -Parent $gitExecutable
$gitInstallDirectory = Split-Path -Parent $gitExecutableDirectory
$gitDirectoryCandidates = @(
    $gitInstallDirectory,
    $gitExecutableDirectory,
    (Split-Path -Parent $gitInstallDirectory)
) | Select-Object -Unique

$opensslDirectory = $env:GITNEXUS_OPENSSL_DIRECTORY
if ($opensslDirectory) {
    if (!(Test-Path -LiteralPath (Join-Path $opensslDirectory 'libcrypto-3-x64.dll') -PathType Leaf) -or
        !(Test-Path -LiteralPath (Join-Path $opensslDirectory 'libssl-3-x64.dll') -PathType Leaf)) {
        throw 'GITNEXUS_OPENSSL_DIRECTORY must contain libcrypto-3-x64.dll and libssl-3-x64.dll.'
    }
}
else {
    foreach ($candidateRoot in $gitDirectoryCandidates) {
        foreach ($relativeDirectory in @('ucrt64/bin', 'mingw64/bin', 'bin')) {
            $candidateDirectory = Join-Path $candidateRoot $relativeDirectory
            if ((Test-Path -LiteralPath (Join-Path $candidateDirectory 'libcrypto-3-x64.dll') -PathType Leaf) -and
                (Test-Path -LiteralPath (Join-Path $candidateDirectory 'libssl-3-x64.dll') -PathType Leaf)) {
                $opensslDirectory = $candidateDirectory
                break
            }
        }
        if ($opensslDirectory) { break }
    }
}

$originalPath = $env:PATH
try {
    if ($opensslDirectory) {
        # Limit DLL resolution changes to this invocation and its child process.
        $env:PATH = $opensslDirectory + [IO.Path]::PathSeparator + $originalPath
    }
    $gitNexusExecutable = (Get-Command gitnexus.cmd -ErrorAction Stop).Source
    & $gitNexusExecutable @GitNexusArguments
    $gitNexusExitCode = $LASTEXITCODE
}
finally {
    $env:PATH = $originalPath
}
exit $gitNexusExitCode
