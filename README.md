# Deadline Rescue

**Aplikasi Pengelola Tugas dan Produktivitas Mahasiswa**

Deadline Rescue merupakan aplikasi desktop yang dibuat untuk membantu mahasiswa mengatur tugas kuliah, memantau tenggat waktu, dan mengelola waktu belajar. Aplikasi ini dikembangkan menggunakan Java dengan tampilan antarmuka Java Swing.

Ide awal pembuatan aplikasi ini cukup sederhana: sering kali mahasiswa memiliki beberapa tugas dengan deadline yang berdekatan, tetapi kesulitan menentukan mana yang harus dikerjakan lebih dahulu. Deadline Rescue hadir untuk membantu mengatasi masalah tersebut melalui pengelolaan tugas, sistem penentuan prioritas, dan fitur pengatur waktu belajar.

Proyek ini dikembangkan sebagai bagian dari penerapan konsep Pemrograman Berorientasi Objek (PBO).



## Fitur Aplikasi

### 1. Dashboard

Dashboard menjadi halaman utama yang menampilkan gambaran umum aktivitas pengguna.

Beberapa informasi yang ditampilkan antara lain:
- Jumlah tugas yang masih harus dikerjakan.
- Jumlah tugas yang sudah selesai.
- Tugas dengan deadline terdekat.
- Ringkasan progres pengerjaan.
- Distribusi tugas berdasarkan prioritas.

### 2. Task Management

Fitur ini digunakan untuk menambahkan dan mengelola tugas yang dimiliki pengguna.

Setiap tugas dapat memiliki informasi berupa:
- Judul tugas.
- Deskripsi.
- Deadline.
- Tingkat prioritas.
- Status pengerjaan.
- Nama proyek atau kategori.
- Tingkat kepentingan.
- Tingkat kesulitan.
- Estimasi waktu pengerjaan.
- Catatan tambahan.

Pengguna juga dapat mengubah dan menghapus tugas sesuai kebutuhan.

### 3. Task Detail & Subtask

Tugas yang memiliki banyak tahapan pengerjaan dapat dibagi menjadi beberapa subtugas agar lebih mudah dikelola.

Fitur ini menyediakan:
- Daftar subtugas dalam bentuk checklist.
- Penanda subtugas yang sudah selesai.
- Persentase progres pengerjaan.
- Hitung mundur menuju deadline.
- Pengelolaan status tugas.
- Pencatatan waktu pengerjaan.
- Catatan khusus untuk setiap tugas.

Dengan membagi tugas menjadi bagian-bagian kecil, pengguna dapat mengetahui perkembangan pekerjaannya secara lebih jelas.

### 4. Priority Center

Priority Center membantu pengguna menentukan tugas yang sebaiknya dikerjakan terlebih dahulu.

Penentuan prioritas dilakukan secara otomatis menggunakan skor antara 0–100. Perhitungan tersebut mempertimbangkan lima faktor:

| Faktor | Bobot |
|---|---:|
| Kedekatan deadline | 40% |
| Tingkat kepentingan | 25% |
| Sisa progres pengerjaan | 15% |
| Tingkat kesulitan | 10% |
| Estimasi waktu pengerjaan | 10% |
| **Total** | **100%** |

Hasil perhitungan kemudian dikelompokkan menjadi empat tingkatan:

| Skor | Kategori | Rekomendasi |
|---|---|---|
| 80–100 | High Priority | Kerjakan sekarang |
| 60–79 | Important | Prioritas tinggi |
| 40–59 | Next | Kerjakan berikutnya |
| 0–39 | Later | Bisa dijadwalkan nanti |

Selain memberikan skor, sistem juga menampilkan alasan mengapa suatu tugas mendapatkan rekomendasi prioritas tertentu.

### 5. Pomodoro Focus Mode

Fitur ini membantu pengguna menjaga konsentrasi selama mengerjakan tugas menggunakan teknik Pomodoro.

Fitur yang tersedia meliputi:
- Focus Timer.
- Short Break.
- Long Break.
- Start, Pause, dan Reset Timer.
- Pemilihan tugas yang sedang dikerjakan.
- Pengaturan durasi timer.
- Pengaturan jumlah sesi sebelum istirahat panjang.
- Riwayat sesi fokus.
- Notifikasi ketika sesi fokus atau istirahat selesai.

