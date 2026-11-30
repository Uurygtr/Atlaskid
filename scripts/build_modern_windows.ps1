$ErrorActionPreference = 'Stop'
$root=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$env:VITE_BUILD_SHA=(& git -C $root rev-parse --short HEAD).Trim()
if (!$env:VITE_BUILD_SHA) { throw 'Cannot determine source revision' }
Push-Location (Join-Path $root 'windows_parent\frontend')
try { pnpm run build; if ($LASTEXITCODE -ne 0) { throw 'Frontend build failed' } } finally { Pop-Location }
$assets=Join-Path $root 'windows_parent\frontend\dist'
$icons=Join-Path $root 'windows_parent\assets'
python -m PyInstaller --noconfirm --clean --onedir --windowed --name AtlasKidModern --icon (Join-Path $icons 'atlas-icon.ico') --add-data "${icons};assets" --paths $root --collect-all tzdata --hidden-import pystray._win32 --collect-all webview --collect-all clr_loader --add-data "${assets};frontend/dist" --add-data "$(Join-Path $root 'academy/content/packs');academy/content/packs" --distpath (Join-Path $root 'work\modern-windows') --workpath (Join-Path $root 'work\modern-pyinstaller') --specpath (Join-Path $root 'work') (Join-Path $root 'windows_parent\app.py')
if ($LASTEXITCODE -ne 0) { throw 'Windows packaging failed' }
