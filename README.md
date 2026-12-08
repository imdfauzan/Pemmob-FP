# NavBuilding

Aplikasi Android (Flutter) untuk navigasi dalam gedung **Tower 2 ITS** (Lantai 7 dan Lantai 9) tanpa GPS dan tanpa beacon, menggunakan dead reckoning (step detector + Game Rotation Vector), deteksi lantai barometer + koreksi manual, scan papan ruangan lokal (ML Kit OCR), rute A*, dan asisten chat Gemini.

## Menjalankan & Build Aplikasi

```bash
flutter pub get
flutter run
```

Build APK release (tidak memerlukan `env.json` atau `--dart-define`):

```bash
flutter build apk --release
```

## Konfigurasi Gemini API Key (Di Dalam Aplikasi)

- **Model Default:** `gemini-3.5-flash-lite` (dikonfigurasi terpusat di `lib/ai/gemini_config.dart`, mendukung `generateContent`, function calling, `id`, dan `thoughtSignature`).
- **Pengaturan Key Tanpa Build Ulang:** Buka tab **Debug & Kalibrasi → Konfigurasi Gemini**, masukkan Gemini API key Anda, lalu tekan **Simpan & Uji Koneksi**.
- **Penyimpanan Aman:** API key disimpan secara lokal menggunakan `flutter_secure_storage` (Android Keystore) dan langsung aktif tanpa perlu restart aplikasi maupun build ulang APK. Key dapat diubah atau dihapus kapan saja lewat tombol **Hapus Key**.
- **Mode Pencarian Lokal (Fallback):** Jika API key belum diatur, autentikasi gagal (401/403), atau perangkat sedang offline/server tidak tersedia, asisten otomatis menjalankan **Pencarian Lokal** berbasis `assets/building.json` dan rute A* sehingga kartu **Mulai rute** tetap berfungsi.
