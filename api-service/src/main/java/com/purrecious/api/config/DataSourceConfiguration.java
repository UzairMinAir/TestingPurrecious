package com.purrecious.api.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@Configuration
public class DataSourceConfiguration {
    @Bean
    HikariDataSource dataSource(Environment environment) {
        String databaseUrl = firstNonBlank(
            environment.getProperty("JDBC_DATABASE_URL"),
            environment.getProperty("DB_URL"),
            environment.getProperty("DATABASE_URL")
        );
        String username = environment.getProperty("DB_USER");
        String password = environment.getProperty("DB_PASS");
        String jdbcUrl;

        if (databaseUrl == null) {
            jdbcUrl = "jdbc:postgresql://localhost:5432/pet_booking_db?stringtype=unspecified";
            username = firstNonBlank(username, "postgres");
            password = firstNonBlank(password, "");
        } else if (databaseUrl.startsWith("jdbc:postgresql:")) {
            jdbcUrl = databaseUrl;
            username = firstNonBlank(username, "");
            password = firstNonBlank(password, "");
        } else {
            URI uri = URI.create(databaseUrl);
            if (!"postgres".equals(uri.getScheme()) && !"postgresql".equals(uri.getScheme())) {
                throw new IllegalArgumentException("DATABASE_URL must be a PostgreSQL connection URL.");
            }
            String[] credentials = uri.getRawUserInfo() == null
                ? new String[]{"", ""}
                : uri.getRawUserInfo().split(":", 2);
            username = firstNonBlank(username, decode(credentials[0]));
            password = firstNonBlank(password, credentials.length > 1 ? decode(credentials[1]) : "");
            jdbcUrl = "jdbc:postgresql://" + uri.getHost() + ":" +
                (uri.getPort() > 0 ? uri.getPort() : 5432) + uri.getRawPath() +
                "?sslmode=require&stringtype=unspecified";
        }

        HikariDataSource source = new HikariDataSource();
        source.setJdbcUrl(jdbcUrl);
        source.setUsername(username);
        source.setPassword(password);
        source.setDriverClassName("org.postgresql.Driver");
        source.setMaximumPoolSize(Integer.parseInt(environment.getProperty("DB_POOL_SIZE", "5")));
        source.setMinimumIdle(1);
        source.setConnectionTimeout(30000);
        source.setMaxLifetime(300000);
        source.setConnectionInitSql("SET TIME ZONE 'Asia/Kuala_Lumpur'");
        return source;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }

    private static String decode(String value) {
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }
}
