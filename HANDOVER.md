# PV String T&C App v2 — Handover (multi-page, Android + Windows)

Pengganti `PV_String_TC_App.html` (v1 satu halaman). Formula, preset (5 modul Jinko, 76 inverter), CSV, ZIP, rename-fail dikekalkan.

## Fail
- `PV_String_TC_Android.html` — susun atur telefon (satu lajur, butang kamera). Bina APK guna AppMint seperti biasa.
- `PV_String_TC_Windows.html` — susun atur desktop (sidebar + panel string). Buka dalam Chrome/Edge, atau bina .exe guna folder `windows-app` (lihat BUILD_WINDOWS.txt).
- `src/` + `build.py` — sumber. Edit di `src/*.js`, `src/extra.css`, jalankan `python3 build.py` -> `dist/`.

## Aliran page (ikut CONTOH_INTERFACE_APPS.pptx)
Home (logo, nama syarikat, PV module library, Inverter model library, ADD PROJECT, senarai projek)
-> Project (Site/Ref/Date/Tested by + Drawing attachment, Inverter, String test, AC power, Reliability, Test factors, Report & export)
- Inverter page: ADD INVERTER; setiap kad ada PV module, No. of string (terus), butang STRING TEST dan AC POWER TEST.
- String test: pilih inverter, chip S1..Sn (hijau/merah), satu borang string sekali gus, Previous/Next.
- Report preview: Full / String only / AC only / Reliability only -> Print / Save as PDF.

## Data tak hilang (permintaan utama)
- Tekan RSD/Optimizer TIDAK lagi kosongkan Temp / Irradiance / Isc (v1 kosongkannya). Medan hanya disabled; nilai kekal dan digunakan semula bila RSD dilepas.
- Voc mod RSD disimpan berasingan (`vocmRsd`) daripada Voc biasa (`vocm`) supaya tak bercampur.
- Borang tidak di-render semula ketika menaip (hanya angka kiraan dikemas kini).
- Kurangkan No. of string / test / hari yang ada data -> minta pengesahan dahulu.
- Simpanan auto (IndexedDB, fallback localStorage), disimpan segera bila app ditutup/tukar tab.

## Perubahan formula
Satu sahaja: `nrsd x voltan RSD` tidak lagi ditambah pada Voc STC di luar mod RSD (medan itu hanya nampak dalam mod RSD; nilai tersembunyi sebelum ini boleh mencemar Voc biasa). Selain itu formula sama dengan v1.

## Storan & pindah data
- Perpustakaan modul/inverter, logo, nama syarikat = global. Projek = berasingan.
- Data lama v1 (localStorage `pv_tc_report_v1` + laporan tersimpan) dimigrasi automatik kali pertama jika app dibuka pada origin yang sama; jika tidak, guna Import file (.json) — fail `report.json` v1 pun diterima.
- Export project (.json) bawa projek + library; boleh dibuka di platform lain (telefon <-> PC).
- Backup all data (menu di Home) / Restore.

## Belum disahkan
- Nombor muka surat PDF (`@page` margin box) — sokongan bergantung enjin cetak.
- APK: perlu uji di AppMint (IndexedDB + window.print dalam WebView).
- Spesifikasi Deye/Felicity masih anggaran.

## Cloud account & sync (Supabase) — ditambah
- Page "Cloud account & sync" (Home). Isi Project URL + anon key Supabase, kemudian Create account / Log in.
- Setup pelayan sekali sahaja: jalankan `supabase_setup.sql` di Supabase SQL Editor (jadual `pv_projects`, `pv_settings`, bucket peribadi `pv-files`, RLS setiap pengguna hanya nampak datanya sendiri).
- Offline-first: simpan di peranti dahulu, sync bila ada internet (auto selepas simpan, bila app dibuka, bila online semula, atau butang Sync now).
- Disync: projek, gambar/lukisan, library modul & inverter, logo, nama syarikat.
- Peraturan: setiap projek, edit terkini menang. Jika projek SAMA diedit di dua peranti sebelum sync, kedua-dua versi dikekalkan (versi peranti lain disimpan sebagai salinan "(other device)"). Padam projek turut dipadam di peranti lain.
- Projek yang sedang dibuka tidak ditimpa oleh sync sehingga abang keluar dari projek itu.
- Fail gambar yang dipadam dari projek tidak dibuang dari storan Supabase (hanya projek yang dipadam rekod barisnya).
- Diuji dengan pelayan tiruan (17 semakan, dua pelayar berasingan). BELUM diuji dengan Supabase sebenar dan APK AppMint — uji satu projek kecil dahulu.
- Jika "Confirm email" dihidupkan di Supabase, selepas Create account abang perlu sahkan email sebelum Log in.

## Update 2026-11-02: Load project + AC TEST
- Home: butang **LOAD PROJECT** di sebelah ADD PROJECT. Buka fail `.json` (project/backup v2 atau report lama v1) melalui `importObject`; projek dimasukkan sebagai projek baru, tidak menimpa yang ada. `.zip` belum disokong (guna .json).
- "AC power (Pac) test" dinamakan semula **AC TEST** (butang inverter, tile, sidebar, laporan, "AC test only").
- Halaman AC TEST ada 3 bahagian per inverter: AC power (Pac) test (tak berubah), **AC voltage measure**, **AC insulation test**.
- Fasa: auto dari spec (nama model 3P/SG01HP3/EH3P/GR3P atau rated V >= 300 = 3 fasa, selain itu 1 fasa); boleh override (Auto / Single / 3 phase) dalam halaman; data tak hilang bila tukar.
  - 1 fasa voltan: L-N. 3 fasa: L1-L2, L1-L3, L2-L3, L1-N, L2-N, L3-N.
  - Insulation: semua point voltan + point ke PE (1 fasa: L-PE, N-PE; 3 fasa: L1/L2/L3-PE, N-PE).
- Nominal: 1 fasa = rated V; 3 fasa L-L = rated V (jika >=300, kalau tak rated x sqrt3), L-N = L-L / sqrt3.
- Had (Test factors > AC test limits, per projek): voltan -6% / +10% (andaian, ubah jika perlu), insulation > 20 MOhm (sama dengan DC).
- Data model: `inv.ac = {vac:{}, ins:{}, phases:""}`, `p.acLimits = {vLow, vHigh, ins}`. Ujian: `test/ac_test.py` (18 semakan, Android + Windows).

---
## v2.4.0 — Update terus dari GitHub
- Repo: https://github.com/shadowakira88-lgtm/pvreport (public). Sumber: `template/app.html`; `python3 build.py "nota"` → `dist/` (Android, Windows, version.json).
- App ambil `https://raw.githubusercontent.com/shadowakira88-lgtm/pvreport/main/dist/` (tetap, tiada tetapan). Butang **CHECK FOR UPDATE** (home Android / sidebar Windows / menu ⋮).
- Kad "Update server" dibuang (app.upd tidak digunakan lagi). Data server (Supabase/PocketBase/Firebase/WebDAV) kekal berasingan.
- Peralihan sekali: app v2.3.1 mesti dapat v2.4.0 melalui saluran lama (Update server lama) — selepas itu GitHub sahaja.
