 <p align="center">
  <img src="logo.png" alt="TamaNeoCamera Logo" width="120">
</p>

<h1 align="center">📸 TamaNeoCamera V4.1</h1>

<h3 align="center">Advanced Web Camera Experience — by Tama-ID</h3>

<p align="center">
  <strong>iPhone Camera Feel • Liquid Glass • Gesture Control • Voice Control</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-4.1-FFD60A?style=for-the-badge">
  <img src="https://img.shields.io/badge/Platform-Web-7C4DFF?style=for-the-badge">
  <img src="https://img.shields.io/badge/Android-APK-3DDC84?style=for-the-badge">
  <img src="https://img.shields.io/badge/PWA-Installable-00C853?style=for-the-badge">
  <img src="https://img.shields.io/badge/Developer-Tama--ID-black?style=for-the-badge">
</p>

<p align="center">
  <strong>Tanpa watermark • Antarmuka modern • Pengalaman kamera fleksibel</strong>
</p>

---

## ✨ About TamaNeoCamera

**TamaNeoCamera V4.1** adalah aplikasi kamera berbasis web dengan tampilan modern yang terinspirasi dari pengalaman kamera iPhone.

Menggunakan desain **Liquid Glass UI**, animasi antarmuka yang halus, sliding camera mode, curved zoom dial, serta berbagai fitur interaktif.

Dikembangkan oleh **Tama-ID** dengan menghadirkan pengalaman kamera yang praktis melalui browser maupun instalasi aplikasi.

TamaNeoCamera mendukung:

- Android melalui APK.
- iPhone dan iPad melalui PWA.
- Desktop melalui browser.

## 🚀 Features

### 📷 Camera System
- Photo Capture.
- Video Recording.
- Front & Rear Camera.
- Burst Capture.
- Camera Switching.
- Zoom Control.
- Exposure Adjustment.

### 🎬 Camera Modes
- SLO-MO.
- VIDEO.
- SIRI (Voice Control).
- PHOTO.
- PORTRAIT.
- CINEMATIC.
- TIME-LAPSE.
- PANO.

*Beberapa mode merupakan simulasi berbasis web dan tidak semuanya menggunakan pemrosesan kamera native.*

### 🔍 Advanced Zoom
- Zoom dial interaktif.
- Rentang zoom hingga 0,5x–5x sesuai dukungan perangkat.
- Tap-to-zoom.
- Sliding zoom interface.
- Smooth zoom interaction.

### 🎙️ Voice Control
Perintah suara yang didukung sesuai implementasi:

- Foto.
- Video.
- Timer.

Menggunakan Web Speech API apabila tersedia di browser.

### ✋ Gesture Control
Kontrol kamera menggunakan deteksi tangan:

- 1 jari: Timer.
- 3 jari: Timer.
- 5 jari: Timer.
- 10 jari: Timer.
- 2 jari: Video.
- Kepalan tangan: Stop recording.

*Pengenalan gestur membutuhkan kamera, pencahayaan, dan pemuatan model MediaPipe.*

### 🖼️ Gallery System
- Penyimpanan media lokal.
- Preview foto dan video.
- Save.
- Share.
- Delete.
- Live Clip dengan tekan lama.

### 🌙 Camera Settings
- Night Mode.
- Flash.
- Live Mode.
- Aspect Ratio.
- Timer.
- Exposure.
- Filters.
- Language Settings.

### ⚙️ Additional Features
- Indonesian & English.
- Liquid Glass Interface.
- Sliding Mode Selector.
- Animated Zoom Dial.
- Settings & About.
- Progressive Web App.

---

## 📲 Download & Installation

### Android APK

Pengguna Android dapat mengunduh versi APK melalui GitHub Releases.

<p align="center">
  <a href="https://github.com/rhmdprtma/TamaNeoCamera/releases/latest">
    <img src="https://img.shields.io/badge/DOWNLOAD-ANDROID_APK-3DDC84?style=for-the-badge&logo=android&logoColor=white">
  </a>
</p>

1. Buka halaman GitHub Releases.
2. Pilih versi terbaru.
3. Unduh file APK yang tersedia.
4. Ikuti petunjuk instalasi Android.
5. Buka TamaNeoCamera.

### iPhone & iPad (PWA)

TamaNeoCamera dapat dipasang melalui Safari tanpa harus mengunduh APK.

1. Buka TamaNeoCamera melalui Safari.
2. Tekan tombol Share.
3. Pilih Add to Home Screen.
4. Tekan Add.
5. Buka aplikasi dari Home Screen.

### Web Version

Akses langsung melalui GitHub Pages tanpa instalasi.

