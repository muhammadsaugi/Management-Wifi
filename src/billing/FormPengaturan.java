package billing;

import connectionDB.connection;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

public class FormPengaturan extends JPanel {

    // --- WARNA TEMA (SAMA PERSIS DENGAN MIKROTIK) ---
    private final Color COLOR_SIDEBAR = new Color(33, 37, 41);
    private final Color COLOR_MENU_ACTIVE = new Color(45, 55, 65);
    private final Color COLOR_MENU_HOVER = new Color(52, 58, 64);
    private final Color COLOR_BLUE = new Color(23, 162, 184);
    private final Color COLOR_BG = new Color(245, 247, 250);
    private final Color COLOR_HEADER = Color.WHITE;
    private final Color COLOR_SUCCESS = new Color(40, 167, 69);

    // --- KOMPONEN UTAMA ---
    private JPanel btnProfil, btnPassword, btnKelolaUser; // Menu Items (JPanel)
    private JPanel cards; // Container Isi
    private CardLayout cardLayout = new CardLayout();
    private JPanel activePanel; // Tracking menu aktif

    // --- KOMPONEN FORM ---
    private JTextField txtNamaPT, txtNoTelp;
    private JTextArea txtAlamat;
    private JPasswordField txtPassLama, txtPassBaru, txtPassKonfirm;
    private JTable tableUsers;
    private DefaultTableModel modelUsers;

    private final static String CARD_PROFIL = "CardProfil";
    private final static String CARD_PASSWORD = "CardPassword";
    private final static String CARD_USER = "CardUser";

