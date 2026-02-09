/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package billing;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;
import javax.swing.border.AbstractBorder;

/**
 * Class ini berisi "Resep" Tampilan UI agar seragam di semua halaman.
 * Author: Admin
 */
public class UIHelper {

    // --- 1. PALET WARNA (Ganti warna di sini, berubah di semua aplikasi) ---
    public static final Color COLOR_PRIMARY   = new Color(23, 162, 184); // Biru Tosca (Tombol Utama)
    public static final Color COLOR_DANGER    = new Color(220, 53, 69);  // Merah (Tombol Hapus/Logout)
    public static final Color COLOR_SUCCESS   = new Color(40, 167, 69);  // Hijau (Tombol Simpan)
    public static final Color COLOR_BG_DARK   = new Color(33, 37, 41);   // Background Sidebar/Dark
    public static final Color COLOR_OUTLINE   = new Color(200, 200, 200);// Warna Garis Pinggir

    // --- 2. FONT CUSTOM ---
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 24);
    public static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);

    // --- 3. METHOD MEMBUAT TOMBOL MELENGKUNG (ROUNDED BUTTON) ---
    public static JButton createRoundedButton(String text, Color baseColor) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Efek saat ditekan atau di-hover
                if (getModel().isPressed()) {
                    g2.setColor(baseColor.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(baseColor.brighter());
                } else {
                    g2.setColor(baseColor);
                }

                // Gambar kotak melengkung (Radius 12)
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose();

                super.paintComponent(g);
            }
        };

        // Styling dasar tombol
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(150, 40)); // Ukuran default

        return button;
    }

    // --- 4. METHOD MEMBUAT TEXTFIELD MELENGKUNG ---
    public static JTextField createRoundedTextField() {
        JTextField field = new JTextField(20);
        field.setFont(FONT_REGULAR);
        field.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(10, COLOR_OUTLINE), // Radius 10
            BorderFactory.createEmptyBorder(5, 10, 5, 10) // Padding text
        ));
        return field;
    }
    
    // --- 5. METHOD MEMBUAT PASSWORD FIELD MELENGKUNG ---
    public static JPasswordField createRoundedPasswordField() {
        JPasswordField field = new JPasswordField(20);
        field.setFont(FONT_REGULAR);
        field.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(10, COLOR_OUTLINE),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        return field;
    }

    // --- 6. INNER CLASS: LOGIKA GARIS PINGGIR MELENGKUNG ---
    // (Static agar bisa dipanggil UIHelper.RoundedBorder)
    public static class RoundedBorder extends AbstractBorder {
        private int radius;
        private Color color;

        public RoundedBorder(int radius, Color color) {
            this.radius = radius;
            this.color = color;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1)); // Ketebalan garis
            g2.draw(new RoundRectangle2D.Float(x, y, width - 1, height - 1, radius, radius));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(this.radius + 1, this.radius + 1, this.radius + 2, this.radius);
        }
    }
}