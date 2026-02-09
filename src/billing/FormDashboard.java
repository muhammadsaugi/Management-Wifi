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
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

public class FormDashboard extends JFrame {

// --- WARNA TEMA ---
private final Color COLOR_SIDEBAR = new Color(33, 37, 41);
private final Color COLOR_MENU_ACTIVE = new Color(45, 55, 65);
private final Color COLOR_MENU_HOVER = new Color(52, 58, 64);

private final Color COLOR_CONTENT_BG = new Color(245, 247, 250);
private final Color COLOR_HEADER_BG = Color.WHITE;

private final Color COLOR_BLUE = new Color(23, 162, 184);
private final Color COLOR_GREEN = new Color(40, 167, 69);
private final Color COLOR_RED = new Color(220, 53, 69);

private JLabel lblTotalPelanggan, lblTotalOmzet, lblBelumLunas;
private JPanel mainContentPanel;
private JTable tableHistory;
private DefaultTableModel modelHistory;

// >>> VARIABEL BARU UNTUK KONTROL AKSES <<<
private String userRole; 
private JPanel menuPengaturan, menuRemoteMikrotik;

// Simpan referensi menu yang sedang aktif
private JPanel activeMenuPanel = null;

// >>> KONSTRUKTOR UTAMA <<<
public FormDashboard(String role) {
    this.userRole = role; // Simpan role
    initComponents();
    showDashboardHome();
}

private void initComponents() {
    setTitle("Dashboard - POLIJE WiFi System");
    setExtendedState(JFrame.MAXIMIZED_BOTH);
    setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    setLayout(new BorderLayout());

    // ===========================
    // 1. SIDEBAR (KIRI)
    // ===========================
    JPanel sidebar = new JPanel();
    sidebar.setPreferredSize(new Dimension(290, 0));
    sidebar.setBackground(COLOR_SIDEBAR);
    sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
    sidebar.setBorder(new EmptyBorder(25, 0, 25, 0));

    // Branding
    JPanel brandWrapper = new JPanel();
    brandWrapper.setBackground(COLOR_SIDEBAR);
    brandWrapper.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
    brandWrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
    brandWrapper.setAlignmentX(Component.LEFT_ALIGNMENT);

    JPanel brandBox = new JPanel();
    brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));
    brandBox.setBackground(COLOR_BLUE);
    brandBox.setPreferredSize(new Dimension(250, 90));
    brandBox.setBorder(new EmptyBorder(15, 20, 15, 20));
    
    JLabel lblBrand = new JLabel("PT ASL");
    lblBrand.setForeground(Color.WHITE);
    lblBrand.setFont(new Font("Segoe UI", Font.BOLD, 28));
    
    JLabel lblSubBrand = new JLabel("WiFi Management");
    lblSubBrand.setForeground(new Color(230, 230, 230));
    lblSubBrand.setFont(new Font("Segoe UI", Font.PLAIN, 12));

    brandBox.add(lblBrand);
    brandBox.add(Box.createRigidArea(new Dimension(0, 5)));
    brandBox.add(lblSubBrand);
    
    brandWrapper.add(brandBox);
    sidebar.add(brandWrapper);
    sidebar.add(Box.createRigidArea(new Dimension(0, 30)));

    // --- MENU ITEMS ---
    JPanel menuDashboard = createSidebarMenuItem("\u2302", "Dashboard");
    activeMenuPanel = menuDashboard; // Set Dashboard sebagai aktif default
    sidebar.add(menuDashboard); 
    
    sidebar.add(createSidebarMenuItem("\uD83D\uDC64", "Data Pelanggan")); 
    sidebar.add(createSidebarMenuItem("\uD83D\uDCF6", "Paket Internet")); 
    sidebar.add(createSidebarMenuItem("\uD83D\uDCB3", "Tagihan & Kasir")); 
    sidebar.add(createSidebarMenuItem("\uD83D\uDDFA", "Peta Pelanggan"));
    sidebar.add(createSidebarMenuItem("\uD83D\uDCC8", "Laporan"));
    
    // Simpan referensi menu Pengaturan
    menuPengaturan = createSidebarMenuItem("\u2699", "Pengaturan"); 
    sidebar.add(menuPengaturan); 
    
    sidebar.add(Box.createVerticalGlue()); // Spacer
    
    // Simpan referensi menu Remote Mikrotik
    menuRemoteMikrotik = createSidebarMenuItem("\uD83D\uDCE1", "Remote Mikrotik"); 
    sidebar.add(menuRemoteMikrotik); 
    
    sidebar.add(Box.createRigidArea(new Dimension(0, 10)));
    sidebar.add(createSidebarMenuItem("\u23FB", "Keluar")); 
    sidebar.add(Box.createRigidArea(new Dimension(0, 20)));

    // >>> KONTROL AKSES BERDASARKAN ROLE <<<
    if ("KASIR".equals(userRole)) {
        menuPengaturan.setVisible(false);
        menuRemoteMikrotik.setVisible(false);
    }
    
    // Panggil helper untuk mengaktifkan Dashboard (setelah semua menu ditambahkan)
    setMenuAsActive(activeMenuPanel);

    add(sidebar, BorderLayout.WEST);

    // ===========================
    // 2. KONTEN (KANAN)
    // ===========================
    mainContentPanel = new JPanel(new BorderLayout());
    mainContentPanel.setBackground(COLOR_CONTENT_BG);
    add(mainContentPanel, BorderLayout.CENTER);
}

