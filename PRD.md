# Product Requirements Document (PRD)

## Revisi alur persediaan dan pendapatan (20 Desember 2026)

Bagian ini menggantikan ketentuan lama yang bertentangan di bawah.

- Pembelian menerima barang baru beserta kode unik, kategori, satuan, harga dan stok minimum dalam satu transaksi. Tidak ada tombol tambah di Data Barang. Barang dengan harga beli berbeda mendapat barcode dan ID baru. Stok masuk hanya dari pembelian supplier. Opname hanya mencatat saldo sama atau lebih kecil dengan alasan.
- Supplier tetap memakai PK id. Nama dinormalisasi dan dijaga unik. UI menampilkan nama dan ID. Riwayat lama dengan nama ganda dipertahankan.
- Harga grosir adalah total satu baris pembelian dari supplier. Modal per unit = total dibagi jumlah (HALF_UP, dua desimal). Simpan total asli pada purchase_details.subtotal. products.selisih_modal menyimpan sisa pembulatan persediaan. Saat penjualan, biaya dialokasikan proporsional dari saldo aktual. sale_details.total_modal menyimpan biaya persis.
- Harga manual tetap di products.harga_jual. Diskon nominal per unit berdiri sendiri di products.harga_diskon dan dapat dikosongkan Owner. products.harga_disetujui mengunci penjualan barcode baru dari Admin sampai Owner menyetujui. PUT /api/products/{id}/prices menerima hargaJual, diskonAktif, hargaDiskon opsional, hanya Owner. Penjualan lama tetap memakai harga asli.
- Server memverifikasi harga, menghitung ulang jumlah uang, menggunakan waktu server untuk penjualan dan menyimpan harga final di detail. Edit data umum tidak dapat mengubah modal atau tarif. Dashboard membandingkan jumlah uang dengan rincian dan stok dengan mutasi.
- purchases.referensi dan sales.referensi menyimpan referensi formulir opsional, 32 karakter heksadesimal dan unik per jenis transaksi. ID utama tetap BIGINT. Pengiriman ulang draft yang sama tidak boleh menggandakan transaksi.
- Owner menetapkan harga awal melalui pembelian barcode baru dan memegang akses pemulihan. Admin dapat menerima barang baru dengan usulan harga dan membeli ulang barang yang ada. Operator menjual dengan tarif yang sama. Tidak ada akun Owner dengan kata sandi bawaan.


## 1. Judul dan Identitas Produk

| Komponen | Keterangan |
|---|---|
| Nama produk | Sistem Inventaris Bengkel |
| Jenis produk | Aplikasi ERP modul Sistem Inventaris |
| Target pengguna | Pemilik atau pengelola bengkel |
| Platform | Desktop dengan Java Swing |
| Backend | Spring Boot REST API |
| Database | MySQL |
| ORM | JPA atau Hibernate |
| Build tool | Maven |
| Versi dokumen | 1.0 |
| Status | Draft kebutuhan produk |

## 2. Ringkasan Produk

Sistem Inventaris Bengkel adalah aplikasi desktop yang digunakan untuk mengelola data barang, pembelian, penjualan, stok, supplier, perubahan harga, penyesuaian stok, dan laporan. Aplikasi ini dirancang untuk menggantikan pencatatan manual menggunakan buku dengan proses yang lebih terstruktur dan mudah ditelusuri.

Aplikasi menggunakan Java Swing sebagai antarmuka pengguna, Spring Boot sebagai backend REST API, dan MySQL sebagai penyimpanan data. Sistem harus tetap sederhana karena pengguna utama terbiasa menggunakan pencatatan manual.

## 3. Latar Belakang

Berdasarkan hasil wawancara, proses pengelolaan stok di bengkel masih dilakukan secara manual. Pemilik mencatat barang, penjualan, pemasukan, modal, dan kebutuhan pembelian menggunakan buku. Pemeriksaan stok dilakukan secara berkala dan pembelian umumnya dilakukan satu kali dalam seminggu.

