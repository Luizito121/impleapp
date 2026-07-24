import conexion.BDconexion;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;

import com.opencsv.CSVReader;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import seguridad.AuthUtil;

@WebServlet("/importarCanales")
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024 * 2,
    maxFileSize = 1024 * 1024 * 30,
    maxRequestSize = 1024 * 1024 * 35
)
public class ImportarCanales extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, java.io.IOException {

        if (!AuthUtil.requireLogin(request, response)) {
            return;
        }

        if (!AuthUtil.requireCsrf(request, response)) {
            return;
        }

        int insertados = 0;
        int errores = 0;
        int fila = 0;

        Connection con = null;
        CSVReader reader = null;

        try {

            Part archivo = request.getPart("archivoCsv");

            Reader input = new InputStreamReader(
                    archivo.getInputStream(),
                    StandardCharsets.UTF_8
            );

            reader = new CSVReader(input);

            con = BDconexion.getConnection();
            con.setAutoCommit(false);

            // Limpiar la tabla antes de importar
            Statement st = con.createStatement();
            st.executeUpdate("TRUNCATE TABLE usuarios_canales");
            st.close();

            String sql = "INSERT INTO usuarios_canales(usuario, canal) VALUES (?, ?)";

            PreparedStatement ps = con.prepareStatement(sql);

            String[] c;
            boolean encabezado = true;

            while ((c = reader.readNext()) != null) {

                fila++;

                try {

                    if (encabezado) {
                        encabezado = false;
                        continue;
                    }

                    if (filaVacia(c)) {
                        continue;
                    }

                    String usuario = limpiar(get(c, 0));
                    String listaCanales = limpiar(get(c, 1));

                    if (usuario == null || listaCanales == null) {
                        continue;
                    }

                    String[] canales = listaCanales.split(",");

                    for (String canal : canales) {

                        canal = limpiar(canal);

                        if (canal == null) {
                            continue;
                        }

                        ps.setString(1, usuario);
                        ps.setString(2, canal);

                        ps.executeUpdate();
                        insertados++;
                    }

                } catch (Exception ex) {

                    errores++;

                    System.out.println("====================================");
                    System.out.println("ERROR FILA: " + fila);
                    System.out.println("USUARIO: " + get(c, 0));
                    System.out.println("DETALLE: " + ex.getMessage());
                    System.out.println("====================================");
                }
            }

            con.commit();

            ps.close();
            reader.close();
            con.close();

            response.sendRedirect(
                    "dashboard.jsp?okCanales=1"
                    + "&ins=" + insertados
                    + "&err=" + errores);

        } catch (Exception e) {

            e.printStackTrace();

            try {
                if (con != null)
                    con.rollback();
            } catch (Exception ex) {
            }

            try {
                if (reader != null)
                    reader.close();
            } catch (Exception ex) {
            }

            try {
                if (con != null)
                    con.close();
            } catch (Exception ex) {
            }

            response.sendRedirect("dashboard.jsp?errorCanales=1");
        }
    }

    private String get(String[] c, int i) {

        if (c == null)
            return null;

        if (i >= c.length)
            return null;

        return c[i];
    }

    private String limpiar(String valor) {

        if (valor == null)
            return null;

        valor = valor.trim().replace("\"", "");

        if (valor.isEmpty())
            return null;

        return valor;
    }

    private boolean filaVacia(String[] c) {

        if (c == null)
            return true;

        for (String x : c) {

            if (x != null && !x.trim().isEmpty()) {
                return false;
            }
        }

        return true;
    }
}