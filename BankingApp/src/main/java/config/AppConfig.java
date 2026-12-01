package config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import exception.ConfigurationException;




public class AppConfig {

    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    public static AppConfig load() {
        String configuredLocation = System.getenv("APP_CONFIG");
        Path path = configuredLocation == null || configuredLocation.isBlank()
                ? defaultConfigPath()
                : Path.of(configuredLocation);
        Properties props = new Properties();
        if (!Files.exists(path)) {
            if (configuredLocation != null && !configuredLocation.isBlank()) {
                throw new ConfigurationException("Configuration file not found: " + path);
            }
            return new AppConfig(props);
        }
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
        } catch (IOException e) {
            throw new ConfigurationException("Could not read " + path + ": " + e.getMessage());
        }
        return new AppConfig(props);
    }

    private static Path defaultConfigPath() {
        Path workingDirectory = Path.of("").toAbsolutePath();
        Path localConfig = workingDirectory.resolve("application.properties");
        if (Files.exists(localConfig)) {
            return localConfig;
        }

        Path parentDirectory = workingDirectory.getParent();
        if (parentDirectory != null) {
            Path parentConfig = parentDirectory.resolve("application.properties");
            if (Files.exists(parentConfig)) {
                return parentConfig;
            }
        }
        return localConfig;
    }

    public static AppConfig of(Properties props) {
        return new AppConfig(props);
    }

    public String mongoUri()      { return require("mongo.uri"); }
    public String mongoDatabase() { return require("mongo.database"); }

    private String require(String key) {
        String envName = key.toUpperCase().replace('.', '_');
        String value = System.getenv(envName);
        if (value == null || value.isBlank()) {
            value = properties.getProperty(key);
        }

        if (value == null || value.isBlank()) {
            throw new ConfigurationException("Missing setting '" + key + "'. Add it to application.properties ");
        }
        return value.trim();
    }


}