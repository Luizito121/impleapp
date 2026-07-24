import conexion.BDconexion;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import org.json.JSONObject;
import seguridad.AuthUtil;

@WebServlet("/exportFirmwareCSV")
public class ExportFirmwareCSVServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (!AuthUtil.requireLogin(request, response)) {
            return;
        }

        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=firmware_95_06_devices.csv");

        try (Connection conn = BDconexion.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT raw_json FROM scalefusion_raw");
             PrintWriter writer = response.getWriter()) {

            writer.println("Nombre,Modelo,Fabricante,Android,Build,Serial,IMEI");

            while (rs.next()) {
                JSONObject device = new JSONObject(rs.getString("raw_json"));
                String build = device.optString("build_version");

                if (build.contains("95.06")) {
                    writer.println(
                            csv(device.optString("name")) + ","
                            + csv(device.optString("model")) + ","
                            + csv(device.optString("make")) + ","
                            + csv(device.optString("os_version")) + ","
                            + csv(build) + ","
                            + csv(device.optString("serial_no")) + ","
                            + csv(device.optString("imei_no"))
                    );
                }
            }

        } catch (Exception e) {
            getServletContext().log("Error al exportar firmware CSV", e);
            if (!response.isCommitted()) {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            }
        }
    }

    private String csv(String value) {
        if (value == null) {
            value = "";
        }

        if (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0) {
            value = "'" + value;
        }

        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