Cara tersebut masih dapat digunakan ketika jumlah transaksi sedikit. Namun, peningkatan permintaan, perubahan harga barang, dan banyaknya supplier dapat menyebabkan kesalahan pencatatan, selisih stok fisik dengan catatan, serta keterlambatan pembelian barang.

## 4. Masalah yang Ingin Diselesaikan

1. Pencatatan stok masih menggunakan buku.
2. Catatan dapat berbeda dengan jumlah stok fisik.
3. Harga beli barang sering berubah.
4. Pemilik sulit mengetahui barang yang harus dibeli kembali.
5. Stok dapat habis ketika permintaan meningkat.
6. Riwayat pembelian dan penjualan sulit ditelusuri.
7. Perhitungan modal, pemasukan, dan keuntungan belum terintegrasi.
8. Data dari beberapa supplier belum tersimpan secara terstruktur.

## 5. Tujuan Produk

1. Menyediakan pencatatan inventaris yang terkomputerisasi.
2. Menampilkan jumlah stok secara lebih cepat dan akurat.
3. Mencatat pembelian dan penjualan secara terintegrasi.
4. Mengurangi kesalahan pencatatan manual.
5. Memberikan peringatan ketika stok berada di bawah batas minimum.
6. Mencatat riwayat perubahan harga beli.
7. Membantu pemilik memantau modal, pemasukan, dan keuntungan.
8. Menyediakan laporan yang dapat digunakan untuk pengambilan keputusan.

## 6. Sasaran Pengguna

Pengguna utama adalah pemilik atau pengelola bengkel yang mengelola stok, pembelian, penjualan, dan pemeriksaan barang secara mandiri. Pengguna tidak diasumsikan memiliki pengetahuan teknis yang mendalam.

## 7. Aktor dan Hak Akses

| Aktor | Hak akses |
|---|---|
| Pemilik/Admin | Login, mengelola barang, kategori, supplier, pembelian, penjualan, penyesuaian stok, melihat laporan, melakukan backup dan pemulihan data |
| Operator | Mencatat penjualan dan melihat data stok sesuai izin yang diberikan |

Rilis ini mendukung Admin dan Operator. Akun Operator disiapkan melalui konfigurasi server.

| Area | Admin | Operator |
|---|---|---|
| Dashboard | Lengkap | Ringkasan stok dan penjualan, termasuk transaksi penjualan terbaru |
| Data Barang | Kelola | Baca dan filter kategori, stok, status |
| Kategori | Kelola | Baca untuk filter barang |
| Penjualan | Catat dan lihat | Catat dan lihat, harga jual mengikuti master |
| Pembelian, mutasi, penyesuaian, supplier, laporan, cadangan | Sesuai endpoint yang ada | Khusus Admin |

Respons barang untuk Operator menghilangkan harga beli dan supplier terakhir. Respons penjualan menghilangkan modal dan keuntungan, termasuk di detail item. Ringkasan dashboard menghilangkan nilai pembelian dan keuntungan, serta menyaring transaksi terbaru menjadi penjualan saja. Server mengembalikan `403 FORBIDDEN` untuk endpoint di luar hak Operator. Harga jual yang berbeda dari master menghasilkan `VALIDATION_ERROR`.

Akun Operator hanya dibuat jika `BENGKEL_OPERATOR_USERNAME` dan `BENGKEL_OPERATOR_PASSWORD` keduanya terisi dan username belum ada. Server menyimpan hash BCrypt. Struktur tabel dan daftar endpoint mengikuti §19 dan §21.

## 8. Ruang Lingkup Sistem

### Termasuk dalam ruang lingkup

- Login dan autentikasi.
- Data barang dan kategori.
- Data supplier.
- Pencatatan pembelian.
- Pencatatan penjualan.
- Perubahan dan riwayat stok.
- Penyesuaian stok berdasarkan pemeriksaan fisik.
- Batas stok minimum.
- Riwayat harga beli.
- Dashboard inventaris.
- Laporan dan ekspor data.
- Backup dan pemulihan database.

