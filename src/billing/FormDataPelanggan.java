package billing;

import connectionDB.connection;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

public class FormDataPelanggan extends JPanel {

    private JTable tabelPelanggan;
    private DefaultTableModel model;
    private JTextField txtCari;

    // Warna Tema
    private final Color COLOR_PRIMARY = new Color(23, 162, 184);
    private final Color COLOR_DANGER  = new Color(220, 53, 69);
    private final Color COLOR_SUCCESS = new Color(40, 167, 69);
    private final Color COLOR_HEADER  = Color.WHITE;

    public FormDataPelanggan() {
        initComponents();
        loadData("");
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(new Color(245, 247, 250));
        
        // --- HEADER ---
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(COLOR_HEADER);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(0, 0, 1, 0, new Color(220, 220, 220)),
            new EmptyBorder(20, 30, 20, 30)
        ));

        JLabel lblTitle = new JLabel("Kelola Data Pelanggan");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblTitle.setForeground(new Color(50, 50, 50));

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionPanel.setOpaque(false);

        txtCari = new JTextField(20);
        txtCari.setPreferredSize(new Dimension(200, 35));
        txtCari.putClientProperty("JTextField.placeholderText", " Cari nama pelanggan...");
        
        JButton btnCari = new JButton("Cari");
        btnCari.setPreferredSize(new Dimension(80, 35));
        styleButton(btnCari, new Color(240, 240, 240), Color.BLACK);
        
        JButton btnTambah = new JButton("+ Tambah Data");
        btnTambah.setPreferredSize(new Dimension(140, 35));
        styleButton(btnTambah, COLOR_PRIMARY, Color.WHITE);
        btnTambah.addActionListener(e -> showDialogDetail(null)); 

        actionPanel.add(txtCari);
        actionPanel.add(btnCari);
        actionPanel.add(btnTambah);

        headerPanel.add(lblTitle, BorderLayout.WEST);
        headerPanel.add(actionPanel, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        // --- TABEL ---
        JPanel tableWrapper = new JPanel(new BorderLayout());
        tableWrapper.setBackground(Color.WHITE);
        tableWrapper.setBorder(new EmptyBorder(20, 20, 20, 20));
        
        JPanel contentContainer = new JPanel(new BorderLayout());
        contentContainer.setBackground(new Color(245, 247, 250));
        contentContainer.setBorder(new EmptyBorder(30, 30, 30, 30));
        contentContainer.add(tableWrapper, BorderLayout.CENTER);

        String[] columns = {"ID", "Nama Pelanggan", "Alamat", "Paket", "Tgl Tagihan", "Aksi"};
        
        model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int column) { return column == 5; }
        };

        tabelPelanggan = new JTable(model);
        tabelPelanggan.setRowHeight(45);
        tabelPelanggan.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tabelPelanggan.setShowVerticalLines(false);
        tabelPelanggan.setIntercellSpacing(new Dimension(0, 0));
        
        JTableHeader header = tabelPelanggan.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 14));
        header.setBackground(new Color(248, 249, 250));
        header.setForeground(new Color(100, 100, 100));
        header.setPreferredSize(new Dimension(0, 40));

        tabelPelanggan.getColumn("Aksi").setCellRenderer(new ButtonRenderer());
        tabelPelanggan.getColumn("Aksi").setCellEditor(new ButtonEditor(new JCheckBox()));
        
        TableColumnModel cm = tabelPelanggan.getColumnModel();
        cm.getColumn(0).setPreferredWidth(50);
        cm.getColumn(1).setPreferredWidth(200);
        cm.getColumn(2).setPreferredWidth(250);
        cm.getColumn(5).setPreferredWidth(160);

        JScrollPane scroll = new JScrollPane(tabelPelanggan);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        
        tableWrapper.add(scroll, BorderLayout.CENTER);
        add(contentContainer, BorderLayout.CENTER);
        
        btnCari.addActionListener(e -> loadData(txtCari.getText()));
    }

    private void loadData(String keyword) {
        model.setRowCount(0);
        try {
            Connection conn = connection.configDB();
            String sql = "SELECT * FROM pelanggan"; 
            if (!keyword.isEmpty()) sql += " WHERE nama_lengkap LIKE '%" + keyword + "%'";
            
            ResultSet rs = conn.createStatement().executeQuery(sql);
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getString("id_pelanggan"),
                    rs.getString("nama_lengkap"),
                    rs.getString("alamat"),
                    rs.getString("id_paket"), 
                    "Setiap Tgl " + rs.getString("tgl_jatuh_tempo"), 
                    "Aksi"
                });
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // --- POP-UP DIALOG ---
    private void showDialogDetail(String idPelanggan) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Detail Data Pelanggan", true);
        dialog.setSize(500, 600);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(20, 40, 20, 40));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 0, 5, 0);
        gbc.gridx = 0; gbc.weightx = 1.0;

        JTextField txtNama = new JTextField(); styleField(txtNama);
        JTextField txtAlamat = new JTextField(); styleField(txtAlamat);
        JTextField txtNoHp = new JTextField(); styleField(txtNoHp);
        
        JComboBox<String> cmbPaket = new JComboBox<>(); 
        loadPaketToCombo(cmbPaket);
        cmbPaket.setPreferredSize(new Dimension(0, 35));

        String[] statusList = {"AKTIF", "NONAKTIF", "ISOLIR"};
        JComboBox<String> cmbStatus = new JComboBox<>(statusList);
        cmbStatus.setPreferredSize(new Dimension(0, 35));

        JSpinner spinTglTagihan = new JSpinner(new SpinnerNumberModel(1, 1, 31, 1));
        spinTglTagihan.setPreferredSize(new Dimension(0, 35));
        JComponent editor = spinTglTagihan.getEditor();
        JFormattedTextField tf = ((JSpinner.DefaultEditor) editor).getTextField();
        tf.setHorizontalAlignment(JTextField.LEFT); 

        JSpinner datePasang = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor editorPasang = new JSpinner.DateEditor(datePasang, "yyyy-MM-dd");
        datePasang.setEditor(editorPasang);
        datePasang.setPreferredSize(new Dimension(0, 35));

        // Susun Layout
        int y = 0;
        gbc.gridy = y++; formPanel.add(createLabel("Nama Lengkap"), gbc);
        gbc.gridy = y++; formPanel.add(txtNama, gbc);
        
        gbc.gridy = y++; formPanel.add(createLabel("Alamat Pemasangan"), gbc);
        gbc.gridy = y++; formPanel.add(txtAlamat, gbc);
        
        gbc.gridy = y++; formPanel.add(createLabel("No. WhatsApp"), gbc);
        gbc.gridy = y++; formPanel.add(txtNoHp, gbc);
        
        gbc.gridy = y++; formPanel.add(createLabel("Paket Internet"), gbc);
        gbc.gridy = y++; formPanel.add(cmbPaket, gbc);
        
        JPanel datePanel = new JPanel(new GridLayout(1, 2, 20, 0));
        datePanel.setOpaque(false);
        
        JPanel p1 = new JPanel(new BorderLayout()); p1.setOpaque(false);
        p1.add(createLabel("Tgl Pasang"), BorderLayout.NORTH);
        p1.add(datePasang, BorderLayout.CENTER);
        
        JPanel p2 = new JPanel(new BorderLayout()); p2.setOpaque(false);
        p2.add(createLabel("Tgl Tagihan (1-31)"), BorderLayout.NORTH);
        p2.add(spinTglTagihan, BorderLayout.CENTER);
        
        datePanel.add(p1);
        datePanel.add(p2);
        
        gbc.gridy = y++; formPanel.add(datePanel, gbc);
        
        gbc.gridy = y++; formPanel.add(createLabel("Status Pelanggan"), gbc);
        gbc.gridy = y++; formPanel.add(cmbStatus, gbc);

        if (idPelanggan != null) {
            try {
                Connection conn = connection.configDB();
                ResultSet rs = conn.createStatement().executeQuery("SELECT * FROM pelanggan WHERE id_pelanggan='" + idPelanggan + "'");
                if (rs.next()) {
                    txtNama.setText(rs.getString("nama_lengkap"));
                    txtAlamat.setText(rs.getString("alamat"));
                    txtNoHp.setText(rs.getString("no_wa"));
                    cmbStatus.setSelectedItem(rs.getString("status"));
                    if(rs.getDate("tgl_pasang") != null) datePasang.setValue(rs.getDate("tgl_pasang"));
                    spinTglTagihan.setValue(rs.getInt("tgl_jatuh_tempo"));
                }
            } catch (Exception e) {}
        }

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 15));
        btnPanel.setBackground(new Color(245, 245, 245));
        btnPanel.setBorder(new MatteBorder(1, 0, 0, 0, new Color(230, 230, 230)));

        JButton btnBatal = new JButton("Batal");
        styleButton(btnBatal, Color.WHITE, Color.BLACK);
        btnBatal.addActionListener(e -> dialog.dispose());

        JButton btnSimpan = new JButton("Simpan Data");
        styleButton(btnSimpan, COLOR_SUCCESS, Color.WHITE);
        
        btnSimpan.addActionListener(e -> {
            try {
                Connection conn = connection.configDB();
                PreparedStatement pst;
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                String tgl1 = sdf.format(datePasang.getValue());
                int tglTagihan = (int) spinTglTagihan.getValue();
                
                String selectedPaket = cmbPaket.getSelectedItem().toString();
                String idPaket = selectedPaket.split(" - ")[0];

                if (idPelanggan == null) {
                    // 1. INSERT PELANGGAN
                    String sql = "INSERT INTO pelanggan (nama_lengkap, alamat, no_wa, id_paket, status, tgl_pasang, tgl_jatuh_tempo) VALUES (?, ?, ?, ?, ?, ?, ?)";
                    pst = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                    pst.setString(1, txtNama.getText());
                    pst.setString(2, txtAlamat.getText());
                    pst.setString(3, txtNoHp.getText());
                    pst.setString(4, idPaket);
                    pst.setString(5, cmbStatus.getSelectedItem().toString());
                    pst.setString(6, tgl1);
                    pst.setInt(7, tglTagihan);
                    pst.executeUpdate();
                    
                    // 2. AMBIL ID
                    ResultSet rsKey = pst.getGeneratedKeys();
                    int newID = 0;
                    if (rsKey.next()) newID = rsKey.getInt(1);
                    
                    // 3. BUAT TAGIHAN OTOMATIS (FIXED: Column Name is 'bulan_tahun')
                    Statement stHarga = conn.createStatement();
                    ResultSet rsHarga = stHarga.executeQuery("SELECT harga FROM paket_internet WHERE id_paket=" + idPaket);
                    int hargaPaket = 0;
                    if (rsHarga.next()) hargaPaket = rsHarga.getInt("harga");
                    
                    SimpleDateFormat sdfBulan = new SimpleDateFormat("MMMM yyyy", new Locale("id", "ID"));
                    String bulanIni = sdfBulan.format(new Date());
                    
                    // DISINI PERBAIKANNYA: Ganti 'bulan' jadi 'bulan_tahun'
                    String sqlTagihan = "INSERT INTO tagihan (id_pelanggan, bulan_tahun, total_tagihan, status) VALUES (?, ?, ?, 'BELUM BAYAR')";
                    PreparedStatement pstTagihan = conn.prepareStatement(sqlTagihan);
                    pstTagihan.setInt(1, newID);
                    pstTagihan.setString(2, bulanIni);
                    pstTagihan.setInt(3, hargaPaket);
                    pstTagihan.execute();
                    
                    JOptionPane.showMessageDialog(dialog, "Berhasil Simpan & Tagihan Bulan Ini Dibuat!");

                } else {
                    // UPDATE
                    String sql = "UPDATE pelanggan SET nama_lengkap=?, alamat=?, no_wa=?, id_paket=?, status=?, tgl_pasang=?, tgl_jatuh_tempo=? WHERE id_pelanggan=?";
                    pst = conn.prepareStatement(sql);
                    pst.setString(1, txtNama.getText());
                    pst.setString(2, txtAlamat.getText());
                    pst.setString(3, txtNoHp.getText());
                    pst.setString(4, idPaket);
                    pst.setString(5, cmbStatus.getSelectedItem().toString());
                    pst.setString(6, tgl1);
                    pst.setInt(7, tglTagihan);
                    pst.setString(8, idPelanggan);
                    pst.execute();
                    JOptionPane.showMessageDialog(dialog, "Data Berhasil Diupdate!");
                }
                
                dialog.dispose();
                loadData("");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage());
                ex.printStackTrace(); // Cek output error di bawah
            }
        });

        btnPanel.add(btnBatal);
        btnPanel.add(btnSimpan);
        
        dialog.add(formPanel, BorderLayout.CENTER);
        dialog.add(btnPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void styleButton(JButton btn, Color bg, Color fg) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        if(bg == Color.WHITE) btn.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200)));
        else btn.setBorderPainted(false);
    }
    private void styleField(JTextField txt) {
        txt.setPreferredSize(new Dimension(0, 35));
        txt.setMargin(new Insets(5, 10, 5, 10));
    }
    private JLabel createLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(new Color(80, 80, 80));
        return lbl;
    }
    private void loadPaketToCombo(JComboBox<String> cmb) {
        cmb.removeAllItems();
        try {
            Connection conn = connection.configDB();
            ResultSet rs = conn.createStatement().executeQuery("SELECT * FROM paket_internet");
            while(rs.next()){
                cmb.addItem(rs.getString("id_paket") + " - " + rs.getString("nama_paket")); 
            }
        } catch (Exception e) { cmb.addItem("Error"); }
    }

    class ButtonRenderer extends JPanel implements TableCellRenderer {
        public ButtonRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 5, 0));
            setOpaque(true);
            setBackground(Color.WHITE);
        }
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            removeAll();
            JButton btnDetail = new JButton("Detail");
            styleButton(btnDetail, COLOR_SUCCESS, Color.WHITE);
            btnDetail.setFont(new Font("SansSerif", Font.PLAIN, 11));
            btnDetail.setPreferredSize(new Dimension(70, 25));
            
            JButton btnHapus = new JButton("Hapus");
            styleButton(btnHapus, COLOR_DANGER, Color.WHITE);
            btnHapus.setFont(new Font("SansSerif", Font.PLAIN, 11));
            btnHapus.setPreferredSize(new Dimension(70, 25));

            if (isSelected) setBackground(table.getSelectionBackground());
            else setBackground(Color.WHITE);

            add(btnDetail);
            add(btnHapus);
            return this;
        }
    }

    class ButtonEditor extends DefaultCellEditor {
        protected JPanel panel;
        protected JButton btnDetail, btnHapus;
        private String idTarget;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            panel.setBackground(Color.WHITE);
            
            btnDetail = new JButton("Detail");
            styleButton(btnDetail, COLOR_SUCCESS, Color.WHITE);
            btnDetail.setFont(new Font("SansSerif", Font.PLAIN, 11));
            btnDetail.setPreferredSize(new Dimension(70, 25));
            
            btnHapus = new JButton("Hapus");
            styleButton(btnHapus, COLOR_DANGER, Color.WHITE);
            btnHapus.setFont(new Font("SansSerif", Font.PLAIN, 11));
            btnHapus.setPreferredSize(new Dimension(70, 25));

            btnDetail.addActionListener(e -> {
                fireEditingStopped();
                showDialogDetail(idTarget);
            });

            btnHapus.addActionListener(e -> {
                fireEditingStopped();
                int confirm = JOptionPane.showConfirmDialog(null, "Yakin hapus ID: " + idTarget + "?", "Hapus", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        connection.configDB().prepareStatement("DELETE FROM pelanggan WHERE id_pelanggan='" + idTarget + "'").execute();
                        loadData("");
                    } catch (Exception ex) {}
                }
            });

            panel.add(btnDetail);
            panel.add(btnHapus);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            idTarget = table.getValueAt(row, 0).toString();
            panel.setBackground(table.getSelectionBackground());
            return panel;
        }
        @Override
        public Object getCellEditorValue() { return ""; }
    }
}