# AGENT.md — Pedoman Teknis Sistem Inventaris Bengkel

## Revisi alur persediaan dan pendapatan (20 Desember 2026)

Bagian ini menggantikan ketentuan lama yang bertentangan di bawah.

- Pembelian menerima barang baru beserta kode unik, kategori, satuan, harga dan stok minimum dalam satu transaksi. Tidak ada tombol tambah di Data Barang. Barang dengan harga beli berbeda mendapat barcode dan ID baru. Stok masuk hanya dari pembelian supplier. Opname hanya mencatat saldo sama atau lebih kecil dengan alasan.
- Supplier tetap memakai PK id. Nama dinormalisasi dan dijaga unik. UI menampilkan nama dan ID. Riwayat lama dengan nama ganda dipertahankan.
- Harga grosir adalah total satu baris pembelian dari supplier. Modal per unit = total dibagi jumlah (HALF_UP, dua desimal). Simpan total asli pada purchase_details.subtotal. products.selisih_modal menyimpan sisa pembulatan persediaan. Saat penjualan, biaya dialokasikan proporsional dari saldo aktual. sale_details.total_modal menyimpan biaya persis.
- Harga manual tetap di products.harga_jual. Diskon nominal per unit berdiri sendiri di products.harga_diskon dan dapat dikosongkan Owner. products.harga_disetujui mengunci penjualan barcode baru dari Admin sampai Owner menyetujui. PUT /api/products/{id}/prices menerima hargaJual, diskonAktif, hargaDiskon opsional, hanya Owner. Penjualan lama tetap memakai harga asli.
- Server memverifikasi harga, menghitung ulang jumlah uang, menggunakan waktu server untuk penjualan dan menyimpan harga final di detail. Edit data umum tidak dapat mengubah modal atau tarif. Dashboard membandingkan jumlah uang dengan rincian dan stok dengan mutasi.
- purchases.referensi dan sales.referensi menyimpan referensi formulir opsional, 32 karakter heksadesimal dan unik per jenis transaksi. ID utama tetap BIGINT. Pengiriman ulang draft yang sama tidak boleh menggandakan transaksi.
- Owner menetapkan harga awal melalui pembelian barcode baru dan memegang akses pemulihan. Admin dapat menerima barang baru dengan usulan harga dan membeli ulang barang yang ada. Operator menjual dengan tarif yang sama. Tidak ada akun Owner dengan kata sandi bawaan.


> Dokumen ini wajib dibaca oleh setiap developer dan AI coding agent sebelum menulis kode.
> Sumber kebutuhan bisnis: `PRD.md` versi 1.0. Jika dokumen ini bertentangan dengan PRD, **PRD yang berlaku** dan dokumen ini harus diperbarui.

---

## 1. Tujuan Dokumen

1. Menetapkan standar arsitektur, struktur kode, dan aturan bisnis teknis untuk aplikasi ERP modul **Sistem Inventaris Bengkel**.
2. Menjamin konsistensi kode antara backend (Spring Boot) dan client desktop (Java Swing).
3. Menjadi acuan review kode dan Definition of Done.
4. Membatasi ruang lingkup agar pengembangan tidak keluar dari PRD.

Ruang lingkup: login, dashboard, barang, kategori, supplier, pembelian, penjualan, mutasi stok, penyesuaian stok, stok minimum, riwayat harga, laporan + ekspor CSV, backup dan pemulihan.
Di luar ruang lingkup: akuntansi penuh, payroll, CRM, marketplace, multi-cabang, pembayaran online.

---

## 2. Gambaran Arsitektur Aplikasi

```text
┌──────────────────────┐   HTTP/JSON   ┌──────────────────────────────────────────┐   JDBC   ┌────────┐
│ Java Swing Client    │ ────────────▶ │ Spring Boot REST API                     │ ───────▶ │ MySQL  │
│ (view, form, tabel,  │ ◀──────────── │ Controller → Service → Repository → JPA  │ ◀─────── │ 8.x    │
│  ApiClient)          │               │ (validasi, bisnis, transaksi, keamanan)  │          │        │
└──────────────────────┘               └──────────────────────────────────────────┘          └────────┘
```

### Stack dan versi

| Komponen | Pilihan | Catatan |
|---|---|---|
| JDK | **Java 21 LTS** | Java 22 diperbolehkan, tetapi bukan LTS dan sudah tidak menerima update. Gunakan 21 agar stabil. |
| Backend | Spring Boot 3.x (Web, Data JPA, Validation, Security) | Satu versi Spring Boot untuk seluruh proyek, dikunci di `pom.xml`. |
| Database | MySQL 8.0.16+ | Wajib untuk dukungan `CHECK` constraint. |
| Migration | Flyway | Lihat bagian 26. |
| Build | Maven | Gunakan Maven wrapper (`mvnw`). |
| Client | Java Swing + `java.net.http.HttpClient` + Jackson | Tanpa akses JDBC. |
| IDE | NetBeans 22 | Buka kedua proyek sebagai Maven project. |
| Utilitas | Lombok (opsional) | Lihat aturan di bagian 5.6. |

### Prinsip layered architecture

| Layer | Tanggung jawab | Tidak boleh |
|---|---|---|
| Controller | Menerima request, validasi format (`@Valid`), memanggil service, membungkus response | Logika bisnis, akses repository |
| Service | Logika bisnis, transaksi, perhitungan, aturan stok | Mengembalikan entity ke controller |
| Repository | Akses data melalui JPA | Logika bisnis |
| Entity | Representasi tabel | Dipakai sebagai request/response API |
| DTO | Kontrak data API | Berisi logika bisnis |
| Mapper | Konversi entity ↔ DTO | Query database |
| Validator | Aturan validasi bisnis lintas field/lintas data | Mengubah data |
| Exception | Error domain + handler global | Menampilkan stack trace ke client |
| Config | Security, Jackson, CORS, bean | Logika bisnis |

**Java Swing hanya menampilkan data dan mengirim input.** Seluruh perhitungan final (subtotal, total, modal, keuntungan, selisih stok) dilakukan oleh backend. Client boleh menampilkan perkiraan total untuk kenyamanan pengguna, tetapi nilai yang disimpan selalu hasil hitung backend.

---

## 3. Struktur Folder Backend

Repositori berisi dua proyek Maven terpisah:

```text
bengkel-inventory/
├── AGENT.md
├── PRD.md
├── bengkel-inventory-backend/
└── bengkel-inventory-desktop/
```

### Struktur package backend

```text
bengkel-inventory-backend/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/bengkel/inventory/
    │   │   ├── BengkelInventoryApplication.java
    │   │   ├── config/
    │   │   │   ├── SecurityConfig.java
    │   │   │   ├── JacksonConfig.java
    │   │   │   └── AppProperties.java
    │   │   ├── security/
    │   │   │   ├── JwtTokenProvider.java
    │   │   │   ├── JwtAuthenticationFilter.java
    │   │   │   ├── TokenBlacklist.java
    │   │   │   └── CurrentUserProvider.java
    │   │   ├── common/
    │   │   │   ├── response/      (ApiResponse, PageResponse, ErrorResponse, FieldErrorDetail)
    │   │   │   ├── enums/         (EntityStatus, TransactionStatus, MovementType, PriceType, AuditAction)
    │   │   │   └── util/          (MoneyUtil, TransactionNumberGenerator)
    │   │   ├── exception/
    │   │   │   ├── ErrorCode.java
    │   │   │   ├── BusinessException.java
    │   │   │   ├── ResourceNotFoundException.java
    │   │   │   ├── DuplicateDataException.java
    │   │   │   ├── InsufficientStockException.java
    │   │   │   └── GlobalExceptionHandler.java
    │   │   └── module/
    │   │       ├── auth/
    │   │       ├── user/              (User, Role — entity & repository, tanpa endpoint publik)
    │   │       ├── dashboard/
    │   │       ├── category/
    │   │       ├── product/
    │   │       ├── supplier/
    │   │       ├── purchase/
    │   │       ├── sale/
    │   │       ├── stock/             (StockMovement, StockAdjustment, StockService)
    │   │       ├── pricehistory/
    │   │       ├── report/
    │   │       ├── audit/
    │   │       └── backup/
    │   └── resources/
    │       ├── application.yml
    │       ├── application-dev.yml
    │       ├── application-prod.yml
    │       ├── logback-spring.xml
    │       └── db/migration/          (V1__init_schema.sql, V2__seed_roles_admin.sql, ...)
    └── test/java/com/bengkel/inventory/
        ├── module/...                 (unit test service)
        └── integration/...            (test API + MySQL Testcontainers)
```

