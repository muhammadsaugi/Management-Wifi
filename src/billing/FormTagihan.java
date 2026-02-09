package billing;

import connectionDB.connection;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

// --- Impor iText untuk PDF ---
import com.itextpdf.text.Document;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.itextpdf.text.Element;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.BaseColor;
import java.io.FileOutputStream;

public class FormTagihan extends JPanel {

    private JTable tabelTagihan;
    private DefaultTableModel modelTagihan;
    // Inisialisasi cmbBulan dan cmbTahun
    private JComboBox<String> cmbBulan;
    private JComboBox<String> cmbTahun;
    private JComboBox<String> cmbFilterStatus;

    // --- WARNA TEMA ---
    private final Color COLOR_PRIMARY = new Color(23, 162, 184);
    private final Color COLOR_SUCCESS = new Color(40, 167, 69);
    private final Color COLOR_WARNING = new Color(255, 193, 7);
    private final Color COLOR_DANGER= new Color(220, 53, 69);
    private final Color COLOR_BG= new Color(245, 247, 250);
    private final Color COLOR_HEADER= Color.WHITE;
    
    // Format mata uang Rupiah
    private final NumberFormat kurs = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));

    public FormTagihan() {
        // Panggil initComponents lebih dulu agar cmbFilterStatus terinisialisasi
        initComponents();
        loadDataTagihan();
        cekIsolirOtomatis(); // Auto Cek Isolir saat dibuka
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(COLOR_BG);

        // ===========================
        // 1. HEADER
        // ===========================
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(COLOR_HEADER);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(0, 0, 1, 0, new Color(220, 220, 220)),
            new EmptyBorder(20, 30, 20, 30)
        ));

        JLabel lblTitle = new JLabel("Transaksi & Tagihan");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblTitle.setForeground(new Color(50, 50, 50));
        
        // Panel Tombol Kanan
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionPanel.setOpaque(false);
        
        // --- TOMBOL EXPORT PDF ---
        JButton btnExportPdf = new JButton("Export PDF");
        styleButton(btnExportPdf, new Color(108, 117, 125), Color.WHITE); // Warna abu-abu
        btnExportPdf.setPreferredSize(new Dimension(140, 35));
        btnExportPdf.addActionListener(e -> exportToPdf());
        actionPanel.add(btnExportPdf);
        // ----------------------------------------------------

        JButton btnBersihkan = new JButton("Bersihkan Data");
        styleButton(btnBersihkan, COLOR_DANGER, Color.WHITE);
        btnBersihkan.setPreferredSize(new Dimension(140, 35));
        btnBersihkan.addActionListener(e -> showDialogBersihkan());

        JButton btnGenerate = new JButton("Buat Tagihan");
        styleButton(btnGenerate, COLOR_WARNING, Color.BLACK);
        btnGenerate.setPreferredSize(new Dimension(140, 35));
        btnGenerate.addActionListener(e -> showDialogGenerate());

        actionPanel.add(btnBersihkan);
        actionPanel.add(btnGenerate);

        headerPanel.add(lblTitle, BorderLayout.WEST);
        headerPanel.add(actionPanel, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        // ===========================
        // 2. KONTEN UTAMA
        // ===========================
        JPanel contentContainer = new JPanel(new BorderLayout());
        contentContainer.setBackground(COLOR_BG);
        contentContainer.setBorder(new EmptyBorder(30, 30, 30, 30));

        JPanel cardPanel = new JPanel(new BorderLayout());
        cardPanel.setBackground(Color.WHITE);
        cardPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        // Filter
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterPanel.setBackground(Color.WHITE);
        filterPanel.setBorder(new EmptyBorder(0, 0, 20, 0));
        
        JLabel lblFilter = new JLabel("Filter Status:");
        lblFilter.setFont(new Font("Segoe UI", Font.BOLD, 13));
        
        cmbFilterStatus = new JComboBox<>(new String[]{"SEMUA", "BELUM BAYAR", "LUNAS"});
        cmbFilterStatus.setPreferredSize(new Dimension(150, 35));
        cmbFilterStatus.addActionListener(e -> loadDataTagihan());
        
        filterPanel.add(lblFilter);
        filterPanel.add(cmbFilterStatus);
        cardPanel.add(filterPanel, BorderLayout.NORTH);

        // Tabel
        String[] columns = {"ID Tagihan", "Nama Pelanggan", "Paket Internet", "Bulan Tagihan", "Total", "Status", "Aksi"};
        modelTagihan = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return column == 6; }
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                // Perbaikan: Class untuk kolom Aksi
                return (columnIndex == 6) ? Object.class : super.getColumnClass(columnIndex);
            }
        };

        tabelTagihan = new JTable(modelTagihan);
        tabelTagihan.setRowHeight(45);
        tabelTagihan.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tabelTagihan.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
        tabelTagihan.getTableHeader().setBackground(new Color(248, 249, 250));
        tabelTagihan.getTableHeader().setPreferredSize(new Dimension(0, 40));

        // Pasang Renderer dan Editor Tombol
        tabelTagihan.getColumn("Aksi").setCellRenderer(new ButtonRenderer());
        tabelTagihan.getColumn("Aksi").setCellEditor(new ButtonEditor(new JCheckBox()));
        
        // Lebar Kolom
        TableColumnModel cm = tabelTagihan.getColumnModel();
        cm.getColumn(0).setPreferredWidth(80);
        cm.getColumn(1).setPreferredWidth(200);
        cm.getColumn(2).setPreferredWidth(150);
        cm.getColumn(6).setPreferredWidth(120);

        JScrollPane scroll = new JScrollPane(tabelTagihan);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        
        cardPanel.add(scroll, BorderLayout.CENTER);
        contentContainer.add(cardPanel, BorderLayout.CENTER);
        add(contentContainer, BorderLayout.CENTER);
    }

    // --- METHOD: EKSPOR KE PDF ---
    private void exportToPdf() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Simpan Laporan Tagihan");
        // Set default filename
        String defaultFileName = "LaporanTagihan_" + new SimpleDateFormat("yyyyMMdd").format(new Date()) + ".pdf";
        fileChooser.setSelectedFile(new java.io.File(defaultFileName));

        int userSelection = fileChooser.showSaveDialog(this);

        if (userSelection == JFileChooser.APPROVE_OPTION) {
            java.io.File fileToSave = fileChooser.getSelectedFile();
            try {
                Document document = new Document();
                PdfWriter.getInstance(document, new FileOutputStream(fileToSave.getAbsolutePath()));
                document.open();

                // Judul
                Paragraph title = new Paragraph("LAPORAN DATA TAGIHAN", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, BaseColor.BLACK));
                title.setAlignment(Element.ALIGN_CENTER);
                document.add(title);
                document.add(new Paragraph("Tanggal Cetak: " + new SimpleDateFormat("dd MMMM yyyy", new Locale("id", "ID")).format(new Date()), FontFactory.getFont(FontFactory.HELVETICA, 10, BaseColor.BLACK)));
                document.add(new Paragraph("\n")); // Spasi

                // Tabel PDF
                PdfPTable pdfTable = new PdfPTable(modelTagihan.getColumnCount() - 1); // Kecuali kolom Aksi
                pdfTable.setWidthPercentage(100);
                pdfTable.setSpacingBefore(10f);
                pdfTable.setSpacingAfter(10f);
                
                // Header Tabel
                for (int i = 0; i < modelTagihan.getColumnCount() - 1; i++) {
                    PdfPCell cell = new PdfPCell(new Phrase(modelTagihan.getColumnName(i), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10)));
                    cell.setBackgroundColor(new BaseColor(240, 240, 240));
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    pdfTable.addCell(cell);
                }

                // Data Tabel
                for (int rows = 0; rows < modelTagihan.getRowCount(); rows++) {
                    for (int cols = 0; cols < modelTagihan.getColumnCount() - 1; cols++) {
                        PdfPCell cell = new PdfPCell(new Phrase(modelTagihan.getValueAt(rows, cols).toString()));
                        cell.setHorizontalAlignment( (cols == 0 || cols == 4) ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT );
                        pdfTable.addCell(cell);
                    }
                }

                document.add(pdfTable);
                document.close();
                
                JOptionPane.showMessageDialog(this, "Laporan PDF berhasil disimpan di:\n" + fileToSave.getAbsolutePath());
            } catch (Exception ex) {
                // PENANGANAN ERROR LEBIH BAIK
                JOptionPane.showMessageDialog(this, "Gagal membuat PDF. Pastikan library iText terpasang dan file tidak sedang dibuka.\nError: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace(); // Cetak error di console untuk debugging
            }
        }
    }

    // --- LOGIKA LOAD DATA ---
    private void loadDataTagihan() {
        modelTagihan.setRowCount(0);
        
        String filter = (cmbFilterStatus != null) ? (String) cmbFilterStatus.getSelectedItem() : "SEMUA";
        
        try (Connection conn = connection.configDB();
             Statement stmt = conn.createStatement()) {
            
            String sql = "SELECT t.id_tagihan, p.nama_lengkap, pk.nama_paket, t.bulan_tahun, t.total_tagihan, t.status " +
                         "FROM tagihan t " +
                         "LEFT JOIN pelanggan p ON t.id_pelanggan = p.id_pelanggan " +
                         "LEFT JOIN paket_internet pk ON p.id_paket = pk.id_paket ";
            
            if (!filter.equals("SEMUA")) sql += "WHERE t.status = '" + filter + "' ";
            sql += "ORDER BY t.id_tagihan DESC";
            
            try (ResultSet rs = stmt.executeQuery(sql)) {
                while(rs.next()) {
                    String nama = rs.getString("nama_lengkap");
                    if(nama == null) nama = "(Pelanggan Terhapus)";
                    String paket = rs.getString("nama_paket");
                    if(paket == null) paket = "-";
                    
                    // MODIFIKASI: Hilangkan ",00"
                    String totalFormatted = kurs.format(rs.getInt("total_tagihan")).replace(",00", "");

                    modelTagihan.addRow(new Object[]{
                        rs.getString("id_tagihan"), nama, paket, rs.getString("bulan_tahun"),
                        totalFormatted, rs.getString("status"), "Aksi"
                    });
                }
            }
        } catch (SQLException e) {
             // PENANGANAN ERROR DATABASE
             JOptionPane.showMessageDialog(this, "Gagal memuat data tagihan. Error SQL: " + e.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
             e.printStackTrace();
        }
    }

    // --- AUTO ISOLIR ---
    private void cekIsolirOtomatis() {
        try (Connection conn = connection.configDB()) {
            
            // Mengambil tanggal hari ini (hanya hari ke-n)
            int hariIni = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
            // Mengambil Bulan Tahun saat ini (misal: Desember 2025)
            String bulanIni = new SimpleDateFormat("MMMM yyyy", new Locale("id", "ID")).format(new Date());

            // Query untuk mendapatkan id_pelanggan yang tagihan bulan ini BELUM BAYAR DAN tgl_jatuh_tempo sudah lewat
            String sqlSelectIsolir = 
                "SELECT t.id_pelanggan FROM tagihan t " +
                "JOIN pelanggan p ON t.id_pelanggan = p.id_pelanggan " +
                "WHERE t.bulan_tahun = ? AND t.status = 'BELUM BAYAR' AND p.status = 'AKTIF' " +
                "AND p.tgl_jatuh_tempo < ?"; 
            
            int count = 0;
            try (PreparedStatement pstSelect = conn.prepareStatement(sqlSelectIsolir);
                 PreparedStatement pstUpdate = conn.prepareStatement("UPDATE pelanggan SET status='ISOLIR' WHERE id_pelanggan=?")) {
                
                pstSelect.setString(1, bulanIni);
                pstSelect.setInt(2, hariIni); // Logika yang benar: p.tgl_jatuh_tempo adalah HARI
                
                try(ResultSet rs = pstSelect.executeQuery()){
                     while (rs.next()) {
                        String id = rs.getString("id_pelanggan");
                        pstUpdate.setString(1, id);
                        pstUpdate.addBatch();
                        count++;
                    }
                    pstUpdate.executeBatch();
                }
            }
            
            if (count > 0) JOptionPane.showMessageDialog(this, "INFO SYSTEM:\nAda " + count + " pelanggan otomatis di-**ISOLIR** karena melewati batas jatuh tempo.");
        } catch (SQLException e) {
             // PENANGANAN ERROR DATABASE
             System.err.println("Error Cek Isolir Otomatis: " + e.getMessage());
        }
    }

   // --- POP-UP NOTA (REVISI FINAL: HTML dan Data Profil) ---
private void showNota(String idTagihan) {
    JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Cetak Nota", true);
    dialog.setSize(380, 550);
    dialog.setLocationRelativeTo(this);
    dialog.setLayout(new BorderLayout());

    String nama="...", paket="...", periode="...", total="...", tglBayar="...", admin="...";
    String namaPerusahaan = "NAMA PERUSAHAAN";
    String alamatPerusahaan = "ALAMAT PERUSAHAAN";
    String noTelpPerusahaan = "0000";
    
    try (Connection conn = connection.configDB();
         Statement stmt = conn.createStatement()) {
        
        // QUERY 1: Ambil data Profil Perusahaan
        try (ResultSet rsProfil = stmt.executeQuery("SELECT nama_perusahaan, alamat_perusahaan, no_telp FROM profil_perusahaan LIMIT 1")) {
            if (rsProfil.next()) {
                // Perbaiki pengambilan data (asumsi nama kolom di db_billing adalah 'nama_perusahaan', 'alamat_perusahaan', 'no_telp')
                namaPerusahaan = rsProfil.getString("nama_perusahaan");
                alamatPerusahaan = rsProfil.getString("alamat_perusahaan");
                noTelpPerusahaan = rsProfil.getString("no_telp");
            }
        }
        
        // QUERY 2: Ambil data Tagihan dan Pelanggan/Pembayaran
        String sql = "SELECT p.nama_lengkap, pk.nama_paket, t.bulan_tahun, t.total_tagihan, bayar.tgl_bayar, bayar.admin_penerima " +
                    "FROM tagihan t " +
                    "JOIN pelanggan p ON t.id_pelanggan = p.id_pelanggan " +
                    "LEFT JOIN paket_internet pk ON p.id_paket = pk.id_paket " +
                    "LEFT JOIN pembayaran bayar ON t.id_tagihan = bayar.id_tagihan " + // Gunakan LEFT JOIN untuk mencegah error jika pembayaran belum tercatat sempurna
                    "WHERE t.id_tagihan = ?";
        
        try (PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, idTagihan);
            try (ResultSet rs = pst.executeQuery()) {
                if(rs.next()){
                    nama = rs.getString("nama_lengkap");
                    paket = rs.getString("nama_paket");
                    if(paket == null) paket = "-";
                    periode = rs.getString("bulan_tahun");
                    
                    // MODIFIKASI: Hilangkan ",00" dan tambahkan spasi setelah Rp
                    total = kurs.format(rs.getInt("total_tagihan")).replace("Rp", "Rp ").replace(",00", "");
                    tglBayar = rs.getString("tgl_bayar");
                    admin = rs.getString("admin_penerima");
                    if(admin == null) admin = "-";
                    if(tglBayar == null) tglBayar = "-";

                    String tanggalNota = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss").format(new Date());

                    // **********************************************
                    // HTML PRINTER STRUK (Lebar Disesuaikan ke 150px)
                    // **********************************************
                    String html =
"<!DOCTYPE html>\n" +
"<html>\n" +
"<head>\n" +
"<meta charset='UTF-8'>\n" +
"<style>\n" +
"body { margin:0; padding:0; font-family:'Courier New', monospace; font-size:12px; }\n" +
".wrap {\n" +
"    width:200px;\n" + // Lebar aman untuk JEditorPane yang di-set 380
"    padding: 5px;\n" +
"}\n" +
".c { text-align:center; margin-bottom: 2px;}\n" +
".l { text-align:left; }\n" +
".line { border-top:1px dashed #000; margin:5px 0; }\n" +
".row { white-space:nowrap; margin-bottom: 2px; }\n" +
".bold { font-weight: bold; }\n" +
"</style>\n" +
"</head>\n" +
"<body>\n" +
"<div class='wrap'>\n" +

"   <div class='c bold'>" + namaPerusahaan.toUpperCase() + "</div>\n" +
"   <div class='c'>" + alamatPerusahaan + "</div>\n" +
"   <div class='c'>Telp: " + noTelpPerusahaan + "</div>\n" +

"   <div class='line'></div>\n" +

"   <div class='row'>ID Tagihan: #" + idTagihan + "</div>\n" +
"   <div class='row'>Kasir     : " + admin + "</div>\n" +
"   <div class='row'>Bayar     : " + tglBayar + "</div>\n" +
"   <div class='row'>Cetak     : " + tanggalNota + "</div>\n" +

"   <div class='line'></div>\n" +

"   <div class='row'>Pelanggan : " + nama + "</div>\n" +
"   <div class='row'>Paket     : " + paket + "</div>\n" +
"   <div class='row'>Periode   : " + periode + "</div>\n" +

"   <div class='line'></div>\n" +

"   <div class='c bold' style='font-size:16px;'>TOTAL DIBAYAR</div>\n" +
"   <div class='c bold' style='font-size:16px; margin-top: 5px;'>" + total + "</div>\n" +

"   <div class='line'></div>\n" +

"   <div class='c bold'>Terima kasih</div>\n" +
"   <div class='c'>Bukti pembayaran sah</div>\n" +

"</div>\n" +
"</body>\n" +
"</html>";

                    
                    JEditorPane editorPane = new JEditorPane("text/html", html);
                    editorPane.setEditable(false);
                    JScrollPane scroll = new JScrollPane(editorPane);
                    scroll.setPreferredSize(new Dimension(350, 400));
                    dialog.add(scroll, BorderLayout.CENTER);

                    JButton btnPrint = new JButton("PRINT NOTA");
                    styleButton(btnPrint, COLOR_PRIMARY, Color.WHITE);
                    btnPrint.setPreferredSize(new Dimension(0, 45));
                    btnPrint.addActionListener(e -> {
                        try { editorPane.print(); } catch (Exception ex) {
                            JOptionPane.showMessageDialog(dialog, "Gagal mencetak nota: " + ex.getMessage(), "Error Cetak", JOptionPane.ERROR_MESSAGE);
                        }
                    });
                    
                    dialog.add(btnPrint, BorderLayout.SOUTH);
                    dialog.setVisible(true);
                } else {
                    JOptionPane.showMessageDialog(this, "Data pembayaran atau tagihan tidak ditemukan.", "Error Data", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    } catch(SQLException e) {
        JOptionPane.showMessageDialog(this, "Gagal memuat data nota. Error SQL: " + e.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
        e.printStackTrace();
    }
}
    // --- POP-UP BERSIHKAN DATA ---
    private void showDialogBersihkan() {
        String[] opsi = {"Batalkan", "Hapus Tagihan Bulan Ini", "RESET TOTAL (Semua)"};
        int pilih = JOptionPane.showOptionDialog(this,
                "Pilih mode pembersihan data:\n\n• Bulan Ini: Hapus data periode berjalan.\n• Reset Total: Hapus SEMUA riwayat Tagihan & Pembayaran.",
                "Bersihkan Data", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, opsi, opsi[0]);

        try (Connection conn = connection.configDB()) {
            if (pilih == 1) {
                SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", new Locale("id", "ID"));
                String bulanIni = sdf.format(new Date());
                try (PreparedStatement pst = conn.prepareStatement("DELETE FROM tagihan WHERE bulan_tahun = ?")) {
                    pst.setString(1, bulanIni);
                    pst.execute();
                }
                JOptionPane.showMessageDialog(this, "Data tagihan bulan " + bulanIni + " dihapus.");
                loadDataTagihan();
            } else if (pilih == 2) {
                int confirm = JOptionPane.showConfirmDialog(this, "YAKIN HAPUS SEMUA? Data Tagihan dan Pembayaran hilang permanen!", "Warning", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (confirm == JOptionPane.YES_OPTION) {
                    try (Statement stmt = conn.createStatement()) {
                        stmt.execute("SET FOREIGN_KEY_CHECKS = 0");
                        stmt.execute("TRUNCATE TABLE pembayaran");
                        stmt.execute("TRUNCATE TABLE tagihan");
                        stmt.execute("SET FOREIGN_KEY_CHECKS = 1");
                    }
                    JOptionPane.showMessageDialog(this, "Semua data Tagihan dan Pembayaran telah dibersihkan.");
                    loadDataTagihan();
                }
            }
        } catch (SQLException e) {
             JOptionPane.showMessageDialog(this, "Gagal membersihkan data. Error SQL: " + e.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
             e.printStackTrace();
        }
    }

    // --- POP-UP GENERATE ---
    private void showDialogGenerate() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Buat Tagihan Baru", true);
        dialog.setSize(400, 320);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(20, 30, 20, 30));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL; gbc.insets = new Insets(5, 0, 5, 0); gbc.gridx = 0; gbc.weightx = 1.0;

        // Inisialisasi cmbBulan dan cmbTahun di sini, dan set bulan tahun saat ini
        String[] bulan = {"Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember"};
        cmbBulan = new JComboBox<>(bulan); cmbBulan.setPreferredSize(new Dimension(0, 35));
        String[] tahun = {"2024", "2025", "2026", "2027"};
        cmbTahun = new JComboBox<>(tahun); cmbTahun.setPreferredSize(new Dimension(0, 35));
        
        // Set default ke bulan dan tahun saat ini
        Calendar cal = Calendar.getInstance();
        cmbBulan.setSelectedIndex(cal.get(Calendar.MONTH));
        cmbTahun.setSelectedItem(String.valueOf(cal.get(Calendar.YEAR)));
        
        gbc.gridy = 0; formPanel.add(new JLabel("Pilih Bulan:"), gbc);
        gbc.gridy = 1; formPanel.add(cmbBulan, gbc);

        gbc.gridy = 2; formPanel.add(new JLabel("Pilih Tahun:"), gbc);
        gbc.gridy = 3; formPanel.add(cmbTahun, gbc);

        JPanel btnPanel = new JPanel();
        JButton btnProses = new JButton("Proses");
        styleButton(btnProses, COLOR_PRIMARY, Color.WHITE);
        btnProses.addActionListener(e -> prosesGenerateTagihan(dialog));
        btnPanel.add(btnProses);

        dialog.add(formPanel, BorderLayout.CENTER);
        dialog.add(btnPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void prosesGenerateTagihan(JDialog dialog) {
        String bln = cmbBulan.getSelectedItem() + " " + cmbTahun.getSelectedItem();
        try (Connection conn = connection.configDB()) {
            
            // 1. Cek apakah tagihan bulan ini sudah ada
            String checkSql = "SELECT COUNT(*) FROM tagihan WHERE bulan_tahun = ?";
            try (PreparedStatement checkPst = conn.prepareStatement(checkSql)) {
                checkPst.setString(1, bln);
                try (ResultSet rsCheck = checkPst.executeQuery()) {
                    if (rsCheck.next() && rsCheck.getInt(1) > 0) {
                        JOptionPane.showMessageDialog(dialog, "Tagihan untuk bulan " + bln + " sudah ada. Proses dibatalkan.", "Peringatan", JOptionPane.WARNING_MESSAGE);
                        dialog.dispose();
                        return;
                    }
                }
            }
            
            // 2. Proses Generate dengan Validasi LUNAS
            String sqlGet = "SELECT p.id_pelanggan, p.nama_lengkap, pk.harga FROM pelanggan p JOIN paket_internet pk ON p.id_paket = pk.id_paket WHERE p.status != 'NONAKTIF'";

            // Query untuk cek status tagihan terakhir per pelanggan
            String sqlLastTagihan = "SELECT status FROM tagihan WHERE id_pelanggan = ? ORDER BY id_tagihan DESC LIMIT 1";

            int count = 0;
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sqlGet);
                 PreparedStatement pstCheck = conn.prepareStatement(sqlLastTagihan);
                 PreparedStatement pstInsert = conn.prepareStatement("INSERT INTO tagihan (id_pelanggan, bulan_tahun, total_tagihan, status) VALUES (?, ?, ?, 'BELUM BAYAR')")) {
                
                while(rs.next()) {
                    String idPelanggan = rs.getString("id_pelanggan");
                    int harga = rs.getInt("harga");
                    
                    // Cek Status Tagihan Terakhir
                    boolean isReadyToGenerate = true;
                    
                    pstCheck.setString(1, idPelanggan);
                    try (ResultSet rsCheck = pstCheck.executeQuery()) {
                        if (rsCheck.next()) {
                            String lastStatus = rsCheck.getString("status");
                            if (lastStatus.equals("BELUM BAYAR")) {
                                isReadyToGenerate = false; // TIDAK BISA dibuatkan tagihan baru
                                // System.out.println("Skip " + rs.getString("nama_lengkap") + ": Tagihan lama BELUM BAYAR");
                            }
                        }
                    }
                    
                    if (isReadyToGenerate) {
                        pstInsert.setString(1, idPelanggan);
                        pstInsert.setString(2, bln);
                        pstInsert.setInt(3, harga);
                        pstInsert.addBatch();
                        count++;
                    }
                }
                pstInsert.executeBatch();
                JOptionPane.showMessageDialog(dialog, "Berhasil: " + count + " tagihan untuk bulan " + bln + " dibuat.\n(Pelanggan dengan tagihan BELUM BAYAR dilewati)", "Info Generate", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
                loadDataTagihan();
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(dialog, "Gagal memproses tagihan. Error SQL: " + e.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    private void prosesBayar(String idTagihan, String nama, String total) {
        int confirm = JOptionPane.showConfirmDialog(this, "Yakin terima pembayaran dari " + nama + "?\nJumlah: " + total, "Konfirmasi Pembayaran", JOptionPane.YES_NO_OPTION);
        if(confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = connection.configDB()) {
                
                // Dapatkan angka murni dari string total tagihan yang sudah diformat (misalnya: "Rp 100.000")
                String rawTotal = total.replaceAll("[^0-9]", ""); // Hapus semua non-digit
                // Pastikan rawTotal tidak kosong sebelum parsing
                int jumlahBayar = (rawTotal.isEmpty()) ? 0 : Integer.parseInt(rawTotal);
                
                // 1. Update Status Tagihan
                try (PreparedStatement pstUpdateTagihan = conn.prepareStatement("UPDATE tagihan SET status='LUNAS' WHERE id_tagihan=?")) {
                    pstUpdateTagihan.setString(1, idTagihan);
                    pstUpdateTagihan.execute();
                }

                // 2. Insert Pembayaran
                String tgl = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
                String waktu = new SimpleDateFormat("HH:mm:ss").format(new Date());

                // REVISI: Tambahkan kolom admin_penerima dan metode
                try (PreparedStatement pstInsertBayar = conn.prepareStatement("INSERT INTO pembayaran (id_tagihan, tgl_bayar, jumlah_bayar, admin_penerima, metode) VALUES (?, ?, ?, ?, ?)")) {
                    pstInsertBayar.setString(1, idTagihan);
                    pstInsertBayar.setString(2, tgl + " " + waktu);// Gabungkan tanggal dan waktu
                    pstInsertBayar.setInt(3, jumlahBayar);
                    pstInsertBayar.setString(4, "KASIR"); // Hardcode: Asumsi user KASIR yang sedang login
                    pstInsertBayar.setString(5, "CASH"); // Hardcode: Asumsi metode CASH
                    pstInsertBayar.execute();
                }
                
                // 3. Update Status Pelanggan (Jika ISOLIR, kembalikan ke AKTIF)
                try (PreparedStatement pstGetPelanggan = conn.prepareStatement("SELECT id_pelanggan FROM tagihan WHERE id_tagihan=?")) {
                    pstGetPelanggan.setString(1, idTagihan);
                    try (ResultSet rs = pstGetPelanggan.executeQuery()) {
                        if(rs.next()) {
                            try (PreparedStatement pstUpdatePelanggan = conn.prepareStatement("UPDATE pelanggan SET status='AKTIF', tgl_jatuh_tempo = ? WHERE id_pelanggan=? AND status='ISOLIR'")) {
                                // Update tgl_jatuh_tempo agar tidak langsung terisolir lagi
                                Calendar c = Calendar.getInstance();
                                c.add(Calendar.MONTH, 1);
                                pstUpdatePelanggan.setInt(1, c.get(Calendar.DAY_OF_MONTH)); // Set jatuh tempo ke tanggal hari ini bulan depan (contoh)
                                pstUpdatePelanggan.setString(2, rs.getString("id_pelanggan"));
                                pstUpdatePelanggan.execute();
                            }
                        }
                    }
                }
                
                loadDataTagihan();
                showNota(idTagihan);
            } catch (SQLException e) {
                 JOptionPane.showMessageDialog(this, "Gagal memproses pembayaran. Error SQL: " + e.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
                 e.printStackTrace();
            } catch (NumberFormatException e) {
                 JOptionPane.showMessageDialog(this, "Gagal memproses total tagihan. Format angka salah: " + e.getMessage(), "Error Data", JOptionPane.ERROR_MESSAGE);
                 e.printStackTrace();
            }
        }
    }

    private void styleButton(JButton btn, Color bg, Color fg) {
        btn.setBackground(bg); btn.setForeground(fg); btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13)); 
        if(bg != Color.WHITE) btn.setBorderPainted(false);
    }

    // --- TABLE RENDERER ---
    class ButtonRenderer extends JPanel implements TableCellRenderer {
        private final JButton btn = new JButton();
        
        public ButtonRenderer() { 
            setLayout(new FlowLayout(FlowLayout.CENTER, 0, 5)); 
            setOpaque(true); 
            setBackground(Color.WHITE); 
            btn.setPreferredSize(new Dimension(110, 30)); 
            btn.setFont(new Font("SansSerif", Font.BOLD, 11));
            add(btn);
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            String status = (String) table.getValueAt(row, 5);
            
            if(status.equals("LUNAS")) { 
                btn.setText("CETAK NOTA"); 
                styleButton(btn, COLOR_PRIMARY, Color.WHITE); 
            }
            else { 
                btn.setText("BAYAR"); 
                styleButton(btn, COLOR_SUCCESS, Color.WHITE); 
            }
            
            if (isSelected) setBackground(table.getSelectionBackground()); else setBackground(Color.WHITE);
            return this;
        }
    }

    // --- TABLE EDITOR (Terpotong, sekarang dilengkapi) ---
    class ButtonEditor extends DefaultCellEditor {
        protected JPanel panel; 
        protected JButton btn; 
        private String idTagihan, namaPelanggan, totalTagihan, status;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            setClickCountToStart(1); // Mulai edit dengan 1 klik
            
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 5)); 
            panel.setBackground(Color.WHITE);
            
            btn = new JButton(); 
            btn.setPreferredSize(new Dimension(110, 30)); 
            btn.setFont(new Font("SansSerif", Font.BOLD, 11));
            
            // Tambahkan ActionListener pada tombol di editor
            btn.addActionListener(e -> {
                // Proses yang dilakukan saat tombol diklik
                fireEditingStopped(); // Hentikan proses editing tabel
                if (status.equals("LUNAS")) {
                    showNota(idTagihan);
                } else {
                    prosesBayar(idTagihan, namaPelanggan, totalTagihan);
                }
            });
            panel.add(btn);
        }
        
        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            // Ambil data dari baris yang diklik
            idTagihan = table.getValueAt(row, 0).toString();
            namaPelanggan = table.getValueAt(row, 1).toString();
            totalTagihan = table.getValueAt(row, 4).toString();
            status = table.getValueAt(row, 5).toString();
            
            // Sesuaikan tampilan tombol di editor
            if (status.equals("LUNAS")) { 
                btn.setText("CETAK NOTA"); 
                styleButton(btn, COLOR_PRIMARY, Color.WHITE);
            } else { 
                btn.setText("BAYAR"); 
                styleButton(btn, COLOR_SUCCESS, Color.WHITE);
            }
            
            panel.setBackground(Color.WHITE);
            return panel;
        }
        
        // Melengkapi method getCellEditorValue
        @Override
        public Object getCellEditorValue() {
             return "Aksi"; // Mengembalikan nilai teks kolom
        }
    }
}