# PV String T&C — MCP (Claude boleh urus pustaka inverter dan panel)

Fungsi: Claude (claude.ai, telefon atau PC) boleh cari datasheet di web, kemudian tambah atau edit model inverter dan PV module dalam akaun abang.
Dalam app, tekan Sync now dan model baharu turun ke semua peranti.

## 1. Pasang fungsi di Supabase (sekali sahaja)
1. Supabase -> Edge Functions -> Deploy a new function -> Via Editor.
2. Nama: `pv-mcp`. Tampal seluruh isi `index.ts`. Tekan Deploy.
3. Buka fungsi `pv-mcp` -> Settings -> matikan "Verify JWT" (OFF). Simpan.
   (CLI: `supabase functions deploy pv-mcp --no-verify-jwt`)

## 2. Letak dua rahsia
Edge Functions -> Secrets -> tambah:
- `MCP_KEY` = kata laluan panjang pilihan abang sendiri (sekurang-kurangnya 24 aksara, huruf dan nombor rawak).
- `MCP_USER_ID` = id akaun abang. Dapatkan dalam SQL Editor: `select id, email from auth.users;`

Jangan simpan `MCP_KEY` dalam repo atau kongsi di mana-mana.

## 3. Sambung ke Claude
claude.ai -> Settings -> Connectors -> Add custom connector
- URL: `https://<PROJECT-REF>.supabase.co/functions/v1/pv-mcp?key=<MCP_KEY>`
- Nama: PV Libraries

## Cara guna
"Cari datasheet Longi LR5-72HTH-580M dan tambah dalam PV module library."
Lepas itu buka app dan tekan Sync now.

## Peringatan
- URL itu seperti kata laluan: sesiapa yang ada boleh ubah pustaka abang. Tukar `MCP_KEY` kalau bocor.
- Hanya pustaka module dan inverter yang boleh diubah. Projek dan laporan tak boleh disentuh.
- Tekan Sync now dalam app dulu sebelum guna (supaya pustaka sudah wujud di server), dan sync semula selepas Claude ubah. Jangan edit pustaka dalam app pada masa yang sama.