Pengaturan bawaan menggunakan:
- 25 menit untuk fokus.
- 5 menit untuk istirahat pendek.
- 4 sesi fokus sebelum istirahat panjang.

Pengguna juga dapat memilih Custom Timer untuk menyesuaikan durasi sesuai kebutuhan.

### 6. Statistics

Halaman Statistics digunakan untuk melihat perkembangan produktivitas pengguna.

Informasi yang disajikan mencakup:
- Ringkasan penyelesaian tugas.
- Grafik produktivitas.
- Distribusi tugas berdasarkan prioritas.
- Informasi deadline.
- Riwayat dan durasi sesi fokus.
- Ringkasan perkembangan berdasarkan rentang waktu.

Fitur ini membantu pengguna mengevaluasi aktivitas dan melihat perkembangan penyelesaian tugas.

---

## Teknologi yang Digunakan

| Teknologi | Penggunaan |
|---|---|
| Java | Bahasa pemrograman utama |
| Java Swing | Membuat antarmuka aplikasi desktop |
| Java AWT | Mendukung komponen grafis dan tata letak |
| Java Collections | Mengelola kumpulan data tugas dan sesi fokus |
| Java Stream API | Mengolah dan memfilter data |
| Java Time API | Mengelola deadline dan waktu pengerjaan |
| CSV | Menyimpan data tugas dan subtugas |
| Properties | Menyimpan pengaturan dan riwayat Pomodoro |

---

## Struktur Proyek

Proyek ini menggunakan pemisahan package berdasarkan tanggung jawab masing-masing bagian, yaitu `model`, `view`, dan `controller`.

```text
DeadlineRescue-finish/
│
├── data/
│   ├── tasks.csv
│   └── subtasks.csv
│
├── src/
│   └── com/
│       └── deadlinerescue/
│           │
│           ├── Main.java
│           │
│           ├── controller/
│           │   ├── AppController.java
│           │   ├── AppDataStorage.java
│           │   ├── CsvStorage.java
│           │   ├── DashboardController.java
│           │   ├── FocusController.java
│           │   ├── FocusHistory.java
│           │   ├── FocusManager.java
│           │   ├── PomodoroStorage.java
│           │   ├── PomodoroTimer.java
│           │   ├── PriorityController.java
│           │   ├── SubtaskCsvStorage.java
│           │   └── TaskController.java
│           │
│           ├── model/
│           │   ├── FocusSession.java
│           │   ├── Reminder.java
│           │   ├── Subtask.java
│           │   ├── Task.java
│           │   ├── TimerSettings.java
│           │   └── UserSettings.java
│           │
│           └── view/
│               ├── ActionButton.java
│               ├── DashboardPanel.java
│               ├── FocusPanel.java
│               ├── IconFactory.java
│               ├── LayoutUtil.java
│               ├── LoginPanel.java
│               ├── MainFrame.java
│               ├── PriorityPanel.java
│               ├── StatisticsPanel.java
│               ├── TaskDetailPanel.java
│               ├── TaskEditDialog.java
│               ├── TaskListPanel.java
│               ├── Theme.java
│               └── ...
│
└── README.md
```

---

## Penerapan Konsep OOP

Sebagai proyek mata kuliah Pemrograman Berorientasi Objek, Deadline Rescue menerapkan beberapa konsep dasar OOP dalam struktur programnya.

### 1. Encapsulation

Konsep encapsulation diterapkan dengan membatasi akses langsung terhadap atribut class menggunakan modifier `private`.

Contohnya terdapat pada class `Task`, yang menyimpan atribut seperti `title`, `description`, `dueDate`, dan `priority`.

Atribut tersebut diakses dan diubah melalui method getter dan setter.

### 2. Inheritance

Inheritance diterapkan melalui penggunaan pewarisan class pada komponen antarmuka yang dibangun menggunakan Java Swing.

Contohnya:
- `DashboardPanel` mewarisi `JPanel`.
- `FocusPanel` mewarisi `JPanel`.
- `PriorityPanel` mewarisi `JPanel`.
- `StatisticsPanel` mewarisi `JPanel`.

Dengan pewarisan tersebut, setiap panel dapat menggunakan kemampuan dasar yang disediakan oleh `JPanel` dan menambahkan fungsinya sendiri.

