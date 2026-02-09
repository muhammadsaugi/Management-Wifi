package connectionDB;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.swing.JOptionPane;

public class connection {
    
    private static Connection mysqlkonek;
    
    public static Connection configDB() throws SQLException {
        try {
            // 1. Definisikan URL Database
            // Format: jdbc:mysql://localhost:3306/NAMA_DATABASE_KAMU
            String url = "jdbc:mysql://localhost:3306/db_billing"; 
            
            // 2. User & Password Default XAMPP
            String user = "root"; 
            String pass = "password"; 
            
            // 3. Registrasi Driver
            DriverManager.registerDriver(new com.mysql.cj.jdbc.Driver());
            
            // 4. Lakukan Koneksi
            mysqlkonek = DriverManager.getConnection(url, user, pass);
            
            // Hapus baris ini nanti kalau aplikasi sudah jadi, ini cuma buat cek
            System.out.println("Koneksi ke Database BERHASIL!"); 
            
        } catch (SQLException e) {
            // Jika gagal, tampilkan pesan error
            System.err.println("Koneksi ke Database GAGAL! " + e.getMessage());
            JOptionPane.showMessageDialog(null, "Gagal Koneksi ke Database:\n" + e.getMessage());
        }
        
        return mysqlkonek;
    }
    
    // Main method untuk mengetes koneksi langsung (Klik Kanan -> Run File)
    public static void main(String[] args) {
        try {
            configDB();
        } catch (SQLException ex) {
            System.out.println("Error test koneksi");
        }
    }
}