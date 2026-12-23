# REA integration

[REA — "Reverse Engineer Anything"](https://github.com/morluto/rea) (MIT, `rea-agents` on npm)
is a Node CLI + MCP server for inspecting binaries, Electron/JS apps, .NET assemblies,
websites and Android APKs. This note records what we use from it, where, and why.

## The short answer: server-side only

| Layer | REA use karta hai? | Kyun |
|---|---|---|
| Android app | Nahi | REA ko Node 22+ aur JVM chahiye. Phone par nahi chalega. |
| API gateway | Nahi | Gateway ka kaam auth + queue hai, analysis ka nahi. |
| Analysis worker | **Haan** | Yahin Node, JVM, jadx aur apktool already hain. |

So the app still talks only to our gateway. REA lives in the worker container and is
invoked as a subprocess with `--json`.

## Kya hum REA se lete hain

| Kaam | REA verb | Hamara fallback |
|---|---|---|
| APK signature (v1/v2/v3, cert digest) | `rea inspect-apk-signature <apk>` | koi nahi — ye naya capability hai |
| Manifest components + native inventory | `rea inspect-artifact app <apk>` | aapt2 badging (partial) |
| Decode (apktool + jadx) | `rea decompile <apk> --output <dir>` | apktool + jadx direct |

`workers/analyze/rea_bridge.py` in teeno ko wrap karta hai. Har call `--json` ke saath
jaati hai aur failure par `ReaResult(ok=False, error=...)` return karti hai — worker
crash nahi hota, sirf us finding ke bina aage badh jaata hai.

## Kya hum REA se nahi lete

- **Native binary analysis (Ghidra / IDA / Hopper / rizin)** — APK ke `.so` files ke liye
  useful ho sakta hai, par ye phase 6+ ka kaam hai aur image size kaafi badha deta hai.
- **MCP server mode** — hamara worker ek batch job hai; subprocess CLI seedha aur
  deterministic hai. MCP tab useful hota hai jab koi agent interactively poochhta ho.
- **Browser / Electron / .NET tooling** — hamare product scope se bahar.

## Version pinning

`Dockerfile.worker` me `REA_VERSION=7.0.0` pinned hai. REA ka CLI evolve hota rehta hai,
isliye:

1. Image build hone ke baad ek baar `rea --help` chalao.
2. `python3 -m workers.analyze.rea_bridge` chalao — ye `capabilities()` print karta hai
   (available, version, jo verbs is build me hain).
3. Jo verb missing ho, `merge_into_report()` us finding ko warning ke saath skip kar dega.

## Legal

REA MIT licensed hai — commercial use allowed, attribution chahiye. Iska
`DISCLAIMER.md` hamare guardrails se match karta hai: lawful analysis only, no DRM or
license-check bypass, no anti-cheat tampering. Attribution `THIRD_PARTY_NOTICES` screen
me jaata hai (jadx, apktool, aapt2 ke saath).