    public FormPengaturan() {
        // Cek DB dulu biar aman
        checkAndCreateTables();
        
        initComponents();
        loadDataProfil();
        
        // Set Default Menu Aktif
        setActiveSubmenu(btnProfil);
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
                new EmptyBorder(20, 30, 20, 30)));

        JLabel lblTitle = new JLabel("Pengaturan Sistem");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblTitle.setForeground(new Color(50, 50, 50));
        
        headerPanel.add(lblTitle, BorderLayout.WEST);
        add(headerPanel, BorderLayout.NORTH);

        // ===========================
        // 2. BODY (SIDEBAR & KONTEN)
        // ===========================
        JPanel mainContent = new JPanel(new BorderLayout());
        mainContent.setBorder(new EmptyBorder(0, 0, 0, 0));

        // --- SIDEBAR KIRI ---
        JPanel sidebarSubmenu = new JPanel();
        sidebarSubmenu.setLayout(new BoxLayout(sidebarSubmenu, BoxLayout.Y_AXIS));
        sidebarSubmenu.setBackground(COLOR_SIDEBAR);
        sidebarSubmenu.setBorder(new EmptyBorder(10, 0, 10, 0));

        // Menu Items (Style Mikrotik: JPanel + MouseListener)
        btnProfil = createSubmenuMenuItem("Profil Instansi", CARD_PROFIL, "🏠");
        btnPassword = createSubmenuMenuItem("Ganti Password", CARD_PASSWORD, "🔑");
        btnKelolaUser = createSubmenuMenuItem("Kelola Pengguna", CARD_USER, "👤");

        sidebarSubmenu.add(btnProfil);
        sidebarSubmenu.add(btnPassword);
        sidebarSubmenu.add(btnKelolaUser);
        sidebarSubmenu.add(Box.createVerticalGlue());

        JPanel leftWrapper = new JPanel(new BorderLayout());
        leftWrapper.setBackground(COLOR_SIDEBAR);
        leftWrapper.setPreferredSize(new Dimension(250, 0));
        leftWrapper.add(sidebarSubmenu, BorderLayout.NORTH);

        // --- KONTEN KANAN ---
        cards = new JPanel(cardLayout);
        cards.setBackground(COLOR_BG);
        cards.setBorder(new EmptyBorder(20, 20, 20, 20)); // Padding konten

        cards.add(createPanelProfil(), CARD_PROFIL);
        cards.add(createPanelSecurity(), CARD_PASSWORD);
        cards.add(createPanelUsers(), CARD_USER);

        // SPLIT PANE
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftWrapper, cards);
        splitPane.setDividerSize(0);
        splitPane.setResizeWeight(0.0);
        splitPane.setEnabled(false);
        splitPane.setDividerLocation(250);
        splitPane.setBorder(null);

        mainContent.add(splitPane, BorderLayout.CENTER);
        add(mainContent, BorderLayout.CENTER);
    }

    // --- LOGIKA MENU SAMPING (SAMA PERSIS DENGAN MIKROTIK) ---
    private JPanel createSubmenuMenuItem(String labelText, String cardName, String iconText) {
        JPanel menuItem = new JPanel(new BorderLayout());
        menuItem.setBackground(COLOR_SIDEBAR);
        menuItem.setMaximumSize(new Dimension(250, 55));
        menuItem.setPreferredSize(new Dimension(250, 55));
        menuItem.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblIcon = new JLabel(iconText);
        lblIcon.setFont(new Font("Segoe UI Symbol", Font.BOLD, 18));
        lblIcon.setForeground(new Color(200, 200, 200));
        lblIcon.setBorder(new EmptyBorder(0, 25, 0, 0));

        JLabel lblText = new JLabel(labelText);
        lblText.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblText.setForeground(new Color(200, 200, 200));
        lblText.setBorder(new EmptyBorder(0, 15, 0, 0));

        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setOpaque(false);
        leftPanel.add(lblIcon, BorderLayout.WEST);
        leftPanel.add(lblText, BorderLayout.CENTER);

        menuItem.add(leftPanel, BorderLayout.CENTER);
        menuItem.setCursor(new Cursor(Cursor.HAND_CURSOR));

        menuItem.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                if (menuItem != activePanel) menuItem.setBackground(COLOR_MENU_HOVER);
            }
            public void mouseExited(MouseEvent e) {
                if (menuItem != activePanel) menuItem.setBackground(COLOR_SIDEBAR);
            }
            public void mouseClicked(MouseEvent e) {
                cardLayout.show(cards, cardName);
                setActiveSubmenu(menuItem);
                
                // Jika masuk menu user, reload data
                if (cardName.equals(CARD_USER)) loadDataUsers();
            }
        });
        return menuItem;
    }

    private void setActiveSubmenu(JPanel newActivePanel) {
        JPanel[] panels = {btnProfil, btnPassword, btnKelolaUser};

        for (JPanel panel : panels) {
            if (panel == newActivePanel) {
                // Style Aktif (Background beda + Border Biru Kiri)
                panel.setBackground(COLOR_MENU_ACTIVE);
                panel.setBorder(BorderFactory.createMatteBorder(0, 5, 0, 0, COLOR_BLUE));
                updateColors(panel, Color.WHITE);
                activePanel = panel;
            } else {
                // Style Tidak Aktif
                panel.setBackground(COLOR_SIDEBAR);
                panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
                updateColors(panel, new Color(200, 200, 200));
            }
        }
    }

    private void updateColors(JPanel parent, Color color) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JPanel) {
                for (Component sub : ((JPanel) c).getComponents()) {
                    if (sub instanceof JLabel) ((JLabel) sub).setForeground(color);
                }
            }
        }
    }

    // ==========================================
    // PANEL 1: PROFIL INSTANSI
    // ==========================================
    private JPanel createPanelProfil() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        // Border dihilangkan agar full di card
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 30, 10, 30);
        gbc.gridx = 0; gbc.weightx = 1.0;

        txtNamaPT = new JTextField(); styleField(txtNamaPT);
        txtNoTelp = new JTextField(); styleField(txtNoTelp);
        txtAlamat = new JTextArea(4, 20);
        txtAlamat.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtAlamat.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.GRAY),
                BorderFactory.createEmptyBorder(5,5,5,5)));

        int y = 0;
        gbc.gridy = y++; p.add(createLabel("Nama Perusahaan / WiFi"), gbc);
        gbc.gridy = y++; p.add(txtNamaPT, gbc);

        gbc.gridy = y++; p.add(createLabel("Alamat Kantor (Struk)"), gbc);
        gbc.gridy = y++; p.add(new JScrollPane(txtAlamat), gbc);

        gbc.gridy = y++; p.add(createLabel("No. Telepon / WA Admin"), gbc);
        gbc.gridy = y++; p.add(txtNoTelp, gbc);

        JButton btnSimpan = new JButton("SIMPAN PROFIL");
        styleButton(btnSimpan, COLOR_BLUE, Color.WHITE);
        btnSimpan.addActionListener(e -> simpanProfil());

        gbc.gridy = y++; gbc.insets = new Insets(30, 30, 0, 30);
        p.add(btnSimpan, gbc);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(Color.WHITE);
        wrap.add(p, BorderLayout.NORTH);
        return wrap;
    }

    // ==========================================
    // PANEL 2: GANTI PASSWORD
    // ==========================================
    private JPanel createPanelSecurity() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 30, 10, 30);
        gbc.gridx = 0; gbc.weightx = 1.0;

        txtPassLama = new JPasswordField(); styleField(txtPassLama);
        txtPassBaru = new JPasswordField(); styleField(txtPassBaru);
        txtPassKonfirm = new JPasswordField(); styleField(txtPassKonfirm);

        int y = 0;
        gbc.gridy = y++; p.add(createLabel("Password Lama"), gbc);
        gbc.gridy = y++; p.add(txtPassLama, gbc);

        gbc.gridy = y++; p.add(createLabel("Password Baru"), gbc);
        gbc.gridy = y++; p.add(txtPassBaru, gbc);

        gbc.gridy = y++; p.add(createLabel("Konfirmasi Password Baru"), gbc);
        gbc.gridy = y++; p.add(txtPassKonfirm, gbc);

        JButton btnUbah = new JButton("GANTI PASSWORD");
        styleButton(btnUbah, COLOR_SUCCESS, Color.WHITE); // Hijau
        btnUbah.addActionListener(e -> gantiPassword());

        gbc.gridy = y++; gbc.insets = new Insets(30, 30, 0, 30);
        p.add(btnUbah, gbc);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(Color.WHITE);
        wrap.add(p, BorderLayout.NORTH);
        return wrap;
    }

    // ==========================================
    // PANEL 3: KELOLA USER (LOG)
    // ==========================================
    private JPanel createPanelUsers() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(30, 30, 30, 30));

        JLabel lbl = new JLabel("Daftar Pengguna / Admin");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 18));
        
        modelUsers = new DefaultTableModel(new String[]{"ID", "Username", "Role"}, 0);
        tableUsers = new JTable(modelUsers);
        tableUsers.setRowHeight(30);
        tableUsers.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        
        p.add(lbl, BorderLayout.NORTH);
        p.add(new JScrollPane(tableUsers), BorderLayout.CENTER);
        
        return p;
    }

    // ==========================================
    // DATABASE LOGIC
    // ==========================================

    private void checkAndCreateTables() {
        try {
            Connection conn = connection.configDB();
            Statement st = conn.createStatement();
            
            st.execute("CREATE TABLE IF NOT EXISTS profil_perusahaan ("
                    + "id INT PRIMARY KEY, "
                    + "nama_perusahaan VARCHAR(100), "
                    + "alamat_perusahaan TEXT, "
                    + "no_telp VARCHAR(20))");
            st.execute("INSERT IGNORE INTO profil_perusahaan VALUES (1, 'NAMA WIFI', 'Alamat Kantor', '08123456789')");

            st.execute("CREATE TABLE IF NOT EXISTS users_admin ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "username VARCHAR(50), "
                    + "password VARCHAR(100), "
                    + "role VARCHAR(20))");
            
            ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users_admin");
            if(rs.next() && rs.getInt(1) == 0) {
                st.execute("INSERT INTO users_admin (username, password, role) VALUES ('admin', 'admin', 'Super Admin')");
            }
        } catch (Exception e) {}
    }

    private void loadDataProfil() {
        try {
            Connection conn = connection.configDB();
            ResultSet rs = conn.createStatement().executeQuery("SELECT * FROM profil_perusahaan WHERE id=1");
            if (rs.next()) {
                txtNamaPT.setText(rs.getString("nama_perusahaan"));
                txtAlamat.setText(rs.getString("alamat_perusahaan"));
                txtNoTelp.setText(rs.getString("no_telp"));
            }
        } catch (Exception e) {}
    }

    private void simpanProfil() {
        try {
            Connection conn = connection.configDB();
            PreparedStatement pst = conn.prepareStatement("UPDATE profil_perusahaan SET nama_perusahaan=?, alamat_perusahaan=?, no_telp=? WHERE id=1");
            pst.setString(1, txtNamaPT.getText());
            pst.setString(2, txtAlamat.getText());
            pst.setString(3, txtNoTelp.getText());
            pst.execute();
            JOptionPane.showMessageDialog(this, "Profil berhasil disimpan.");
        } catch (Exception e) { JOptionPane.showMessageDialog(this, "Error: " + e.getMessage()); }
    }

    private void gantiPassword() {
        String lama = new String(txtPassLama.getPassword());
        String baru = new String(txtPassBaru.getPassword());
        String konfirm = new String(txtPassKonfirm.getPassword());

        if (lama.isEmpty() || baru.isEmpty()) { JOptionPane.showMessageDialog(this, "Isi semua kolom."); return; }
        if (!baru.equals(konfirm)) { JOptionPane.showMessageDialog(this, "Konfirmasi tidak cocok."); return; }

        try {
            Connection conn = connection.configDB();
            PreparedStatement cek = conn.prepareStatement("SELECT * FROM users_admin WHERE username='admin' AND password=?");
            cek.setString(1, lama);
            if (cek.executeQuery().next()) {
                PreparedStatement up = conn.prepareStatement("UPDATE users_admin SET password=? WHERE username='admin'");
                up.setString(1, baru); up.execute();
                JOptionPane.showMessageDialog(this, "Password berhasil diperbarui.");
                txtPassLama.setText(""); txtPassBaru.setText(""); txtPassKonfirm.setText("");
            } else { JOptionPane.showMessageDialog(this, "Password lama salah."); }
        } catch (Exception e) { JOptionPane.showMessageDialog(this, "Error: " + e.getMessage()); }
    }
    
    private void loadDataUsers() {
        modelUsers.setRowCount(0);
        try {
            Connection conn = connection.configDB();
            ResultSet rs = conn.createStatement().executeQuery("SELECT * FROM users_admin");
            while(rs.next()){ modelUsers.addRow(new Object[]{rs.getString("id"), rs.getString("username"), rs.getString("role")}); }
        } catch(Exception e){}
    }

    // --- STYLING HELPERS ---
    private JLabel createLabel(String t) {
        JLabel l = new JLabel(t);
        l.setFont(new Font("Segoe UI", Font.BOLD, 14));
        l.setForeground(new Color(80, 80, 80));
        return l;
    }

    private void styleField(JTextField t) {
        t.setPreferredSize(new Dimension(0, 40));
        t.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        t.setMargin(new Insets(5, 10, 5, 10));
    }

    private void styleButton(JButton b, Color bg, Color fg) {
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setPreferredSize(new Dimension(0, 45));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }
}