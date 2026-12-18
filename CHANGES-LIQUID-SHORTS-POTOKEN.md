# Perubahan sesi ini (belum dikompilasi — jalankan build dulu)

## Mini player
- Tombol X di SEMUA mini player (kapsul, kotak, bilah, bola, snapshot deck): `MiniCloseButton` / `BubbleCloseBadge` (LiquidFx.kt).
- `DualPlayback.closeMain()` / `closeShorts()` (DualMini.kt): Shorts ditutup -> Main kembali (jeda) bila ada.
- X menjalankan animasi tenggelam (`rememberMiniDismiss`) lalu menutup.

## Shorts
- `Player.preload(item)` (baru, default no-op; PlayerImpl menghangatkan stream berikutnya tanpa mengganggu yang sedang main).
- ShortsScreen: preload stream berikut setelah Short aktif benar-benar main; prefetch thumbnail -1..+4; `more()` dipicu 6 item sebelum akhir
  dan tidak pernah membatalkan/mereset; detail (komentar/like) ditunda 900 ms agar tidak berebut dengan load stream; spinner saat memuat.
- Checkbox "Otomatis" (kanan atas) = auto-scroll; juga ada di Kustomisasi > Efek (`ui.shortsAutoScroll`).

## PO token / BotGuard
- engine-js `pot.ts`: ulang BotGuard hingga 3x (dalam batas deadline boot 20 dtk), GenerateIT fallback ke youtube.com/api/jnn/v1 + retry per endpoint. `tsc --noEmit` bersih.
- WebView source: kebijakan Trusted Types default (seperti YTPRO), header Origin/Referer, endpoint ganda (youtube.com lalu jnn-pa), 3x coba dengan WebView baru,
  cache token 15 menit per video, `warmUp()` 5 dtk setelah start.
- Router: coba ulang 1x per penyedia, `switchProvider()`.
- Kustomisasi > PO Token: 3 checkbox "Ketika BotGuard gagal": muat ulang otomatis (maks 3x), sambung dari posisi terakhir / mulai baru, token baru dari penyedia lain.
  Logika di `recoverFromBotGuardFailures()` (PlaybackCoordinator.kt).

## Tema
- Nexora: 39 -> 14 tema: Pokok (5), Premium (6), Transparan (2, Transparan tidak bisa dihapus), Salju (baru, dengan salju jatuh; mati bila animasi dimatikan).
- Tekan lama chip tema = hapus dari daftar; "Pulihkan tema yang dihapus". Pilihan lama yang sudah dibuang otomatis jatuh ke tema pertama.
- Animasi kaca mencair (`liquidMelt`), pegas saat ditekan (`liquidPress`), masuk/keluar pegas; satu checkbox `ui.liquidAnim` (Kustomisasi > Efek).

## Algoritma Beranda
- Kustomisasi > Algoritma Beranda: 5 kolom, tiap kolom Simpan / Hapus. Tersimpan -> rak "Untuk Anda: <topik>" di Beranda (setelah bagian pertama). Kosong = default.

## Rotasi token terjadwal (tambahan terakhir)
- Kustomisasi > PO Token > "Ganti penyedia token otomatis": checkbox terpisah untuk setiap N menit / jam / hari (default: 1 hari), angka bisa diubah.
- Mode: Bergiliran (urutan bawaan) atau Urutan custom (tombol "Naik" di tiap penyedia). Hanya di mode otomatis; dicek tiap 1 menit.
