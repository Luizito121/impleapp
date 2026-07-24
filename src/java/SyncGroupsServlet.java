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

@WebServlet("/syncGroups")
public class SyncGroupsServlet extends HttpServlet {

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

        Connection conn = null;

        try {
            JSONArray groups = new JSONArray(fetchScaleFusion(
                    "https://api.scalefusion.com/api/v1/device_groups.json",
                    AppConfig.getScaleFusionApiKey()
            ));

            conn = BDconexion.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement resetSync = conn.prepareStatement(
                    "UPDATE scalefusion_groups SET last_sync = NULL"
            )) {
                resetSync.executeUpdate();
            }

            for (int i = 0; i < groups.length(); i++) {
                JSONObject group = groups.getJSONObject(i);
                long id = group.optLong("id");
                String name = group.optString("name");

                Long deviceProfileId = group.isNull("device_profile_id")
                        ? null : group.getLong("device_profile_id");
                Long parentGroupId = group.isNull("parent_group_id")
                        ? null : group.getLong("parent_group_id");

                try (PreparedStatement rawStmt = conn.prepareStatement(
                        "REPLACE INTO scalefusion_groups_raw (group_id, raw_json, fecha_sync) VALUES (?, ?, NOW())"
                )) {
                    rawStmt.setLong(1, id);
                    rawStmt.setString(2, group.toString());
                    rawStmt.executeUpdate();
                }

                try (PreparedStatement stmt = conn.prepareStatement(
                        "INSERT INTO scalefusion_groups "
                        + "(id,name,device_profile_id,parent_group_id,last_sync,status,eliminado_manual) "
                        + "VALUES (?,?,?,?,NOW(),'ACTIVE',0) "
                        + "ON DUPLICATE KEY UPDATE "
                        + "name = VALUES(name), "
                        + "device_profile_id = VALUES(device_profile_id), "
                        + "parent_group_id = VALUES(parent_group_id), "
                        + "last_sync = NOW(), "
                        + "status = IF(eliminado_manual = 1, 'DELETED', 'ACTIVE')"
                )) {
                    stmt.setLong(1, id);
                    stmt.setString(2, name);

                    if (deviceProfileId != null) {
                        stmt.setLong(3, deviceProfileId);
                    } else {
                        stmt.setNull(3, java.sql.Types.BIGINT);
                    }

                    if (parentGroupId != null) {
                        stmt.setLong(4, parentGroupId);
                    } else {
                        stmt.setNull(4, java.sql.Types.BIGINT);
                    }

                    stmt.executeUpdate();
                }
            }

            try (PreparedStatement markRemoved = conn.prepareStatement(
                    "UPDATE scalefusion_groups SET status = 'REMOVED' WHERE last_sync IS NULL AND eliminado_manual = 0"
            )) {
                markRemoved.executeUpdate();
            }

            conn.commit();
            response.sendRedirect(request.getContextPath() + "/dashboard.jsp?syncGroups=ok");

        } catch (Exception e) {
            rollback(conn);
            getServletContext().log("Error al sincronizar grupos", e);
            response.sendRedirect(request.getContextPath() + "/dashboard.jsp?syncGroups=error");

        } finally {
            close(conn);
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

    private void rollback(Connection conn) {
        if (conn == null) {
            return;
        }

        try {
            conn.rollback();
        } catch (Exception ignored) {
        }
    }

    private void close(Connection conn) {
        if (conn == null) {
            return;
        }

        try {
            conn.close();
        } catch (Exception ignored) {
        }
    }
}
