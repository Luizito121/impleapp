package conexion;

import config.AppConfig;
import java.sql.Connection;
import java.sql.DriverManager;

public class BDconexion {

    public static Connection getConnection() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");

        return DriverManager.getConnection(
                AppConfig.getDatabaseUrl(),
                AppConfig.getDatabaseUser(),
                AppConfig.getDatabasePassword()
        );
    }
}