### Di luar ruang lingkup

- Akuntansi penuh.
- Payroll atau penggajian.
- CRM.
- Marketplace.
- Manajemen pelanggan yang kompleks.
- Manajemen cabang.
- Integrasi pembayaran online.

## 9. Fitur Utama

### 9.1 Login dan Autentikasi

Pengguna memasukkan username dan password. Sistem memverifikasi kredensial dan memberikan akses berdasarkan role.

### 9.2 Dashboard Inventaris

Dashboard menampilkan ringkasan jenis barang, stok rendah, stok habis, nilai pembelian, penjualan, keuntungan, barang yang perlu dibeli, dan transaksi terbaru.

### 9.3 Master Data Barang

Pengguna dapat menambah, melihat, mengubah, mencari, dan menonaktifkan data barang. Data barang meliputi kode, nama, kategori, satuan, harga beli terakhir, harga jual, stok, stok minimum, dan status aktif.

### 9.4 Kategori Barang

Pengguna dapat mengelola kategori seperti oli, sparepart, ban, aki, dan kategori lain sesuai kebutuhan bengkel.

### 9.5 Supplier

Pengguna dapat menyimpan beberapa supplier beserta nama, alamat, nomor telepon, dan status aktifnya.

### 9.6 Pembelian Barang

Pengguna mencatat pembelian dari supplier. Setelah transaksi berhasil, stok bertambah dan harga beli terbaru masuk ke riwayat harga.

### 9.7 Penjualan Barang

Pengguna mencatat barang yang terjual. Sistem memeriksa stok, menghitung subtotal dan total, mengurangi stok, serta menghitung keuntungan.

### 9.8 Mutasi Stok

Sistem menyimpan riwayat setiap perubahan stok yang berasal dari pembelian, penjualan, penyesuaian, atau pembatalan transaksi yang sah.

### 9.9 Penyesuaian Stok

Pengguna dapat menyesuaikan stok sistem berdasarkan hasil pemeriksaan fisik. Setiap penyesuaian wajib memiliki alasan dan tercatat dalam riwayat.

### 9.10 Stok Minimum

Pengguna dapat menentukan batas minimum setiap barang. Sistem memberi peringatan ketika stok sama dengan atau lebih rendah dari batas tersebut.

### 9.11 Riwayat Harga

Sistem menyimpan perubahan harga beli dan harga jual beserta tanggal, transaksi, supplier, dan pengguna yang melakukan perubahan.

### 9.12 Laporan

Sistem menyediakan laporan stok, pembelian, penjualan, keuntungan, stok rendah, mutasi stok, dan riwayat harga berdasarkan periode atau filter tertentu.

### 9.13 Backup dan Pemulihan Data

Admin dapat membuat backup database dan memulihkan data melalui proses yang terkontrol.

## 10. User Story

| ID | Fitur | User story |
|---|---|---|
| US-01 | Login | Sebagai pengguna, saya ingin login agar hanya pengguna terdaftar yang dapat mengakses sistem. |
| US-02 | Dashboard | Sebagai pemilik, saya ingin melihat ringkasan stok dan transaksi agar dapat memantau kondisi bengkel dengan cepat. |
| US-03 | Barang | Sebagai admin, saya ingin mengelola data barang agar seluruh inventaris tercatat. |
| US-04 | Kategori | Sebagai admin, saya ingin mengelompokkan barang berdasarkan kategori agar pencarian lebih mudah. |
| US-05 | Supplier | Sebagai admin, saya ingin menyimpan data beberapa supplier agar sumber pembelian dapat ditelusuri. |
| US-06 | Pembelian | Sebagai admin, saya ingin mencatat pembelian agar stok dan modal bertambah secara otomatis. |
| US-07 | Penjualan | Sebagai admin, saya ingin mencatat penjualan agar stok berkurang dan keuntungan dapat dihitung. |
| US-08 | Mutasi stok | Sebagai admin, saya ingin melihat riwayat perubahan stok agar setiap pergerakan barang dapat ditelusuri. |
| US-09 | Penyesuaian | Sebagai admin, saya ingin menyesuaikan stok berdasarkan stok fisik agar data sistem tetap sesuai kondisi nyata. |
| US-10 | Stok minimum | Sebagai pemilik, saya ingin menerima peringatan stok rendah agar dapat membeli barang tepat waktu. |
| US-11 | Riwayat harga | Sebagai pemilik, saya ingin melihat perubahan harga agar dapat memantau perubahan modal. |
| US-12 | Laporan | Sebagai pemilik, saya ingin mengekspor laporan agar dapat mengevaluasi operasional bengkel. |
| US-13 | Backup | Sebagai admin, saya ingin melakukan backup agar data dapat dipulihkan jika terjadi masalah. |

