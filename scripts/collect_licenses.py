"""Copy installed third-party license notices into the Windows preview."""
from importlib import metadata
from pathlib import Path
import shutil
import sys

target=Path('work/windows-dist/AtlasKidParent/THIRD-PARTY-LICENSES')
for package in ('pyinstaller','pyinstaller-hooks-contrib','pillow','pystray','qrcode','tzdata','six','colorama','pywin32-ctypes','altgraph','packaging','pefile','setuptools','cryptography','cffi','pycparser'):
    distribution=metadata.distribution(package)
    for entry in distribution.files or []:
        name=Path(str(entry)).name.lower()
        if name.startswith(('license','licence','copying','notice')) and '.dist-info' in str(entry):
            source=distribution.locate_file(entry)
            if source.is_file():
                destination=target/package/Path(str(entry)).name
                destination.parent.mkdir(parents=True,exist_ok=True)
                shutil.copy2(source,destination)
python_license=Path(sys.base_prefix)/'LICENSE.txt'
if python_license.is_file():
    destination=target/'python'/'LICENSE.txt';destination.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(python_license,destination)
