package com.purrecious.util;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

/** Tiny JDBC helper. Rows come back as Map<columnName, value> so JSPs can read ${row.petName}. */
public final class Db {
    private static final String URL, USER, PASS;

    static {
        String env = firstNonEmpty(System.getenv("JAWSDB_URL"), System.getenv("CLEARDB_DATABASE_URL"), System.getenv("DATABASE_URL"));
        String opts = "?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8&connectionTimeZone=LOCAL";
        if (env != null) {                      // Heroku: mysql://user:pass@host:port/dbname
            java.net.URI u = java.net.URI.create(env);
            String[] ui = u.getUserInfo().split(":", 2);
            URL = "jdbc:mysql://" + u.getHost() + ":" + (u.getPort() > 0 ? u.getPort() : 3306) + u.getPath() + opts;
            USER = ui[0];
            PASS = ui.length > 1 ? ui[1] : "";
        } else {                                // Local (Eclipse / XAMPP / MySQL): override with env vars if needed
            URL = firstNonEmpty(System.getenv("DB_URL"), "jdbc:mysql://localhost:3306/pet_booking_db" + opts);
            USER = firstNonEmpty(System.getenv("DB_USER"), "root");
            PASS = firstNonEmpty(System.getenv("DB_PASS"), "");     // <-- change if your MySQL root has a password
        }
    }

    public static class DbException extends RuntimeException {
        public DbException(Throwable t) { super(t); }
    }

    private Db() {}

    private static String firstNonEmpty(String... v) {
        for (String s : v) if (s != null && !s.isEmpty()) return s;
        return null;
    }

    public static Connection get() {
        try {
            Connection c = DriverManager.getConnection(URL, USER, PASS);
            try (Statement s = c.createStatement()) { s.execute("SET time_zone = '+08:00'"); }   // Malaysia time
            return c;
        } catch (SQLException e) { throw new DbException(e); }
    }

    private static PreparedStatement prep(Connection c, String sql, Object[] p, boolean keys) throws SQLException {
        PreparedStatement ps = keys ? c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS) : c.prepareStatement(sql);
        for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
        return ps;
    }

    // ---- queries on an existing connection (use these inside transactions) ----
    public static List<Map<String, Object>> all(Connection c, String sql, Object... p) {
        try (PreparedStatement ps = prep(c, sql, p, false); ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData md = rs.getMetaData();
            List<Map<String, Object>> rows = new ArrayList<>();
            while (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                for (int i = 1; i <= md.getColumnCount(); i++) {
                    Object v;
                    switch (md.getColumnType(i)) {
                        case Types.TIMESTAMP: v = rs.getTimestamp(i); break;
                        case Types.DATE:      v = rs.getDate(i); break;
                        case Types.TIME:      v = rs.getTime(i); break;
                        default:              v = rs.getObject(i);
                    }
                    m.put(md.getColumnLabel(i), v);
                }
                rows.add(m);
            }
            return rows;
        } catch (SQLException e) { throw new DbException(e); }
    }

    public static Map<String, Object> one(Connection c, String sql, Object... p) {
        List<Map<String, Object>> r = all(c, sql, p);
        return r.isEmpty() ? null : r.get(0);
    }

    public static int update(Connection c, String sql, Object... p) {
        try (PreparedStatement ps = prep(c, sql, p, false)) { return ps.executeUpdate(); }
        catch (SQLException e) { throw new DbException(e); }
    }

    public static long insert(Connection c, String sql, Object... p) {
        try (PreparedStatement ps = prep(c, sql, p, true)) {
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { return k.next() ? k.getLong(1) : 0; }
        } catch (SQLException e) { throw new DbException(e); }
    }

    // ---- one-shot versions (open + close their own connection) ----
    public static List<Map<String, Object>> all(String sql, Object... p) { try (Connection c = get()) { return all(c, sql, p); } catch (SQLException e) { throw new DbException(e); } }
    public static Map<String, Object> one(String sql, Object... p) { try (Connection c = get()) { return one(c, sql, p); } catch (SQLException e) { throw new DbException(e); } }
    public static int update(String sql, Object... p) { try (Connection c = get()) { return update(c, sql, p); } catch (SQLException e) { throw new DbException(e); } }
    public static long insert(String sql, Object... p) { try (Connection c = get()) { return insert(c, sql, p); } catch (SQLException e) { throw new DbException(e); } }

    /** First column of first row (0 if none). */
    public static Object val(String sql, Object... p) {
        Map<String, Object> r = one(sql, p);
        if (r == null) return 0L;
        Object v = r.values().iterator().next();
        return v == null ? 0L : v;
    }
    public static long count(String sql, Object... p) { return ((Number) val(sql, p)).longValue(); }
    public static BigDecimal sum(String sql, Object... p) { return new BigDecimal(val(sql, p).toString()); }
}
