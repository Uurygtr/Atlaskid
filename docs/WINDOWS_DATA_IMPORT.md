# Windows family data import

The packaged application uses `%LOCALAPPDATA%\AtlasKid`, separate from the source project. Do not remove the original family data. Close the old panel **and its connection service** first. The importer refuses to overwrite an existing destination and stops if the default local service port is active. From PowerShell run:

```powershell
& "C:\path\to\AtlasKidParent.exe" --import-data "C:\Users\deniz\OneDrive\Desktop\Atlaskid"
```

This copies the source `data` folder, including pairing certificates and databases, using SQLite backup for consistent database copies; it never deletes the source. Check the copied family data in the packaged app before retiring the original. Keep both copies private because pairing keys are included. If `%LOCALAPPDATA%\AtlasKid` already exists, no files are changed; inspect and back up that existing folder before deciding on a separate migration. Packaged startup was smoke-tested with an isolated empty profile, but migration of the real family data and physical pairing with the packaged server have not yet been exercised.
