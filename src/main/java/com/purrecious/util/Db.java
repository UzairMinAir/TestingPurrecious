package com.purrecious.util;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

/** Tiny JDBC helper for PostgreSQL. */
public final class Db {
    private static final String URL, USER, PASS;

    static {
        String env = firstNonEmpty(System.getenv("DATABASE_URL"), System.getenv("DB_URL"));
        String opts = "sslmode=require&stringtype=unspecified";
        if (env != null && env.startsWith("jdbc:postgresql:")) {
            URL = env;
            USER = firstNonEmpty(System.getenv("DB_USER"), "");
            PASS = firstNonEmpty(System.getenv("DB_PASS"), "");
        } else if (env != null) {
            java.net.URI u = java.net.URI.create(env);
            String userInfo = u.getUserInfo();
            if (userInfo == null || !("postgres".equals(u.getScheme()) || "postgresql".equals(u.getScheme()))) {
                throw new IllegalArgumentException("DATABASE_URL must be a PostgreSQL connection URL.");
            }
            String[] ui = userInfo.split(":", 2);
            URL = "jdbc:postgresql://" + u.getHost() + ":" + (u.getPort() > 0 ? u.getPort() : 5432) + u.getPath() + "?" + opts;
            USER = ui[0];
            PASS = ui.length > 1 ? ui[1] : "";
        } else {
            URL = "jdbc:postgresql://localhost:5432/pet_booking_db?stringtype=unspecified";
            USER = firstNonEmpty(System.getenv("DB_USER"), "postgres");
            PASS = firstNonEmpty(System.getenv("DB_PASS"), "");
        }
    }

    public static class DbException extends RuntimeException {
        public DbException(Throwable t) { super(t); }
    }

    private static final class Row extends LinkedHashMap<String, Object> {
        private static final long serialVersionUID = 1L;
        private static Object lc(Object k) { return k instanceof String ? ((String) k).toLowerCase(Locale.ROOT) : k; }
        @Override public Object put(String k, Object v) { return super.put(k.toLowerCase(Locale.ROOT), v); }
        @Override public Object get(Object k) { return super.get(lc(k)); }
        @Override public boolean containsKey(Object k) { return super.containsKey(lc(k)); }
        @Override public Object getOrDefault(Object k, Object d) { return super.getOrDefault(lc(k), d); }
    }

    private Db() {}

    private static String firstNonEmpty(String... v) {
        for (String s : v) if (s != null && !s.isEmpty()) return s;
        return null;
    }

    public static Connection get() {
        try {
            Connection c = DriverManager.getConnection(URL, USER, PASS);
            try (Statement s = c.createStatement()) { s.execute("SET TIME ZONE 'Asia/Kuala_Lumpur'"); }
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
                Map<String, Object> m = new Row();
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
