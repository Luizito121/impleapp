import config.AppConfig;
import conexion.BDconexion;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import org.json.JSONArray;
import org.json.JSONObject;
import seguridad.AuthUtil;

@WebServlet("/syncApps")
public class SyncAppsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, "Usa POST para sincronizar.");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (!AuthUtil.requireLogin(request, response)) {
            return;
        }

        if (!AuthUtil.requireCsrf(request, response)) {
            return;
        }

        try (Connection conn = BDconexion.getConnection()) {
            JSONObject json = new JSONObject(fetchScaleFusion(
                    "https://api.scalefusion.com/api/v1/android/store_apps.json",
                    AppConfig.getScaleFusionApiKey()
            ));
            JSONArray apps = json.getJSONArray("store_apps");

            for (int i = 0; i < apps.length(); i++) {
                JSONObject app = apps.getJSONObject(i);
                String createdAt = limpiarFecha(app.optString("created_at"));

                try (PreparedStatement stmt = conn.prepareStatement(
                        "INSERT INTO scalefusion_apps "
                        + "(package_name, app_name, version, created_at, updated_on, apk_size, release_notes, icon_url, created_by) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE "
                        + "app_name = VALUES(app_name), "
                        + "version = VALUES(version), "
                        + "updated_on = VALUES(updated_on), "
                        + "apk_size = VALUES(apk_size), "
                        + "icon_url = VALUES(icon_url)"
                )) {
                    stmt.setString(1, app.optString("package"));
                    stmt.setString(2, app.optString("label"));
                    stmt.setString(3, app.optString("current_version"));
                    stmt.setString(4, createdAt);
                    stmt.setString(5, app.optString("updated_on"));
                    stmt.setString(6, app.optString("apk_size"));

                    String releaseNotes = app.optString("release_notes");
                    if (releaseNotes == null || releaseNotes.equals("null")) {
                        stmt.setNull(7, java.sql.Types.VARCHAR);
                    } else {
                        stmt.setString(7, releaseNotes);
                    }

                    stmt.setString(8, app.optString("icon_url"));
                    stmt.setString(9, app.optString("by"));
                    stmt.executeUpdate();
                }
            }

            response.sendRedirect(request.getContextPath() + "/dashboard.jsp?syncApps=ok");

        } catch (Exception e) {
            getServletContext().log("Error al sincronizar apps", e);
            response.sendRedirect(request.getContextPath() + "/dashboard.jsp?syncApps=error");
        }
    }

    private String limpiarFecha(String fecha) {
        if (fecha == null || fecha.isEmpty()) {
            return fecha;
        }

        return fecha.replace("T", " ").replace("Z", "");
    }

    private String fetchScaleFusion(String endpoint, String apiKey) throws IOException {
        HttpURLConnection connApi = (HttpURLConnection) new URL(endpoint).openConnection();

        try {
            connApi.setConnectTimeout(15000);
            connApi.setReadTimeout(30000);
            connApi.setRequestMethod("GET");
            connApi.setRequestProperty("Authorization", "Token " + apiKey);
            connApi.setRequestProperty("Accept", "application/json");

            int status = connApi.getResponseCode();

            if (status < 200 || status >= 300) {
                throw new IOException("Scalefusion respondio HTTP " + status);
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connApi.getInputStream(), StandardCharsets.UTF_8)
            )) {
                StringBuilder result = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }

                return result.toString();
            }

        } finally {
            connApi.disconnect();
        }
    }
}
