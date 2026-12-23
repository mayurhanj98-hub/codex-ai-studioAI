# CodeX AI Studio — starter repo

AI-powered Android analysis + learning app. Ye repo **phase 0/1 ka skeleton** hai:
architecture, contracts aur UI shell ready hain; heavy lifting (jadx worker, build
worker) ke hooks bane hue hain.

```
codex-ai-studio/
├── android/     Kotlin + Compose app (MVVM, Room, Retrofit)
├── backend/     FastAPI gateway + analysis worker + SQL schema
└── README.md
```

## Kya chalta hai aaj

| Hissa | Status |
|---|---|
| Android navigation, theme, 7 screens | Skeleton ready, compile hone chahiye |
| Room entities + DAO | Ready |
| Retrofit API contract | Ready |
| AnalyzerViewModel (consent → analyze → poll) | Ready |
| FastAPI: projects, jobs, ai routers | Ready |
| Groq streaming proxy | Ready |
| Safe APK extraction (zip-slip, zip-bomb) | Ready |
| aapt2 + jadx report builder | Ready (worker container me) |
| REA bridge (signature, inspect, decode) | Ready — `workers/analyze/rea_bridge.py` |
| Binding mapper (click-to-understand) | Phase 6 — abhi empty list |
| Build worker (Gradle) | Phase 5 — sirf stub |

## Android chalao

```bash
cd android
# Android Studio me kholo, ya:
./gradlew :app:assembleDebug
```
Requirements: JDK 17, Android SDK 35, Gradle 8.7+.

> Is repo me `gradlew` wrapper shaamil nahi hai. Android Studio me project kholte hi
> "Sync" karo — wo wrapper generate kar dega. Ya `gradle wrapper` chala lo.

## Backend chalao

```bash
cd backend
cp .env.example .env        # GROQ_API_KEY bharo
pip install -r requirements.txt
uvicorn app.main:app --reload
```

Ya poora stack:

```bash
cd backend && docker compose up --build
```

API docs: http://localhost:8000/docs

## Analysis worker

```bash
docker build -f Dockerfile.worker -t codex-worker .
docker run --rm --read-only --tmpfs /tmp:size=2g \
  -v "$PWD/sample.apk:/in/sample.apk:ro" codex-worker \
  python3 -c "from workers.analyze.apk_reader import analyze_to_json; from pathlib import Path; print(analyze_to_json(Path('/in/sample.apk')))"
```

## REA (Reverse Engineer Anything)

Analysis worker me [REA](https://github.com/morluto/rea) (MIT) bhi lagta hai — APK
signature verification, manifest components aur structured decode ke liye.
Detail: `docs/REA_INTEGRATION.md`.

```bash
# image ke andar, ek baar check karo ki kya available hai
python3 -m workers.analyze.rea_bridge
```

REA sirf worker container me chalta hai (Node 22 + JVM chahiye). App me kabhi nahi.

## Security rules jo code me already hain

- `authorized: false` → 403. Consent ke bina analysis nahi.
- Upload presigned URL se jaata hai, gateway se nahi (15 min expiry).
- `safe_extract()` zip-slip, entry-count aur size caps lagata hai.
- Worker: non-root, read-only rootfs, no network, 2 vCPU / 4 GB cap.
- APK kabhi execute nahi hota — jadx/aapt2 sirf bytes parse karte hain.
- Groq key sirf server par. App me sirf JWT.

## Aage kya (blueprint ke phases)

1. **P1** UI polish + file picker + Room wiring (yahan se shuru)
2. **P2** Upload → worker → report dashboard
3. **P3** AI explain + 3 modes
4. **P4** Code viewer + diff
5. **P5** Build worker
6. **P6** Binding mapper (click-to-understand)
7. **P7** Academy (XP, streak, lessons)
8. **P8** Hardening + release

## License / attribution

jadx (Apache-2.0), apktool (Apache-2.0), aapt2 (Apache-2.0), REA (MIT). Inka NOTICE app ke
"Open source licenses" screen me dikhana zaroori hai.