### Isi satu modul (contoh `product`)

```text
module/product/
├── controller/ProductController.java
├── service/ProductService.java
├── service/ProductServiceImpl.java
├── repository/ProductRepository.java
├── repository/ProductSpecification.java
├── entity/Product.java
├── dto/ProductCreateRequest.java
├── dto/ProductUpdateRequest.java
├── dto/ProductStatusRequest.java
├── dto/ProductResponse.java
├── dto/ProductFilter.java
├── mapper/ProductMapper.java
└── validator/ProductValidator.java
```

---

## 4. Struktur Folder Java Swing

```text
bengkel-inventory-desktop/
├── pom.xml
└── src/main/
    ├── java/com/bengkel/inventory/desktop/
    │   ├── BengkelDesktopApp.java          (main: set Look and Feel, buka LoginFrame)
    │   ├── config/
    │   │   └── ClientConfig.java           (baca client.properties)
    │   ├── api/
    │   │   ├── ApiClient.java              (HttpClient, header, timeout, parsing)
    │   │   ├── ApiException.java
    │   │   ├── AuthApi.java
    │   │   ├── ProductApi.java
    │   │   ├── PurchaseApi.java
    │   │   └── ...                         (satu class per resource PRD)
    │   ├── dto/                            (salinan kontrak JSON, bukan entity)
    │   ├── session/
    │   │   └── UserSession.java            (token & data user di memori)
    │   ├── ui/
    │   │   ├── MainFrame.java              (sidebar + CardLayout)
    │   │   ├── login/LoginFrame.java
    │   │   ├── dashboard/DashboardPanel.java
    │   │   ├── product/ProductListPanel.java, ProductFormDialog.java
    │   │   ├── purchase/PurchaseFormPanel.java, PurchaseListPanel.java
    │   │   ├── sale/SaleFormPanel.java, SaleListPanel.java
    │   │   ├── stock/...
    │   │   ├── report/...
    │   │   └── component/                 (PaginationBar, MoneyField, LoadingOverlay, tabel model)
    │   └── util/
    │       ├── SwingTask.java              (wrapper SwingWorker)
    │       ├── MoneyFormatter.java
    │       ├── DateFormatter.java
    │       └── MessageDialog.java
    └── resources/
        ├── client.properties
        └── icons/
```

Aturan:
- Client **tidak memiliki** dependency JDBC, JPA, atau driver MySQL.
- File `.form` NetBeans GUI Builder disimpan di repo. Kode dalam blok `// <editor-fold defaultstate="collapsed" desc="Generated Code">` tidak boleh diedit manual.
- Panel hanya memanggil class di `api/`, tidak membuat request HTTP sendiri.

---

## 5. Standar Penamaan

### 5.1 File dan class

| Jenis | Pola | Contoh |
|---|---|---|
| Entity | Kata benda tunggal, Inggris | `Product`, `PurchaseDetail` |
| Controller | `<Resource>Controller` | `PurchaseController` |
| Service | `<Resource>Service` + `<Resource>ServiceImpl` | `SaleService`, `SaleServiceImpl` |
| Repository | `<Entity>Repository` | `StockMovementRepository` |
| Request DTO | `<Resource><Aksi>Request` | `ProductCreateRequest` |
| Response DTO | `<Resource>Response` / `<Resource>DetailResponse` | `SaleDetailResponse` |
| Mapper | `<Resource>Mapper` | `SupplierMapper` |
| Validator | `<Resource>Validator` | `SaleValidator` |
| Exception | `<Kondisi>Exception` | `InsufficientStockException` |
| Swing | `<Resource><Jenis>Panel/Dialog/Frame` | `SaleFormPanel`, `ProductFormDialog` |

### 5.2 Method

- camelCase, diawali kata kerja: `createPurchase`, `findById`, `deactivateProduct`, `calculateProfit`.
- Repository mengikuti konvensi Spring Data: `findByKodeBarang`, `existsByNamaKategoriIgnoreCase`.
- Method boolean diawali `is`, `has`, `can`: `isLowStock()`, `hasTransactions()`.

### 5.3 Variable dan field

- camelCase. Nama field Java **mengikuti nama kolom PRD** dalam bentuk camelCase: `kode_barang` → `kodeBarang`, `stok_minimum` → `stokMinimum`, `harga_beli` → `hargaBeli`.
- Nama field JSON sama dengan nama field Java.
- Konstanta: `UPPER_SNAKE_CASE` (`DEFAULT_PAGE_SIZE`).
- Enum: nilai `UPPER_SNAKE_CASE` (`PURCHASE_IN`, `ACTIVE`).
- Dilarang singkatan ambigu (`qty2`, `tmp`, `data1`).

### 5.4 Endpoint

- Prefix `/api`, resource jamak, kebab-case: `/api/stock-movements`, `/api/price-histories`.
- Tidak memakai kata kerja di path kecuali sub-resource yang tercantum di PRD (`/api/auth/login`, `/api/backups/restore`, `/api/products/{id}/status`).
- Query parameter camelCase: `?page=0&size=20&sort=namaBarang,asc&categoryId=3`.

### 5.5 Database

- Nama tabel dan kolom **mengikuti PRD bagian 19**: snake_case, tabel jamak (`products`, `sale_details`).
- Primary key: `id`. Foreign key: `<tabel_tunggal>_id` (`category_id`, `supplier_id`).
- Index: `idx_<tabel>_<kolom>`. Unique: `uk_<tabel>_<kolom>`. FK: `fk_<tabel>_<referensi>`.
- Kolom tabel mengikuti PRD bagian 19. Penambahan kolom harus didahului pembaruan PRD. Jejak waktu dan pelaku perubahan dicatat di `audit_logs`.

### 5.6 Aturan Lombok

- Boleh: `@Getter`, `@Setter`, `@RequiredArgsConstructor`, `@Builder` pada DTO.
- Dilarang pada entity: `@Data`, `@EqualsAndHashCode`, `@ToString` tanpa exclude (memicu lazy loading dan rekursi relasi).
- Request/response DTO disarankan memakai Java `record`.

---

## 6. Pola Implementasi REST API

### 6.1 Daftar endpoint resmi (PRD bagian 21)

Hanya endpoint berikut yang boleh dibuat:

```text
POST   /api/auth/login
POST   /api/auth/logout
GET    /api/dashboard/summary
GET    /api/products
POST   /api/products
GET    /api/products/{id}
PUT    /api/products/{id}
PATCH  /api/products/{id}/status
GET    /api/categories
POST   /api/categories
PUT    /api/categories/{id}
GET    /api/suppliers
POST   /api/suppliers
PUT    /api/suppliers/{id}
GET    /api/purchases
POST   /api/purchases
GET    /api/purchases/{id}
GET    /api/sales
POST   /api/sales
GET    /api/sales/{id}
GET    /api/stock-movements
POST   /api/stock-adjustments
GET    /api/stock-adjustments
GET    /api/price-histories
GET    /api/reports/stock
GET    /api/reports/purchases
GET    /api/reports/sales
GET    /api/reports/profit
POST   /api/backups
POST   /api/backups/restore
```

Catatan penyesuaian tanpa menambah endpoint:
- Menonaktifkan kategori dan supplier dilakukan melalui field `status` pada `PUT`.
- Laporan stok rendah/habis memakai `GET /api/reports/stock?stockStatus=LOW|OUT`.
- Ekspor CSV (PRD bagian 25) memakai `?format=csv` (response `text/csv`) pada endpoint yang sudah ada:
  - `/api/reports/stock`, `/api/reports/purchases`, `/api/reports/sales`, dan `/api/reports/profit`.
  - `/api/stock-movements` untuk laporan mutasi stok.
  - `/api/price-histories` untuk laporan perubahan harga.
