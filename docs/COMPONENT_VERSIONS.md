# Component versions and milestone artifacts

- Integrated release target: 0.6.0-alpha remains **not accepted**.
- Android Child: 0.5.13-alpha, versionCode 19; debug build installed on the physical SM-X230 without clearing data. Its existing Device Owner remained configured. Physical kiosk lifecycle and recovery remain unverified.
- Windows Parent: unsigned onedir preview; test-profile startup passed. Family data is not automatically imported. See WINDOWS_DATA_IMPORT.md. The newly packaged server has not been paired with the physical tablet.
- Android Parent: 0.1.0-dev debug build, installed on emulator. Real HTTPS API tested against an isolated synthetic family; physical family pairing is not yet verified.
- iOS Parent: SwiftUI and authenticated API integration source, not compiled or tested.
- UI redesign is partial: child waiting screen, Academy theme and Android Parent; the requested complete cross-platform redesign remains unfinished.
