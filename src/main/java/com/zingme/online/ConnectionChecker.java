package com.zingme.online;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;
import java.sql.Connection;

@Component
public class ConnectionChecker implements CommandLineRunner {

    private final DataSource dataSource;

    public ConnectionChecker(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(String... args) {
        try (Connection conn = dataSource.getConnection()) {
            System.out.println("MySQL: CONNECTED");
        } catch (Exception e) {
            System.out.println("MySQL: FAILED - " + e.getMessage());
        }
    }
}