# NavBuilding — PRD Final
Final Project Pemrograman Mobile - 8 Desember 2026

## 1. Ringkasan

NavBuilding adalah aplikasi Android (Flutter) untuk navigasi dalam gedung tanpa GPS dan tanpa beacon. Posisi diperkirakan dari langkah, arah, dan tekanan udara, lalu dikoreksi dengan scan papan ruangan. Asisten chat berbasis Gemini memahami permintaan pengguna dan memulai rute.

Cakupan: Tower 2 ITS, lantai 7 (kelas 701–705, toilet) dan lantai 9 (lab 902, 904, toilet), 2 lift dan 2 tangga darurat. Perangkat uji: Samsung S22 Ultra.

## 2. Masalah dan tujuan

GPS tidak maksimal di dalam gedung, sehingga orang baru sulit menemukan ruangan.
Tujuannya: user bisa memilih ruangan, lalu dipandu panah dan jarak estimasi sampai depan pintu, termasuk pindah lantai (tampilan seperti Precision Finding Airtag pada iPhone).

## 3. Skenario demo

1. Di lantai 7, pengguna scan papan 701 dan melakukan kalibrasi arah.
2. Pengguna mengetik di AI nya: "antar aku ke lab 904".
3. Asisten memulai rute lewat Lift 1.
4. Layar Finder memandu ke lift, barometer mendeteksi lantai 9.
5. Panduan lanjut sampai pintu 904, lalu menyebut sisi kiri atau kanan.

## 4. Cakupan

- **Masuk:** peta OSM + denah, rute A\*, dead reckoning, deteksi lantai, scan papan (OCR), Finder, asisten chat, panel debug sensor.
    - **Desain UI:** Glassmorphism (meniru UI iOS 26), menerapkan pill-shaped dan nuansa blur.

- **Tidak masuk:** AR 3D, suara, Gemini Vision, login, backend, gedung lain, lantai selain 7 dan 9.

## 5. Sensor

| Sensor | Peran |
| --- | --- |
| Step detector | Menambah posisi tiap langkah |
| Gyroscope + accelerometer (Game Rotation Vector) | Arah dan belokan |
| Magnetometer | Pembanding arah awal, peringatan gangguan magnet |
| Barometer | Deteksi pindah lantai |
| Accelerometer | HP datar = Finder (seperti Precision Finding iOS), HP tegak = kamera |
| Kamera | OCR papan ruangan (ML Kit, di perangkat) |

## 6. Fitur dan kriteria diterima

| Fitur | Diterima jika |
| --- | --- |
| Peta | Denah lantai 7 dan 9 tampil di atas OSM, bisa ganti lantai |
| Set posisi | Bisa lewat ketuk titik di peta (tombol "Set posisi sekarang" dan mengambil data di peta) atau scan papan |
| Rute | 701→703 = 35,2 m; 701→toilet = 38,4 m; 701→904 lewat Lift 1, jalan kaki 47,2 m |
| Finder | Panah ke titik belok berikutnya, jarak berkurang saat berjalan, getar saat arah pas |
| Lantai | Naik/turun 7↔9 terdeteksi, ada tombol koreksi manual |
| Scan | Nomor 701–705, 902, 904, dan TOILET dikenali |
| Chat | "aku kebelet kencing" dan "antar ke 904" memulai rute yang benar |
| Debug | Semua nilai sensor tampil langsung |

## 7. Layar

1. **Peta:** denah, posisi, rute, pilih lantai, daftar tujuan.
2. **Finder:** panah besar, jarak, instruksi, tombol "Sudah sampai".
3. **Scan:** kamera, hasil baca, konfirmasi posisi.
4. **Asisten:** chat teks dan kartu "Mulai rute".
5. **Debug & Kalibrasi:** sensor, arah, panjang langkah.

## 8. Logika posisi

