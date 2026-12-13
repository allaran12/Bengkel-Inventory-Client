# Client Sistem Inventaris Bengkel

Aplikasi desktop Java Swing untuk mengelola inventaris, mencatat pembelian dan penjualan, menyesuaikan stok, serta melihat dashboard dan laporan. Client berkomunikasi dengan backend melalui REST API.

## Tampilan aplikasi

### Login

![Layar Login Inventaris Bengkel dengan kolom username dan kata sandi](docs/screenshots/login.png)

### Dashboard

![Dashboard dengan ringkasan stok, nilai transaksi, barang yang perlu dibeli, dan transaksi terbaru](docs/screenshots/dashboard.png)

Screenshot Dashboard menggunakan data contoh.

## Menjalankan dari NetBeans 22

1. Instal JDK 21 dan NetBeans 22. Jika JDK 21 belum terdaftar, buka **Tools → Java Platforms → Add Platform** lalu pilih folder instalasi JDK 21.
2. Jalankan [backend](https://github.com/allaran12/Bengkel-Inventory-Backend) beserta database MySQL sesuai panduan backend. Port bawaan API adalah `8080`.
3. Di NetBeans, pilih **File → Open Project**. Buka folder hasil clone yang berisi `pom.xml`, atau folder `SistemInventarisClient` jika memakai salinan repositori gabungan.
4. Pilih proyek client dan tekan **F6** (**Run Project**). Jika NetBeans meminta kelas utama, pilih `com.bengkel.inventory.desktop.BengkelDesktopApp`.
5. Di layar Login, masuk dengan akun yang disiapkan di backend. Jika alamat API berbeda dari `http://localhost:8080`, buka **Pengaturan server**, masukkan alamat dan port yang sesuai, lalu simpan sebelum login.

## Menjalankan dari terminal

Dengan JDK 21 dan Maven, jalankan perintah berikut dari folder yang berisi `pom.xml`.

```sh
mvn compile exec:java
```

Jalankan `mvn verify` untuk membangun client dan menjalankan tes.