## 11. Acceptance Criteria

| Fitur | Kriteria penerimaan |
|---|---|
| Login | Username dan password wajib diisi, kredensial valid dapat masuk, kredensial salah menghasilkan pesan error. |
| Dashboard | Sistem menampilkan ringkasan stok, transaksi, stok rendah, dan transaksi terbaru berdasarkan data database. |
| Barang | Kode barang unik, field wajib tervalidasi, data dapat dicari dan diubah, barang yang sudah dipakai dalam transaksi tidak dihapus secara fisik. |
| Kategori | Nama kategori wajib diisi dan tidak boleh duplikat. |
| Supplier | Data supplier dapat ditambah, diubah, dicari, dan dinonaktifkan. |
| Pembelian | Supplier dan minimal satu item wajib dipilih, total dihitung otomatis, stok bertambah setelah penyimpanan berhasil. |
| Penjualan | Item wajib dipilih, jumlah harus positif, penjualan melebihi stok ditolak, stok berkurang setelah penyimpanan berhasil. |
| Mutasi stok | Setiap perubahan stok memiliki tanggal, sumber, jumlah, dan saldo stok. |
| Penyesuaian | Stok fisik wajib diisi, alasan wajib diisi, selisih dihitung otomatis, perubahan tercatat. |
| Stok minimum | Barang di bawah atau sama dengan batas minimum tampil sebagai stok rendah. |
| Riwayat harga | Setiap perubahan harga tercatat dengan tanggal dan sumber perubahan. |
| Laporan | Laporan dapat difilter berdasarkan periode dan diekspor sesuai format yang tersedia. |
| Backup | Sistem dapat membuat backup dan menampilkan hasil proses kepada admin. |

## 12. Alur Bisnis Pembelian

1. Admin membuka menu Pembelian.
2. Admin memilih supplier.
3. Admin memasukkan tanggal transaksi.
4. Admin menambahkan satu atau lebih barang.
5. Admin mengisi jumlah dan harga beli tiap barang.
6. Sistem menghitung subtotal dan total pembelian.
7. Admin menyimpan transaksi.
8. Backend memvalidasi data dan menjalankan transaksi database.
9. Stok barang bertambah.
10. Riwayat harga tersimpan jika harga berubah.
11. Mutasi stok dan detail pembelian tersimpan.
12. Sistem menampilkan notifikasi berhasil.

## 13. Alur Bisnis Penjualan

1. Admin membuka menu Penjualan.
2. Admin memasukkan tanggal transaksi.
3. Admin memilih barang.
4. Admin memasukkan jumlah dan harga jual.
5. Sistem memeriksa ketersediaan stok.
6. Sistem menghitung subtotal, total, modal, dan keuntungan.
7. Admin menyimpan transaksi.
8. Backend mengurangi stok dalam transaksi database.
9. Detail penjualan dan mutasi stok tersimpan.
10. Sistem menampilkan notifikasi berhasil.

## 14. Alur Bisnis Penyesuaian Stok

1. Admin melakukan pemeriksaan stok fisik.
2. Admin memilih barang yang memiliki perbedaan.
3. Sistem menampilkan stok menurut sistem.
4. Admin memasukkan stok fisik dan alasan penyesuaian.
5. Sistem menghitung selisih.
6. Admin menyimpan penyesuaian.
7. Stok sistem diperbarui.
8. Mutasi dan audit penyesuaian tersimpan.

