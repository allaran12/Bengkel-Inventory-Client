# Client Sistem Inventaris Bengkel

Aplikasi desktop Java Swing untuk mengelola inventaris, mencatat pembelian dan penjualan, menyesuaikan stok, serta melihat dashboard dan laporan. Client berkomunikasi dengan backend melalui REST API.

## Menjalankan client

1. Siapkan JDK 21 dan Maven. Jalankan [backend](https://github.com/allaran12/Bengkel-Inventory-Backend) terlebih dahulu.
2. Dari folder yang berisi `pom.xml`, jalankan perintah berikut.

```sh
mvn compile exec:java
```

Di NetBeans 22, buka folder yang berisi `pom.xml` sebagai proyek Maven, lalu jalankan `com.bengkel.inventory.desktop.BengkelDesktopApp`.

Client memakai alamat `http://localhost:8080` secara bawaan. Jika backend berjalan di alamat atau port lain, buka **Pengaturan server** di layar Login dan simpan alamat yang sesuai. Masuk dengan akun yang disiapkan di backend.

Jalankan `mvn verify` untuk membangun client dan menjalankan tes.
