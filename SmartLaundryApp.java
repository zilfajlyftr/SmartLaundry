import java.sql.*;                      // Untuk koneksi dan operasi JDBC (Connection, PreparedStatement, ResultSet, dll.)
import java.util.*;                     // Untuk Scanner, List, ArrayList, dll.
import java.util.Date;                  // Untuk Date (opsional, tapi tetap dipakai di beberapa bagian)
import java.time.LocalDate;             // Untuk manipulasi tanggal modern (lebih aman & rapi)
import java.time.format.DateTimeFormatter; // Untuk format tanggal (yyyy-MM-dd)

/**
 * FILE: SmartLaundryApp.java........
 * APLIKASI: Smart Laundry (CRUD Transaksi Laundry)
 */
public class SmartLaundryApp {

    // =========================
    // KONFIGURASI DATABASE MYSQL
    // =========================
    static final String DB_URL = "jdbc:mysql://localhost:3306/db_laundry"; // Nama database: db_laundry
    static final String USER = "root";                                     // Username MySQL
    static final String PASS = "";                                         // Password MySQL 

    // =========================
    // LOGIN ADMIN (HARDCODED)
    // =========================
    static final String ADMIN_USERNAME = "admin";
    static final String ADMIN_PASSWORD = "12345";

    // Scanner global untuk input user
    static Scanner scanner = new Scanner(System.in);

    /**
     * MAIN PROGRAM
     * - Login admin dulu
     * - Kalau login berhasil, tampilkan menu utama (CRUD)
     */
    public static void main(String[] args) {

        // 1) Tampilkan judul aplikasi
        System.out.println("=================================");
        System.out.println("        APLIKASI SMART LAUNDRY    ");
        System.out.println("=================================");

        // 2) Login admin (wajib)
        // Jika gagal login, program berhenti.
        if (!loginAdmin()) {
            System.out.println("Login gagal 3x. Program dihentikan.");
            return; // Keluar dari program
        }

        // 3) Jika login berhasil, masuk menu CRUD
        while (true) {
            System.out.println("\n=== MENU SMART LAUNDRY ===");
            System.out.println("1. Tambah Transaksi (Create)");
            System.out.println("2. Lihat Daftar Transaksi (Read)");
            System.out.println("3. Update Berat Laundry (Update)");
            System.out.println("4. Hapus Transaksi (Delete)");
            System.out.println("5. Keluar");
            System.out.print("Pilih menu: ");

            try {
                // Ambil input user lalu parsing ke integer
                int pilihan = Integer.parseInt(scanner.nextLine());

                // Percabangan menu menggunakan switch-case
                switch (pilihan) {
                    case 1:
                        tambahTransaksi();     // CREATE
                        break;
                    case 2:
                        lihatTransaksi();      // READ
                        break;
                    case 3:
                        updateTransaksi();     // UPDATE
                        break;
                    case 4:
                        hapusTransaksi();      // DELETE
                        break;
                    case 5:
                        System.out.println("Terima kasih! Program selesai.");
                        return; // Keluar dari program
                    default:
                        System.out.println("Pilihan tidak valid. Masukkan angka 1-5.");
                }
            } catch (NumberFormatException e) {
                // Exception handling jika user input bukan angka
                System.out.println("Input harus berupa angka. Coba lagi.");
            }
        }
    }

    // ==========================================================
    //  LOGIN ADMIN
    // ==========================================================
    /**
     * Fungsi login admin sederhana (hardcoded).
     * - User diberi 3 kesempatan login
     * - Jika benar -> true
     * - Jika salah 3x -> false
     */
    private static boolean loginAdmin() {
        int kesempatan = 3; // jumlah kesempatan login

        // Perulangan selama kesempatan masih ada
        while (kesempatan > 0) {
            System.out.println("\n=== LOGIN ADMIN LAUNDRY ===");
            System.out.print("Username: ");
            String u = scanner.nextLine().trim(); // manipulasi String: trim()

            System.out.print("Password: ");
            String p = scanner.nextLine().trim(); // manipulasi String: trim()

            // Validasi username & password
            if (u.equals(ADMIN_USERNAME) && p.equals(ADMIN_PASSWORD)) {
                System.out.println("Login berhasil. Selamat datang Admin!");
                return true;
            } else {
                kesempatan--;
                System.out.println("Username/Password salah. Sisa kesempatan: " + kesempatan);
            }
        }
        return false; // jika gagal 3x
    }