## 15. Aturan Bisnis

1. Stok bertambah setelah pembelian berhasil disimpan.
2. Stok berkurang setelah penjualan berhasil disimpan.
3. Penjualan tidak boleh melebihi stok tersedia.
4. Jumlah stok tidak boleh bernilai negatif.
5. Barang dengan stok di bawah atau sama dengan stok minimum harus diberi peringatan.
6. Transaksi yang sudah tersimpan tidak boleh dihapus sembarangan.
7. Koreksi transaksi dilakukan melalui pembatalan atau penyesuaian yang tercatat.
8. Perubahan harga beli harus masuk ke riwayat harga.
9. Setiap perubahan stok harus memiliki sumber transaksi.
10. Total transaksi dihitung otomatis oleh sistem.
11. Keuntungan dihitung berdasarkan harga jual dikurangi harga modal dikalikan jumlah.
12. Nilai uang menggunakan ketelitian desimal dan tidak boleh menggunakan tipe floating point.
13. Kode barang harus unik.
14. Barang yang sudah memiliki riwayat transaksi hanya dapat dinonaktifkan.
15. Proses pembelian, penjualan, dan penyesuaian stok harus bersifat atomic.

## 16. Kebutuhan Fungsional

| ID | Kebutuhan | Prioritas |
|---|---|---|
| FR-01 | Sistem menyediakan login dan logout. | Must |
| FR-02 | Sistem mengelola data pengguna dan role. | Should |
| FR-03 | Sistem mengelola data barang. | Must |
| FR-04 | Sistem mengelola kategori barang. | Must |
| FR-05 | Sistem mengelola supplier. | Must |
| FR-06 | Sistem mencatat pembelian dan detail pembelian. | Must |
| FR-07 | Sistem mencatat penjualan dan detail penjualan. | Must |
| FR-08 | Sistem memperbarui stok secara otomatis. | Must |
| FR-09 | Sistem mencatat mutasi stok. | Must |
| FR-10 | Sistem menyediakan penyesuaian stok. | Must |
| FR-11 | Sistem memberi peringatan stok minimum. | Must |
| FR-12 | Sistem mencatat riwayat harga. | Should |
| FR-13 | Sistem menampilkan dashboard. | Must |
| FR-14 | Sistem menyediakan laporan stok dan transaksi. | Must |
| FR-15 | Sistem menyediakan ekspor laporan. | Should |
| FR-16 | Sistem menyediakan backup dan pemulihan data. | Should |

## 17. Kebutuhan Nonfungsional

| ID | Kebutuhan |
|---|---|
| NFR-01 | Antarmuka harus mudah digunakan oleh pengguna nonteknis. |
| NFR-02 | Validasi input harus ditampilkan dengan pesan yang jelas. |
| NFR-03 | Proses pencarian data harus memberikan respons dalam waktu yang wajar pada ukuran data operasional bengkel. |
| NFR-04 | Backend harus menggunakan transaksi database untuk perubahan stok. |
| NFR-05 | Password harus disimpan dalam bentuk hash. |
| NFR-06 | API harus memiliki penanganan error terstandar. |
| NFR-07 | Data transaksi harus memiliki audit trail dasar. |
| NFR-08 | Sistem harus mencegah stok negatif dan data transaksi tidak konsisten. |
| NFR-09 | Sistem harus dapat dikembangkan untuk lebih dari satu pengguna. |
| NFR-10 | Kode sumber harus mengikuti pemisahan tanggung jawab antar-layer. |

## 18. Struktur Data Utama

Data utama sistem terdiri dari pengguna, role, barang, kategori, supplier, pembelian, detail pembelian, penjualan, detail penjualan, mutasi stok, penyesuaian stok, riwayat harga, dan audit log.

## 19. Rancangan Entitas Database

