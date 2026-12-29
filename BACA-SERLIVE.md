# SerLive (tahap 1)

Turunan Amethyst-Android (commit b0c24f8), lisensi LGPL-3.0 (lihat LICENSE).
Perubahan SerLive: nama aplikasi, SerLiveActivity (dashboard + cek server), manifest.
Login Microsoft dan cek akun tidak diubah.

Belum ada: kamera, capture, streaming, AI Host.

## Push ke GitHub lewat Termux
Buat repo kosong dulu, lalu:

    pkg install git unzip
    termux-setup-storage
    unzip ~/storage/downloads/SerLive-source.zip -d ~
    cd ~/SerLive
    git init -b main
    git add -A -f
    git commit -m "SerLive tahap 1"
    git remote add origin https://github.com/USERNAME/SerLive.git
    git push -u origin main

Password diisi Personal Access Token GitHub (izin repo + workflow).
Hasil APK ada di tab Actions, artifact SerLive-debug.