    // ==========================================================
    //  CREATE: Tambah transaksi laundry baru
    // ==========================================================
    private static void tambahTransaksi() {

        // Input ID pembeli
        System.out.print("\nID Pembeli (angka): ");
        int idPembeli;
        try {
            idPembeli = Integer.parseInt(scanner.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("ID harus angka. Proses dibatalkan.");
            return;
        }

        // Input nama pelanggan
        System.out.print("Nama Pelanggan: ");
        String nama = scanner.nextLine().trim(); // manipulasi String

        if (nama.isEmpty()) {
            System.out.println("Nama tidak boleh kosong. Proses dibatalkan.");
            return;
        }

        // Input berat laundry
        double berat;
        try {
            System.out.print("Berat (Kg): ");
            berat = Double.parseDouble(scanner.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("Input berat salah, set ke default 1 kg.");
            berat = 1.0;
        }

        // Pilih tipe layanan (Reguler / Express)
        System.out.print("Tipe Layanan (1. Reguler / 2. Express): ");
        int tipe;
        try {
            tipe = Integer.parseInt(scanner.nextLine());
        } catch (Exception e) {
            tipe = 1; // default reguler
        }

        // Membuat objek layanan berdasarkan pilihan user (polymorphism)
        LayananLaundry layanan;
        if (tipe == 2) {
            layanan = new CuciExpress(berat);
        } else {
            layanan = new CuciReguler(berat);
        }

        // Hitung total harga (perhitungan matematika)
        double totalHarga = layanan.hitungHarga();

        // Manipulasi tanggal:
        // tanggalTerima = hari ini
        // estimasiSelesai = hari ini + durasi layanan
        LocalDate tanggalTerima = LocalDate.now();
        LocalDate estimasiSelesai = tanggalTerima.plusDays(layanan.getDurasiHari());

        // Format tanggal untuk database (yyyy-MM-dd)
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        // JDBC: insert ke database
        try {
            // Memaksa driver MySQL terbaca (kadang dibutuhkan di beberapa environment)
            Class.forName("com.mysql.cj.jdbc.Driver");

            // Try-with-resources agar koneksi otomatis tertutup
            try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {

                // Query INSERT (CREATE)
                String sql = "INSERT INTO transaksi " +
                        "(id_pembeli, nama_pelanggan, jenis_layanan, berat, total_harga, tanggal_terima, estimasi_selesai) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)";

                PreparedStatement pstmt = conn.prepareStatement(sql);

                // Set parameter
                pstmt.setInt(1, idPembeli);
                pstmt.setString(2, nama);
                pstmt.setString(3, layanan.getInfoLayanan().toUpperCase());
                pstmt.setDouble(4, berat);
                pstmt.setDouble(5, totalHarga);
                pstmt.setString(6, tanggalTerima.format(fmt));
                pstmt.setString(7, estimasiSelesai.format(fmt));

                // Eksekusi
                pstmt.executeUpdate();

                System.out.println("Transaksi berhasil ditambahkan!");
                System.out.println("Total Harga: " + totalHarga);
                System.out.println("Estimasi Selesai: " + estimasiSelesai.format(fmt));
            }

        } catch (SQLException e) {
            // Exception handling JDBC
            System.out.println("Gagal tambah transaksi (SQL Error): " + e.getMessage());
        } catch (ClassNotFoundException e) {
            // Exception jika driver tidak ditemukan
            System.out.println("Driver MySQL tidak ditemukan: " + e.getMessage());
        }
    }

    // ==========================================================
    //  READ: Menampilkan semua transaksi
    // ==========================================================
    private static void lihatTransaksi() {
        // JDBC: select dari database
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {

                String sql = "SELECT * FROM transaksi ORDER BY id_pembeli ASC";
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql);

                // Collection Framework: ArrayList untuk menampung data transaksi
                List<String> daftar = new ArrayList<>();

                while (rs.next()) {
                    // Ambil data dari ResultSet
                    int id = rs.getInt("id_pembeli");
                    String nama = rs.getString("nama_pelanggan");
                    String layanan = rs.getString("jenis_layanan");
                    double berat = rs.getDouble("berat");
                    double total = rs.getDouble("total_harga");
                    String terima = rs.getString("tanggal_terima");
                    String selesai = rs.getString("estimasi_selesai");

                    // Buat format string untuk ditampilkan
                    String data = String.format(
                            "ID: %d | Nama: %s | Layanan: %s | Berat: %.2f | Total: %.2f | Terima: %s | Selesai: %s",
                            id, nama, layanan, berat, total, terima, selesai
                    );

                    daftar.add(data);
                }

                // Tampilkan hasil
                System.out.println("\n=== DAFTAR TRANSAKSI ===");
                if (daftar.isEmpty()) {
                    System.out.println("Belum ada transaksi.");
                } else {
                    for (String d : daftar) { // perulangan
                        System.out.println(d);
                    }
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal baca transaksi (SQL Error): " + e.getMessage());
        } catch (ClassNotFoundException e) {
            System.out.println("Driver MySQL tidak ditemukan: " + e.getMessage());
        }
    }

    // ==========================================================
    //  UPDATE: Update berat laundry berdasarkan id_pembeli
    // ==========================================================
    private static void updateTransaksi() {
        System.out.print("\nMasukkan ID Pembeli yang ingin diupdate: ");
        int id;
        try {
            id = Integer.parseInt(scanner.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("ID harus angka. Proses dibatalkan.");
            return;
        }

        System.out.print("Masukkan berat baru (Kg): ");
        double beratBaru;
        try {
            beratBaru = Double.parseDouble(scanner.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("Berat harus angka. Proses dibatalkan.");
            return;
        }

        // Update juga total harga berdasarkan jenis layanan sebelumnya (agar konsisten)
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {

                // 1) Ambil jenis layanan transaksi lama
                String cekSql = "SELECT jenis_layanan FROM transaksi WHERE id_pembeli = ?";
                PreparedStatement cekStmt = conn.prepareStatement(cekSql);
                cekStmt.setInt(1, id);

                ResultSet rs = cekStmt.executeQuery();

                if (!rs.next()) {
                    System.out.println("Data dengan ID tersebut tidak ditemukan.");
                    return;
                }

                String jenisLayanan = rs.getString("jenis_layanan").toUpperCase();

                // 2) Tentukan layanan berdasarkan jenis layanan lama
                LayananLaundry layanan;
                if (jenisLayanan.contains("EXPRESS")) {
                    layanan = new CuciExpress(beratBaru);
                } else {
                    layanan = new CuciReguler(beratBaru);
                }

                // 3) Hitung ulang total harga
                double totalHargaBaru = layanan.hitungHarga();

                // 4) Query UPDATE
                String sql = "UPDATE transaksi SET berat = ?, total_harga = ? WHERE id_pembeli = ?";
                PreparedStatement pstmt = conn.prepareStatement(sql);
                pstmt.setDouble(1, beratBaru);
                pstmt.setDouble(2, totalHargaBaru);
                pstmt.setInt(3, id);

                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    System.out.println("Transaksi berhasil diupdate!");
                    System.out.println("Total baru: " + totalHargaBaru);
                } else {
                    System.out.println("Update gagal. ID tidak ditemukan.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal update transaksi (SQL Error): " + e.getMessage());
        } catch (ClassNotFoundException e) {
            System.out.println("Driver MySQL tidak ditemukan: " + e.getMessage());
        }
    }

    // ==========================================================
    //  DELETE: Hapus transaksi berdasarkan id_pembeli
    // ==========================================================
    private static void hapusTransaksi() {
        System.out.print("\nMasukkan ID Pembeli yang ingin dihapus: ");
        int id;
        try {
            id = Integer.parseInt(scanner.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("ID harus angka. Proses dibatalkan.");
            return;
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {

                String sql = "DELETE FROM transaksi WHERE id_pembeli = ?";
                PreparedStatement pstmt = conn.prepareStatement(sql);
                pstmt.setInt(1, id);

                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    System.out.println("Transaksi berhasil dihapus!");
                } else {
                    System.out.println("ID tidak ditemukan. Tidak ada data yang dihapus.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal hapus transaksi (SQL Error): " + e.getMessage());
        } catch (ClassNotFoundException e) {
            System.out.println("Driver MySQL tidak ditemukan: " + e.getMessage());
        }
    }
}

// ======================================================================
// INTERFACE: OperasiLayanan
// (Kriteria PBO: memakai interface)
// ======================================================================
interface OperasiLayanan {
    double hitungHarga();     // Menghitung harga laundry berdasarkan berat & tarif
    int getDurasiHari();      // Durasi pengerjaan (hari)
    String getInfoLayanan();  // Informasi layanan (nama layanan)
}

// ======================================================================
// SUPERCLASS: LayananLaundry
// (Kriteria PBO: inheritance - superclass)
// ======================================================================
abstract class LayananLaundry implements OperasiLayanan {

    // Protected agar bisa dipakai subclass
    protected double berat;        // Berat laundry (Kg)
    protected double hargaPerKilo; // Tarif per kilo

    // Konstruktor
    public LayananLaundry(double berat, double hargaPerKilo) {
        this.berat = berat;
        this.hargaPerKilo = hargaPerKilo;
    }
}

// ======================================================================
// SUBCLASS: CuciReguler
// (Kriteria PBO: subclass mewarisi superclass)
// ======================================================================
class CuciReguler extends LayananLaundry {

    // Konstruktor: tarif reguler = 7000 per kilo (contoh)
    public CuciReguler(double berat) {
        super(berat, 7000);
    }

    // Override method dari interface
    @Override
    public double hitungHarga() {
        return this.berat * this.hargaPerKilo; // perhitungan matematika
    }

    @Override
    public int getDurasiHari() {
        return 3; // Reguler 3 hari
    }

    @Override
    public String getInfoLayanan() {
        return "Reguler (3 Hari)";
    }
}

// ======================================================================
// SUBCLASS: CuciExpress
// ======================================================================
class CuciExpress extends LayananLaundry {

    // Konstruktor: tarif express = 12000 per kilo (contoh)
    public CuciExpress(double berat) {
        super(berat, 12000);
    }

    @Override
    public double hitungHarga() {
        return this.berat * this.hargaPerKilo; // perhitungan matematika
    }

    @Override
    public int getDurasiHari() {
        return 1; // Express 1 hari
    }

    @Override
    public String getInfoLayanan() {
        return "Express (1 Hari)";
    }
}