| Entitas | Atribut utama | Relasi |
|---|---|---|
| users | id, username, password_hash, role_id, status | Memiliki role dan membuat transaksi |
| roles | id, nama_role | Memiliki banyak user |
| categories | id, nama_kategori, status | Memiliki banyak barang |
| products | id, kode_barang, nama_barang, category_id, satuan, harga_beli, harga_jual, stok, stok_minimum, status | Berelasi dengan kategori, pembelian, penjualan, mutasi, dan harga |
| suppliers | id, nama_supplier, alamat, telepon, status | Memiliki banyak pembelian |
| purchases | id, nomor_transaksi, tanggal, supplier_id, total, status, created_by | Memiliki banyak detail pembelian |
| purchase_details | id, purchase_id, product_id, jumlah, harga_beli, subtotal | Berelasi dengan pembelian dan barang |
| sales | id, nomor_transaksi, tanggal, total, total_modal, total_keuntungan, status, created_by | Memiliki banyak detail penjualan |
| sale_details | id, sale_id, product_id, jumlah, harga_jual, harga_modal, subtotal, keuntungan | Berelasi dengan penjualan dan barang |
| stock_movements | id, product_id, tipe, sumber_id, jumlah, stok_sebelum, stok_sesudah, tanggal, created_by | Mencatat semua perubahan stok |
| stock_adjustments | id, product_id, stok_sistem, stok_fisik, selisih, alasan, tanggal, created_by | Mencatat koreksi stok |
| price_histories | id, product_id, tipe_harga, harga_lama, harga_baru, sumber_id, tanggal | Mencatat perubahan harga |
| audit_logs | id, user_id, aksi, entitas, entitas_id, waktu, keterangan | Mencatat aktivitas penting |

## 20. Integrasi Java Swing dan Spring Boot

Java Swing berperan sebagai client desktop. Client mengirim request HTTP berbentuk JSON ke Spring Boot REST API. Backend menangani autentikasi, validasi, logika bisnis, dan akses database.

Java Swing tidak boleh mengubah database secara langsung. Seluruh perubahan stok, transaksi, dan data utama dilakukan melalui endpoint backend.

Alur komunikasi:

```text
Java Swing Client -> HTTP/JSON -> Spring Boot REST API -> JPA/Hibernate -> MySQL
```

Client harus memiliki penanganan untuk loading, timeout, error jaringan, response sukses, dan response gagal.

## 21. Daftar Endpoint REST API

| Method | Endpoint | Fungsi |
|---|---|---|
| POST | /api/auth/login | Login pengguna |
| POST | /api/auth/logout | Logout pengguna |
| GET | /api/dashboard/summary | Ringkasan dashboard |
| GET | /api/products | Daftar barang |
| POST | /api/products | Menambah barang |
| GET | /api/products/{id} | Detail barang |
| PUT | /api/products/{id} | Mengubah barang |
| PATCH | /api/products/{id}/status | Mengubah status barang |
| GET | /api/categories | Daftar kategori |
| POST | /api/categories | Menambah kategori |
| PUT | /api/categories/{id} | Mengubah kategori |
| GET | /api/suppliers | Daftar supplier |
| POST | /api/suppliers | Menambah supplier |
| PUT | /api/suppliers/{id} | Mengubah supplier |
| GET | /api/purchases | Daftar pembelian |
| POST | /api/purchases | Membuat pembelian |
| GET | /api/purchases/{id} | Detail pembelian |
| GET | /api/sales | Daftar penjualan |
| POST | /api/sales | Membuat penjualan |
| GET | /api/sales/{id} | Detail penjualan |
| GET | /api/stock-movements | Riwayat mutasi stok |
| POST | /api/stock-adjustments | Membuat penyesuaian stok |
| GET | /api/stock-adjustments | Daftar penyesuaian stok |
| GET | /api/price-histories | Riwayat harga |
| GET | /api/reports/stock | Laporan stok |
| GET | /api/reports/purchases | Laporan pembelian |
| GET | /api/reports/sales | Laporan penjualan |
| GET | /api/reports/profit | Laporan keuntungan |
| POST | /api/backups | Membuat backup |
| POST | /api/backups/restore | Memulihkan backup |

