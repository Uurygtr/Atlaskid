$ErrorActionPreference = 'Stop'
# Run from the repository root after installing requirements-build.txt.
$root=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$assets=Join-Path $root 'windows_parent\assets'
python -m PyInstaller --noconfirm --clean --onedir --windowed --name AtlasKidParent --icon (Join-Path $assets 'atlas-icon.ico') --add-data "${assets};assets" --paths $root --collect-all tzdata --hidden-import pystray._win32 --distpath work/windows-dist --workpath work/pyinstaller-build --specpath work scripts/parent_entry.py
if ($LASTEXITCODE -ne 0) { throw 'Windows Parent packaging failed.' }
python scripts/collect_licenses.py
if ($LASTEXITCODE -ne 0) { throw 'License collection failed.' }