// --- LOGIKA GANTI HALAMAN ---
private void gantiHalaman(JPanel panelBaru) {
    mainContentPanel.removeAll();
    mainContentPanel.add(panelBaru, BorderLayout.CENTER);
    mainContentPanel.revalidate();
    mainContentPanel.repaint();
}
    
// --- HELPER: MENGAKTIFKAN MENU ---
private void setMenuAsActive(JPanel menuItem) {
    // 1. RESET MENU LAMA (JIKA ADA)
    if (activeMenuPanel != null) {
        activeMenuPanel.setBackground(COLOR_SIDEBAR);
        activeMenuPanel.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
        setMenuTextColor(activeMenuPanel, new Color(200, 200, 200)); // Kembali abu-abu
    }
    
    // 2. SET MENU BARU JADI AKTIF
    activeMenuPanel = menuItem;
    menuItem.setBackground(COLOR_MENU_ACTIVE);
    menuItem.setBorder(BorderFactory.createMatteBorder(0, 6, 0, 0, COLOR_BLUE)); // Border biru
    setMenuTextColor(menuItem, Color.WHITE); // Teks jadi putih
}

// --- TAMPILAN DASHBOARD HOME ---
private void showDashboardHome() {
    JPanel homePanel = new JPanel(new BorderLayout());
    homePanel.setBackground(COLOR_CONTENT_BG);

    // Header
    JPanel headerPanel = new JPanel(new BorderLayout());
    headerPanel.setBackground(COLOR_HEADER_BG);
    headerPanel.setBorder(BorderFactory.createCompoundBorder(
        new MatteBorder(0, 0, 1, 0, new Color(210, 210, 210)),
        new EmptyBorder(25, 40, 25, 40)
    ));
    
    JLabel lblSapa = new JLabel("Dashboard Overview");
    lblSapa.setFont(new Font("Segoe UI", Font.BOLD, 26));
    lblSapa.setForeground(new Color(50, 50, 50));
    JLabel lblDate = new JLabel(new java.util.Date().toString());
    lblDate.setFont(new Font("Segoe UI", Font.PLAIN, 14));
    lblDate.setForeground(Color.GRAY);

    headerPanel.add(lblSapa, BorderLayout.NORTH);
    headerPanel.add(lblDate, BorderLayout.SOUTH);
    homePanel.add(headerPanel, BorderLayout.NORTH);

    // Body Content
    JPanel bodyPanel = new JPanel();
    bodyPanel.setLayout(new BoxLayout(bodyPanel, BoxLayout.Y_AXIS));
    bodyPanel.setBackground(COLOR_CONTENT_BG);
    bodyPanel.setBorder(new EmptyBorder(30, 40, 30, 40));

    // 1. Kartu Statistik
    JPanel cardsContainer = new JPanel(new GridLayout(1, 3, 25, 0));
    cardsContainer.setOpaque(false);
    cardsContainer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
    
    lblTotalPelanggan = new JLabel("0");
    lblTotalOmzet = new JLabel("Rp 0");
    lblBelumLunas = new JLabel("0");

    cardsContainer.add(createCard("TOTAL USER", lblTotalPelanggan, "Pelanggan Aktif", COLOR_BLUE));
    cardsContainer.add(createCard("OMZET BULAN INI", lblTotalOmzet, "Pendapatan Masuk", COLOR_GREEN));
    cardsContainer.add(createCard("BELUM LUNAS", lblBelumLunas, "Pelanggan Nunggak", COLOR_RED));

    bodyPanel.add(cardsContainer);
    bodyPanel.add(Box.createRigidArea(new Dimension(0, 30)));

    // 2. Tabel Riwayat
    JPanel tableWrapper = new JPanel(new BorderLayout());
    tableWrapper.setBackground(Color.WHITE);
    tableWrapper.setBorder(new EmptyBorder(20, 20, 20, 20));
    
    JLabel lblTableTitle = new JLabel("Riwayat Transaksi Terakhir");
    lblTableTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
    lblTableTitle.setForeground(new Color(80, 80, 80));
    lblTableTitle.setBorder(new EmptyBorder(0, 0, 15, 0));
    
    String[] cols = {"No", "Tanggal Bayar", "Nama Pelanggan", "Nominal", "Admin"};
    modelHistory = new DefaultTableModel(cols, 0) {
        public boolean isCellEditable(int row, int col) {return false;}
    };
    tableHistory = new JTable(modelHistory);
    tableHistory.setRowHeight(35);
    tableHistory.setFont(new Font("Segoe UI", Font.PLAIN, 14));
    tableHistory.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
    tableHistory.getTableHeader().setBackground(new Color(245, 245, 245));
    tableHistory.setShowVerticalLines(false);
    
    JScrollPane scrollTable = new JScrollPane(tableHistory);
    scrollTable.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)));
    scrollTable.getViewport().setBackground(Color.WHITE);
    
    tableWrapper.add(lblTableTitle, BorderLayout.NORTH);
    tableWrapper.add(scrollTable, BorderLayout.CENTER);
    
    bodyPanel.add(tableWrapper);

    homePanel.add(bodyPanel, BorderLayout.CENTER);

    loadDataRingkasan();
    loadHistoryTable();
    gantiHalaman(homePanel);
}

