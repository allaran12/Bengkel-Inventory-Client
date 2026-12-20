# Client Sistem Inventaris Bengkel

Aplikasi desktop Java Swing untuk mengelola inventaris, mencatat pembelian dan penjualan, menyesuaikan stok, serta melihat dashboard dan laporan. Client berkomunikasi dengan backend melalui REST API.

## Tampilan dan alur penggunaan

Tema biru berbasis FlatLaf menyelaraskan warna, tipografi, ikon, tombol, tabel, dan dialog di seluruh aplikasi.

- **Login.** Foto gudang tampil di sisi kiri dan formulir masuk di sisi kanan. Pesan kesalahan ditampilkan di dekat kolom isian, dan **Pengaturan server** dapat dibuka sebelum masuk.
- **Navigasi.** Menu di sisi kiri mengelompokkan halaman ke dalam Ringkasan, Transaksi, Stok, Data Master, dan Laporan. Halaman aktif diberi sorotan. Bilah atas menampilkan tanggal, status koneksi, dan tombol profil.
- **Dashboard.** Pilih **Hari ini**, **7 hari**, **Bulan ini**, atau **Pilih tanggal**. Enam kartu menampilkan jumlah jenis barang, stok rendah, stok habis, total pembelian, total penjualan, dan estimasi keuntungan. Klik kartu untuk membuka halaman terkait atau gunakan **Catat Pembelian** pada tabel **Barang yang Perlu Dibeli**. Tabel **Transaksi Terbaru** menampilkan ringkasan pembelian dan penjualan.
- **Tabel, formulir, dan laporan.** Halaman inventaris dan transaksi memakai gaya tabel dan formulir yang konsisten. Label berwarna membantu membedakan status stok. Di halaman **Laporan**, pilih periode dan filter yang tersedia, lalu gunakan **Ekspor CSV** untuk menyimpan hasil.
- **Profil.** Klik nama pengguna di bilah atas untuk membuka panel profil. Panel menampilkan nama dan peran pengguna serta tombol **Keluar**. Admin dan Owner dapat membuat cadangan. Owner juga dapat memulihkan database.

- **Pembelian.** Isi jumlah dan total grosir pada satu baris tagihan. Gunakan **Barcode baru** untuk barang baru atau modal per unit yang berubah. Daftar supplier menampilkan nama dan ID.
- **Harga.** Barang baru yang dicatat Admin menunggu persetujuan Owner pada **Data Barang**. Tombol **Harga** mengatur harga manual dan diskon. Jika diskon dimatikan, penjualan berikutnya memakai harga manual.

### Login

![Layar Login Inventaris Bengkel dengan kolom nama pengguna dan kata sandi](docs/screenshots/login.png)

### Dashboard

![Dashboard dengan ringkasan stok, nilai transaksi, barang yang perlu dibeli, dan transaksi terbaru](docs/screenshots/dashboard.png)

Tangkapan layar Dashboard menggunakan data contoh.

## Menjalankan client

Siapkan JDK 21. Jalankan backend dan database MySQL sesuai panduan proyek. [Panduan backend](https://github.com/allaran12/Bengkel-Inventory-Backend)

### Terminal

Dengan Maven, jalankan perintah berikut dari folder yang berisi `pom.xml`.

```sh
mvn compile exec:java
```

Jalankan `mvn verify` untuk membangun client dan menjalankan tes.

### NetBeans 22

Jika JDK 21 belum terdaftar, buka **Tools → Java Platforms → Add Platform** dan pilih folder instalasi JDK 21. Dari **File → Open Project**, buka folder yang berisi `pom.xml` sebagai proyek Maven, lalu tekan **F6**. Jika NetBeans meminta kelas utama, pilih `com.bengkel.inventory.desktop.BengkelDesktopApp`.

### Koneksi ke server

Client memakai alamat `http://localhost:8080` secara bawaan. Jika backend berjalan di alamat atau port lain, buka **Pengaturan server** di layar Login dan simpan alamat yang sesuai. Masuk dengan akun yang disiapkan di backend.


### Distribusi

Jalankan **mvn clean verify** untuk menghasilkan **target/Bengkel-Client.jar** dengan semua dependensi. Jalankan dengan **java -jar Bengkel-Client.jar**. Salin **scripts/Jalankan-Client.cmd** ke folder JAR untuk menjalankan dari Command Prompt. Dari Windows dengan JDK dan Maven, gunakan **scripts/package-windows.ps1** untuk membuat peluncur .exe dan ZIP yang menyertakan Java runtime.
