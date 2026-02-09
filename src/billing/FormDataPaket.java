package billing;

import connectionDB.connection; // Pastikan package dan class ini tersedia
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.DecimalFormat; // Import tambahan untuk format desimal
import java.text.NumberFormat;
import java.util.Locale;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

public class FormDataPaket extends JPanel {

    private JTable tabelPaket;
    private DefaultTableModel model;
    private JTextField txtCari;

    // Warna Tema
    private final Color COLOR_PRIMARY = new Color(23, 162, 184); // Biru Cyan
    private final Color COLOR_DANGER = new Color(220, 53, 69); // Merah
    private final Color COLOR_SUCCESS = new Color(40, 167, 69); // Hijau
    private final Color COLOR_HEADER = Color.WHITE;

    public FormDataPaket() {
        initComponents();
        loadData("");
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(new Color(245, 247, 250)); // Abu Muda
        
        // --- 1. HEADER ---
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(COLOR_HEADER);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(0, 0, 1, 0, new Color(220, 220, 220)),
            new EmptyBorder(20, 30, 20, 30)
        ));

        JLabel lblTitle = new JLabel("Kelola Paket Internet");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblTitle.setForeground(new Color(50, 50, 50));

        // Panel Kanan (Search & Tambah)
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionPanel.setOpaque(false);

        txtCari = new JTextField(20);
        txtCari.setPreferredSize(new Dimension(200, 35));
        txtCari.putClientProperty("JTextField.placeholderText", " Cari Paket...");
        
        JButton btnCari = new JButton("Cari");
        styleButton(btnCari, new Color(240, 240, 240), Color.BLACK);
        
        JButton btnTambah = new JButton("+ Tambah Paket");
        styleButton(btnTambah, COLOR_PRIMARY, Color.WHITE);
        btnTambah.setPreferredSize(new Dimension(140, 35));
        
        // Event Tambah -> Buka Pop-up Kosong
        btnTambah.addActionListener(e -> showDialogDetail(null)); 

        actionPanel.add(txtCari);
        actionPanel.add(btnCari);
        actionPanel.add(btnTambah);

        headerPanel.add(lblTitle, BorderLayout.WEST);
        headerPanel.add(actionPanel, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        // --- 2. TABEL DATA ---
        JPanel tableWrapper = new JPanel(new BorderLayout());
        tableWrapper.setBackground(Color.WHITE);
        tableWrapper.setBorder(new EmptyBorder(20, 20, 20, 20));
        
        JPanel contentContainer = new JPanel(new BorderLayout());
        contentContainer.setBackground(new Color(245, 247, 250));
        contentContainer.setBorder(new EmptyBorder(30, 30, 30, 30));
        contentContainer.add(tableWrapper, BorderLayout.CENTER);

        String[] columns = {"ID", "Nama Paket", "Kecepatan", "Harga Bulanan", "Keterangan", "Aksi"};
        
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return column == 5; } // Hanya kolom aksi editable
            @Override
            public Class<?> getColumnClass(int column) {
                // Untuk memastikan kolom 'Aksi' menggunakan renderer dan editor yang benar
                if (column == 5) return Object.class; 
                return super.getColumnClass(column);
            }
        };

        tabelPaket = new JTable(model);
        tabelPaket.setRowHeight(45);
        tabelPaket.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tabelPaket.setShowVerticalLines(false);
        tabelPaket.setIntercellSpacing(new Dimension(0, 0));
        
        JTableHeader header = tabelPaket.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 14));
        header.setBackground(new Color(248, 249, 250));
        header.setForeground(new Color(100, 100, 100));
        header.setPreferredSize(new Dimension(0, 40));

        // Pasang Tombol di Tabel
        tabelPaket.getColumn("Aksi").setCellRenderer(new ButtonRenderer());
        tabelPaket.getColumn("Aksi").setCellEditor(new ButtonEditor(new JCheckBox()));
        
        // Lebar Kolom
        TableColumnModel cm = tabelPaket.getColumnModel();
        cm.getColumn(0).setPreferredWidth(50);
        cm.getColumn(1).setPreferredWidth(200);
        cm.getColumn(3).setPreferredWidth(150);
        cm.getColumn(5).setPreferredWidth(160);

        JScrollPane scroll = new JScrollPane(tabelPaket);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        
        tableWrapper.add(scroll, BorderLayout.CENTER);
        add(contentContainer, BorderLayout.CENTER);
        
        // Event Cari
        btnCari.addActionListener(e -> loadData(txtCari.getText()));
    }

    // --- FUNGSI LOAD DATA ---
    private void loadData(String keyword) {
        model.setRowCount(0);
        try {
            // Asumsi connection.configDB() mengembalikan Connection yang valid
            Connection conn = connection.configDB(); 
            String sql = "SELECT * FROM paket_internet";
            if (!keyword.isEmpty()) sql += " WHERE nama_paket LIKE '%" + keyword + "%' OR keterangan LIKE '%" + keyword + "%'";
            // Tambahkan ORDER BY agar data lebih teratur
            sql += " ORDER BY id_paket DESC"; 
            ResultSet rs = conn.createStatement().executeQuery(sql);
            
            // Menggunakan Locale Indonesia untuk format Rupiah
            NumberFormat kursIndo = NumberFormat.getCurrencyInstance(new Locale("id", "ID")); 
            
            // MODIFIKASI: Hapus desimal .00
            if (kursIndo instanceof DecimalFormat) {
                DecimalFormat decimalFormat = (DecimalFormat) kursIndo;
                decimalFormat.setMinimumFractionDigits(0);
                decimalFormat.setMaximumFractionDigits(0);
            }

            while (rs.next()) {
                double harga = rs.getDouble("harga");
                model.addRow(new Object[]{
                    rs.getString("id_paket"),
                    rs.getString("nama_paket"),
                    rs.getString("kecepatan"),
                    kursIndo.format(harga), // Format Rp otomatis tanpa desimal
                    rs.getString("keterangan"),
                    "Aksi" // Placeholder untuk tombol
                });
            }
            rs.close();
            conn.close();
        } catch (Exception e) { 
            JOptionPane.showMessageDialog(this, "Gagal memuat data paket: " + e.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace(); 
        }
    }

    // ==========================================
    // 3. POP-UP DIALOG (FORM INPUT)
    // ==========================================
    private void showDialogDetail(String idPaket) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), 
                                     idPaket == null ? "Form Tambah Paket Internet" : "Form Edit Paket Internet", 
                                     true);
        dialog.setSize(500, 550);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.setResizable(false);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(20, 40, 20, 40));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 5, 0); // Spasi antara komponen
        gbc.gridx = 0; gbc.weightx = 1.0;

        // Komponen Input
        JTextField txtNama = new JTextField(); styleField(txtNama);
        JTextField txtKecepatan = new JTextField(); styleField(txtKecepatan);
        JTextField txtHarga = new JTextField(); styleField(txtHarga);
        JTextArea txtKet = new JTextArea(3, 20); 
        txtKet.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200), 1, true));
        txtKet.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtKet.setLineWrap(true);
        txtKet.setWrapStyleWord(true);
        JScrollPane scrollKet = new JScrollPane(txtKet);
        scrollKet.setPreferredSize(new Dimension(0, 80));

        // Susun Form
        int y = 0;
        gbc.gridy = y++; formPanel.add(createLabel("Nama Paket (Misal: Home 10Mbps)"), gbc);
        gbc.gridy = y++; formPanel.add(txtNama, gbc);
        
        gbc.gridy = y++; formPanel.add(createLabel("Kecepatan (Misal: 10 Mbps)"), gbc);
        gbc.gridy = y++; formPanel.add(txtKecepatan, gbc);
        
        gbc.gridy = y++; formPanel.add(createLabel("Harga Bulanan (Angka Saja, cth: 150000)"), gbc);
        gbc.gridy = y++; formPanel.add(txtHarga, gbc);
        
        gbc.gridy = y++; formPanel.add(createLabel("Keterangan Tambahan"), gbc);
        gbc.gridy = y++; formPanel.add(scrollKet, gbc);

        // Jika Edit, Load Data Lama
        if (idPaket != null) {
            try (Connection conn = connection.configDB();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM paket_internet WHERE id_paket='" + idPaket + "'")) {
                if (rs.next()) {
                    txtNama.setText(rs.getString("nama_paket"));
                    txtKecepatan.setText(rs.getString("kecepatan"));
                    // Harga ditampilkan sebagai angka biasa untuk diedit
                    txtHarga.setText(String.valueOf(rs.getInt("harga"))); 
                    txtKet.setText(rs.getString("keterangan"));
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(dialog, "Gagal memuat data lama: " + e.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
            }
        }

        // Panel Tombol Bawah
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        btnPanel.setBackground(new Color(245, 245, 245));
        btnPanel.setBorder(new MatteBorder(1, 0, 0, 0, new Color(230, 230, 230)));
        
        JButton btnBatal = new JButton("Batal");
        styleButton(btnBatal, Color.WHITE, Color.BLACK);
        btnBatal.setPreferredSize(new Dimension(90, 35));
        btnBatal.addActionListener(e -> dialog.dispose());

        JButton btnSimpan = new JButton("Simpan Paket");
        styleButton(btnSimpan, COLOR_SUCCESS, Color.WHITE);
        btnSimpan.setPreferredSize(new Dimension(120, 35));
        
        btnSimpan.addActionListener(e -> {
            // Validasi Sederhana
            if (txtNama.getText().isEmpty() || txtKecepatan.getText().isEmpty() || txtHarga.getText().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Semua kolom wajib diisi (kecuali Keterangan)!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!txtHarga.getText().matches("\\d+")) {
                JOptionPane.showMessageDialog(dialog, "Harga harus berupa angka!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            try (Connection conn = connection.configDB()) {
                String sql;
                PreparedStatement pst;
                
                if (idPaket == null) {
                    // Insert
                    sql = "INSERT INTO paket_internet (nama_paket, kecepatan, harga, keterangan) VALUES (?, ?, ?, ?)";
                    pst = conn.prepareStatement(sql);
                    pst.setString(1, txtNama.getText());
                    pst.setString(2, txtKecepatan.getText());
                    pst.setInt(3, Integer.parseInt(txtHarga.getText())); // Pastikan ini angka
                    pst.setString(4, txtKet.getText());
                } else {
                    // Update
                    sql = "UPDATE paket_internet SET nama_paket=?, kecepatan=?, harga=?, keterangan=? WHERE id_paket=?";
                    pst = conn.prepareStatement(sql);
                    pst.setString(1, txtNama.getText());
                    pst.setString(2, txtKecepatan.getText());
                    pst.setInt(3, Integer.parseInt(txtHarga.getText()));
                    pst.setString(4, txtKet.getText());
                    pst.setString(5, idPaket);
                }
                pst.execute();
                pst.close();

                JOptionPane.showMessageDialog(dialog, "Paket Berhasil Disimpan!");
                dialog.dispose();
                loadData(""); // Refresh Tabel
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error menyimpan data: " + ex.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        });

        btnPanel.add(btnBatal);
        btnPanel.add(btnSimpan);
        
        dialog.add(formPanel, BorderLayout.CENTER);
        dialog.add(btnPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    // --- UI HELPERS ---
    private void styleButton(JButton btn, Color bg, Color fg) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200)),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        if(bg != Color.WHITE) btn.setBorderPainted(false);
    }
    private void styleField(JTextField txt) { 
        txt.setPreferredSize(new Dimension(0, 35)); 
        txt.setMargin(new Insets(5, 10, 5, 10));
        txt.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txt.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200), 1, true));
    }
    private JLabel createLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(new Color(80, 80, 80));
        return lbl;
    }

    // --- TABLE RENDERER (TOMBOL DI TABEL) ---
    class ButtonRenderer extends JPanel implements TableCellRenderer {
        private final JButton btnEdit = new JButton("Edit");
        private final JButton btnHapus = new JButton("Hapus");
        
        public ButtonRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 5, 0));
            setOpaque(true);
            
            styleButton(btnEdit, COLOR_PRIMARY, Color.WHITE);
            btnEdit.setPreferredSize(new Dimension(60, 25));
            btnEdit.setFont(new Font("SansSerif", Font.PLAIN, 11));
            btnEdit.setBorder(new EmptyBorder(0,0,0,0));
            
            styleButton(btnHapus, COLOR_DANGER, Color.WHITE);
            btnHapus.setPreferredSize(new Dimension(60, 25));
            btnHapus.setFont(new Font("SansSerif", Font.PLAIN, 11));
            btnHapus.setBorder(new EmptyBorder(0,0,0,0));
            
            add(btnEdit);
            add(btnHapus);
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            // Set background berdasarkan seleksi
            if (isSelected) setBackground(table.getSelectionBackground());
            else setBackground(Color.WHITE);

            // Perlu mengatur ulang warna latar belakang tombol untuk menghindari pewarnaan yang salah
            btnEdit.setBackground(COLOR_PRIMARY);
            btnHapus.setBackground(COLOR_DANGER);
            
            return this;
        }
    }

    class ButtonEditor extends DefaultCellEditor {
        protected JPanel panel;
        protected JButton btnEdit, btnHapus;
        private String idTarget;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            setClickCountToStart(1); // Mulai editing pada klik pertama
            
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            panel.setOpaque(true);
            
            btnEdit = new JButton("Edit");
            styleButton(btnEdit, COLOR_PRIMARY, Color.WHITE);
            btnEdit.setPreferredSize(new Dimension(60, 25));
            btnEdit.setFont(new Font("SansSerif", Font.PLAIN, 11));
            btnEdit.setBorder(new EmptyBorder(0,0,0,0));
            
            btnHapus = new JButton("Hapus");
            styleButton(btnHapus, COLOR_DANGER, Color.WHITE);
            btnHapus.setPreferredSize(new Dimension(60, 25));
            btnHapus.setFont(new Font("SansSerif", Font.PLAIN, 11));
            btnHapus.setBorder(new EmptyBorder(0,0,0,0));

            btnEdit.addActionListener(e -> {
                fireEditingStopped(); // Penting untuk mengakhiri mode edit
                showDialogDetail(idTarget);
            });

            btnHapus.addActionListener(e -> {
                fireEditingStopped();
                int confirm = JOptionPane.showConfirmDialog(null, "Yakin hapus paket " + idTarget + "?", "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (confirm == JOptionPane.YES_OPTION) {
                    try (Connection conn = connection.configDB();
                         PreparedStatement pst = conn.prepareStatement("DELETE FROM paket_internet WHERE id_paket=?")) {
                        pst.setString(1, idTarget);
                        pst.execute();
                        JOptionPane.showMessageDialog(null, "Paket Berhasil Dihapus!");
                        loadData(""); // Refresh Tabel
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(null, "Gagal menghapus data: " + ex.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
                    }
                }
            });

            panel.add(btnEdit);
            panel.add(btnHapus);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            idTarget = table.getValueAt(row, 0).toString(); // Ambil ID Paket dari kolom pertama
            // Set background panel editor agar sesuai dengan background saat terpilih
            if (isSelected) panel.setBackground(table.getSelectionBackground());
            else panel.setBackground(table.getBackground());
            
            // Perlu mengatur ulang warna latar belakang tombol
            btnEdit.setBackground(COLOR_PRIMARY);
            btnHapus.setBackground(COLOR_DANGER);
            
            return panel;
        }
        
        @Override
        public Object getCellEditorValue() { 
            return ""; // Tidak mengembalikan nilai data, hanya untuk trigger aksi
        }
    }
    
    // Main Method (Untuk Testing)
    public static void main(String args[]) {
        // Hanya untuk testing, pastikan Anda telah menyiapkan:
        // 1. Database (misal: MySQL)
        // 2. Tabel `paket_internet` dengan kolom: id_paket (PK, auto_increment), nama_paket, kecepatan, harga, keterangan.
        // 3. Kelas `connectionDB.connection` yang mengembalikan koneksi yang valid.
        
        try {
            // Opsional: Atur Look and Feel
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {}
        
        JFrame f = new JFrame("Aplikasi Billing - Data Paket Internet");
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.add(new FormDataPaket());
        f.setSize(900, 650);
        f.setVisible(true);
        f.setLocationRelativeTo(null);
    }
}