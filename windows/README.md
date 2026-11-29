# Nyx Bot Windows Preview 0.3.0

Windows x64 portable desktop preview of the existing Nyx command engine. **Local simulator, not a working KiwiTalk/LOCO client.** No live KakaoTalk messaging, account login, notification reading, accessibility automation, or session access. No network traffic from the desktop application.

## Install
GitHub Actions → Windows Preview → successful run on windows-preview → NyxBot-Windows-x64 artifact. Extract the complete NyxBot directory and open NyxBot.exe. Keep the bundled runtime and app directories beside the exe. Java installation is not needed. This is an unsigned portable preview; Windows may show a reputation warning. Do not run an untrusted executable.

## Use
- Configure allowed simulated room IDs, one per line. An empty list blocks all events.
- Optionally restrict simulated sender IDs. Only exact identifiers are accepted.
- Choose the event origin (another participant, my own message, or bot output), then enter a message, e.g. 닉스야 출석해줘.
- The desktop console processes manually entered test messages only. No message is sent to KakaoTalk.
- Open the catalog tab to see the 302 existing registered command names and aliases and their implementation states. Only 76 have local handlers; some of those are explanatory or deliberately limited.
- The local data file contains simulated command records such as attendance and points, and the configured test room IDs. It is stored in %LOCALAPPDATA%\NyxBotPreview. This is not a production database for third-party chats.

## Architecture
- Reuses app/src/main/java/com/nyx/bot/Engine.java, Catalog.java and RoomGate.java.
- DesktopEventRouter accepts an explicitly supplied simulated event. Exact room/user checks precede core execution; bot output and duplicate IDs are discarded, and own-message events are handled as ordinary user commands.
- DesktopStore uses an atomic replacement of a local properties file where supported. Engine commands are not crash-atomic across multiple storage writes; this is a single-process test environment.
- The KiwiTalk architecture is documented at https://github.com/KiwiTalk/KiwiTalk/blob/dev/ARCHITECTURE.md. Its internal client crates do not establish an approved, working external bot interface. No KiwiTalk code or existing account session is bundled. Live integration remains unimplemented.

## Build
Windows x64 with JDK 17 and PowerShell: from repository root run powershell -ExecutionPolicy Bypass -File windows/build.ps1 (or pwsh -File windows/build.ps1). Uses jpackage app-image; no external Java dependencies. Existing Android main and gateway-preview branches are unchanged.
