package config;

public final class AppConfig {

    private static final String DEFAULT_DB_URL
            = "jdbc:mysql://localhost:3306/implementacion?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC";
    private static final String USERBD
            = "root";
    private static final String PASS
            = "";
    private static final String API
            = "719b6f64997442dcb5676e3c73e834d1";

    private AppConfig() {
    }

    public static String getDatabaseUrl() {
        return getOptional("APP_DB_URL", "app.db.url", DEFAULT_DB_URL);
    }

    public static String getDatabaseUser() {
        return getOptional("APP_DB_USER", "app.db.user", USERBD);
    }

    public static String getDatabasePassword() {
        return getOptional("APP_DB_PASSWORD", "app.db.password", PASS);
    }

    public static String getScaleFusionApiKey() {
        return getOptional("SCALEFUSION_API_KEY", "scalefusion.api.key", API);
    }

    private static String getOptional(String envName, String propertyName, String defaultValue) {
        String value = System.getenv(envName);

        if (isBlank(value)) {
            value = System.getProperty(propertyName);
        }

        return isBlank(value) ? defaultValue : value.trim();
    };

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
