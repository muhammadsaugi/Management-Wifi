package billing;

import connectionDB.connection;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.List;
import java.util.Map;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.border.TitledBorder;

// IMPORT LIBRARY MIKROTIK
import me.legrange.mikrotik.ApiConnection;
import javax.net.SocketFactory;

public class FormRemoteMikrotik extends JPanel {

    // --- WARNA TEMA (SERAGAM DENGAN PENGATURAN) ---
    private final Color COLOR_SIDEBAR = new Color(33, 37, 41);
    private final Color COLOR_MENU_ACTIVE = new Color(45, 55, 65);
    private final Color COLOR_MENU_HOVER = new Color(52, 58, 64);
    private final Color COLOR_BLUE = new Color(23, 162, 184);
    private final Color COLOR_BG = new Color(245, 247, 250);
    private final Color COLOR_HEADER = Color.WHITE;

    // --- KOMPONEN NAVIGASI ---
    private JPanel btnDash, btnTraffic, btnUsers, btnNetwork, btnTools;
    private JPanel cards;
    private CardLayout cardLayout = new CardLayout();
    private JPanel activePanel; 

    // --- KOMPONEN MONITORING ---
    private JLabel lblStatus, lblIp, lblUptime, lblTemp, lblVoltage;
    // Ganti ProgressBar dengan Label Besar untuk Tampilan Baru
    private JLabel lblCpuBig, lblMemBig, lblHddBig;
    private JProgressBar barCpu, barMem, barHdd; // Masih dipakai sebagai indikator visual kecil
    private JTextArea txtPingResult, txtLog;
    private JTextField txtPingTarget;
    
    // TABEL
    private JTable tblInterface, tblPppoe, tblHotspot, tblDhcp, tblArp, tblQueue, tblLog;
    private DefaultTableModel modelInterface, modelPppoe, modelHotspot, modelDhcp, modelArp, modelQueue, modelLog;
    
    // KONTROL KONEKSI
    private JButton btnConnect, btnDisconnect, btnSetting;
    private String routerIP = "", routerUser = "", routerPass = "";
    private int routerPort = 8728;
    private ApiConnection con = null;
    private boolean isMonitoring = false;