// --- HELPER: MENU SIDEBAR ---
private JPanel createSidebarMenuItem(String iconText, String labelText) {
    JPanel menuItem = new JPanel(new BorderLayout());
    menuItem.setBackground(COLOR_SIDEBAR); // Default warna sidebar
    
    menuItem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
    menuItem.setPreferredSize(new Dimension(290, 60));
    menuItem.setAlignmentX(Component.LEFT_ALIGNMENT);
    menuItem.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0)); // Default tanpa border biru

    JLabel lblIcon = new JLabel(iconText);
    lblIcon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 18));
    lblIcon.setForeground(new Color(200, 200, 200)); // Default abu-abu
    lblIcon.setBorder(new EmptyBorder(0, 30, 0, 0));

    JLabel lblText = new JLabel(labelText);
    lblText.setFont(new Font("Segoe UI", Font.BOLD, 15));
    lblText.setForeground(new Color(200, 200, 200)); // Default abu-abu
    lblText.setBorder(new EmptyBorder(0, 15, 0, 0));

    JPanel leftPanel = new JPanel(new BorderLayout());
    leftPanel.setOpaque(false);
    leftPanel.add(lblIcon, BorderLayout.WEST);
    leftPanel.add(lblText, BorderLayout.CENTER);
    menuItem.add(leftPanel, BorderLayout.CENTER);

    // EVENT LISTENER: KLIK MENU
    menuItem.setCursor(new Cursor(Cursor.HAND_CURSOR));
    menuItem.addMouseListener(new MouseAdapter() {
        public void mouseEntered(MouseEvent e) {
            if (menuItem != activeMenuPanel) menuItem.setBackground(COLOR_MENU_HOVER);
        }
        public void mouseExited(MouseEvent e) {
            if (menuItem != activeMenuPanel) menuItem.setBackground(COLOR_SIDEBAR);
        }
        public void mouseClicked(MouseEvent e) {
            
            // >>> Pengecekan Role <<<
            if ("KASIR".equals(userRole) && 
                (labelText.equals("Pengaturan") || labelText.equals("Remote Mikrotik"))) {
                JOptionPane.showMessageDialog(null, "Akses ditolak! Anda tidak memiliki izin.", "Akses Terbatas", JOptionPane.WARNING_MESSAGE);
                return; 
            }
            
            // 1. SET MENU BARU JADI AKTIF
            setMenuAsActive(menuItem);

            // 2. NAVIGASI HALAMAN
            if (labelText.equals("Keluar")) {
                int confirm = JOptionPane.showConfirmDialog(null, "Yakin ingin keluar?", "Logout", JOptionPane.YES_NO_OPTION);
                if(confirm == JOptionPane.YES_OPTION){
                    // MEMANGGIL KELAS STUB
                    dispose(); new FromLogin().setVisible(true);
                }
            }
            else if (labelText.equals("Dashboard")) showDashboardHome();
            // MEMANGGIL KELAS STUB
            else if (labelText.equals("Data Pelanggan")) gantiHalaman(new FormDataPelanggan()); 
            else if (labelText.equals("Paket Internet")) gantiHalaman(new FormDataPaket()); 
            else if (labelText.equals("Tagihan & Kasir")) gantiHalaman(new FormTagihan());
            else if (labelText.equals("Laporan")) gantiHalaman(new FormLaporan());
            else if (labelText.equals("Pengaturan")) gantiHalaman(new FormPengaturan()); 
            else if (labelText.equals("Remote Mikrotik")) gantiHalaman(new FormRemoteMikrotik()); 
            else if (labelText.equals("Peta Pelanggan")) gantiHalaman(new FormMaps());
        }
    });
    return menuItem;
}