### 3. Polymorphism

Polymorphism terlihat dari penggunaan method overriding pada komponen antarmuka.

Salah satu contohnya adalah implementasi method `paintComponent()` atau `paint()` pada komponen grafis untuk menyesuaikan tampilan sesuai kebutuhan aplikasi.

### 4. Abstraction

Abstraction diterapkan dengan memisahkan tanggung jawab program ke dalam beberapa class dan package.

Contohnya, pengelolaan tugas dilakukan melalui `TaskController`, sedangkan proses perhitungan prioritas dilakukan oleh `PriorityController`.

Dengan demikian, bagian antarmuka tidak perlu menangani seluruh proses pengolahan data secara langsung.

### 5. Exception Handling

Exception handling digunakan untuk menangani kemungkinan kesalahan selama aplikasi berjalan, terutama pada proses pembacaan dan penyimpanan data.

Contohnya adalah penggunaan `IOException` ketika aplikasi mengalami kendala saat mengakses file penyimpanan.

---

## Cara Menjalankan Aplikasi

### Persyaratan

Sebelum menjalankan aplikasi, pastikan perangkat sudah memiliki:

- Java Development Kit (JDK).
- IDE Java seperti IntelliJ IDEA, NetBeans, atau Eclipse.

### Langkah Menjalankan

1. Unduh atau clone repository Deadline Rescue.
2. Ekstrak folder proyek apabila menggunakan file ZIP.
3. Buka folder proyek melalui IDE.
4. Pastikan konfigurasi JDK sudah sesuai.
5. Cari file `Main.java` di dalam package `com.deadlinerescue`.
6. Jalankan method `main()` pada file tersebut.

Aplikasi akan membuka halaman login dan dilanjutkan ke halaman utama setelah proses login demo berhasil.

---

## Penyimpanan Data

Deadline Rescue menggunakan penyimpanan lokal sehingga tidak memerlukan koneksi database eksternal.

Data tugas dan subtugas disimpan dalam format CSV, sedangkan pengaturan dan riwayat Pomodoro disimpan menggunakan format Properties.

Beberapa lokasi penyimpanan yang digunakan aplikasi:

| Data | Lokasi |
|---|---|
| Data tugas | `data/tasks.csv` |
| Data subtugas | `data/subtasks.csv` |
| Pengaturan Pomodoro | `~/.deadline-rescue/pomodoro-settings.properties` |
| Siklus Pomodoro | `~/.deadline-rescue/pomodoro-cycle.properties` |
| Riwayat fokus | `~/.deadline-rescue/focus-history.properties` |

Aplikasi akan membuat data contoh ketika belum menemukan data tugas yang tersimpan. Setelah itu, perubahan data tugas akan disimpan secara otomatis.

---

## Pengembangan Selanjutnya

Beberapa hal yang masih dapat dikembangkan dari Deadline Rescue antara lain:

- Mengembangkan sistem login agar mendukung akun pengguna yang sebenarnya.
- Menambahkan sistem notifikasi deadline yang lebih lengkap.
- Mengembangkan penyimpanan data menggunakan database.
- Menambahkan sinkronisasi data antarperangkat.
- Menambahkan fitur ekspor laporan produktivitas.
- Mengembangkan tampilan aplikasi agar semakin responsif dan mudah digunakan.

---

## Anggota Kelompok 
| Nama | NIM |
|---|---|
| Usrotun Saidah| L0123138 |
| Andrea Keena Amabel | L0125033 |
| Alvinas Fajar Saputra | L0125126 |

---

## Penutup

Deadline Rescue dibuat sebagai upaya sederhana untuk membantu mahasiswa menghadapi banyaknya tugas dan deadline yang sering kali datang bersamaan.

Melalui fitur pengelolaan tugas, penentuan prioritas, dan Pomodoro Focus Mode, aplikasi ini diharapkan dapat membantu pengguna bekerja lebih teratur dan memanfaatkan waktu dengan lebih baik.

Proyek ini juga menjadi sarana untuk menerapkan konsep Pemrograman Berorientasi Objek dalam sebuah aplikasi desktop yang memiliki fungsi nyata.

**Deadline Rescue — Manage Your Tasks, Beat Your Deadlines.**