- Ekspor CSV memakai filter yang sama dengan tampilan, tanpa pagination.
- Filter laporan: `startDate`, `endDate`, `productId`, `categoryId`, `supplierId`, dan `tipe` (jenis transaksi).
- PRD menyebut pembatalan transaksi, tetapi endpoint pembatalan, pengelolaan pengguna, dan daftar file backup tidak tercantum pada PRD bagian 21. Sesuai keputusan PRD bagian 30, endpoint tersebut tidak dibuat pada MVP. Koreksi transaksi sementara dilakukan melalui penyesuaian stok.

### 6.2 Contoh controller

```java
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> findAll(
            @Valid ProductFilter filter,
            @PageableDefault(size = 20, sort = "namaBarang") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success("Data barang berhasil diambil",
                productService.findAll(filter, pageable)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProductResponse>> create(
            @Valid @RequestBody ProductCreateRequest request) {
        ProductResponse body = productService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Barang berhasil ditambahkan", body));
    }
}
```

### 6.3 Aturan

- Controller tidak berisi `if` bisnis, perhitungan, atau `try-catch` (ditangani `GlobalExceptionHandler`).
- Semua endpoint list mendukung `page`, `size` (maks 100), `sort`, dan filter yang relevan (`keyword`, `categoryId`, `supplierId`, `status`, `startDate`, `endDate`).
- Field `sort` divalidasi terhadap whitelist kolom agar tidak bisa disisipi nama kolom sembarang.
- Format tanggal JSON: ISO-8601 (`2026-12-10T10:00:00`), tanggal saja `2026-12-10`.

### 6.4 Isi `GET /api/dashboard/summary` (PRD 9.2)

Parameter opsional `startDate` dan `endDate` (default: bulan berjalan) berlaku untuk nilai transaksi. Hanya transaksi berstatus `COMPLETED` yang dihitung.

| Field | Isi |
|---|---|
| `totalJenisBarang` | Jumlah barang `ACTIVE` |
| `jumlahStokRendah` | Barang `ACTIVE` dengan `stok <= stok_minimum` |
| `jumlahStokHabis` | Barang `ACTIVE` dengan `stok = 0` |
| `nilaiPembelian` | Σ `purchases.total` pada periode |
| `nilaiPenjualan` | Σ `sales.total` pada periode |
| `keuntungan` | Σ `sales.total_keuntungan` pada periode |
| `barangPerluDibeli` | Maksimal 10 barang dengan `stok <= stok_minimum`, urut stok terendah, beserta satuan barang |
| `transaksiTerbaru` | 10 pembelian dan penjualan terbaru (jenis, nomor, tanggal, total) |

```json
{
  "timestamp": "2026-12-10T10:00:00Z",
  "status": 200,
  "success": true,
  "message": "Ringkasan dashboard berhasil diambil",
  "data": {
    "periode": { "startDate": "2026-12-01", "endDate": "2026-12-31" },
    "totalJenisBarang": 124,
    "jumlahStokRendah": 9,
    "jumlahStokHabis": 2,
    "nilaiPembelian": 8450000.00,
    "nilaiPenjualan": 11200000.00,
    "keuntungan": 2310000.00,
    "barangPerluDibeli": [
      { "productId": 7, "kodeBarang": "OLI-001", "namaBarang": "Oli Motor 1L", "stok": 0, "stokMinimum": 5, "satuan": "botol" }
    ],
    "transaksiTerbaru": [
      { "jenis": "PENJUALAN", "nomorTransaksi": "PJ-20261210-000042", "tanggal": "2026-12-10T11:15:00", "total": 270000.00 }
    ]
  }
}
```

---

## 7. Pola Implementasi Service

- Interface + implementasi (`ProductService`, `ProductServiceImpl`).
- Class service diberi `@Transactional(readOnly = true)`; method yang mengubah data diberi `@Transactional`.
- Service menerima DTO request, mengembalikan DTO response.
- Identitas user diambil dari `CurrentUserProvider`, **bukan** dari body request.
- Satu service boleh memanggil service lain hanya melalui interface (contoh: `SaleServiceImpl` memanggil `StockService` dan `AuditLogService`).
- Semua perubahan stok wajib melalui `StockService`. Tidak ada class lain yang memanggil `product.setStok(...)`.

```java
public interface StockService {
    Product increase(Long productId, int jumlah, MovementType tipe, Long sumberId);
    Product decrease(Long productId, int jumlah, MovementType tipe, Long sumberId);
    Product adjust(Long productId, int stokFisik, Long sumberId);
}
```

---

## 8. Pola Repository

- Extend `JpaRepository<Entity, Long>` dan, untuk filter dinamis, `JpaSpecificationExecutor<Entity>`.
- Query kustom memakai JPQL dengan parameter bernama:

```java
@Query("SELECT p FROM Product p WHERE p.status = :status AND p.stok <= p.stokMinimum")
Page<Product> findLowStock(@Param("status") EntityStatus status, Pageable pageable);
```

