# Nyx Bot Windows 0.4.0 — Local Feature Lab

Windows x64 portable local simulator. No live KakaoTalk, KiwiTalk, LOCO, notification access, accessibility automation, session access, or network traffic. Extract the entire NyxBot folder and run NyxBot.exe (bundled Java runtime). Unsigned preview.

## Commands
The catalog distinguishes locally implemented, locally adapted, limited/help, external-service-dependent, and unavailable commands. Names/aliases are not equivalent to unique fully implemented functions.

- `!명령어 [keyword]`, room/sender filters, own event tests, deduplication.
- Attendance, points, fixed-price collectibles and cosmetics, opt-in transfers/gifts, deterministic weapon levels.
- Self-entered daily mood scores and diary; local console only. The data store is not encrypted and the simulator does not authenticate the person typing an ID. Do not enter private or real identifying information. Clear your records with `!내데이터삭제 확인`.
- `!수학 심화`, `!수학 미적`, `!수학 기하`, `!영어 심화`, history and basic vocabulary practice. Original questions, not official exam data. `!수학 멀티` begins a room-wide no-stake first-answer quiz. `!수학 종료` ends your hosted quiz. Multiple subjects use the same single room slot.
- `!플래피`, `!리듬게임`, `!아리나이트`, `!목요일`, `!마피아` are text-based deterministic solo puzzles/adventures, not graphical, audio, or original Ariana games. No wagers or purchases.
- `!주식` opens a fictional market (ALPHA, BETA, GAMMA). 100000 separate practice credits per simulated room/user. `!주식 다음` advances a local tick; market prices are deterministic fictional values. Market, limit, stop, stop-limit and OCO orders, cancellation, alerts, history and holdings. No real securities data, money, conversion to transferable points or investment advice. Orders reserve available credits/shares; non-expired orders execute when the local price meets their conditions, not a real exchange. No real fees or settlement lag.
- `!홍보` is a local room notice board; `!용돈` is a fixed daily reward (no ads). `!트리편지` only sends to the sender's own local tree. `!트리숲` lists tree owners within the simulated room. Quiet mode and mention settings save preferences only; no real message styling or notification sending.
- External features (real weather/markets, image generation, AI chat, music/voice rooms, VTuber current data, real board-game engines, account moderation) require approved providers/data and are not simulated as live. No gambling with points, stranger matching, secret profile collection or paid services.
- Prior project code remains separate. No claim of feature parity with Ariana.

The app stores simulation data in %LOCALAPPDATA%\NyxBotPreview. Keep real chat content and personal information out of this simulator. State is persisted per room/user. Global ranking aliases are deliberately room-local; no cross-room identity aggregation. Only local operator enters IDs.

Build: `pwsh -File windows/build.ps1`. GitHub Actions runs core, desktop and feature tests before creating portable EXE. Android branches are unchanged.