<p align="center">
  <a href="https://rhmdprtma.github.io/TamaNeoCamera/">
    <img src="https://img.shields.io/badge/OPEN-WEB_CAMERA-7C4DFF?style=for-the-badge">
  </a>
</p>

*Pastikan alamat GitHub Pages sesuai dengan konfigurasi repository.*

---

## 🌐 GitHub Pages Setup

Untuk mengaktifkan GitHub Pages:

1. Buka repository TamaNeoCamera.
2. Masuk ke Settings.
3. Pilih Pages.
4. Pada Build and Deployment, pilih Deploy from a branch.
5. Pilih branch `main`.
6. Pilih folder `/(root)`.
7. Tekan Save.

Tunggu proses deployment selesai.

---

## 🛠️ Technology Stack

| Technology | Purpose |
|---|---|
| HTML5 | Application Structure |
| CSS3 | Liquid Glass UI |
| JavaScript | Application Logic |
| MediaDevices API | Camera Access |
| MediaRecorder API | Video Recording |
| Canvas API | Image & Video Processing |
| IndexedDB | Local Media Storage |
| MediaPipe Hands | Hand Gesture Detection |
| Web Speech API | Voice Recognition |
| Service Worker | Offline Caching |
| Web App Manifest | PWA Installation |

---

## 📁 Project Structure

```text
TamaNeoCamera/
│
├── index.html
├── manifest.json
├── sw.js
│
├── icon.svg
├── icon-192.png
├── icon-512.png
├── logo.png
│
├── README.md
└── LICENSE
```

---

## 📱 Compatibility

| Platform | Support |
|---|---|
| Android | APK / Browser |
| iPhone | Safari / PWA |
| iPad | Safari / PWA |
| Windows | Modern Browser |
| macOS | Modern Browser |

### Requirements

- Browser yang mendukung MediaDevices API.
- Koneksi HTTPS untuk akses kamera.
- Izin kamera dan mikrofon.
- Internet untuk memuat model MediaPipe.
- Dukungan fitur browser untuk fungsi tertentu.

*Kompatibilitas setiap fitur bergantung pada perangkat, sistem operasi, dan browser.*

---

## 🔐 Privacy & Security

TamaNeoCamera dirancang untuk menggunakan akses kamera dan mikrofon melalui izin browser.

Beberapa hal penting:

- Kamera hanya dapat digunakan setelah izin diberikan.
- Mikrofon membutuhkan izin tersendiri.
- Media lokal disimpan menggunakan mekanisme penyimpanan browser apabila fitur tersebut digunakan.
- Data IndexedDB dapat terhapus ketika data situs dibersihkan.
- Tidak ada jaminan bahwa seluruh fitur berjalan secara offline.

Jangan memberikan izin kamera atau mikrofon kepada aplikasi yang tidak dipercaya.

---

## ⚠️ Important Notes

1. Zoom 0,5x ultra-wide asli bergantung pada dukungan lensa perangkat.
2. Live Clip bukan Live Photo native iPhone.
3. Flash bergantung pada kemampuan kamera dan browser.
4. Voice Control bergantung pada dukungan Web Speech API.
5. Gesture Control membutuhkan MediaPipe Hands.
6. Beberapa mode kamera merupakan simulasi berbasis web.
7. Kualitas hasil foto dan video bergantung pada perangkat.
8. PWA dan APK dapat memiliki perbedaan kemampuan karena lingkungan eksekusinya.

---

## 📜 Changelog

| Version | Changes |
|---|---|
| V4.1 | Voice Control, Language Settings, Per-Hand Gesture, PWA |
| V4.0 | iPhone Layout, Mode Below Shutter, Canvas Video |
| V3.4 | Six-Dots Panel, Sliding Bubble, Zoom Dial |
| V3.3 | Gallery, Video, Gesture Fixes |

---

## 👨‍💻 Developer

**Rahmad Pratama**

Brand: **Tama-ID**

Credits: **Apriliana**

GitHub: [@rhmdprtma](https://github.com/rhmdprtma)

Repository: [TamaNeoCamera](https://github.com/rhmdprtma/TamaNeoCamera)

---

## 📄 License

This project is protected by its accompanying LICENSE file.

Please read the LICENSE before copying, modifying, redistributing, or using this project.

---

<p align="center">
  <strong>© 2026 Rahmad Pratama. All Rights Reserved.</strong>
  <br>
  Built with passion by Tama-ID. 🫧
  <br><br>
  <strong>TamaNeoCamera V4.1</strong>
  <br>
  <i>Experience the next level of web camera technology.</i>
</p>
