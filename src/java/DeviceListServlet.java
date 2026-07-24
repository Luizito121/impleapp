import conexion.BDconexion;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import org.json.JSONObject;
import seguridad.AuthUtil;

@WebServlet("/devices")
public class DeviceListServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (!AuthUtil.requireLogin(request, response)) {
            return;
        }

        try (Connection conn = BDconexion.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT device_id, raw_json FROM scalefusion_raw")) {

            ArrayList<JSONObject> devices = new ArrayList<>();

            while (rs.next()) {
                devices.add(new JSONObject(rs.getString("raw_json")));
            }

            request.setAttribute("devices", devices);
            request.getRequestDispatcher("devices.jsp").forward(request, response);

        } catch (Exception e) {
            getServletContext().log("Error al cargar dispositivos", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }
}