// Helper: Ubah warna teks & icon dalam menu
private void setMenuTextColor(JPanel panel, Color color) {
    Component[] comps = panel.getComponents();
    if (comps.length > 0 && comps[0] instanceof JPanel) {
        JPanel left = (JPanel) comps[0];
        for (Component c : left.getComponents()) {
            if (c instanceof JLabel) ((JLabel) c).setForeground(color);
        }
    }
}

// --- LOGIKA DATA ---
private void loadDataRingkasan() {
    try {
        // Pengecekan koneksi harus dipastikan benar
        Connection conn = connection.configDB(); 
        Statement stat = conn.createStatement();
        
        // Total Pelanggan Aktif
        try {
            ResultSet rs1 = stat.executeQuery("SELECT COUNT(*) FROM pelanggan WHERE status='AKTIF'");
            if(rs1.next()) lblTotalPelanggan.setText(rs1.getString(1));
        } catch (Exception e) { lblTotalPelanggan.setText("0"); }

        // Pelanggan Belum Lunas
        try {
            String sqlNunggak = "SELECT COUNT(DISTINCT id_pelanggan) FROM tagihan WHERE status = 'BELUM BAYAR'";
            ResultSet rs2 = stat.executeQuery(sqlNunggak);
            if(rs2.next()) lblBelumLunas.setText(rs2.getString(1));
        } catch (Exception e) { lblBelumLunas.setText("0"); }
        
        // Omzet Bulan Ini (SUDAH DIPERBAIKI FORMAT NOMINAL)
        try {
            String sqlOmzet = "SELECT SUM(jumlah_bayar) FROM pembayaran WHERE MONTH(tgl_bayar) = MONTH(CURRENT_DATE()) AND YEAR(tgl_bayar) = YEAR(CURRENT_DATE())";
            ResultSet rs3 = stat.executeQuery(sqlOmzet);
            if(rs3.next()) {
                double omzet = rs3.getDouble(1);
                
                // --- START PERBAIKAN FORMATTING OMZET ---
                NumberFormat kurs = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
                
                // Hilangkan digit pecahan (koma/titik desimal) agar tidak terlihat Rp 100.000,00
                if (kurs instanceof DecimalFormat) {
                    DecimalFormat decimalFormat = (DecimalFormat) kurs;
                    decimalFormat.setMinimumFractionDigits(0);
                    decimalFormat.setMaximumFractionDigits(0);
                }
                
                String omzetFormatted = kurs.format(omzet);
                
                // Pastikan ada spasi setelah "Rp" untuk kerapian UI
                omzetFormatted = omzetFormatted.replace("Rp", "Rp ").trim();
                
                lblTotalOmzet.setText(omzetFormatted);
                // --- END PERBAIKAN FORMATTING OMZET ---
            } else {
                lblTotalOmzet.setText("Rp 0");
            }
        } catch (Exception e) { lblTotalOmzet.setText("Rp 0"); }
    } catch (Exception e) { /* Handle SQL Connection Error */ }
}