    public FormRemoteMikrotik() {
        initComponents();
        loadConfigDB();
        setActiveSubmenu(btnDash); // Default Active
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(COLOR_BG);

        // ===========================
        // 1. HEADER (JUDUL & KONTROL KONEKSI)
        // ===========================
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(COLOR_HEADER);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(220, 220, 220)),
                new EmptyBorder(20, 30, 20, 30)));

        JLabel lblTitle = new JLabel("Monitoring Mikrotik");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblTitle.setForeground(new Color(50, 50, 50));

        // Panel Tombol Koneksi (Kanan Atas)
        JPanel conPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        conPanel.setOpaque(false);
        
        lblStatus = new JLabel("Disconnected ●  ");
        lblStatus.setForeground(Color.RED);
        lblStatus.setFont(new Font("Segoe UI", Font.BOLD, 14));

        btnSetting = new JButton("\u2699"); // Gear Symbol
        btnSetting.setToolTipText("Setting Router");
        styleTopButton(btnSetting, new Color(108, 117, 125));
        btnSetting.setFont(new Font("Segoe UI Symbol", Font.BOLD, 18));
        btnSetting.setPreferredSize(new Dimension(50, 35));
        btnSetting.addActionListener(e -> showSettingDialog());

        btnConnect = new JButton("Connect");
        styleTopButton(btnConnect, new Color(40, 167, 69));
        btnConnect.addActionListener(e -> startMonitoring());
        
        btnDisconnect = new JButton("Stop");
        styleTopButton(btnDisconnect, new Color(220, 53, 69));
        btnDisconnect.setEnabled(false);
        btnDisconnect.addActionListener(e -> stopMonitoring());

        conPanel.add(lblStatus);
        conPanel.add(btnSetting);
        conPanel.add(btnConnect);
        conPanel.add(btnDisconnect);

        headerPanel.add(lblTitle, BorderLayout.WEST);
        headerPanel.add(conPanel, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        // ===========================
        // 2. BODY (SIDEBAR & CARDS)
        // ===========================
        JPanel mainContent = new JPanel(new BorderLayout());
        mainContent.setBorder(new EmptyBorder(0, 0, 0, 0));

        // --- SIDEBAR MENU (IDENTIK DENGAN PENGATURAN) ---
        JPanel sidebarSubmenu = new JPanel();
        sidebarSubmenu.setLayout(new BoxLayout(sidebarSubmenu, BoxLayout.Y_AXIS));
        sidebarSubmenu.setBackground(COLOR_SIDEBAR);
        sidebarSubmenu.setBorder(new EmptyBorder(10, 0, 10, 0));

        // Menu Items (Unicode Symbol)
        btnDash = createSubmenuMenuItem("Dashboard", "CARD_DASH", "📊");
        btnTraffic = createSubmenuMenuItem("Traffic Monitor", "CARD_TRAFF", "⇄");
        btnUsers = createSubmenuMenuItem("Active Users", "CARD_USER", "👥");
        btnNetwork = createSubmenuMenuItem("Network", "CARD_NET", "🌐");
        btnTools = createSubmenuMenuItem("Tools & Logs", "CARD_TOOL", "🛠");

        sidebarSubmenu.add(btnDash);
        sidebarSubmenu.add(btnTraffic);
        sidebarSubmenu.add(btnUsers);
        sidebarSubmenu.add(btnNetwork);
        sidebarSubmenu.add(btnTools);
        sidebarSubmenu.add(Box.createVerticalGlue());

        JPanel leftWrapper = new JPanel(new BorderLayout());
        leftWrapper.setBackground(COLOR_SIDEBAR);
        leftWrapper.setPreferredSize(new Dimension(250, 0));
        leftWrapper.add(sidebarSubmenu, BorderLayout.NORTH);

        // --- CARDS CONTENT ---
        cards = new JPanel(cardLayout);
        cards.setBackground(COLOR_BG);
        cards.setBorder(new EmptyBorder(20, 20, 20, 20)); 

        cards.add(createPanelDashboard(), "CARD_DASH");
        cards.add(createPanelInterfaces(), "CARD_TRAFF");
        cards.add(createPanelUsers(), "CARD_USER");
        cards.add(createPanelNetwork(), "CARD_NET");
        cards.add(createPanelTools(), "CARD_TOOL");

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

    // --- LOGIKA MENU SAMPING (SAMA DENGAN PENGATURAN) ---
    private JPanel createSubmenuMenuItem(String labelText, String cardName, String iconText) {
        JPanel menuItem = new JPanel(new BorderLayout());
        menuItem.setBackground(COLOR_SIDEBAR);
        menuItem.setMaximumSize(new Dimension(250, 55));
        menuItem.setPreferredSize(new Dimension(250, 55));
        menuItem.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblIcon = new JLabel(iconText);
        lblIcon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 20));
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
            }
        });
        return menuItem;
    }

    private void setActiveSubmenu(JPanel newActivePanel) {
        JPanel[] panels = {btnDash, btnTraffic, btnUsers, btnNetwork, btnTools};
        for (JPanel panel : panels) {
            if (panel == newActivePanel) {
                panel.setBackground(COLOR_MENU_ACTIVE);
                panel.setBorder(BorderFactory.createMatteBorder(0, 5, 0, 0, COLOR_BLUE));
                updateColors(panel, Color.WHITE);
                activePanel = panel;
            } else {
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
    // PANEL DASHBOARD (REDESIGN)
    // ==========================================

    private JPanel createPanelDashboard() {
        JPanel p = new JPanel(new BorderLayout(0, 20));
        p.setOpaque(false);
        
        // 1. INFO HEADER (IP, Uptime, dll)
        JPanel infoGrid = new JPanel(new GridLayout(1, 4, 15, 0));
        infoGrid.setOpaque(false);
        infoGrid.setPreferredSize(new Dimension(0, 100)); // Tinggi tetap

        lblIp = new JLabel("-"); lblUptime = new JLabel("-"); 
        lblTemp = new JLabel("-"); lblVoltage = new JLabel("-");

        infoGrid.add(createCard("Router IP", lblIp, new Color(23, 162, 184)));
        infoGrid.add(createCard("Uptime", lblUptime, new Color(102, 16, 242)));
        infoGrid.add(createCard("Temp", lblTemp, new Color(255, 193, 7)));
        infoGrid.add(createCard("Voltage", lblVoltage, new Color(253, 126, 20)));
        
        p.add(infoGrid, BorderLayout.NORTH);

        // 2. RESOURCE MONITOR (TAMPILAN BARU: KOTAK BESAR)
        JPanel resPanel = new JPanel(new GridLayout(1, 3, 20, 0));
        resPanel.setOpaque(false);
        
        lblCpuBig = new JLabel("0%"); lblCpuBig.setFont(new Font("Segoe UI", Font.BOLD, 48));
        lblMemBig = new JLabel("0 MB"); lblMemBig.setFont(new Font("Segoe UI", Font.BOLD, 36));
        lblHddBig = new JLabel("0 MB"); lblHddBig.setFont(new Font("Segoe UI", Font.BOLD, 36));
        
        barCpu = new JProgressBar(0, 100); barCpu.setPreferredSize(new Dimension(0, 10));
        barMem = new JProgressBar(0, 100); barMem.setPreferredSize(new Dimension(0, 10));
        barHdd = new JProgressBar(0, 100); barHdd.setPreferredSize(new Dimension(0, 10));

        resPanel.add(createResourceBox("CPU LOAD", lblCpuBig, barCpu, new Color(220, 53, 69))); // Merah
        resPanel.add(createResourceBox("FREE RAM", lblMemBig, barMem, new Color(40, 167, 69))); // Hijau
        resPanel.add(createResourceBox("FREE HDD", lblHddBig, barHdd, new Color(0, 123, 255))); // Biru

        p.add(resPanel, BorderLayout.CENTER);
        return p;
    }
    
    // Helper untuk Kotak Resource Besar
    private JPanel createResourceBox(String title, JLabel valLabel, JProgressBar bar, Color themeColor) {
        JPanel box = new JPanel(new BorderLayout(10, 10));
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(1, 1, 1, 1, new Color(220,220,220)),
            new EmptyBorder(20, 20, 20, 20)
        ));
        
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblTitle.setForeground(Color.GRAY);
        
        valLabel.setHorizontalAlignment(SwingConstants.CENTER);
        valLabel.setForeground(themeColor);
        
        bar.setForeground(themeColor);
        bar.setBackground(new Color(240, 240, 240));
        bar.setBorderPainted(false);
        
        box.add(lblTitle, BorderLayout.NORTH);
        box.add(valLabel, BorderLayout.CENTER);
        box.add(bar, BorderLayout.SOUTH);
        
        return box;
    }

    // ==========================================
    // PANEL LAINNYA (Standard Table)
    // ==========================================

    private JPanel createPanelInterfaces() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(createTitleBorder("Live Traffic Monitor"));
        
        modelInterface = new DefaultTableModel(new String[]{"Interface", "Type", "RX (Download)", "TX (Upload)", "Status"}, 0);
        tblInterface = new JTable(modelInterface); styleTable(tblInterface);
        
        p.add(new JScrollPane(tblInterface), BorderLayout.CENTER);
        return p;
    }

    private JPanel createPanelUsers() {
        JPanel wrapper = new JPanel(new GridLayout(2, 1, 0, 20));
        wrapper.setOpaque(false);

        JPanel pPppoe = new JPanel(new BorderLayout());
        pPppoe.setBackground(Color.WHITE); pPppoe.setBorder(createTitleBorder("Active PPPoE Sessions"));
        modelPppoe = new DefaultTableModel(new String[]{"Name", "Service", "IP Address", "Uptime", "Caller ID"}, 0);
        tblPppoe = new JTable(modelPppoe); styleTable(tblPppoe);
        JButton btnKickPppoe = new JButton("Disconnect PPPoE User");
        styleTopButton(btnKickPppoe, Color.RED);
        btnKickPppoe.addActionListener(e -> kickUser("pppoe"));
        pPppoe.add(new JScrollPane(tblPppoe), BorderLayout.CENTER);
        pPppoe.add(btnKickPppoe, BorderLayout.SOUTH);

        JPanel pHotspot = new JPanel(new BorderLayout());
        pHotspot.setBackground(Color.WHITE); pHotspot.setBorder(createTitleBorder("Active Hotspot Sessions"));
        modelHotspot = new DefaultTableModel(new String[]{"User", "IP Address", "Uptime", "Mac Address"}, 0);
        tblHotspot = new JTable(modelHotspot); styleTable(tblHotspot);
        JButton btnKickHs = new JButton("Disconnect Hotspot User");
        styleTopButton(btnKickHs, Color.RED);
        btnKickHs.addActionListener(e -> kickUser("hotspot"));
        pHotspot.add(new JScrollPane(tblHotspot), BorderLayout.CENTER);
        pHotspot.add(btnKickHs, BorderLayout.SOUTH);

        wrapper.add(pPppoe); wrapper.add(pHotspot);
        return wrapper;
    }

    private JPanel createPanelNetwork() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(Color.WHITE);
        wrapper.setBorder(new EmptyBorder(10, 10, 10, 10));

        JTabbedPane subTab = new JTabbedPane();
        subTab.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        
        modelDhcp = new DefaultTableModel(new String[]{"Address", "MAC Address", "Host Name", "Server", "Status"}, 0);
        tblDhcp = new JTable(modelDhcp); styleTable(tblDhcp);
        subTab.addTab("DHCP Leases", new JScrollPane(tblDhcp));
        
        modelArp = new DefaultTableModel(new String[]{"IP Address", "MAC Address", "Interface", "Status"}, 0);
        tblArp = new JTable(modelArp); styleTable(tblArp);
        subTab.addTab("ARP Table", new JScrollPane(tblArp));
        
        modelQueue = new DefaultTableModel(new String[]{"Name", "Target", "Max Limit (Up/Down)", "Packet Marks"}, 0);
        tblQueue = new JTable(modelQueue); styleTable(tblQueue);
        subTab.addTab("Simple Queues", new JScrollPane(tblQueue));
        
        JButton btnRefreshNet = new JButton("Refresh Data");
        styleTopButton(btnRefreshNet, new Color(23, 162, 184));
        btnRefreshNet.addActionListener(e -> updateNetworkTab());
        
        wrapper.add(btnRefreshNet, BorderLayout.NORTH);
        wrapper.add(subTab, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createPanelTools() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(COLOR_BG);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setResizeWeight(0.4);
        split.setBorder(null);

        JPanel pPing = new JPanel(new BorderLayout(5, 5));
        pPing.setBackground(Color.WHITE);
        pPing.setBorder(createTitleBorder("Ping Tool"));
        JPanel pInput = new JPanel(new FlowLayout(FlowLayout.LEFT)); pInput.setOpaque(false);
        txtPingTarget = new JTextField("8.8.8.8", 15);
        JButton btnPing = new JButton("PING");
        styleTopButton(btnPing, Color.ORANGE);
        btnPing.addActionListener(e -> doPing());
        pInput.add(new JLabel("Target IP/Domain:")); pInput.add(txtPingTarget); pInput.add(btnPing);
        txtPingResult = new JTextArea(); txtPingResult.setEditable(false);
        txtPingResult.setFont(new Font("Monospaced", Font.PLAIN, 12));
        pPing.add(pInput, BorderLayout.NORTH);
        pPing.add(new JScrollPane(txtPingResult), BorderLayout.CENTER);

        JPanel pLog = new JPanel(new BorderLayout());
        pLog.setBackground(Color.WHITE);
        pLog.setBorder(createTitleBorder("Router Logs (Last 50)"));
        modelLog = new DefaultTableModel(new String[]{"Time", "Topics", "Message"}, 0);
        tblLog = new JTable(modelLog); styleTable(tblLog);
        JButton btnRefreshLog = new JButton("Refresh Logs");
        styleTopButton(btnRefreshLog, Color.BLUE);
        btnRefreshLog.addActionListener(e -> updateLogs());
        pLog.add(btnRefreshLog, BorderLayout.NORTH);
        pLog.add(new JScrollPane(tblLog), BorderLayout.CENTER);

        split.setTopComponent(pPing); split.setBottomComponent(pLog);
        wrapper.add(split, BorderLayout.CENTER);
        return wrapper;
    }

    // ==========================================
    // LOGIKA MONITORING
    // ==========================================

    private void startMonitoring() {
        if (con != null) return;
        new Thread(() -> {
            try {
                con = ApiConnection.connect(SocketFactory.getDefault(), routerIP, routerPort, 3000);
                con.login(routerUser, routerPass);
                SwingUtilities.invokeLater(() -> {
                    lblStatus.setText("CONNECTED ●  "); lblStatus.setForeground(Color.GREEN);
                    btnConnect.setEnabled(false); btnDisconnect.setEnabled(true); btnSetting.setEnabled(false);
                });
                isMonitoring = true;
                while (isMonitoring) {
                    updateResources(); updateInterfaces(); updateActiveUsers();
                    Thread.sleep(2000); 
                }
            } catch (Exception e) {
                stopMonitoring();
                JOptionPane.showMessageDialog(this, "Koneksi Terputus: " + e.getMessage());
            }
        }).start();
    }

    private void stopMonitoring() {
        isMonitoring = false;
        try { if(con!=null) con.close(); con=null; } catch(Exception e){}
        SwingUtilities.invokeLater(() -> {
            lblStatus.setText("DISCONNECTED ●  "); lblStatus.setForeground(Color.RED);
            btnConnect.setEnabled(true); btnDisconnect.setEnabled(false); btnSetting.setEnabled(true);
            barCpu.setValue(0); barMem.setValue(0); barHdd.setValue(0);
            lblCpuBig.setText("0%"); lblMemBig.setText("0 MB"); lblHddBig.setText("0 MB");
        });
    }

    private void updateResources() {
        try {
            List<Map<String, String>> res = con.execute("/system/resource/print");
            List<Map<String, String>> health = null;
            try { health = con.execute("/system/health/print"); } catch(Exception ex){}
            if (!res.isEmpty()) {
                Map<String, String> r = res.get(0);
                long totalMem = Long.parseLong(r.get("total-memory"));
                long freeMem = Long.parseLong(r.get("free-memory"));
                long totalHdd = Long.parseLong(r.get("total-hdd-space"));
                long freeHdd = Long.parseLong(r.get("free-hdd-space"));
                int cpu = Integer.parseInt(r.get("cpu-load"));
                
                int memPercent = (int) ((1 - (double)freeMem/totalMem) * 100);
                int hddPercent = (int) ((1 - (double)freeHdd/totalHdd) * 100);

                SwingUtilities.invokeLater(() -> {
                    lblIp.setText(routerIP); lblUptime.setText(r.get("uptime"));
                    
                    // Update Big Labels
                    lblCpuBig.setText(cpu + "%");
                    lblMemBig.setText((freeMem/1024/1024) + " MB");
                    lblHddBig.setText((freeHdd/1024/1024) + " MB");
                    
                    // Update Bars
                    barCpu.setValue(cpu); 
                    barMem.setValue(100 - memPercent); // Memakai free, bar logic terbalik
                    barHdd.setValue(100 - hddPercent);
                });
            }
            if(health != null && !health.isEmpty()) {
                Map<String, String> h = health.get(0);
                SwingUtilities.invokeLater(() -> {
                    if(h.containsKey("temperature")) lblTemp.setText(h.get("temperature") + "°C");
                    if(h.containsKey("voltage")) lblVoltage.setText(h.get("voltage") + "V");
                });
            }
        } catch (Exception e) {}
    }

    private void updateInterfaces() {
        try {
            List<Map<String, String>> list = con.execute("/interface/print");
            SwingUtilities.invokeLater(() -> {
                modelInterface.setRowCount(0);
                for (Map<String, String> r : list) {
                    modelInterface.addRow(new Object[]{
                        r.get("name"), r.get("type"), formatBytes(r.get("rx-byte")), formatBytes(r.get("tx-byte")), r.get("running").equals("true") ? "UP" : "DOWN"
                    });
                }
            });
        } catch (Exception e) {}
    }

    private void updateActiveUsers() {
        try {
            List<Map<String, String>> ppp = con.execute("/ppp/active/print");
            List<Map<String, String>> hot = con.execute("/ip/hotspot/active/print");
            SwingUtilities.invokeLater(() -> {
                modelPppoe.setRowCount(0);
                for(Map<String, String> r : ppp) modelPppoe.addRow(new Object[]{r.get("name"), r.get("service"), r.get("address"), r.get("uptime"), r.get("caller-id")});
                modelHotspot.setRowCount(0);
                for(Map<String, String> r : hot) modelHotspot.addRow(new Object[]{r.get("user"), r.get("address"), r.get("uptime"), r.get("mac-address")});
            });
        } catch (Exception e) {}
    }

    private void updateNetworkTab() {
        if(con==null) return;
        new Thread(() -> {
            try {
                List<Map<String, String>> dhcp = con.execute("/ip/dhcp-server/lease/print");
                List<Map<String, String>> arp = con.execute("/ip/arp/print");
                List<Map<String, String>> queue = con.execute("/queue/simple/print");
                SwingUtilities.invokeLater(() -> {
                    modelDhcp.setRowCount(0);
                    for(Map<String, String> r : dhcp) modelDhcp.addRow(new Object[]{r.get("address"), r.get("mac-address"), r.getOrDefault("host-name", ""), r.get("server"), r.get("status")});
                    modelArp.setRowCount(0);
                    for(Map<String, String> r : arp) modelArp.addRow(new Object[]{r.get("address"), r.get("mac-address"), r.get("interface"), "DC"}); 
                    modelQueue.setRowCount(0);
                    for(Map<String, String> r : queue) modelQueue.addRow(new Object[]{r.get("name"), r.get("target"), r.get("max-limit"), r.getOrDefault("packet-marks", "-")});
                });
            } catch(Exception e) {}
        }).start();
    }

    private void updateLogs() {
        if(con==null) return;
        new Thread(() -> {
            try {
                List<Map<String, String>> logs = con.execute("/log/print");
                int start = Math.max(0, logs.size() - 50);
                List<Map<String, String>> last50 = logs.subList(start, logs.size());
                SwingUtilities.invokeLater(() -> {
                    modelLog.setRowCount(0);
                    for (int i = last50.size() - 1; i >= 0; i--) {
                        Map<String, String> r = last50.get(i);
                        modelLog.addRow(new Object[]{r.get("time"), r.get("topics"), r.get("message")});
                    }
                });
            } catch(Exception e) {}
        }).start();
    }

    // --- FITUR PING YANG SUDAH DIPERBAIKI ---
    private void doPing() {
        if (con == null) {
            JOptionPane.showMessageDialog(this, "Router belum terkoneksi!");
            return;
        }
        String target = txtPingTarget.getText().trim();
        if (target.isEmpty()) return;

        txtPingResult.setText(""); // Reset hasil
        txtPingResult.append("Pinging " + target + "...\n");
        txtPingResult.append("--------------------------------------------------\n");

        new Thread(() -> {
            try {
                // FIXED: Menambahkan key 'address=' agar dikenali API Mikrotik
                String command = "/ping address=" + target + " count=4";
                
                List<Map<String, String>> res = con.execute(command);
                for(Map<String, String> r : res) {
                    SwingUtilities.invokeLater(() -> {
                        // Cek apakah ada field 'time' (berhasil) atau tidak (timeout)
                        if (r.containsKey("time")) {
                            String ip = r.getOrDefault("host", target);
                            String time = r.get("time");
                            String size = r.getOrDefault("size", "32");
                            String ttl = r.getOrDefault("ttl", "-");
                            txtPingResult.append("Reply from " + ip + ": bytes=" + size + " time=" + time + " TTL=" + ttl + "\n");
                        } else {
                            txtPingResult.append("Request timed out (Seq " + r.get("seq") + ")\n");
                        }
                    });
                }
                SwingUtilities.invokeLater(() -> txtPingResult.append("\nPing Finished.\n"));
            } catch(Exception e) { 
                SwingUtilities.invokeLater(() -> txtPingResult.append("Error: " + e.getMessage() + "\n")); 
            }
        }).start();
    }
    // ------------------------------------------

    private void kickUser(String type) {
        if(con==null) return;
        JTable table = type.equals("pppoe") ? tblPppoe : tblHotspot;
        int row = table.getSelectedRow();
        if(row == -1) { JOptionPane.showMessageDialog(this, "Pilih user dulu!"); return; }
        String name = (String) table.getValueAt(row, 0); 
        int confirm = JOptionPane.showConfirmDialog(this, "Kick user " + name + "?", "Kick", JOptionPane.YES_NO_OPTION);
        if(confirm != JOptionPane.YES_OPTION) return;
        new Thread(() -> {
            try {
                String cmdFind = type.equals("pppoe") ? "/ppp/active/print" : "/ip/hotspot/active/print";
                String cmdRemove = type.equals("pppoe") ? "/ppp/active/remove" : "/ip/hotspot/active/remove";
                List<Map<String, String>> users = con.execute(cmdFind + " where name=\"" + name + "\"");
                if(!users.isEmpty()) {
                    String id = users.get(0).get(".id");
                    con.execute(cmdRemove + " .id=" + id);
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Disconnected!"));
                }
            } catch(Exception e) {}
        }).start();
    }

    private void showSettingDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Konfigurasi Router", true);
        dialog.setSize(400, 300); dialog.setLocationRelativeTo(this);
        JPanel p = new JPanel(new GridLayout(5, 2, 10, 10)); p.setBorder(new EmptyBorder(20,20,20,20));
        JTextField tIp = new JTextField(routerIP); JTextField tPort = new JTextField(String.valueOf(routerPort)); JTextField tUser = new JTextField(routerUser); JPasswordField tPass = new JPasswordField(routerPass);
        p.add(new JLabel("IP Address:")); p.add(tIp); p.add(new JLabel("API Port:")); p.add(tPort);
        p.add(new JLabel("Username:")); p.add(tUser); p.add(new JLabel("Password:")); p.add(tPass);
        JButton btnSave = new JButton("Simpan"); styleTopButton(btnSave, new Color(23, 162, 184));
        btnSave.addActionListener(e -> {
            try {
                Connection c = connection.configDB();
                String sql = "INSERT INTO setting_mikrotik (id, ip_address, username, password, port) VALUES (1, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE ip_address=?, username=?, password=?, port=?";
                PreparedStatement pst = c.prepareStatement(sql);
                pst.setString(1, tIp.getText()); pst.setString(2, tUser.getText()); pst.setString(3, new String(tPass.getPassword())); pst.setInt(4, Integer.parseInt(tPort.getText()));
                pst.setString(5, tIp.getText()); pst.setString(6, tUser.getText()); pst.setString(7, new String(tPass.getPassword())); pst.setInt(8, Integer.parseInt(tPort.getText()));
                pst.execute(); loadConfigDB(); dialog.dispose();
            } catch(Exception ex) { JOptionPane.showMessageDialog(dialog, "Error: "+ex.getMessage()); }
        });
        dialog.add(p, BorderLayout.CENTER); dialog.add(btnSave, BorderLayout.SOUTH); dialog.setVisible(true);
    }

    private void loadConfigDB() {
        try {
            ResultSet rs = connection.configDB().createStatement().executeQuery("SELECT * FROM setting_mikrotik WHERE id=1");
            if(rs.next()) {
                routerIP = rs.getString("ip_address"); routerUser = rs.getString("username"); routerPass = rs.getString("password");
                routerPort = rs.getInt("port"); if (routerPort == 0) routerPort = 8728;
            }
        } catch (Exception e) {}
    }

    private String formatBytes(String val) {
        try {
            long b = Long.parseLong(val); if(b<1024) return b+" B";
            int e = (int) (Math.log(b) / Math.log(1024));
            return String.format("%.1f %sB", b / Math.pow(1024, e), "KMGTPE".charAt(e-1));
        } catch(Exception e) { return "0 B"; }
    }

    private void styleTopButton(JButton btn, Color bg) {
        btn.setBackground(bg); btn.setForeground(Color.WHITE); btn.setFocusPainted(false); btn.setFont(new Font("Segoe UI", Font.BOLD, 12)); btn.setPreferredSize(new Dimension(100, 35));
    }
    private void styleTable(JTable t) {
        t.setRowHeight(25); t.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
    }
    private JPanel createCard(String t, JLabel v, Color c) {
        JPanel p = new JPanel(new BorderLayout()); p.setBackground(c); p.setBorder(new EmptyBorder(10,10,10,10));
        JLabel lt = new JLabel(t); lt.setForeground(new Color(255,255,255,200)); lt.setFont(new Font("Segoe UI", Font.BOLD, 11));
        v.setForeground(Color.WHITE); v.setFont(new Font("Segoe UI", Font.BOLD, 16));
        p.add(lt, BorderLayout.NORTH); p.add(v, BorderLayout.CENTER);
        return p;
    }
    private TitledBorder createTitleBorder(String t) {
        return BorderFactory.createTitledBorder(null, t, TitledBorder.DEFAULT_JUSTIFICATION, TitledBorder.DEFAULT_POSITION, new Font("Segoe UI", Font.BOLD, 14));
    }
}