## 22. Validasi Input

- Username dan password wajib diisi.
- Kode barang wajib unik.
- Nama barang, kategori, supplier, dan satuan wajib diisi.
- Harga tidak boleh negatif.
- Jumlah barang harus lebih besar dari nol.
- Stok minimum tidak boleh negatif.
- Supplier wajib dipilih pada transaksi pembelian.
- Minimal satu detail barang wajib ada pada pembelian dan penjualan.
- Penjualan tidak boleh melebihi stok.
- Alasan penyesuaian stok wajib diisi.
- Format tanggal harus valid.
- Data duplikat harus ditolak dengan pesan yang jelas.

## 23. Penanganan Error

Backend menggunakan format response error yang konsisten, minimal terdiri dari kode error, pesan, waktu, dan detail validasi jika tersedia.

Contoh response:

```json
{
  "timestamp": "2026-12-10T10:00:00Z",
  "status": 400,
  "code": "INSUFFICIENT_STOCK",
  "message": "Stok Oli Motor tidak mencukupi",
  "errors": []
}
```

Jenis error minimal:

- Data tidak ditemukan.
- Validasi gagal.
- Data duplikat.
- Stok tidak mencukupi.
- Transaksi tidak valid.
- Tidak terautentikasi.
- Tidak memiliki hak akses.
- Koneksi database gagal.
- Kesalahan server.

## 24. Keamanan Sistem

1. Password disimpan menggunakan hash yang aman.
2. Endpoint terlindungi dari akses tanpa autentikasi.
3. Hak akses diperiksa berdasarkan role.
4. Query database menggunakan parameter atau ORM.
5. Data transaksi memiliki audit log dasar.
6. Informasi error internal tidak ditampilkan kepada pengguna akhir.
7. Backup hanya dapat dilakukan oleh Admin.
8. Session atau token autentikasi harus dikelola dengan aman.

## 25. Laporan dan Ekspor Data

Laporan yang tersedia:

- Laporan seluruh stok.
- Laporan stok rendah dan stok habis.
- Laporan pembelian berdasarkan periode.
- Laporan penjualan berdasarkan periode.
- Laporan keuntungan berdasarkan periode.
- Laporan mutasi stok.
- Laporan perubahan harga.

Laporan dapat difilter berdasarkan tanggal, barang, kategori, supplier, dan jenis transaksi. Format ekspor minimal adalah CSV. Format PDF atau Excel dapat ditambahkan sesuai kebutuhan implementasi.

## 26. Prioritas Fitur Menggunakan MoSCoW

| Prioritas | Fitur |
|---|---|
| Must have | Login, barang, kategori, supplier, pembelian, penjualan, stok otomatis, stok minimum, mutasi stok, dashboard dasar |
| Should have | Penyesuaian stok, riwayat harga, laporan, ekspor CSV, audit log |
| Could have | Cetak nota, ekspor PDF atau Excel, grafik dashboard |
| Won't have pada MVP | Akuntansi penuh, payroll, CRM, marketplace, integrasi pembayaran online, multi-cabang |

## 27. MVP Versi Pertama

MVP harus mencakup:

1. Login Admin dan Operator.
2. Master data barang.
3. Kategori barang.
4. Supplier.
5. Pembelian.
6. Penjualan, termasuk akses Operator sesuai bagian 7.
7. Perubahan stok otomatis.
8. Peringatan stok minimum.
9. Mutasi stok.
10. Dashboard dasar.
11. Laporan stok, pembelian, dan penjualan.
12. Validasi serta penanganan error.

## 28. Fitur Pengembangan Lanjutan

- Pengelolaan pengguna melalui alur tersendiri.
- Cetak nota transaksi.
- Ekspor PDF dan Excel.
- Grafik tren penjualan.
- Rekomendasi jumlah pembelian berdasarkan riwayat penjualan.
- Barcode scanner.
- Manajemen retur dan barang rusak.
- Sinkronisasi beberapa komputer.
- Notifikasi stok melalui email atau aplikasi pesan.

