package billing;

import connectionDB.connection;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.sql.*;
import java.util.*;
import java.util.List;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

// IMPORT LIBRARY MAPS
import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.viewer.*;
import org.jxmapviewer.input.PanMouseInputListener;
import org.jxmapviewer.input.ZoomMouseWheelListenerCenter;
import org.jxmapviewer.painter.CompoundPainter;
import org.jxmapviewer.painter.Painter;

public class FormMaps extends JPanel {

    private JXMapViewer mapViewer;
    private int currentMapMode = 0; // 0=OSM (Jalan), 1=Satellite, 2=Dark
    private DefaultTileFactory tileOSM, tileSatellite, tileDark;

    // UI Components
    private JSplitPane splitPane;
    private JPanel inputPanel; // Panel Bawah
    private JTextField txtLat, txtLon; 
    private JComboBox<String> cmbTipe;
    private JComboBox<ItemCombo> cmbParent, cmbPelanggan;
    private JTextField txtNamaPerangkat; 
    private JPanel formContent; 
    private JButton btnMode, btnDark, btnFullscreen; 

    // Data Peta
    private Set<MyWaypoint> waypoints = new HashSet<>();
    private List<CableConnection> cables = new ArrayList<>();
    private Map<Integer, GeoPosition> mapPosisiInfra = new HashMap<>();
    
    // Status awal JSplitPane (untuk perbaikan tombol fullscreen)
    private double initialSplitWeight = 0.7;

    // Warna unik untuk setiap tipe perangkat
    private final Map<String, Color> colorMap = new HashMap<>();
    private final Map<String, Shape> shapeMap = new HashMap<>();

    public FormMaps() {
        System.setProperty("http.agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
        
        initColorAndShapeMap();
        initMap();
        initComponents();
        loadDataAndDraw(); 
    }

    private void initColorAndShapeMap() {
        // Inisialisasi warna unik untuk setiap tipe
        colorMap.put("SERVER", new Color(220, 20, 60)); // Crimson Red
        colorMap.put("ODP", new Color(30, 144, 255)); // Dodger Blue
        colorMap.put("POP", new Color(138, 43, 226)); // Blue Violet
        colorMap.put("SPLITTER", new Color(255, 140, 0)); // Dark Orange
        colorMap.put("HTB", new Color(0, 206, 209)); // Dark Turquoise
        colorMap.put("CLIENT", new Color(50, 205, 50)); // Lime Green
        
        // Inisialisasi bentuk untuk setiap tipe (menggunakan Rectangle dan Ellipse2D)
        shapeMap.put("SERVER", new Rectangle2D.Double(-10, -10, 20, 20));
        shapeMap.put("ODP", createDiamondShape());
        shapeMap.put("POP", new Ellipse2D.Double(-10, -10, 20, 20));
        shapeMap.put("SPLITTER", new Rectangle2D.Double(-8, -6, 16, 12));
        shapeMap.put("HTB", createTriangleShape());
        shapeMap.put("CLIENT", new Ellipse2D.Double(-6, -6, 12, 12));
    }

    // Method untuk membuat bentuk diamond
    private Shape createDiamondShape() {
        Polygon diamond = new Polygon();
        diamond.addPoint(0, -12);
        diamond.addPoint(12, 0);
        diamond.addPoint(0, 12);
        diamond.addPoint(-12, 0);
        return diamond;
    }

    // Method untuk membuat bentuk segitiga
    private Shape createTriangleShape() {
        Polygon triangle = new Polygon();
        triangle.addPoint(0, -10);
        triangle.addPoint(8, 8);
        triangle.addPoint(-8, 8);
        return triangle;
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        // --- 1. MAP VIEWER (ATAS) ---
        JPanel mapContainer = new JPanel(new BorderLayout());
        
        // Overlay Tombol Mode di Peta
        JPanel overlay = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        overlay.setOpaque(false);
        overlay.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Tombol Mode Gelap/Terang
        btnDark = new JButton("Dark Mode");
        btnDark.setBackground(new Color(50, 50, 50));
        btnDark.setForeground(Color.WHITE);
        btnDark.addActionListener(e -> toggleDarkMode());

        // Tombol Ganti Mode Peta (Jalan/Satelit)
        btnMode = new JButton("Mode: Jalan");
        btnMode.setBackground(Color.WHITE);
        btnMode.addActionListener(e -> toggleMapType());
        
        // Tombol Fullscreen / Mode Normal
        btnFullscreen = new JButton("Layar Penuh");
        btnFullscreen.setBackground(Color.WHITE);
        btnFullscreen.addActionListener(e -> toggleFullscreen());

        overlay.add(btnMode);
        overlay.add(btnDark);
        overlay.add(btnFullscreen);
        
        mapViewer.setLayout(new BorderLayout());
        mapViewer.add(overlay, BorderLayout.NORTH);
        mapContainer.add(mapViewer, BorderLayout.CENTER);

        // --- 2. INPUT KONTROL (BAWAH) ---
        inputPanel = createInputForm();
        inputPanel.setPreferredSize(new Dimension(0, 180));
        inputPanel.setBorder(new MatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY));

        // --- Split Pane Utama (Map Atas, Input Bawah) ---
        splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, mapContainer, inputPanel);
        splitPane.setResizeWeight(initialSplitWeight); 
        splitPane.setDividerSize(5); 

