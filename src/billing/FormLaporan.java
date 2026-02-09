/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package billing;
import connectionDB.connection;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Calendar;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
/**
 *
 * @author Sauqi Assegaf
 */
public class FormLaporan extends JPanel{
   private final Color COLOR_CONTENT_BG = new Color(245, 247, 250);
    private final Color COLOR_BLUE = new Color(23, 162, 184);
    private final Color COLOR_GREEN = new Color(40, 167, 69);
    
    private JComboBox<String> cmbBulan, cmbTahun;
    private JButton btnFilter;
    private JLabel lblOmzetBulanIni;
    private JTable tableLaporan;
    private DefaultTableModel modelLaporan;
    
    // Data untuk ComboBox (Indeks 1=Januari, 12=Desember)
    private final String[] NAMA_BULAN = {"", "Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember"};

    public FormLaporan() {
        initComponents();
        loadInitialData();
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(COLOR_CONTENT_BG);
        setBorder(new EmptyBorder(30, 40, 30, 40));

        // --- PANEL KONTROL (Filter & Omzet Card) ---
        JPanel controlPanel = new JPanel(new BorderLayout());
        controlPanel.setOpaque(false);
        controlPanel.setBorder(new EmptyBorder(0, 0, 20, 0));

        // Filter Panel (KIRI)
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterPanel.setOpaque(false);
        
        // ComboBox Bulan
        cmbBulan = new JComboBox<>(NAMA_BULAN);
        cmbBulan.setPreferredSize(new Dimension(120, 35));
        
        // ComboBox Tahun (Diisi dinamis)
        cmbTahun = new JComboBox<>();
        cmbTahun.setPreferredSize(new Dimension(80, 35));
        fillTahunCombo();
        
        btnFilter = new JButton("Filter Data");
        btnFilter.setBackground(COLOR_BLUE);
        btnFilter.setForeground(Color.WHITE);
        btnFilter.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnFilter.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnFilter.setPreferredSize(new Dimension(120, 35));
        
        filterPanel.add(new JLabel("Pilih Bulan/Tahun:"));
        filterPanel.add(cmbBulan);
        filterPanel.add(cmbTahun);
        filterPanel.add(btnFilter);
        
        controlPanel.add(filterPanel, BorderLayout.WEST);

        // Omzet Card (KANAN)
        lblOmzetBulanIni = new JLabel("Rp 0");
        JPanel omzetCard = createOmzetCard(lblOmzetBulanIni);
        controlPanel.add(omzetCard, BorderLayout.EAST);
        
        add(controlPanel, BorderLayout.NORTH);

        // --- PANEL TABEL LAPORAN ---
        JPanel tableWrapper = new JPanel(new BorderLayout());
        tableWrapper.setBackground(Color.WHITE);
        tableWrapper.setBorder(BorderFactory.createCompoundBorder(
            new EmptyBorder(10, 10, 10, 10),
            BorderFactory.createLineBorder(new Color(230, 230, 230))
        ));
        
        JLabel lblTableTitle = new JLabel("Data Tagihan Pelanggan (Terfilter)");
        lblTableTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTableTitle.setForeground(new Color(80, 80, 80));
        lblTableTitle.setBorder(new EmptyBorder(0, 0, 15, 0));
        tableWrapper.add(lblTableTitle, BorderLayout.NORTH);

        String[] cols = {"No", "ID Tagihan", "Nama Pelanggan", "Bulan Tagihan", "Nominal", "Status"};
        modelLaporan = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int row, int col) {return false;}
        };
        tableLaporan = new JTable(modelLaporan);
        tableLaporan.setRowHeight(30);
        tableLaporan.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tableLaporan.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        tableLaporan.getTableHeader().setBackground(new Color(245, 245, 245));
        tableLaporan.setShowVerticalLines(false);
        
        JScrollPane scrollTable = new JScrollPane(tableLaporan);
        scrollTable.getViewport().setBackground(Color.WHITE);
        tableWrapper.add(scrollTable, BorderLayout.CENTER);
        
        add(tableWrapper, BorderLayout.CENTER);

        // --- EVENT LISTENER ---
        btnFilter.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadDataLaporan();
            }
        });
    }

    // --- LOGIKA COMBOBOX TAHUN ---
    private void fillTahunCombo() {
        int tahunSekarang = Calendar.getInstance().get(Calendar.YEAR);
        cmbTahun.addItem(String.valueOf(tahunSekarang));
        for (int i = 1; i <= 5; i++) {
            cmbTahun.addItem(String.valueOf(tahunSekarang + i));
            cmbTahun.addItem(String.valueOf(tahunSekarang - i)); 
        }
    }

    // --- LOGIKA DATA LAPORAN ---
    private void loadInitialData() {
        int bulanSekarang = Calendar.getInstance().get(Calendar.MONTH) + 1;
        int tahunSekarang = Calendar.getInstance().get(Calendar.YEAR);
        cmbBulan.setSelectedIndex(bulanSekarang);
        cmbTahun.setSelectedItem(String.valueOf(tahunSekarang));
        loadDataLaporan();
    }

    private void loadDataLaporan() {
        int selectedBulanIndex = cmbBulan.getSelectedIndex();
        String selectedTahun = (String) cmbTahun.getSelectedItem();
        
        if (selectedBulanIndex == 0 || selectedTahun == null) {
            JOptionPane.showMessageDialog(this, "Silakan pilih Bulan dan Tahun yang valid.", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Ambil Nama Bulan yang dipilih untuk Filter Tagihan dan Omzet
        String namaBulan = NAMA_BULAN[selectedBulanIndex];
        String filterTagihan = namaBulan + " " + selectedTahun; 
        
        // 1. Hitung Omzet (berdasarkan bulan_tahun di tagihan "Nama Bulan YYYY")
        loadOmzet(filterTagihan);
        
        // 2. Load Tagihan (berdasarkan bulan_tahun di tagihan "Nama Bulan YYYY")
        loadTagihan(filterTagihan);
    }
    
    // --- PERBAIKAN: MEMUAT DATA OMZET BERDASARKAN FILTER (Tagihan Bulan Tertentu) ---
    private void loadOmzet(String filterTagihan) {
        double totalOmzet = 0;
        
        try {
            Connection conn = connection.configDB();
            
            // JOIN ke tabel tagihan untuk filter bulan_tahun yang dipilih
            String sql = "SELECT SUM(p.jumlah_bayar) AS total FROM pembayaran p " +
                         "JOIN tagihan t ON p.id_tagihan = t.id_tagihan " +
                         "WHERE t.bulan_tahun = ?"; 
            
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, filterTagihan); // Binding parameter filter "Nama Bulan YYYY"
            
            ResultSet rs = pst.executeQuery();
            
            if(rs.next()) {
                totalOmzet = rs.getDouble("total");
            }

            // Format Rupiah (tanpa desimal)
            NumberFormat kurs = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
            if (kurs instanceof DecimalFormat) {
                DecimalFormat decimalFormat = (DecimalFormat) kurs;
                decimalFormat.setMinimumFractionDigits(0);
                decimalFormat.setMaximumFractionDigits(0);
            }
            String omzetFormatted = kurs.format(totalOmzet).replace("Rp", "Rp ").trim();
            
            lblOmzetBulanIni.setText(omzetFormatted);
            
        } catch (Exception e) {
            lblOmzetBulanIni.setText("Rp 0 (Error)");
            // e.printStackTrace(); 
        }
    }

    // --- MEMUAT DATA TAGIHAN BERDASARKAN FILTER (Bulan Tagihan) ---
    private void loadTagihan(String filterTagihan) {
        modelLaporan.setRowCount(0);
        
        // Format Rupiah (tanpa desimal)
        NumberFormat kurs = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
        if (kurs instanceof DecimalFormat) {
            DecimalFormat decimalFormat = (DecimalFormat) kurs;
            decimalFormat.setMinimumFractionDigits(0);
            decimalFormat.setMaximumFractionDigits(0);
        }

        try {
            Connection conn = connection.configDB();
            String sql = "SELECT t.id_tagihan, pl.nama_lengkap, t.bulan_tahun, t.total_tagihan, t.status " +
                         "FROM tagihan t " +
                         "JOIN pelanggan pl ON t.id_pelanggan = pl.id_pelanggan " +
                         "WHERE t.bulan_tahun = ? " + 
                         "ORDER BY t.id_tagihan ASC";
            
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, filterTagihan); 
            
            ResultSet rs = pst.executeQuery();
            int no = 1;
            while(rs.next()) {
                double nominal = rs.getDouble("total_tagihan");
                String nominalFormatted = kurs.format(nominal).replace("Rp", "Rp ").trim();
                
                String bulanTahunDisplay = rs.getString("bulan_tahun"); 

                modelLaporan.addRow(new Object[]{
                    no++,
                    rs.getInt("id_tagihan"),
                    rs.getString("nama_lengkap"),
                    bulanTahunDisplay,
                    nominalFormatted,
                    rs.getString("status")
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal memuat data tagihan: " + e.getMessage(), "Error SQL", JOptionPane.ERROR_MESSAGE);
            // e.printStackTrace(); 
        }
    }

    // --- HELPER: KARTU OMZET ---
    private JPanel createOmzetCard(JLabel valueLabel) {
        JPanel card = new JPanel() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(COLOR_GREEN); 
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
            }
        };
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(15, 20, 15, 20));
        card.setOpaque(false);
        card.setPreferredSize(new Dimension(300, 100));
        
        JLabel lblTitle = new JLabel("TOTAL OMZET (TERFILTER)");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTitle.setForeground(new Color(255, 255, 255, 220));
        
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 28)); 
        valueLabel.setForeground(Color.WHITE);
        
        card.add(lblTitle);
        card.add(Box.createRigidArea(new Dimension(0, 5)));
        card.add(valueLabel);
        return card;
    }
    
}