- Penguncian baris untuk perubahan stok:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT p FROM Product p WHERE p.id IN :ids ORDER BY p.id")
List<Product> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);
```

- Kunci selalu diambil **berurutan berdasarkan `id`** untuk mencegah deadlock.
- Native query hanya untuk laporan agregat yang sulit dengan JPQL, tetap memakai parameter.
- Gunakan projection/DTO query untuk laporan agar tidak memuat entity penuh.
- Relasi `@ManyToOne(fetch = FetchType.LAZY)` sebagai default; gunakan `@EntityGraph` atau `JOIN FETCH` pada detail untuk menghindari N+1.
- `spring.jpa.open-in-view=false`.

---

## 9. Pola DTO dan Mapper

- Request dan response selalu DTO. Entity tidak pernah keluar dari layer service.
- DTO request untuk create dan update dipisah jika field-nya berbeda.
- Field turunan (subtotal, total, keuntungan, selisih) **tidak ada** di request DTO.
- Mapper ditulis manual (class `@Component`) agar mudah dibaca dan di-debug. MapStruct boleh dipakai jika disepakati tim, tidak dicampur.

```java
public record ProductCreateRequest(
        @NotBlank @Size(max = 30) String kodeBarang,
        @NotBlank @Size(max = 100) String namaBarang,
        @NotNull Long categoryId,
        @NotBlank @Size(max = 20) String satuan,
        @NotNull @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal hargaBeli,
        @NotNull @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal hargaJual,
        @NotNull @PositiveOrZero Integer stokMinimum
) {}
```

Stok awal dimasukkan melalui penyesuaian stok setelah barang dibuat dengan stok default `0`. Request create barang tidak memuat `stok`. Admin memasukkan stok fisik dan alasan penyesuaian; pencatatan menghasilkan catatan penyesuaian dan audit log, serta mutasi stok jika jumlah fisik berbeda dari stok sistem.

`ProductResponse` menyertakan `namaSupplierTerakhir` sebagai field turunan dari pembelian terakhir barang tersebut; nilainya `null` jika belum pernah dibeli. Field ini tidak menambah kolom database atau endpoint.

```java
@Component
public class ProductMapper {
    public ProductResponse toResponse(Product p) {
        return new ProductResponse(p.getId(), p.getKodeBarang(), p.getNamaBarang(),
                p.getCategory().getId(), p.getCategory().getNamaKategori(), p.getSatuan(),
                p.getHargaBeli(), p.getHargaJual(), p.getStok(), p.getStokMinimum(),
                p.isLowStock(), p.getStatus());
    }
}
```

---

## 10. Pola Validasi

Tiga lapis validasi:

| Lapis | Lokasi | Contoh |
|---|---|---|
| Format | DTO (Jakarta Bean Validation) | wajib isi, panjang, angka positif, format tanggal |
| Bisnis | `validator/` dipanggil service | kode barang unik, kategori aktif, stok cukup, minimal satu item, barang tidak duplikat dalam satu transaksi |
| Database | Constraint MySQL | `UNIQUE`, `NOT NULL`, `FOREIGN KEY`, `CHECK (stok >= 0)` |

Aturan validasi wajib (PRD bagian 22):

- Username dan password wajib.
- `kodeBarang` unik; `namaKategori` unik (case-insensitive).
- Nama barang, kategori, supplier, satuan wajib.
- Harga `>= 0`, `jumlah > 0`, `stokMinimum >= 0`, `stokFisik >= 0`.
- `supplierId` wajib pada pembelian; supplier harus aktif.
- Pembelian dan penjualan minimal satu item; produk yang sama tidak boleh muncul dua kali dalam satu transaksi (gabungkan di client).
- Barang nonaktif tidak boleh dipakai di transaksi baru.
- Penjualan tidak boleh melebihi stok.
- `alasan` penyesuaian wajib, maksimal 255 karakter.
- Format tanggal harus valid (ISO-8601).

Pesan validasi dalam Bahasa Indonesia yang dipahami pengguna nonteknis: `"Jumlah harus lebih dari 0"`, bukan `"must be greater than 0"`.

---

## 11. Pola Penanganan Exception

- Semua error domain extend `BusinessException` yang membawa `ErrorCode`.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) mengubah exception menjadi `ErrorResponse`.
- Stack trace hanya ditulis ke log, tidak pernah ke response.

```java
@Getter
public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Data tidak valid"),
    INVALID_TRANSACTION(HttpStatus.BAD_REQUEST, "Transaksi tidak valid"),
    INSUFFICIENT_STOCK(HttpStatus.BAD_REQUEST, "Stok tidak mencukupi"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Silakan login terlebih dahulu"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Username atau password salah"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Anda tidak memiliki hak akses"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Data tidak ditemukan"),
    DUPLICATE_DATA(HttpStatus.CONFLICT, "Data sudah ada"),
    CONCURRENT_UPDATE(HttpStatus.CONFLICT, "Data sedang diubah pengguna lain, coba lagi"),
    DATABASE_ERROR(HttpStatus.SERVICE_UNAVAILABLE, "Koneksi database bermasalah"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Terjadi kesalahan pada server");

    private final HttpStatus status;
    private final String defaultMessage;
    ErrorCode(HttpStatus status, String defaultMessage) { this.status = status; this.defaultMessage = defaultMessage; }
}
```

Pemetaan exception minimal di handler:

| Exception | ErrorCode |
|---|---|
| `MethodArgumentNotValidException`, `ConstraintViolationException`, `HttpMessageNotReadableException` | `VALIDATION_ERROR` |
| `ResourceNotFoundException` | `NOT_FOUND` |
| `DuplicateDataException`, `DataIntegrityViolationException` (unique) | `DUPLICATE_DATA` |
| `InsufficientStockException` | `INSUFFICIENT_STOCK` |
| `BadCredentialsException` | `INVALID_CREDENTIALS` |
| `AccessDeniedException` | `FORBIDDEN` |
| `PessimisticLockingFailureException`, `OptimisticLockingFailureException` | `CONCURRENT_UPDATE` |
| `CannotGetJdbcConnectionException` | `DATABASE_ERROR` |
| `Exception` (fallback) | `INTERNAL_ERROR` |

---

## 12. Standar Response API

Tipe waktu: transaksi memakai `LocalDateTime` dengan zona aplikasi `Asia/Jakarta` (dikonfigurasi di backend dan JVM). Field `timestamp` pada response memakai `Instant` (UTC, akhiran `Z`) sesuai contoh PRD bagian 23.

### 12.1 Response sukses (objek tunggal)

```json
{
  "timestamp": "2026-12-10T10:00:00Z",
  "status": 201,
  "success": true,
  "message": "Pembelian berhasil disimpan",
  "data": {
    "id": 15,
    "nomorTransaksi": "PB-20261210-000015",
    "tanggal": "2026-12-10T09:58:00",
    "supplierId": 2,
    "namaSupplier": "CV Sumber Oli",
    "total": 1250000.00,
    "status": "COMPLETED",
    "details": [
      { "productId": 7, "kodeBarang": "OLI-001", "namaBarang": "Oli Motor 1L",
        "jumlah": 20, "hargaBeli": 50000.00, "subtotal": 1000000.00 },
      { "productId": 9, "kodeBarang": "BSI-003", "namaBarang": "Busi Standar",
        "jumlah": 10, "hargaBeli": 25000.00, "subtotal": 250000.00 }
    ]
  }
}
```

### 12.2 Response sukses (list dengan pagination)

```json
{
  "timestamp": "2026-12-10T10:00:00Z",
  "status": 200,
  "success": true,
  "message": "Data barang berhasil diambil",
  "data": {
    "content": [
      { "id": 7, "kodeBarang": "OLI-001", "namaBarang": "Oli Motor 1L", "namaKategori": "Oli",
        "satuan": "botol", "hargaBeli": 50000.00, "hargaJual": 65000.00,
        "stok": 4, "stokMinimum": 5, "lowStock": true, "status": "ACTIVE" }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "sort": "namaBarang,asc"
  }
}
```

### 12.3 Response error (format PRD bagian 23)

```json
{
  "timestamp": "2026-12-10T10:00:00Z",
  "status": 400,
  "code": "INSUFFICIENT_STOCK",
  "message": "Stok Oli Motor 1L tidak mencukupi. Tersedia 4, diminta 6",
  "errors": []
}
```

```json
{
  "timestamp": "2026-12-10T10:00:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Data tidak valid",
  "errors": [
    { "field": "items[0].jumlah", "message": "Jumlah harus lebih dari 0" },
    { "field": "supplierId", "message": "Supplier wajib dipilih" }
  ]
}
```

Aturan:
- `message` selalu ramah pengguna; detail teknis hanya di log.
- Nilai uang dikirim sebagai angka JSON dengan 2 desimal; client wajib mem-parsing ke `BigDecimal` (Jackson `USE_BIG_DECIMAL_FOR_FLOATS`).

---

## 13. Standar Status HTTP

| Status | Penggunaan |
|---|---|
| 200 OK | GET berhasil, PUT/PATCH berhasil, login, logout, restore berhasil |
| 201 Created | POST yang membuat data (barang, kategori, supplier, pembelian, penjualan, penyesuaian, backup) |
| 400 Bad Request | Validasi gagal, JSON rusak, transaksi tidak valid, stok tidak mencukupi (`INSUFFICIENT_STOCK`) |
| 401 Unauthorized | Belum login, token kedaluwarsa/tidak valid, kredensial salah |
| 403 Forbidden | Role tidak berhak (misal Operator memanggil backup) |
| 404 Not Found | ID tidak ditemukan |
| 409 Conflict | Data duplikat, konflik penguncian |
| 500 Internal Server Error | Error tidak terduga |
| 503 Service Unavailable | Database tidak dapat dihubungi |

Client membedakan jenis kesalahan dari field `code`, bukan hanya dari status HTTP.

---

## 14. Aturan Transaksi Database

1. Pembelian, penjualan, dan penyesuaian stok wajib dalam **satu** `@Transactional` di service: header, detail, update stok, mutasi, riwayat harga, dan audit log berhasil bersama atau gagal bersama.
2. Isolation default MySQL InnoDB (`REPEATABLE READ`) + `PESSIMISTIC_WRITE` pada baris produk yang terlibat.
3. `@Transactional` hanya pada method `public` di class service, tidak dipanggil dari method lain di class yang sama (self-invocation tidak terproxy).
4. Rollback untuk semua exception: `@Transactional(rollbackFor = Exception.class)` pada method penulis.
5. Tidak ada pemanggilan HTTP eksternal, proses file berat, atau `Thread.sleep` di dalam transaksi.
6. Tabel menggunakan engine InnoDB.
7. Lock timeout: `innodb_lock_wait_timeout` default; error lock dikembalikan sebagai `CONCURRENT_UPDATE`.

---

## 15. Aturan Pengelolaan Stok

1. Kolom `products.stok` bertipe `INT NOT NULL DEFAULT 0` dengan `CHECK (stok >= 0)`.
2. Stok hanya diubah oleh `StockService` dalam transaksi.
3. Setiap perubahan stok wajib membuat satu baris `stock_movements`:

| Kolom | Isi |
|---|---|
| `product_id` | Barang |
| `tipe` | `PURCHASE_IN`, `SALE_OUT`, `ADJUSTMENT_IN`, `ADJUSTMENT_OUT`, `CANCELLATION_IN`, `CANCELLATION_OUT` |
| `sumber_id` | ID pembelian / penjualan / penyesuaian (diartikan bersama `tipe`) |
| `jumlah` | Selalu positif |
| `stok_sebelum`, `stok_sesudah` | Saldo sebelum dan sesudah |
| `tanggal`, `created_by` | Waktu transaksi dan user |

4. `CANCELLATION_IN` dan `CANCELLATION_OUT` disiapkan untuk pembatalan transaksi yang sah (PRD 9.8). Keduanya baru dipakai setelah PRD mencantumkan endpoint pembatalan.
5. Invarian: `stok_sesudah = stok_sebelum ± jumlah` dan `stok_sesudah = products.stok` setelah commit.
6. Stok rendah: `stok <= stok_minimum`. Stok habis: `stok = 0`.
7. `stock_movements` bersifat append-only: tidak ada update dan delete.
8. Field `stok` diabaikan pada `PUT /api/products/{id}`. Perubahan manual harus lewat penyesuaian stok.

---

## 16. Aturan Pembelian

1. Supplier wajib dipilih dan berstatus aktif.
2. Minimal satu item; setiap item: `productId`, `jumlah > 0`, `hargaBeli >= 0`.
3. Backend menghitung `subtotal = jumlah × hargaBeli` dan `total = Σ subtotal`.
4. Stok bertambah sebesar `jumlah` per item.
5. Jika `hargaBeli` berbeda dari `products.harga_beli`, simpan `price_histories` (`tipe_harga = BELI`, `harga_lama`, `harga_baru`, `sumber_id` = id pembelian) lalu perbarui `products.harga_beli`.
6. `nomor_transaksi` dibuat backend: `PB-yyyyMMdd-<id 6 digit>`, unik.
7. Status awal `COMPLETED`.

### Riwayat harga (PRD 9.11)

Setiap perubahan harga dicatat `PriceHistoryService` di `price_histories`, dalam transaksi yang sama dengan perubahannya.

| Sumber perubahan | `tipe_harga` | `sumber_id` |
|---|---|---|
| Pembelian dengan harga beli berbeda dari `products.harga_beli` | `BELI` | ID pembelian |
| `PUT /api/products/{id}` mengubah `hargaBeli` | `BELI` | `NULL` (perubahan dari master barang) |
| `PUT /api/products/{id}` mengubah `hargaJual` | `JUAL` | `NULL` (perubahan dari master barang) |

- Baris dibuat hanya jika `hargaBaru.compareTo(hargaLama) != 0`.
- PRD 9.11 meminta supplier dan pengguna ikut tercatat, tetapi entitas `price_histories` (PRD bagian 19) tidak memiliki kolomnya. Tanpa menambah kolom, keduanya ditelusuri sebagai berikut:
  - Perubahan dari pembelian: supplier dari `purchases.supplier_id` dan pengguna dari `purchases.created_by`, melalui `sumber_id`.
  - Perubahan dari master barang: pengguna dari audit log `PRICE_CHANGE` dengan entitas `products`.
- `GET /api/price-histories` mengembalikan hasil join tersebut (`nomorTransaksi`, `namaSupplier`, `username`) agar langsung terbaca di client.

### Contoh request

```http
POST /api/purchases
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{
  "supplierId": 2,
  "tanggal": "2026-12-10T09:58:00",
  "items": [
    { "productId": 7, "jumlah": 20, "hargaBeli": 50000.00 },
    { "productId": 9, "jumlah": 10, "hargaBeli": 25000.00 }
  ]
}
```

### Alur transaksi pembelian

```text
Swing PurchaseFormPanel
  └─ PurchaseApi.create(request)  [SwingWorker, tombol Simpan dinonaktifkan]
       └─ POST /api/purchases
            └─ PurchaseController.create(@Valid)
                 └─ PurchaseServiceImpl.create()  ── BEGIN TRANSACTION
                      1. PurchaseValidator: supplier aktif, item ≥ 1, produk unik & aktif
                      2. Kunci produk: findAllByIdForUpdate(ids) ORDER BY id
                      3. Hitung subtotal & total (BigDecimal, scale 2, HALF_UP)
                      4. Simpan purchases + purchase_details
                      5. Generate nomor_transaksi dari id
                      6. Per item: StockService.increase(PURCHASE_IN) → update stok + stock_movements
                      7. Per item: jika harga berubah → price_histories + update harga_beli
                      8. AuditLogService.record(CREATE, "purchases", id)
                    ── COMMIT (gagal di langkah mana pun → ROLLBACK seluruhnya)
            └─ 201 + PurchaseDetailResponse
  └─ Tampilkan notifikasi berhasil, reset form, refresh stok
```

### Contoh kode service

```java
@Override
@Transactional(rollbackFor = Exception.class)
public PurchaseDetailResponse create(PurchaseCreateRequest request) {
    purchaseValidator.validate(request);
    Supplier supplier = supplierRepository.findById(request.supplierId())
            .orElseThrow(() -> new ResourceNotFoundException("Supplier tidak ditemukan"));
    Map<Long, Product> products = lockProducts(request.items());
    User user = currentUserProvider.getCurrentUser();

    Purchase purchase = new Purchase(supplier, request.tanggal(), user);
    for (PurchaseItemRequest item : request.items()) {
        Product product = products.get(item.productId());
        BigDecimal subtotal = MoneyUtil.multiply(item.hargaBeli(), item.jumlah());
        purchase.addDetail(new PurchaseDetail(product, item.jumlah(), item.hargaBeli(), subtotal));
    }
    purchase.recalculateTotal();
    purchaseRepository.saveAndFlush(purchase);
    purchase.setNomorTransaksi(numberGenerator.purchase(purchase));

    for (PurchaseDetail d : purchase.getDetails()) {
        stockService.increase(d.getProduct().getId(), d.getJumlah(), MovementType.PURCHASE_IN, purchase.getId());
        priceHistoryService.recordPurchasePrice(d.getProduct(), d.getHargaBeli(), purchase.getId());
    }
    auditLogService.record(AuditAction.CREATE, "purchases", purchase.getId(), purchase.getNomorTransaksi());
    return purchaseMapper.toDetailResponse(purchase);
}
```

---

## 17. Aturan Penjualan

1. Minimal satu item; `jumlah > 0`; `hargaJual >= 0`.
2. `hargaJual` default diambil dari `products.harga_jual` di client, boleh diubah pengguna. Jika lebih rendah dari harga modal, client menampilkan konfirmasi; backend tetap menerima.
3. Stok diperiksa **setelah** baris produk dikunci. Jika `stok < jumlah`, lempar `InsufficientStockException` dan seluruh transaksi dibatalkan.
4. `harga_modal` per item = `products.harga_beli` pada saat transaksi (snapshot). Nilai ini tidak berubah walaupun harga beli berubah kemudian.
5. Backend menghitung `subtotal`, `keuntungan`, `total`, `total_modal`, `total_keuntungan` (bagian 19).
6. `nomor_transaksi`: `PJ-yyyyMMdd-<id 6 digit>`.

### Contoh request

```json
{
  "tanggal": "2026-12-10T11:15:00",
  "items": [
    { "productId": 7, "jumlah": 2, "hargaJual": 65000.00 },
    { "productId": 9, "jumlah": 4, "hargaJual": 35000.00 }
  ]
}
```

### Alur transaksi penjualan

```text
Swing SaleFormPanel
  └─ (opsional) tampilkan stok tersedia & perkiraan total — hanya informasi
  └─ SaleApi.create(request)  [SwingWorker]
       └─ POST /api/sales
            └─ SaleServiceImpl.create()  ── BEGIN TRANSACTION
                 1. SaleValidator: item ≥ 1, produk unik & aktif, jumlah > 0
                 2. Kunci produk: findAllByIdForUpdate(ids) ORDER BY id
                 3. Cek stok setiap item → kurang? throw InsufficientStockException (400)
                 4. Snapshot harga_modal = product.hargaBeli
                 5. Hitung subtotal, keuntungan, total, total_modal, total_keuntungan
                 6. Simpan sales + sale_details, generate nomor_transaksi
                 7. Per item: StockService.decrease(SALE_OUT) → update stok + stock_movements
                 8. AuditLogService.record(CREATE, "sales", id)
               ── COMMIT / ROLLBACK
            └─ 201 + SaleDetailResponse
  └─ 400 INSUFFICIENT_STOCK → tampilkan pesan stok tidak cukup, form tidak di-reset
```

```java
// Di dalam StockServiceImpl.decrease (dipanggil dalam transaksi yang sama)
if (product.getStok() < jumlah) {
    throw new InsufficientStockException(product.getNamaBarang(), product.getStok(), jumlah);
}
int before = product.getStok();
product.setStok(before - jumlah);
movementRepository.save(StockMovement.out(product, tipe, sumberId, jumlah, before, product.getStok(), currentUser()));
```

---

## 18. Aturan Penyesuaian Stok

1. Input: `productId`, `stokFisik` (`>= 0`), `alasan` (wajib).
2. Backend mengunci produk, membaca `stok_sistem`, menghitung `selisih = stokFisik - stokSistem`.
3. Simpan `stock_adjustments` dan set `products.stok = stokFisik`.
4. Buat mutasi `ADJUSTMENT_IN` (selisih positif) atau `ADJUSTMENT_OUT` (selisih negatif) dengan `jumlah = |selisih|`. Jika selisih 0, stok tidak berubah sehingga tidak ada mutasi. Penyesuaiannya tetap tersimpan sebagai catatan pemeriksaan.
5. Catat audit log dengan alasan.
6. Penyesuaian tidak dapat diubah atau dihapus. Kesalahan dikoreksi dengan penyesuaian baru.

```json
{ "productId": 7, "stokFisik": 3, "alasan": "Selisih hasil stok opname mingguan, 1 botol bocor" }
```

---

## 19. Aturan Perhitungan Keuntungan

Semua perhitungan memakai `BigDecimal`, scale 2, `RoundingMode.HALF_UP`, melalui `MoneyUtil`.

```text
subtotal_item     = harga_jual × jumlah
modal_item        = harga_modal × jumlah
keuntungan_item   = (harga_jual − harga_modal) × jumlah
total             = Σ subtotal_item
total_modal       = Σ modal_item
total_keuntungan  = Σ keuntungan_item
```

```java
public final class MoneyUtil {
    public static final int SCALE = 2;
    public static BigDecimal multiply(BigDecimal price, int qty) {
        return price.multiply(BigDecimal.valueOf(qty)).setScale(SCALE, RoundingMode.HALF_UP);
    }
    public static BigDecimal normalize(BigDecimal v) { return v.setScale(SCALE, RoundingMode.HALF_UP); }
    private MoneyUtil() {}
}
```

- Kolom uang: `DECIMAL(15,2)`.
- Bandingkan nilai uang dengan `compareTo`, bukan `equals`.
- Laporan keuntungan dihitung dari data `sale_details` yang tersimpan (snapshot), bukan dari harga barang saat ini.
- Metode harga modal = harga beli terakhir. Jika pemilik meminta rata-rata tertimbang, perubahan dilakukan hanya di `SaleServiceImpl` setelah PRD diperbarui.

---

## 20. Aturan Soft Delete

| Data | Perlakuan |
|---|---|
| Barang, kategori, supplier, user | Kolom `status` (`ACTIVE`/`INACTIVE`). Tidak ada `DELETE` fisik. |
| Pembelian, penjualan, detail | Tidak pernah dihapus atau diubah setelah tersimpan. Kolom `status` disiapkan untuk pembatalan di masa depan. |
| Mutasi stok, penyesuaian, riwayat harga, audit log | Append-only. |

- Data `INACTIVE` tidak muncul di pilihan transaksi baru, tetapi tetap tampil di riwayat dan laporan.
- List master default menampilkan `ACTIVE`; filter `status=ALL` untuk melihat semuanya.
- Tidak ada endpoint `DELETE` di aplikasi ini.

---

## 21. Aturan Audit Log

- Dicatat oleh `AuditLogService.record(aksi, entitas, entitasId, keterangan)` di dalam transaksi yang sama dengan aksinya.
- Aksi yang wajib dicatat: `LOGIN_SUCCESS`, `LOGIN_FAILED`, `LOGOUT`, `CREATE`, `UPDATE`, `STATUS_CHANGE`, `STOCK_ADJUSTMENT`, `PRICE_CHANGE`, `BACKUP`, `RESTORE`.
- `LOGIN_FAILED` dicatat di transaksi terpisah (`REQUIRES_NEW`) agar tetap tersimpan walau proses login gagal.
- `keterangan` berisi ringkasan perubahan (misal `"hargaJual 60000.00 → 65000.00"`); **tidak boleh** berisi password, token, atau hash.
- Audit log tidak dapat diubah atau dihapus melalui aplikasi.

---

## 22. Keamanan Login dan Password

1. Password di-hash dengan **BCrypt** (`BCryptPasswordEncoder`, strength 10–12). Kolom `password_hash VARCHAR(60)`.
2. Autentikasi stateless memakai JWT (header `Authorization: Bearer <token>`), masa berlaku 8 jam (satu shift kerja), signing secret dari environment variable minimal 256 bit.
3. `POST /api/auth/logout` memasukkan `jti` token ke `TokenBlacklist` sampai token kedaluwarsa.
4. Semua endpoint selain `/api/auth/login` wajib terautentikasi.
5. Otorisasi berbasis role memakai `@PreAuthorize`:
   - `ADMIN`: semua endpoint.
   - `OPERATOR`: GET dashboard summary, daftar/detail barang, daftar kategori, daftar/detail penjualan; POST penjualan dan logout. Login tetap publik. Endpoint lain khusus Admin.
   - Filter respons Operator di service/DTO. Sembunyikan harga beli, supplier terakhir, modal, keuntungan, dan pembelian sesuai PRD §7. Harga jual Operator mengikuti master dan diperiksa dalam transaksi server.
   - `/api/backups/**` hanya `ADMIN`.
6. Pesan login gagal selalu generik: "Username atau password salah".
7. Akun admin awal dibuat lewat migration dengan password sementara yang **wajib diganti** saat deploy; hash diisi dari environment, bukan password asli di repo.
8. `ApplicationRunner` membuat akun Operator melalui `BENGKEL_OPERATOR_USERNAME` dan `BENGKEL_OPERATOR_PASSWORD` bila keduanya terisi dan akun belum ada.
9. Client menyimpan token hanya di memori (`UserSession`), tidak ditulis ke file.
10. Jika backend dipakai lebih dari satu komputer dalam jaringan, aktifkan HTTPS.

---

## 23. Pengelolaan Konfigurasi Environment

Profil: `dev`, `test`, `prod`. Nilai rahasia **tidak pernah** di-commit.

```yaml
# application.yml
spring:
  application:
    name: bengkel-inventory
  profiles:
    active: ${APP_PROFILE:dev}
  datasource:
    url: ${DB_URL:jdbc:mysql://localhost:3306/bengkel_inventory?serverTimezone=Asia/Jakarta}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
  jackson:
    time-zone: Asia/Jakarta
  flyway:
    enabled: true

server:
  port: ${SERVER_PORT:8080}

app:
  jwt:
    secret: ${JWT_SECRET}
    expiration-minutes: 480
  backup:
    directory: ${BACKUP_DIR:./backups}
    mysqldump-path: ${MYSQLDUMP_PATH:mysqldump}
    mysql-path: ${MYSQL_PATH:mysql}
```

```properties
# client.properties (desktop)
api.base-url=http://localhost:8080
api.connect-timeout-seconds=5
api.request-timeout-seconds=15
api.report-timeout-seconds=60
```

- Sediakan `.env.example` berisi nama variabel tanpa nilai rahasia.
- `.gitignore` wajib mencakup `.env`, `backups/`, `logs/`, `target/`, `nbproject/private/`.
- `ddl-auto` hanya `validate` (atau `none`). Skema dikelola Flyway.

---

## 24. Logging

- SLF4J + Logback (bawaan Spring Boot). Dilarang `System.out.println` dan `printStackTrace()`.
- Level: `ERROR` (gagal sistem), `WARN` (penolakan bisnis penting, login gagal), `INFO` (transaksi berhasil, backup, startup), `DEBUG` (hanya profil dev).
- Setiap request diberi `requestId` di MDC dan dikembalikan pada header `X-Request-Id`.
- Format log transaksi: `INFO Purchase created nomor=PB-20261210-000015 items=2 total=1250000.00 user=admin`.
- Dilarang mencatat password, hash, token JWT, atau isi request login.
- File log: `logs/bengkel-inventory.log`, rolling harian, simpan 30 hari.
- SQL logging (`show-sql`) hanya aktif di dev.
- Client Swing mencatat error ke `logs/desktop.log` melalui `java.util.logging` atau SLF4J simple.

---

## 25. Pengujian Unit dan Integrasi

| Jenis | Tools | Target |
|---|---|---|
| Unit service | JUnit 5 + Mockito + AssertJ | Perhitungan, validasi, aturan stok |
| Repository | `@DataJpaTest` + Testcontainers MySQL | Query kustom, constraint, lock |
| Integrasi API | `@SpringBootTest` + `MockMvc` + Testcontainers MySQL | Endpoint, status HTTP, format response, keamanan |
| Client | JUnit 5 | `ApiClient` (parsing sukses/error), formatter uang |

Kasus uji wajib:
- Pembelian menambah stok, membuat mutasi, dan mencatat riwayat harga hanya bila harga berubah.
- Penjualan melebihi stok → 400 `INSUFFICIENT_STOCK`, **stok dan tabel lain tidak berubah** (rollback).
- Penjualan multi-item dengan satu item gagal → seluruh transaksi rollback.
- Keuntungan dihitung dari `harga_modal` snapshot.
- Penyesuaian dengan selisih positif, negatif, dan nol (nol tidak membuat mutasi).
- Kode barang duplikat → 409.
- Endpoint tanpa token → 401; Operator ke backup → 403.
- Dua penjualan bersamaan pada stok terbatas tidak menghasilkan stok negatif.
- Nilai uang `0.1 + 0.2` dan pembulatan sesuai `HALF_UP`.

Gunakan MySQL (Testcontainers), bukan H2, agar perilaku `CHECK`, lock, dan tipe data sama dengan produksi. Penamaan test: `methodName_kondisi_hasilYangDiharapkan` (contoh `create_stockInsufficient_throwsInsufficientStockException`).

---

## 26. Pengelolaan Database Migration

- Flyway, folder `src/main/resources/db/migration`.
- Nama file: `V<nomor>__<deskripsi_snake_case>.sql` (`V3__add_index_sales_tanggal.sql`).
- File migration yang sudah dijalankan di lingkungan mana pun **tidak boleh diubah**; buat versi baru.
- `V1__init_schema.sql` membuat seluruh tabel PRD bagian 19 dengan InnoDB, `utf8mb4`, FK, unique, index, dan `CHECK`.
- `V2__seed_roles_admin.sql` mengisi `ADMIN`, `OPERATOR`, dan akun admin awal.
- Index minimal: `products(kode_barang)` unique, `products(nama_barang)`, `purchases(tanggal)`, `sales(tanggal)`, `stock_movements(product_id, tanggal)`, `price_histories(product_id, tanggal)`, `audit_logs(waktu)`.
- Stok awal tidak boleh diisi lewat script migration atau `UPDATE` langsung. Setelah barang dibuat dengan stok `0`, stok awal dicatat melalui penyesuaian stok sesuai keputusan PRD bagian 30 dan aturan bisnis 9.

Contoh potongan:

```sql
CREATE TABLE products (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    kode_barang    VARCHAR(30)   NOT NULL,
    nama_barang    VARCHAR(100)  NOT NULL,
    category_id    BIGINT        NOT NULL,
    satuan         VARCHAR(20)   NOT NULL,
    harga_beli     DECIMAL(15,2) NOT NULL DEFAULT 0,
    harga_jual     DECIMAL(15,2) NOT NULL DEFAULT 0,
    stok           INT           NOT NULL DEFAULT 0,
    stok_minimum   INT           NOT NULL DEFAULT 0,
    status         VARCHAR(10)   NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uk_products_kode_barang UNIQUE (kode_barang),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories(id),
    CONSTRAINT chk_products_stok CHECK (stok >= 0),
    CONSTRAINT chk_products_stok_minimum CHECK (stok_minimum >= 0),
    CONSTRAINT chk_products_harga CHECK (harga_beli >= 0 AND harga_jual >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

**ID:** seluruh tabel memakai `BIGINT AUTO_INCREMENT` (Java `Long`). UUID tidak dipakai di proyek ini. Nomor transaksi untuk pengguna disimpan terpisah di `nomor_transaksi`.

---

## 27. Penanganan Koneksi Backend dari Java Swing

- Satu instance `ApiClient` (singleton) memakai `java.net.http.HttpClient` dengan `connectTimeout` dari `client.properties`.
- Setiap request memiliki timeout: 15 detik (default), 60 detik (laporan, backup, restore).
- `ApiClient` menambahkan header `Authorization`, `Accept: application/json`, `Content-Type: application/json`.
- Response dipetakan:
  - 2xx → DTO melalui Jackson (`ObjectMapper` dengan `JavaTimeModule` dan `USE_BIG_DECIMAL_FOR_FLOATS`).
  - 4xx/5xx → parsing `ErrorResponse` → `ApiException(status, code, message, errors)`.
  - `HttpTimeoutException` → `ApiException(code = "TIMEOUT")`.
  - `ConnectException` → `ApiException(code = "CONNECTION_FAILED")`.
- 401 di luar login → hapus `UserSession`, tampilkan "Sesi berakhir, silakan login kembali", buka `LoginFrame`.
- Request `POST` transaksi **tidak boleh di-retry otomatis** (risiko transaksi ganda). GET boleh di-retry manual oleh pengguna lewat tombol "Coba lagi".
- Status bar `MainFrame` menampilkan status koneksi backend (cek ringan dengan memanggil endpoint yang ada, misal `GET /api/dashboard/summary` saat membuka dashboard).

```java
public <T> T post(String path, Object body, TypeReference<ApiResponse<T>> type) {
    HttpRequest request = baseRequest(path, defaultTimeout)
            .POST(HttpRequest.BodyPublishers.ofString(toJson(body)))
            .build();
    return send(request, type);
}
```

---

## 28. Standar Tampilan dan Navigasi Java Swing

- Look and Feel: FlatLaf Light (atau Nimbus jika tidak boleh menambah dependency), diatur sekali di `BengkelDesktopApp`.
- `MainFrame`: sidebar kiri (Dashboard, Barang, Kategori, Supplier, Pembelian, Penjualan, Mutasi Stok, Penyesuaian Stok, Riwayat Harga, Laporan, Backup) + konten `CardLayout` + status bar (user login, status koneksi).
- Menu ditampilkan sesuai role. Warna UI berasal dari `UiColors` dan `BengkelLaf.properties`.
- Form input memakai `JDialog` modal untuk master data; transaksi memakai panel penuh dengan tabel item.
- Tabel: `AbstractTableModel` kustom per resource, tidak memakai `DefaultTableModel` dengan `Object[]`.
- Setiap list memiliki kolom pencarian, filter, sorting kolom (dikirim ke backend), dan `PaginationBar`.
- Uang ditampilkan `Rp 1.250.000` (`Locale("id", "ID")`), rata kanan. Tanggal `10/12/2026 09:58`.
- Baris stok rendah diberi warna latar kuning, stok habis merah muda, dengan teks keterangan (tidak bergantung warna saja).
- Field wajib diberi tanda `*`; pesan validasi ditampilkan di bawah field atau dialog dengan bahasa sederhana.
- Konfirmasi wajib sebelum menyimpan transaksi, penyesuaian, menonaktifkan data, dan restore.
- Shortcut: `Ctrl+S` simpan, `Esc` tutup dialog, `Enter` cari.
- Ukuran minimum jendela 1280×720.

---

## 29. Penanganan Loading, Error, dan Timeout pada Client

- **Semua** request HTTP dijalankan di `SwingWorker` (dibungkus `SwingTask`), tidak pernah di Event Dispatch Thread.
- Update komponen UI hanya di EDT (`done()` atau `SwingUtilities.invokeLater`).
- Saat loading: tombol aksi dinonaktifkan, kursor `WAIT_CURSOR`, indikator loading tampil. Ini sekaligus mencegah double submit.

| Kondisi | Tampilan ke pengguna |
|---|---|
| `VALIDATION_ERROR` | Daftar field yang salah, form tetap terisi |
| `INSUFFICIENT_STOCK` | Pesan stok tersedia vs diminta, baris item disorot |
| `DUPLICATE_DATA` | "Kode barang sudah digunakan" |
| `UNAUTHORIZED` | Kembali ke login |
| `FORBIDDEN` | "Anda tidak memiliki akses ke fitur ini" |
| `TIMEOUT` pada POST transaksi | "Server tidak merespons. Periksa daftar transaksi sebelum menyimpan ulang agar tidak tercatat dua kali." |
| `CONNECTION_FAILED` | "Tidak dapat terhubung ke server. Pastikan aplikasi server berjalan." + tombol Coba lagi |
| 500/503 | "Terjadi kesalahan pada server. Hubungi pengelola sistem." |

```java
new SwingTask<>(
    () -> saleApi.create(request),
    result -> { MessageDialog.success(this, "Penjualan " + result.nomorTransaksi() + " tersimpan"); resetForm(); },
    error -> MessageDialog.error(this, error),
    () -> setLoading(false)
).execute();
```

---

## 30. Aturan Backup Database

1. Hanya `ADMIN` (`POST /api/backups`, `POST /api/backups/restore`).
2. Backup memakai `mysqldump --single-transaction --routines --triggers` yang dijalankan backend melalui `ProcessBuilder` dengan argumen berupa list (tanpa shell, tanpa penggabungan string perintah).
3. Kredensial database dikirim lewat file opsi sementara (`--defaults-extra-file`) dengan permission terbatas, lalu dihapus. Password tidak muncul di argumen proses atau log.
4. Nama file: `bengkel_inventory_yyyyMMdd_HHmmss.sql`, disimpan di `app.backup.directory` di server.
5. Restore hanya menerima nama file yang ada di direktori backup (validasi terhadap daftar file, cegah path traversal `../`).
6. Sebelum restore, backend otomatis membuat backup pengaman terlebih dahulu.
7. Restore dikonfirmasi dua kali di client. Satu instans backend memegang akses eksklusif ke API selama restore, mulai dari sebelum cadangan pengaman hingga pencatatan audit selesai. Permintaan lain mendapat HTTP 409 `CONCURRENT_UPDATE` selama restore, dan restore ditolak selama permintaan API lain masih berjalan. Jika ada instans backend lain atau penulis langsung ke database yang sama, hentikan aksesnya sebelum restore.
8. Hasil backup/restore dicatat di audit log dan log aplikasi; response berisi nama file, ukuran, dan waktu.
9. Rekomendasi operasional: backup minimal setiap hari kerja dan disalin ke media lain (flashdisk/cloud) seminggu sekali. Uji restore minimal sebulan sekali di database terpisah.

---

## 31. Larangan Teknis

1. Menggunakan `double`/`float` untuk harga, total, modal, atau keuntungan.
2. Menggunakan `java.util.Date`, `Calendar`, atau `Timestamp` di kode aplikasi (gunakan `LocalDateTime`/`LocalDate`).
3. Mencampur UUID dan auto increment.
4. Mengubah stok dari client atau dari service selain `StockService`.
5. Mengakses MySQL langsung dari Java Swing.
6. Menaruh logika bisnis atau perhitungan final di Swing.
7. Menghapus fisik transaksi, mutasi, penyesuaian, riwayat harga, atau audit log.
8. Membuat endpoint `DELETE` atau endpoint lain yang tidak ada di PRD bagian 21.
9. Menambah modul di luar inventaris (akuntansi, payroll, CRM, pelanggan, multi-cabang) tanpa alasan bisnis tertulis dan pembaruan PRD.
10. Menyusun SQL dengan penggabungan string (`"... WHERE kode = '" + kode + "'"`).
11. Menyimpan password teks biasa, atau mencatat password/token di log.
12. Mengembalikan entity JPA sebagai response API.
13. Memakai `ddl-auto: update/create` di luar test.
14. Menulis rahasia (password DB, JWT secret) di kode atau `application.yml` yang di-commit.
15. Menjalankan request HTTP di EDT.
16. Menelan exception (`catch (Exception e) {}`) atau `printStackTrace()`.
17. Mengambil list tanpa pagination untuk data yang dapat bertambah (barang, transaksi, mutasi, riwayat, audit).
18. Mengubah file migration Flyway yang sudah dijalankan.
19. Mengedit kode generated NetBeans GUI Builder secara manual.

---

## 32. Checklist Sebelum Fitur Dianggap Selesai

**Ruang lingkup**
- [ ] Fitur dan endpoint tercantum di PRD.
- [ ] Tidak ada endpoint atau modul baru di luar PRD.

**Backend**
- [ ] Controller → Service → Repository terpisah; entity tidak keluar dari service.
- [ ] DTO request tervalidasi; validasi bisnis di validator.
- [ ] Uang `BigDecimal` scale 2; waktu `LocalDateTime`; ID `Long`.
- [ ] Proses yang mengubah stok memakai `@Transactional` + lock produk + `StockService`.
- [ ] Mutasi stok, riwayat harga, dan audit log tercatat sesuai aturan.
- [ ] Stok tidak bisa negatif (dicek di service dan constraint DB).
- [ ] List mendukung pagination, pencarian, sorting, filter.
- [ ] Response sukses dan error sesuai format bagian 12; status HTTP sesuai bagian 13.
- [ ] Endpoint dilindungi autentikasi dan role.
- [ ] Tidak ada query tanpa parameter.
- [ ] Migration Flyway baru (jika skema berubah) dan aplikasi start dengan `ddl-auto: validate`.

**Client Swing**
- [ ] Request di `SwingWorker`, UI diperbarui di EDT.
- [ ] Loading, error, timeout, koneksi gagal, dan 401 ditangani.
- [ ] Tombol simpan nonaktif selama proses (cegah double submit).
- [ ] Konfirmasi sebelum aksi penting; format Rupiah dan tanggal Indonesia.
- [ ] Tidak ada perhitungan final atau perubahan stok di client.

**Kualitas**
- [ ] Unit test dan integration test untuk alur utama dan kasus gagal lulus (`mvn verify`).
- [ ] Rollback teruji untuk transaksi gagal.
- [ ] Log tidak berisi data sensitif.
- [ ] Tidak ada warning kompilasi baru, kode diformat, tidak ada kode mati atau `TODO` tanpa issue.
- [ ] Diuji manual di NetBeans 22: backend jalan, client login, alur fitur end-to-end berhasil.
- [ ] Dokumen (AGENT.md/README) diperbarui jika ada aturan baru.