- **Koordinat:** meter. +X ke timur (menuju Tangga 1), +Y ke utara. Koridor y = −2,8 sampai +2,8.
- **Arah:** `heading = normalize(yawGame + offset)`. Kalibrasi: HP datar, hadap ke Tangga 1 (+X, 90°), lalu `offset = 90 − yawGame`.
- **Langkah:** `x += L·sin(heading)`, `y += L·cos(heading)`. Default L = 0,65 m. Kalibrasi: jalan 8 m (10 ubin), `L = 8 / jumlah langkah`.
- **Map matching:** y dikunci ke 0, x dibatasi 0–49,6.
- **Anchor (scan atau ketuk):** posisi = x pintu, y = 0, lantai = lantai titik, tekanan acuan = tekanan saat itu.
- **Lantai:** haluskan tekanan ±2 detik, `dp = p − acuan`. Di lantai 7, jika dp < −0,65 hPa selama 3 detik maka lantai 9 dan acuan dikurangi 0,90. Di lantai 9, jika dp > +0,65 maka lantai 7 dan acuan ditambah 0,90. Nilai absolut hasil survei tidak dipakai karena tekanan berubah mengikuti cuaca.
- **Finder:** simpul segaris digabung, `sudut = atan2(dx, dy) − heading`. Hijau + getar jika |sudut| < 15°. Titik belok tercapai pada radius 1,5 m.
- **Tiba:** sisa jarak koridor ≤ 2 m. Saat menghadap +X, pintu di +Y ada di kiri; saat menghadap −X, di kanan.
- **Pindah lantai:** tampilkan "Naik Lift 1 ke lantai 9", tunggu barometer, lalu posisi diset ke lift tersebut di lantai baru.

## 9. Data

`assets/building.json` berisi `building`, `barometer`, `floors`, `nodes` (pintu, tangga, titik koridor), dan `edges` (`walk`, `lift`, `stairs`). Biaya `walk` dihitung dari jarak. Biaya lift 20 dan tangga 35 adalah bobot pilihan rute, bukan meter, sehingga tidak ikut ditampilkan sebagai jarak.

Konversi ke peta: `lat = lat0 + y/111320`, `lon = lon0 + x/(111320·cos(lat0))`.

Ukuran lebar tiap ruangan belum disurvei, jadi denah menampilkan koridor, batas gedung (y = ±11,6), dan penanda pintu, bukan dinding antar ruangan.

## 10. Asisten chat

Model `gemini-3.8-flash`, REST `generateContent`, dengan function calling.

| Fungsi | Hasil |
| --- | --- |
| `get_current_location()` | lantai, titik terdekat |
| `list_places(floor?, type?)` | daftar tempat |
| `find_nearest(type)` | tempat terdekat menurut A\* |
| `start_navigation(place_id)` | memulai rute, jarak |
| `stop_navigation()` | menghentikan rute |

Aturan: jawab dalam Bahasa Indonesia, singkat; jangan mengarang tempat atau jarak; tanya balik jika ambigu; di luar navigasi, tolak dengan sopan. Tanpa internet, pakai pencarian kata kunci dari `aliases`.

## 11. Non-fungsional dan batasan

- Navigasi tetap jalan tanpa internet; chat dan ubin OSM butuh internet.
- Jarak adalah estimasi dan bisa melenceng; scan ulang mengoreksinya.
- API key tidak boleh di-commit. Key di APK bisa diekstrak, jadi hapus setelah demo.
- Pintu 701/704 dan 702 hanya berjarak 0,8 m, di bawah ketelitian dead reckoning.

## 12. Rencana uji

| Uji | Cara | Hasil |
| --- | --- | --- |
| Error posisi tanpa scan | 701→703, 3 kali, ukur selisih di akhir |  |
| Error dengan scan | Rute sama, scan sekali di tengah atau akhir |  |
| Deteksi lantai | 5 kali naik/turun |  |
| OCR | Tiap papan 3 kali |  |
| Chat | 10 kalimat berbeda |  |