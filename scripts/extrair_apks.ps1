param($adbPath, $targetDevice)

$packages = & $adbPath -s $targetDevice shell pm list packages -f
$nwdCount = 0
$thirdCount = 0
$sysCount = 0

foreach ($line in $packages) {
    if ($line -match '^package:(.+)=([a-zA-Z0-9_\.]+)$') {
        $apkPath = $matches[1]
        $pkgName = $matches[2]
        
        if ($pkgName -like 'com.nwd*' -or $pkgName -like 'com.bt*' -or $pkgName -like '*zlink*' -or $pkgName -like '*carkit*') {
            $destDir = "extracted_apks\nwd_automotivo"
            $nwdCount++
        } elseif ($apkPath -like '/data/app/*') {
            $destDir = "extracted_apks\apps_terceiros"
            $thirdCount++
        } else {
            $destDir = "extracted_apks\sistema"
            $sysCount++
        }
        
        $destFile = Join-Path $destDir "$pkgName.apk"
        if (-not (Test-Path $destFile)) {
            & $adbPath -s $targetDevice pull $apkPath $destFile | Out-Null
        }
    }
}

Write-Output "Extracao concluida: NWD=$nwdCount, Terceiros=$thirdCount, Sistema=$sysCount"
