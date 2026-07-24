package conexion;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import seguridad.AuthUtil;
import seguridad.PasswordUtil;

@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String usuario = request.getParameter("usuario");
        String password = request.getParameter("password");

        try (Connection conn = BDconexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT contrasena FROM usuarios WHERE usuario = ?"
             )) {

            ps.setString(1, usuario);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String passDB = rs.getString("contrasena");

                    if (PasswordUtil.matches(password, passDB)) {
                        if (PasswordUtil.needsRehash(passDB)) {
                            actualizarPasswordHash(conn, usuario, PasswordUtil.hash(password));
                        }

                        AuthUtil.createAuthenticatedSession(request, usuario);
                        response.sendRedirect(request.getContextPath() + "/dashboard.jsp");
                        return;
                    }
                }
            }

        } catch (Exception e) {
            getServletContext().log("Error al iniciar sesion", e);
        }

        response.sendRedirect(request.getContextPath() + "/index.html?error=1");
    }

    private void actualizarPasswordHash(Connection conn, String usuario, String passwordHash)
            throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE usuarios SET contrasena = ? WHERE usuario = ?"
        )) {
            ps.setString(1, passwordHash);
            ps.setString(2, usuario);
            ps.executeUpdate();
        }
    }
}
