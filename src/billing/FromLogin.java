package billing;

import connectionDB.connection;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.sql.*;
import javax.swing.border.AbstractBorder;

public class FromLogin extends JFrame {

    private JPasswordField passwordField;
    private JToggleButton showPasswordBtn;

    // --- DEFINISI WARNA ---
    private final Color PRIMARY_COLOR = new Color(23, 162, 184); // Biru Tosca
    private final Color SECONDARY_COLOR = new Color(40, 167, 69); // Hijau
    private final Color DARK_BG = new Color(33, 37, 41); // Hitam Abu
   
    public FromLogin() {
        initComponents();
    }

    private void initComponents() {
        setTitle("WiFi Management System - Login");
        setSize(1000, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new GridLayout(1, 2));

        // 1. PANEL KIRI - BACKGROUND IMAGE
        JPanel leftPanel = new BackgroundImagePanel();
        leftPanel.setLayout(new GridBagLayout());
        
        // Setup Overlay Text (Judul di atas gambar)
        JPanel overlayPanel = new JPanel();
        overlayPanel.setLayout(new BoxLayout(overlayPanel, BoxLayout.Y_AXIS));
        overlayPanel.setOpaque(false);

        JLabel titleLabel = new JLabel("WiFi Manager");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 42));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("PT. ASL Prima Data");
        subtitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        subtitleLabel.setForeground(new Color(255, 255, 255, 230));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel taglineLabel = new JLabel("Fast Network Solution");
        taglineLabel.setFont(new Font("Segoe UI", Font.ITALIC, 16));
        taglineLabel.setForeground(new Color(255, 255, 255, 200));
        taglineLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        overlayPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        overlayPanel.add(titleLabel);
        overlayPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        overlayPanel.add(subtitleLabel);
        overlayPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        overlayPanel.add(taglineLabel);

        leftPanel.add(overlayPanel);

        // 2. PANEL KANAN - FORM LOGIN
        JPanel rightPanel = new JPanel();
        rightPanel.setBackground(Color.WHITE);
        rightPanel.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 40, 10, 40);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // --- REVISI LOGO (DILEBARIN/GEPENG) ---
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        JLabel logoLabel = new JLabel();
        try {
            ImageIcon logoIcon = new ImageIcon(getClass().getResource("/image/logo-asl.jpg"));
            
            // UBAH DISINI: Lebar 380, Tinggi 80 (Biar gepeng/lebar)
            Image scaledImage = logoIcon.getImage().getScaledInstance(380, 80, Image.SCALE_SMOOTH);
            
            logoLabel.setIcon(new ImageIcon(scaledImage));
            logoLabel.setHorizontalAlignment(SwingConstants.CENTER);
            rightPanel.add(logoLabel, gbc);
        } catch (Exception e) {
            System.err.println("Gagal memuat logo: " + e.getMessage());
            JLabel logoErrorLabel = new JLabel("LOGO PT. ASL PRIMA DATA", SwingConstants.CENTER);
            logoErrorLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
            logoErrorLabel.setForeground(DARK_BG);
            rightPanel.add(logoErrorLabel, gbc);
        }

        // Judul Form
        gbc.gridy = 1;
        JLabel loginTitle = new JLabel("Selamat Datang", SwingConstants.CENTER);
        loginTitle.setFont(new Font("Segoe UI", Font.BOLD, 36));
        loginTitle.setForeground(DARK_BG);
        rightPanel.add(loginTitle, gbc);

        gbc.gridy = 2;
        JLabel loginSubtitle = new JLabel("Silakan login untuk melanjutkan", SwingConstants.CENTER);
        loginSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        loginSubtitle.setForeground(Color.GRAY);
        rightPanel.add(loginSubtitle, gbc);

        // Input Username (Huruf Besar)
        gbc.gridy = 3;
        gbc.gridwidth = 1;
        gbc.insets = new Insets(25, 40, 8, 40);
        JLabel userLabel = new JLabel("USERNAME");
        userLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        userLabel.setForeground(DARK_BG);
        rightPanel.add(userLabel, gbc);

        gbc.gridy = 4;
        gbc.insets = new Insets(5, 40, 15, 40);
        JTextField usernameField = createRoundedTextField();
        rightPanel.add(usernameField, gbc);

        // Input Password (Huruf Besar)
        gbc.gridy = 5;
        gbc.insets = new Insets(15, 40, 8, 40);
        JLabel passLabel = new JLabel("PASSWORD");
        passLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        passLabel.setForeground(DARK_BG);
        rightPanel.add(passLabel, gbc);

        gbc.gridy = 6;
        gbc.insets = new Insets(5, 40, 15, 40);
        JPanel passwordPanel = createPasswordFieldWithToggle();
        rightPanel.add(passwordPanel, gbc);

        // Tombol Login
        gbc.gridy = 7;
        gbc.insets = new Insets(30, 40, 15, 40);
        JButton loginBtn = createRoundedButton("LOGIN");
        loginBtn.addActionListener(e -> performLogin(usernameField.getText(), new String(passwordField.getPassword())));
        rightPanel.add(loginBtn, gbc);

        // Enter key listener
        passwordField.addActionListener(e -> performLogin(usernameField.getText(), new String(passwordField.getPassword())));

        add(leftPanel);
        add(rightPanel);
    }

    // --- INNER CLASS: BACKGROUND PANEL ---
    class BackgroundImagePanel extends JPanel {
        private Image backgroundImage;

        public BackgroundImagePanel() {
            try {
                backgroundImage = new ImageIcon(getClass().getResource("/image/background.png")).getImage();
            } catch (Exception e) {
                // Silent error
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;

            if (backgroundImage != null) {
                g2d.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), this);
                g2d.setColor(new Color(0, 0, 0, 150));
                g2d.fillRect(0, 0, getWidth(), getHeight());
            } else {
                GradientPaint gradient = new GradientPaint(
                    0, 0, new Color(41, 128, 185),
                    getWidth(), getHeight(), new Color(52, 73, 94)
                );
                g2d.setPaint(gradient);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        }
    }

    // --- HELPER COMPONENTS ---
    private JTextField createRoundedTextField() {
        JTextField field = new JTextField(20);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        field.setPreferredSize(new Dimension(320, 50));
        field.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(12, new Color(200, 200, 200)),
            BorderFactory.createEmptyBorder(5, 15, 5, 15)
        ));
        return field;
    }

    private JPanel createPasswordFieldWithToggle() {
        JPanel panel = new JPanel(new BorderLayout(5, 0));
        panel.setOpaque(false);

        passwordField = new JPasswordField(20);
        passwordField.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        passwordField.setPreferredSize(new Dimension(270, 50));
        passwordField.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(12, new Color(200, 200, 200)),
            BorderFactory.createEmptyBorder(5, 15, 5, 15)
        ));

        showPasswordBtn = new JToggleButton("👁");
        showPasswordBtn.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 20));
        showPasswordBtn.setPreferredSize(new Dimension(50, 50));
        showPasswordBtn.setFocusPainted(false);
        showPasswordBtn.setBorderPainted(false);
        showPasswordBtn.setBackground(new Color(236, 240, 241));
        showPasswordBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        showPasswordBtn.setToolTipText("Lihat Password");

        showPasswordBtn.addActionListener(e -> {
            if (showPasswordBtn.isSelected()) {
                passwordField.setEchoChar((char) 0);
                showPasswordBtn.setText("🚫");
            } else {
                passwordField.setEchoChar('•');
                showPasswordBtn.setText("👁");
            }
        });

        panel.add(passwordField, BorderLayout.CENTER);
        panel.add(showPasswordBtn, BorderLayout.EAST);
        return panel;
    }

    private JButton createRoundedButton(String text) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (getModel().isPressed()) {
                    g2.setColor(getBackground().darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(SECONDARY_COLOR);
                } else {
                    g2.setColor(getBackground());
                }

                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose();
                super.paintComponent(g);
            }
        };

        button.setFont(new Font("Segoe UI", Font.BOLD, 16));
        button.setForeground(Color.WHITE);
        button.setBackground(PRIMARY_COLOR);
        button.setPreferredSize(new Dimension(320, 55));
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    class RoundedBorder extends AbstractBorder {
        private int radius;
        private Color color;

        RoundedBorder(int radius, Color color) {
            this.radius = radius;
            this.color = color;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2));
            g2.draw(new RoundRectangle2D.Float(x, y, width - 1, height - 1, radius, radius));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(4, 8, 4, 8);
        }
    }

    // --- LOGIKA LOGIN (DATABASE) ---
    private void performLogin(String username, String password) {
        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Username dan Password harus diisi!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            Connection conn = connection.configDB();
            String sql = "SELECT * FROM users_admin WHERE username = '" + username + "' AND password = '" + password + "'";
            Statement stat = conn.createStatement();
            ResultSet rs = stat.executeQuery(sql);

            if (rs.next()) {
                // >>> PERUBAHAN DISINI <<<
                String role = rs.getString("level"); // Ambil level user

                JOptionPane.showMessageDialog(this,
                    "Login berhasil!\nSelamat datang, " + role,
                    "Sukses",
                    JOptionPane.INFORMATION_MESSAGE);
                dispose();
                // Kirim level (role) ke FormDashboard
                new FormDashboard(role).setVisible(true);

            } else {
                JOptionPane.showMessageDialog(this,
                    "Username atau Password salah!",
                    "Gagal Login",
                    JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Error koneksi database: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    // --- MAIN METHOD ---
    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(FromLogin.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }

        java.awt.EventQueue.invokeLater(() -> {
            new FromLogin().setVisible(true);
        });
    }
}