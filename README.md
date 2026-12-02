# PV String T&C

Aplikasi laporan T&C string/inverter PV (offline). Android HTML + Windows HTML.

- `template/app.html` — satu sumber untuk kedua-dua platform.
- `python3 build.py "nota keluaran"` — hasilkan `dist/` (stamp versi `VERSION`, build number, platform).
- `dist/` — fail yang diambil aplikasi semasa **CHECK FOR UPDATE** (raw.githubusercontent.com/shadowakira88-lgtm/pvreport/main/dist/).
- `windows-app/` — projek Electron untuk bina .exe (salin `dist/PV_String_TC_Windows.html` sebagai index.html jika perlu).

## Keluarkan versi baru
1. Ubah `template/app.html`, naikkan `VERSION`.
2. `python3 build.py "apa yang baru"`
3. `git add -A && git commit && git push` — semua peranti dapat update bila tekan Check for update.
