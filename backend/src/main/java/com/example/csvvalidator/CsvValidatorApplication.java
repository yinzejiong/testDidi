package com.example.csvvalidator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.csvvalidator.mapper")
public class CsvValidatorApplication {

    public static void main(String[] args) throws IOException {
        ensureDatabaseDirectory();
        SpringApplication.run(CsvValidatorApplication.class, args);
    }

    /**
     * SQLite only creates the database file when its parent directory already exists.
     * Create the default data directory before the DataSource is initialized.
     */
    private static void ensureDatabaseDirectory() throws IOException {
        String dbPath = System.getenv().getOrDefault("CSV_VALIDATOR_DB", "data/csv-validator.db");
        if (dbPath.isBlank() || ":memory:".equals(dbPath) || dbPath.startsWith("file:")) {
            return;
        }
        Path parent = Paths.get(dbPath).toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }
}
