# NavBuilding

Aplikasi Android (Flutter) untuk navigasi dalam gedung **Tower 2 ITS** (Lantai 7 dan Lantai 9) tanpa GPS dan tanpa beacon, menggunakan dead reckoning (step detector + Game Rotation Vector), deteksi lantai barometer + koreksi manual, scan papan ruangan lokal (ML Kit OCR), rute A*, dan asisten chat Gemini.

## Menjalankan Aplikasi

```bash
flutter pub get
flutter run
```

Build APK release demo:

```bash
flutter build apk --release
```

## Konfigurasi Gemini API Key & Model

- **Model Default:** `gemini-3.5-flash-lite` (dikonfigurasi terpusat di `lib/ai/gemini_config.dart`, mendukung `generateContent`, function calling, `id`, dan `thoughtSignature`).
- **Key Demo Bersama (Default):** Aplikasi menyertakan **key demo bersama (publik)** sebagai nilai default pada `lib/ai/gemini_config.dart` agar siapa pun yang meng-clone repository atau memasang APK demo dapat langsung mencoba asisten Gemini tanpa menyiapkan `env.json`.
- **Batasan Keamanan & Kuota:** Key default tersebut adalah key demo publik yang **memakai kuota bersama** dan **dapat dicabut sewaktu-waktu**. Key yang berada di repository publik maupun di dalam APK **tidak tersembunyi** oleh R8 atau obfuscation — jangan pernah menaruh key produksi/pribadi secara langsung di kode sumber.
- **Override dengan Key Pribadi (Prioritas Utama):** Untuk memakai key pribadi tanpa mengubah kode, salin `env.example.json` menjadi `env.json` (file `env.json` sudah masuk `.gitignore`), isi `GEMINI_API_KEY`, lalu jalankan atau build dengan:

```bash
flutter run --dart-define-from-file=env.json
flutter build apk --release --dart-define-from-file=env.json
```

Jika koneksi internet putus atau API Gemini tidak dapat dijangkau, asisten secara otomatis tetap menyediakan **mode pencarian lokal** berbasis `assets/building.json` dan A*.