        add(splitPane, BorderLayout.CENTER);
        
        // Initial setup
        CardLayout cl = (CardLayout) formContent.getLayout();
        cl.show(formContent, "CLIENT");
        loadComboPelanggan();
    }
    
    // --- CREATE INPUT FORM (Panel Bawah) ---
    private JPanel createInputForm() {
        JPanel formWrapper = new JPanel(new BorderLayout());
        formWrapper.setBorder(new EmptyBorder(10, 10, 10, 10));
        formWrapper.setBackground(Color.WHITE);
        
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 5, 3, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL; 
        
        // --- Kolom 1 (Tipe & Parent) ---
        int y = 0;
        gbc.gridx = 0; gbc.weightx = 0.35;
        gbc.gridy = y++; form.add(new JLabel("Tipe Perangkat:"), gbc);
        String[] tipes = {"CLIENT (Pelanggan)", "ODP", "SERVER", "POP", "SPLITTER", "HTB CONVERTER"};
        cmbTipe = new JComboBox<>(tipes);
        cmbTipe.setPreferredSize(new Dimension(0, 30));
        gbc.gridy = y++; form.add(cmbTipe, gbc);
        
        gbc.gridy = y++; form.add(new JLabel("Sambung Ke (Induk):"), gbc);
        cmbParent = new JComboBox<>(); cmbParent.setPreferredSize(new Dimension(0, 30));
        gbc.gridy = y++; form.add(cmbParent, gbc);

        // --- Kolom 2 (Nama & Koordinat) ---
        y = 0;
        gbc.gridx = 1; gbc.weightx = 0.45;
        gbc.gridy = y++; form.add(new JLabel("Nama/Pilih Pelanggan:"), gbc);
        
        formContent = new JPanel(new CardLayout());
        formContent.setOpaque(false);
        txtNamaPerangkat = new JTextField(); txtNamaPerangkat.setPreferredSize(new Dimension(0, 30));
        cmbPelanggan = new JComboBox<>(); cmbPelanggan.setPreferredSize(new Dimension(0, 30));

        formContent.add(txtNamaPerangkat, "MANUAL"); 
        formContent.add(cmbPelanggan, "CLIENT");
        
        gbc.gridy = y++; form.add(formContent, gbc);

        gbc.gridy = y++; form.add(new JLabel("Koordinat (Lat/Lon):"), gbc);
        JPanel pCoord = new JPanel(new GridLayout(1, 2, 5, 0)); pCoord.setOpaque(false);
        txtLat = new JTextField(); txtLat.setEditable(false);
        txtLon = new JTextField(); txtLon.setEditable(false);
        pCoord.add(txtLat); pCoord.add(txtLon);
        gbc.gridy = y++; form.add(pCoord, gbc);

        // --- Kolom 3 (Tombol Simpan) ---
        y = 0;
        gbc.gridx = 2; gbc.weightx = 0.20;
        gbc.gridheight = 4; 
        JButton btnSimpan = new JButton("SIMPAN DATA");
        styleButton(btnSimpan, new Color(40, 167, 69));
        btnSimpan.addActionListener(e -> simpanData());
        gbc.gridy = 0; gbc.insets = new Insets(20, 5, 5, 5); 
        form.add(btnSimpan, gbc);
        
        formContentLogic();
        
        formWrapper.add(form, BorderLayout.CENTER);
        return formWrapper;
    }
    
    private void formContentLogic() {
        CardLayout cl = (CardLayout) formContent.getLayout();
        cmbTipe.addActionListener(e -> {
            String t = (String) cmbTipe.getSelectedItem();
            if(t.startsWith("CLIENT")) { 
                cl.show(formContent, "CLIENT"); 
                loadComboPelanggan();
                cmbParent.setEnabled(true); 
            } else { 
                cl.show(formContent, "MANUAL"); 
                cmbParent.setEnabled(!t.equals("SERVER"));
            }
        });
    }

    private void initMap() {
        // 1. TILE JALAN (OSM)
        TileFactoryInfo infoOSM = new TileFactoryInfo(1, 19, 19, 256, true, true, 
                "https://tile.openstreetmap.org", "x", "y", "z") {
            public String getTileUrl(int x, int y, int zoom) {
                int z = 19 - zoom;
                return this.baseURL + "/" + z + "/" + x + "/" + y + ".png";
            }
        };
        tileOSM = new DefaultTileFactory(infoOSM);

        // 2. TILE SATELIT (Google Satellite)
        TileFactoryInfo infoSat = new TileFactoryInfo(1, 20, 20, 256, true, true, 
                "https://mt1.google.com/vt/lyrs=s&x", "x", "y", "z") {
            public String getTileUrl(int x, int y, int zoom) {
                return this.baseURL + "=" + x + "&y=" + y + "&z=" + zoom;
            }
        };
        tileSatellite = new DefaultTileFactory(infoSat);
        
        // 3. TILE DARK MODE (CartoDB Dark Matter)
        TileFactoryInfo infoDark = new TileFactoryInfo(1, 19, 19, 256, true, true, 
                "https://tiles.basemaps.cartocdn.com/dark_all", "x", "y", "z") {
            public String getTileUrl(int x, int y, int zoom) {
                int z = 19 - zoom;
                return this.baseURL + "/" + z + "/" + x + "/" + y + ".png";
            }
        };
        tileDark = new DefaultTileFactory(infoDark);

        mapViewer = new JXMapViewer();
        mapViewer.setTileFactory(tileOSM); 
        mapViewer.setZoom(5);
        mapViewer.setAddressLocation(new GeoPosition(-7.645, 112.907)); 

        // Mouse Controller
        PanMouseInputListener mm = new PanMouseInputListener(mapViewer);
        mapViewer.addMouseListener(mm);
        mapViewer.addMouseMotionListener(mm);
        mapViewer.addMouseWheelListener(new ZoomMouseWheelListenerCenter(mapViewer));

        // EVENT KLIK PETA
        mapViewer.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    if (!checkMarkerClick(e.getPoint())) {
                        GeoPosition geo = mapViewer.convertPointToGeoPosition(e.getPoint());
                        txtLat.setText(String.valueOf(geo.getLatitude()));
                        txtLon.setText(String.valueOf(geo.getLongitude()));
                    }
                }
            }
        });
    }

    // --- KLIK MARKER (Pop-up Deskripsi) ---
    private boolean checkMarkerClick(Point p) {
        Rectangle rect = mapViewer.getViewportBounds();
        for (MyWaypoint wp : waypoints) {
            Point2D wpPoint = mapViewer.getTileFactory().geoToPixel(wp.getPosition(), mapViewer.getZoom());
            wpPoint.setLocation(wpPoint.getX() - rect.getX(), wpPoint.getY() - rect.getY());
            
            // Check if click is within marker bounds
            Shape shape = getShapeForType(wp.tipe);
            if (shape != null) {
                Shape translatedShape = AffineTransform.getTranslateInstance(wpPoint.getX(), wpPoint.getY()).createTransformedShape(shape);
                if (translatedShape.contains(p)) {
                    showInfoDialog(wp);
                    return true;
                }
            }
        }
        return false;
    }
    
    // --- POP-UP DESKRIPSI (Menggantikan Panel Detail Bawah) ---
    private void showInfoDialog(MyWaypoint wp) {
        JPanel p = new JPanel(new GridLayout(0, 1, 5, 5));
        String parentName = getParentName(wp.parentId);
        
        p.add(new JLabel("<html><h3>" + wp.nama + " (" + wp.tipe + ")</h3></html>"));
        p.add(new JLabel("Induk: " + parentName));
        p.add(new JLabel(String.format("Lat: %.6f, Lon: %.6f", wp.getPosition().getLatitude(), wp.getPosition().getLongitude())));

        // Detail Tambahan untuk Client
        if (wp.tipe.startsWith("CLIENT")) {
            Connection conn = null;
            try {
                conn = connection.configDB();
                ResultSet rs = conn.createStatement().executeQuery(
                    "SELECT p.alamat, pk.nama_paket " +
                    "FROM pelanggan p LEFT JOIN paket_internet pk ON p.id_paket = pk.id_paket " +
                    "WHERE p.id_pelanggan=" + wp.id
                );
                if(rs.next()) {
                    p.add(new JLabel("Alamat: " + rs.getString("alamat")));
                    String namaPaket = rs.getString("nama_paket");
                    p.add(new JLabel("Paket: " + (namaPaket != null ? namaPaket : "Tidak Diketahui")));
                }
            } catch(Exception e) { 
                p.add(new JLabel("Error loading client details."));
            } finally {
                try { if (conn != null) conn.close(); } catch (SQLException ex) {}
            }
        }

        String[] options = {"Tutup", "HAPUS TITIK"};
        int select = JOptionPane.showOptionDialog(this, p, "Deskripsi Titik", 
                JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, 
                null, options, options[0]);

        if (select == 1) { 
            hapusData(wp);
        }
    }
    
    // --- Helper untuk mendapatkan nama Parent (Induk) ---
    private String getParentName(int parentId) {
        if (parentId == 0) return "SERVER UTAMA";
        for (int i = 0; i < cmbParent.getItemCount(); i++) {
            ItemCombo item = cmbParent.getItemAt(i);
            if (item.id == parentId) {
                return item.text;
            }
        }
        return "ID Induk: " + parentId;
    }

    private void hapusData(MyWaypoint wp) {
        int confirm = JOptionPane.showConfirmDialog(this, "Yakin hapus data ini dari peta?", "Hapus", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            Connection conn = connection.configDB();
            if (wp.tipe.equals("CLIENT")) {
                conn.prepareStatement("UPDATE pelanggan SET latitude=0, longitude=0, parent_id=0 WHERE id_pelanggan=" + wp.id).execute();
            } else {
                conn.prepareStatement("DELETE FROM lokasi_jaringan WHERE id=" + wp.id).execute();
            }
            loadDataAndDraw();
            JOptionPane.showMessageDialog(this, "Terhapus.");
        } catch(Exception e) { 
            JOptionPane.showMessageDialog(this, "Gagal Hapus Data: " + e.getMessage());
        }
    }

    // --- RENDERER (GAMBAR) ---
    private void drawPainters() {
        // 1. Kabel
        Painter<JXMapViewer> cablePainter = new Painter<JXMapViewer>() {
            public void paint(Graphics2D g, JXMapViewer map, int w, int h) {
                g = (Graphics2D) g.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setStroke(new BasicStroke(2)); 
                Rectangle rect = map.getViewportBounds();

                for (CableConnection c : cables) {
                    Point2D p1 = map.getTileFactory().geoToPixel(c.start, map.getZoom());
                    Point2D p2 = map.getTileFactory().geoToPixel(c.end, map.getZoom());
                    g.setColor(c.color);
                    g.drawLine((int)(p1.getX()-rect.getX()), (int)(p1.getY()-rect.getY()), 
                               (int)(p2.getX()-rect.getX()), (int)(p2.getY()-rect.getY()));
                }
                g.dispose();
            }
        };

        // 2. Waypoint (Bentuk dan Warna Unik) - menggunakan CustomWaypointPainter
        CustomWaypointPainter<MyWaypoint> wpPainter = new CustomWaypointPainter<>();
        wpPainter.setWaypoints(waypoints);
        wpPainter.setRenderer(new CustomWaypointRenderer<MyWaypoint>() {
            public void paintWaypoint(Graphics2D g, JXMapViewer map, MyWaypoint wp) {
                g = (Graphics2D) g.create();
                Point2D p = map.getTileFactory().geoToPixel(wp.getPosition(), map.getZoom());
                Rectangle rect = map.getViewportBounds();
                int x = (int)(p.getX()-rect.getX());
                int y = (int)(p.getY()-rect.getY());

                // Dapatkan warna dan bentuk berdasarkan tipe
                String cleanType = wp.tipe.split(" ")[0]; // Untuk "HTB CONVERTER" -> "HTB"
                Color color = colorMap.getOrDefault(cleanType, Color.GRAY);
                Shape shape = getShapeForType(cleanType);

                if (shape != null) {
                    // Buat transformasi untuk memposisikan bentuk
                    AffineTransform transform = new AffineTransform();
                    transform.translate(x, y);
                    
                    // Gambar bentuk dengan warna
                    Shape translatedShape = transform.createTransformedShape(shape);
                    g.setColor(color);
                    g.fill(translatedShape);
                    
                    // Border putih
                    g.setColor(Color.WHITE);
                    g.setStroke(new BasicStroke(2));
                    g.draw(translatedShape);
                }

                // Label Nama
                Color textColor = (currentMapMode == 2) ? Color.WHITE : Color.BLACK;
                g.setFont(new Font("SansSerif", Font.BOLD, 11));
                
                // Background label
                Color bgColor = (currentMapMode == 2) ? new Color(0, 0, 0, 180) : new Color(255, 255, 255, 180);
                g.setColor(bgColor);
                g.fillRect(x+15, y-5, wp.nama.length()*7 + 6, 16);
                
                // Teks Label
                g.setColor(textColor);
                g.drawString(wp.nama, x+18, y+7);
                
                g.dispose();
            }
        });

        CompoundPainter<JXMapViewer> cp = new CompoundPainter<>(Arrays.asList(cablePainter, wpPainter));
        mapViewer.setOverlayPainter(cp);
        mapViewer.repaint();
    }

    // Helper method untuk mendapatkan bentuk berdasarkan tipe
    private Shape getShapeForType(String type) {
        String cleanType = type.split(" ")[0]; // Untuk handle "HTB CONVERTER"
        return shapeMap.get(cleanType);
    }

    // --- LOAD DATA ---
    private void loadDataAndDraw() {
        waypoints.clear(); cables.clear(); mapPosisiInfra.clear();
        cmbParent.removeAllItems(); cmbParent.addItem(new ItemCombo(0, "-- Tidak Ada / SERVER UTAMA --"));

        Connection conn = null;
        Statement st = null;
        try {
            conn = connection.configDB();
            st = conn.createStatement();
            
            // 1. Load Infrastruktur
            ResultSet rs = st.executeQuery("SELECT * FROM lokasi_jaringan");
            while(rs.next()) {
                int id = rs.getInt("id");
                int pid = rs.getInt("parent_id"); 
                GeoPosition pos = new GeoPosition(rs.getDouble("latitude"), rs.getDouble("longitude"));
                mapPosisiInfra.put(id, pos);
                waypoints.add(new MyWaypoint(id, rs.getString("nama_lokasi"), rs.getString("tipe"), pos, pid)); 
                cmbParent.addItem(new ItemCombo(id, rs.getString("nama_lokasi") + " (" + rs.getString("tipe") + ")"));
                
                // Kabel Infra
                if(pid > 0 && mapPosisiInfra.containsKey(pid))
                    cables.add(new CableConnection(pos, mapPosisiInfra.get(pid), Color.ORANGE));
            }

            // 2. Load Client
            ResultSet rsC = st.executeQuery("SELECT id_pelanggan, nama_lengkap, latitude, longitude, parent_id FROM pelanggan WHERE latitude!=0");
            while(rsC.next()) {
                int pid = rsC.getInt("parent_id"); 
                GeoPosition pos = new GeoPosition(rsC.getDouble("latitude"), rsC.getDouble("longitude"));
                waypoints.add(new MyWaypoint(rsC.getInt("id_pelanggan"), rsC.getString("nama_lengkap"), "CLIENT", pos, pid)); 
                
                if(pid > 0 && mapPosisiInfra.containsKey(pid))
                    cables.add(new CableConnection(pos, mapPosisiInfra.get(pid), Color.GREEN));
            }
            drawPainters();
        } catch(Exception e) { 
            JOptionPane.showMessageDialog(this, "ERROR DATABASE SAAT LOAD DATA PETA: " + e.getMessage(), "Eror Fatal", JOptionPane.ERROR_MESSAGE);
        } finally {
            try { if (st != null) st.close(); } catch (SQLException ex) {}
            try { if (conn != null) conn.close(); } catch (SQLException ex) {}
        }
    }

    private void simpanData() {
        if(txtLat.getText().isEmpty()) { JOptionPane.showMessageDialog(this, "Klik peta dulu!"); return; }
        String tipe = (String) cmbTipe.getSelectedItem();
        ItemCombo parent = (ItemCombo) cmbParent.getSelectedItem();
        
        if (parent == null && !tipe.equals("SERVER")) {
            JOptionPane.showMessageDialog(this, "Sambungan Induk tidak boleh kosong!", "Input Salah", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int pid = (parent!=null) ? parent.id : 0;
        double lat = Double.parseDouble(txtLat.getText());
        double lon = Double.parseDouble(txtLon.getText());
        Connection conn = null;

        try {
            conn = connection.configDB();
            if(tipe.startsWith("CLIENT")) {
                ItemCombo cl = (ItemCombo) cmbPelanggan.getSelectedItem();
                
                if (cl == null) {
                    JOptionPane.showMessageDialog(this, "Pilih data pelanggan dulu!", "Input Salah", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                
                String sql = "UPDATE pelanggan SET latitude=?, longitude=?, parent_id=? WHERE id_pelanggan=?";
                PreparedStatement pst = conn.prepareStatement(sql);
                pst.setDouble(1, lat); pst.setDouble(2, lon); pst.setInt(3, pid); pst.setInt(4, cl.id);
                pst.execute();
                
            } else {
                
                if (txtNamaPerangkat.getText().trim().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Nama Perangkat tidak boleh kosong!", "Input Salah", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                
                String cleanTipe = tipe.split(" ")[0];
                String sql = "INSERT INTO lokasi_jaringan (nama_lokasi, tipe, latitude, longitude, parent_id) VALUES (?,?,?,?,?)";
                PreparedStatement pst = conn.prepareStatement(sql);
                pst.setString(1, txtNamaPerangkat.getText()); pst.setString(2, cleanTipe);
                pst.setDouble(3, lat); pst.setDouble(4, lon); pst.setInt(5, pid);
                pst.execute();
            }
            resetForm(); loadDataAndDraw(); JOptionPane.showMessageDialog(this, "Berhasil disimpan!");
        } catch(Exception e) { 
            JOptionPane.showMessageDialog(this, "Gagal Simpan Data: " + e.getMessage());
        } finally {
            try { if (conn != null) conn.close(); } catch (SQLException ex) {}
        }
    }

    // --- HELPERS ---
    
    // Mode Gelap/Terang
    private void toggleDarkMode() {
        if (currentMapMode == 2) {
            currentMapMode = 0; 
            mapViewer.setTileFactory(tileOSM);
            btnDark.setText("Dark Mode");
            btnMode.setText("Mode: Jalan");
        } else {
            currentMapMode = 2; 
            mapViewer.setTileFactory(tileDark);
            btnDark.setText("Light Mode");
            btnMode.setText("Mode: Gelap");
        }
        drawPainters();
        mapViewer.repaint();
    }
    
    // Mode Peta (Jalan/Satelit)
    private void toggleMapType() {
        if (currentMapMode == 0) {
            currentMapMode = 1; 
            mapViewer.setTileFactory(tileSatellite);
            btnMode.setText("Mode: Satelit");
            btnDark.setText("Dark Mode");
        } else if (currentMapMode == 1) {
            currentMapMode = 0; 
            mapViewer.setTileFactory(tileOSM);
            btnMode.setText("Mode: Jalan");
            btnDark.setText("Dark Mode");
        } else if (currentMapMode == 2) {
            mapViewer.setTileFactory(tileSatellite);
            currentMapMode = 1;
            btnMode.setText("Mode: Satelit");
            btnDark.setText("Dark Mode");
        }
        drawPainters();
        mapViewer.repaint();
    }
    
    // Fix: Tombol Fullscreen/Mode Normal
    private void toggleFullscreen() {
        int currentDividerLocation = splitPane.getDividerLocation();
        
        if (currentDividerLocation > (splitPane.getHeight() - 50)) {
            int normalLocation = (int) (splitPane.getHeight() * initialSplitWeight);
            splitPane.setDividerLocation(normalLocation); 
            splitPane.setDividerSize(5);
            btnFullscreen.setText("Layar Penuh");
            inputPanel.setVisible(true);
        } else {
            splitPane.setDividerLocation(1.0); 
            splitPane.setDividerSize(0);
            btnFullscreen.setText("Mode Normal");
            inputPanel.setVisible(false);
        }
    }
    
    private void loadComboPelanggan() {
        cmbPelanggan.removeAllItems();
        Connection conn = null;
        try {
            conn = connection.configDB();
            ResultSet rs = conn.createStatement().executeQuery("SELECT id_pelanggan, nama_lengkap FROM pelanggan WHERE latitude = 0 ORDER BY nama_lengkap ASC");
            while(rs.next()) cmbPelanggan.addItem(new ItemCombo(rs.getInt("id_pelanggan"), rs.getString("nama_lengkap")));
        } catch(Exception e){} 
        finally {
            try { if (conn != null) conn.close(); } catch (SQLException ex) {}
        }
    }
    
    private void resetForm() { 
        txtNamaPerangkat.setText(""); 
        txtLat.setText(""); 
        txtLon.setText(""); 
        cmbTipe.setSelectedIndex(0); 
        if (cmbParent.getItemCount() > 0) cmbParent.setSelectedIndex(0); 
    }
    
    private void styleButton(JButton btn, Color bg) { btn.setBackground(bg); btn.setForeground(Color.WHITE); btn.setFont(new Font("Segoe UI", Font.BOLD, 12)); btn.setPreferredSize(new Dimension(0, 30)); }

    // ==================== CUSTOM CLASSES ====================
    
    // Custom Waypoint Painter untuk menghindari dependency
    private static class CustomWaypointPainter<S extends Waypoint> implements Painter<JXMapViewer> {
        private Set<S> waypoints;
        private CustomWaypointRenderer<? super S> renderer;
        
        public void setWaypoints(Set<? extends S> waypoints) {
            this.waypoints = (Set<S>) waypoints;
        }
        
        public void setRenderer(CustomWaypointRenderer<? super S> r) {
            this.renderer = r;
        }
        
        @Override
        public void paint(Graphics2D g, JXMapViewer map, int width, int height) {
            if (waypoints == null || renderer == null) {
                return;
            }
            
            for (S waypoint : waypoints) {
                renderer.paintWaypoint(g, map, waypoint);
            }
        }
    }
    
    // Custom Waypoint Renderer interface
    private interface CustomWaypointRenderer<T extends Waypoint> {
        void paintWaypoint(Graphics2D g, JXMapViewer map, T waypoint);
    }

    // Classes lainnya
    private static class MyWaypoint extends DefaultWaypoint {
        int id; String nama, tipe; int parentId; 
        public MyWaypoint(int id, String n, String t, GeoPosition c, int pid) { 
            super(c); 
            this.id=id; 
            nama=n; 
            tipe=t; 
            this.parentId = pid;
        }
    }
    
    private static class CableConnection {
        GeoPosition start, end; Color color;
        public CableConnection(GeoPosition s, GeoPosition e, Color c) { start=s; end=e; color=c; }
    }
    
    private static class ItemCombo {
        int id; String text;
        public ItemCombo(int id, String text) { this.id=id; this.text=text; }
        @Override public String toString() { return text; }
    }
}