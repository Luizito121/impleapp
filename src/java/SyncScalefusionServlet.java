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

@WebServlet("/syncDevices")
public class SyncScalefusionServlet extends HttpServlet {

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
            String apiKey = AppConfig.getScaleFusionApiKey();
            int page = 1;
            boolean more = true;

            while (more) {
                JSONObject json = new JSONObject(fetchScaleFusion(
                        "https://api.scalefusion.com/api/v1/devices.json?page=" + page,
                        apiKey
                ));
                JSONArray devices = json.getJSONArray("devices");

                if (devices.length() == 0) {
                    more = false;
                    break;
                }

                for (int i = 0; i < devices.length(); i++) {
                    JSONObject wrapper = devices.getJSONObject(i);
                    JSONObject device = wrapper.getJSONObject("device");

                    long id = device.optLong("id");
                    String lastConnected = device.optString("last_connected_at");
                    lastConnected = lastConnected.replace("T", " ").replace("Z", "");

                    try (PreparedStatement rawStmt = conn.prepareStatement(
                            "REPLACE INTO scalefusion_raw (device_id, raw_json, fecha_sync) VALUES (?, ?, NOW())"
                    )) {
                        rawStmt.setLong(1, id);
                        rawStmt.setString(2, device.toString());
                        rawStmt.executeUpdate();
                    }

                    try (PreparedStatement stmt = conn.prepareStatement(
                            "REPLACE INTO scalefusion_devices "
                                    + "(id,name,serial_no,imei_no,model_name,make,os_version,build_version,last_connected_at) "
                                    + "VALUES (?,?,?,?,?,?,?,?,?)"
                    )) {
                        stmt.setLong(1, id);
                        stmt.setString(2, device.optString("name"));
                        stmt.setString(3, device.optString("serial_no"));
                        stmt.setString(4, device.optString("imei_no"));
                        stmt.setString(5, device.optString("model_name"));
                        stmt.setString(6, device.optString("make"));
                        stmt.setString(7, device.optString("os_version"));
                        stmt.setString(8, device.optString("build_version"));
                        stmt.setString(9, lastConnected);
                        stmt.executeUpdate();
                    }
                }

                page++;
            }

            response.sendRedirect(request.getContextPath() + "/dashboard.jsp?sync=ok");

        } catch (Exception e) {
            getServletContext().log("Error al sincronizar dispositivos", e);
            response.sendRedirect(request.getContextPath() + "/dashboard.jsp?sync=error");
        }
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
