package com.sportfield.database;
import java.nio.file.*;
import java.sql.*;
import java.util.Properties;

/** MySQL JDBC. Folder lokal hanya menyimpan konfigurasi dan foto. */
public final class Database {
    private final Path directory;
    private final String url, username, password;
    public Database(Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
        Properties p = new Properties();
        Path config = this.directory.resolve("mysql.properties");
        if (Files.exists(config)) try (var in = Files.newInputStream(config)) { p.load(in); }
        catch (java.io.IOException e) { throw new IllegalStateException("Konfigurasi MySQL tidak dapat dibaca.", e); }
        url = System.getProperty("sportfield.jdbc.url", p.getProperty("db.url", "jdbc:mysql://127.0.0.1:3306/sportfield_booking_v2?connectionTimeZone=LOCAL&connectTimeout=5000&socketTimeout=15000"));
        username = System.getProperty("sportfield.jdbc.user", p.getProperty("db.username", "root"));
        password = System.getProperty("sportfield.jdbc.password", p.getProperty("db.password", ""));
    }
    public Path directory() { return directory; }
    public Connection connect() throws SQLException { return DriverManager.getConnection(url, username, password); }
    @FunctionalInterface public interface SqlWork<T> { T execute(Connection c) throws SQLException; }
    public <T> T read(SqlWork<T> work) {
        try (Connection c = connect()) { return work.execute(c); }
        catch (SQLException e) { throw failure(e); }
    }
    /** Satu baris mutex InnoDB menserialkan perubahan lintas instance aplikasi.
     * Sederhana untuk aplikasi akademik; cek slot dan insert berada dalam transaksi yang sama. */
    public <T> T transaction(SqlWork<T> work) {
        try (Connection c = connect()) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try {
                try (Statement s = c.createStatement(); ResultSet ignored = s.executeQuery("SELECT id FROM app_lock WHERE id=1 FOR UPDATE")) { ignored.next(); }
                T result = work.execute(c); c.commit(); return result;
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        } catch (SQLException e) { throw failure(e); }
    }
    private IllegalStateException failure(SQLException e) {
        return new IllegalStateException("Operasi MySQL gagal. Periksa server dan data/mysql.properties. " + e.getMessage(), e);
    }
    public void initialize() {
        try { Files.createDirectories(directory); }
        catch (java.io.IOException e) { throw new IllegalStateException("Folder data tidak dapat dibuat.", e); }
        read(c -> {
            try (var in = Database.class.getResourceAsStream("/database/schema.sql")) {
                if (in == null) throw new IllegalStateException("Schema MySQL tidak ditemukan.");
                String sql = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                try (Statement s = c.createStatement()) {
                    for (String ddl : sql.split(";")) if (!ddl.isBlank()) s.executeUpdate(ddl);
                }
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            return null;
        });
    }
}
