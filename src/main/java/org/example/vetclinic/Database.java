package org.example.vetclinic;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceConfiguration;
import jakarta.persistence.PersistenceUnitTransactionType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Ger anslutningar mot MySQL-databasen i Docker, både via JPA (EntityManager)
 * och via ren JDBC (Connection).
 * Anslutningsuppgifter läses från miljövariabler eller filen .env i projektroten
 * (DB_URL, DB_USER, DB_PASSWORD), så att lösenord aldrig hamnar i git.
 */
public final class Database {

    // Skapas först när JPA används (lazy), så att JDBC-klasser inte startar Hibernate i onödan
    private static EntityManagerFactory emf;

    private Database() {
    }

    public static synchronized EntityManager createEntityManager() {
        if (emf == null) {
            emf = createFactory();
        }
        return emf.createEntityManager();
    }

    public static synchronized void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }

    /**
     * Startar JPA med PersistenceConfiguration (Jakarta Persistence 3.2) i stället för persistence.xml.
     * All konfiguration står här i koden.
     */
    private static EntityManagerFactory createFactory() {
        Map<String, String> env = loadDotEnv();
        return new PersistenceConfiguration("vetclinic")                              // persistence unit
                .provider("org.hibernate.jpa.HibernatePersistenceProvider")           // Hibernate gör jobbet
                .transactionType(PersistenceUnitTransactionType.RESOURCE_LOCAL)       // vi sköter transaktioner själva
                .managedClass(Pet.class)                                              // entiteterna
                .property(PersistenceConfiguration.JDBC_DRIVER, "com.mysql.cj.jdbc.Driver")
                .property(PersistenceConfiguration.JDBC_URL,
                        setting(env, "DB_URL", "jdbc:mysql://localhost:3306/vetclinic"))
                .property(PersistenceConfiguration.JDBC_USER, setting(env, "DB_USER", null))
                .property(PersistenceConfiguration.JDBC_PASSWORD, setting(env, "DB_PASSWORD", null))
                .property("hibernate.show_sql", "true")                               // SQL-loggning
                .property("hibernate.format_sql", "true")
                .property("hibernate.hbm2ddl.auto", "validate")                       // SQL-skriptet skapar tabellerna
                .createEntityManagerFactory();
    }

    /** Miljövariabel går före .env; saknas båda används standardvärdet. */
    private static String setting(Map<String, String> dotEnv, String key, String defaultValue) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            value = dotEnv.get(key);
        }
        if (value == null || value.isBlank()) {
            if (defaultValue == null) {
                throw new IllegalStateException(key + " saknas – lägg till den i .env eller som miljövariabel");
            }
            return defaultValue;
        }
        return value;
    }

    private static Map<String, String> loadDotEnv() {
        Map<String, String> values = new HashMap<>();
        Path file = Path.of(".env");
        if (!Files.exists(file)) {
            return values;
        }
        try {
            for (String line : Files.readAllLines(file)) {
                line = line.strip();
                if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) {
                    continue;
                }
                int i = line.indexOf('=');
                values.put(line.substring(0, i).strip(), line.substring(i + 1).strip());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Kunde inte läsa .env", e);
        }
        return values;
    }

    /**
     * Nedan kopplar upp Java mot databasen så Java programspråket kan prata med databasen.
     * @return en öppen anslutning till databasen
     * @throws SQLException om anslutningen misslyckas
     */
    public static Connection getConnection() throws SQLException {
        Map<String, String> env = loadDotEnv();
        String url = setting(env, "DB_URL", "jdbc:mysql://localhost:3306/vetclinic");   // URL, med standardvärde
        String user = setting(env, "DB_USER", null);                                     // användare, måste finnas
        String password = setting(env, "DB_PASSWORD", null);                                 // lösenord, måste finnas
        return DriverManager.getConnection(url, user, password);
    }
}
