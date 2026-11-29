$ErrorActionPreference = 'Stop'
# Run from the repository root after installing requirements-build.txt.
python -m PyInstaller --noconfirm --clean --onedir --windowed --name AtlasKidParent --paths . --collect-all tzdata --hidden-import pystray._win32 --distpath work/windows-dist --workpath work/pyinstaller-build --specpath work scripts/parent_entry.py
if ($LASTEXITCODE -ne 0) { throw 'Windows Parent packaging failed.' }
python scripts/collect_licenses.py
if ($LASTEXITCODE -ne 0) { throw 'License collection failed.' }
