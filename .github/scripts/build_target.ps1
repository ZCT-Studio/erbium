param(
    [Parameter(Mandatory)][ValidatePattern('^\d+(\.\d+)+(,\d+(\.\d+)+)*$')][string]$Games,
    [string]$Loaders = "fabric,forge,neoforge",
    [string]$Output = "release-output"
)
$ErrorActionPreference = 'Stop'
$wrapper = if ($IsWindows) { '.\gradlew.bat' } else { './gradlew' }
$flags = @("-PgameVersion=$Games", "-Ploaders=$Loaders", "-PpackageOutput=$Output", "--console=plain")
if ($env:JAVA17_HOME -or $env:JAVA21_HOME -or $env:JAVA25_HOME) {
    $flags += "-Porg.gradle.java.installations.fromEnv=JAVA17_HOME,JAVA21_HOME,JAVA25_HOME"
}
& $wrapper @flags mergeJars
exit $LASTEXITCODE