## 29. Risiko Proyek dan Mitigasi

| Risiko | Dampak | Mitigasi |
|---|---|---|
| Pengguna sulit beradaptasi | Sistem tidak digunakan | Buat alur sederhana dan lakukan pelatihan singkat |
| Data awal tidak lengkap | Laporan tidak akurat | Lakukan migrasi dan verifikasi stok awal |
| Salah input transaksi | Stok tidak sesuai | Gunakan validasi, konfirmasi, dan audit log |
| Koneksi backend terganggu | Transaksi tertunda | Tampilkan status koneksi dan pesan error yang jelas |
| Database rusak | Data hilang | Jadwalkan backup rutin dan uji pemulihan |
| Perubahan harga tidak dicatat | Keuntungan salah | Simpan harga modal pada detail transaksi dan riwayat harga |
| Scope melebar | Pengerjaan terlambat | Terapkan prioritas MoSCoW dan batasan ruang lingkup |

## 30. Asumsi dan Informasi yang Masih Perlu Dikonfirmasi

### Asumsi

- Sistem pada tahap awal digunakan oleh satu pemilik atau admin.
- Satu transaksi dapat berisi beberapa barang.
- Harga jual dapat berbeda dari harga beli.
- Barang memiliki satuan yang dapat dicatat seperti botol, unit, set, atau pcs.
- Sistem digunakan pada komputer yang memiliki akses ke backend.

### Keputusan

1. Cetak nota tidak dibuat pada MVP; tombol cetak disembunyikan.
2. Respons barang menyertakan `namaSupplierTerakhir` sebagai field turunan dari pembelian terakhir barang tersebut. Field ini tidak menambah kolom database atau endpoint.
3. Endpoint yang belum tercantum pada bagian 21 tidak dibuat pada MVP. Ini mencakup pembatalan transaksi, pengelolaan pengguna, dan daftar file backup.
4. Stok awal dimasukkan melalui penyesuaian stok setelah barang dibuat. Barang baru memiliki stok `0`; admin memasukkan jumlah fisik dan alasan penyesuaian. Catatan disimpan pada `stock_adjustments` dan audit log; mutasi stok dibuat jika jumlah fisik berbeda dari stok sistem, sesuai aturan penyesuaian stok.

### Informasi yang masih perlu dikonfirmasi

1. Apakah aplikasi digunakan pada satu komputer atau beberapa komputer?
2. Apakah penjualan harus menyimpan data pelanggan?
3. Apakah pembayaran tunai dan transfer perlu dibedakan?
4. Apakah barang retur atau rusak perlu dikelola?
5. Apakah laporan harus diekspor ke PDF atau Excel?
6. Apakah diperlukan barcode?
7. Apakah diperlukan pengguna selain pemilik?
8. Apakah backup dilakukan secara manual atau otomatis?

## 31. Kriteria Keberhasilan Produk

Produk dianggap berhasil apabila:

1. Pemilik dapat mengelola barang tanpa menggunakan buku sebagai pencatatan utama.
2. Pembelian dan penjualan secara otomatis memperbarui stok.
3. Sistem menolak penjualan yang melebihi stok tersedia.
4. Pemilik dapat mengetahui barang yang stoknya rendah.
5. Selisih stok dapat dicatat melalui penyesuaian resmi.
6. Riwayat pembelian, penjualan, dan perubahan stok dapat ditelusuri.
7. Harga modal dan keuntungan dapat dihitung berdasarkan transaksi.
8. Laporan dapat ditampilkan berdasarkan periode.
9. Data dapat dicadangkan dan dipulihkan.
10. Pengguna dapat menjalankan proses utama tanpa pelatihan teknis yang panjang.

---

## Catatan Batasan Produk

PRD ini hanya mencakup modul Sistem Inventaris untuk operasional bengkel. Modul akuntansi penuh, payroll, CRM, marketplace, dan fungsi ERP lain di luar inventaris tidak termasuk dalam implementasi MVP.