private void loadHistoryTable() {
    modelHistory.setRowCount(0);
    
    // --- START PERBAIKAN FORMATTING HISTORY ---
    NumberFormat kurs = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
    // Hilangkan digit pecahan (koma/titik desimal)
    if (kurs instanceof DecimalFormat) {
        DecimalFormat decimalFormat = (DecimalFormat) kurs;
        decimalFormat.setMinimumFractionDigits(0);
        decimalFormat.setMaximumFractionDigits(0);
    }
    // --- END PERBAIKAN FORMATTING HISTORY ---

    try {
        // Pengecekan koneksi harus dipastikan benar
        Connection conn = connection.configDB();
        String sql = "SELECT p.tgl_bayar, pl.nama_lengkap, p.jumlah_bayar, p.admin_penerima " + 
                      "FROM pembayaran p " +
                      "JOIN tagihan t ON p.id_tagihan = t.id_tagihan " +
                      "JOIN pelanggan pl ON t.id_pelanggan = pl.id_pelanggan " +
                      "ORDER BY p.id_pembayaran DESC LIMIT 10";
        
        ResultSet rs = conn.createStatement().executeQuery(sql);
        int no = 1;
        while(rs.next()) {
            double nominal = rs.getDouble("jumlah_bayar");
            
            // FORMATTING: Gunakan kurs yang sudah dimodifikasi
            String nominalFormatted = kurs.format(nominal);
            
            // Tambahkan spasi setelah "Rp"
            nominalFormatted = nominalFormatted.replace("Rp", "Rp ").trim();

            modelHistory.addRow(new Object[]{
                no++,
                rs.getString("tgl_bayar"),
                rs.getString("nama_lengkap"),
                nominalFormatted, // Gunakan hasil format yang sudah direvisi
                rs.getString("admin_penerima")
            });
        }
    } catch (Exception e) { /* Handle SQL Error */ }
}

private JPanel createCard(String title, JLabel valueLabel, String subtitle, Color color) {
    JPanel card = new JPanel() {
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
        }
    };
    card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
    card.setBorder(new EmptyBorder(25, 25, 25, 25));
    card.setOpaque(false);
    card.setPreferredSize(new Dimension(200, 160));

    JLabel lblTitle = new JLabel(title);
    lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
    lblTitle.setForeground(new Color(255, 255, 255, 220));
    
    // Mengatur ukuran font Omzet (dikecilkan agar muat)
    if (title.equals("OMZET BULAN INI")) {
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 32)); 
    } else {
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 48)); 
    }
    valueLabel.setForeground(Color.WHITE);
    
    JLabel lblSub = new JLabel(subtitle);
    lblSub.setFont(new Font("Segoe UI", Font.ITALIC, 13));
    lblSub.setForeground(Color.WHITE);

    card.add(lblTitle);
    card.add(Box.createRigidArea(new Dimension(0, 5)));
    card.add(valueLabel);
    card.add(Box.createVerticalGlue());
    card.add(lblSub);
    return card;
}

public static void main(String args[]) {
    try {
        for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
            if ("Nimbus".equals(info.getName())) {
                javax.swing.UIManager.setLookAndFeel(info.getClassName());
                break;
            }
        }
    } catch (Exception ex) {}
    
    java.awt.EventQueue.invokeLater(() -> {
        // ASUMSI: Role 'ADMIN' untuk testing.
        new FormDashboard("ADMIN").setVisible(true); 
    });
}
}