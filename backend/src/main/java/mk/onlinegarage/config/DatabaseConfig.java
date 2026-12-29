package mk.onlinegarage.config;

import com.zaxxer.hikari.HikariDataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.*;

@Configuration
public class DatabaseConfig {
    @Bean @ConfigurationProperties("spring.datasource.hikari")
    HikariDataSource dataSource(AppProperties app) {
        URI uri = URI.create(app.databaseUrl().trim());
        String[] login = uri.getRawUserInfo().split(":", 2);
        var ds = new HikariDataSource();
        ds.setJdbcUrl("jdbc:postgresql://" + uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "") + uri.getPath()
                + (String.valueOf(uri.getQuery()).contains("sslmode=require") ? "?sslmode=require" : ""));
        ds.setUsername(decode(login[0]));
        ds.setPassword(login.length > 1 ? decode(login[1]) : "");
        return ds;
    }

    private static String decode(String s) { return URLDecoder.decode(s.replace("+", "%2B"), StandardCharsets.UTF_8); }
}
