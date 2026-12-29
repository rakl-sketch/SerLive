# SerLive 0.3 (tahap 3: cek server dan live layar)

Baru: cek status server Java, siaran layar ke RTMP (RootEncoder, Apache 2.0).

Baru: rekam animasi contoh ke MP4 (MediaCodec), riwayat rekaman.

Sudah ada: onboarding, beranda, cek perangkat, pengaturan server, kamera, AI Host, riwayat, pengaturan.
Belum ada: menjalankan Minecraft, mod kamera, capture, streaming, AI.

## Build APK di GitHub
1. Ekstrak ZIP, lalu upload ISI folder SerLive ke root repository.
2. Pastikan file .github/workflows/build.yml ikut. Folder berawalan titik sering tersembunyi di HP;
   kalau hilang, buat manual lewat Add file > Create new file dengan nama path tersebut.
3. Buka tab Actions > Build APK. Setelah selesai, unduh artifact SerLive-debug.
