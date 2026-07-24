<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.sql.*" %>
<%@ page import="conexion.BDconexion" %>
<%@ page import="seguridad.AuthUtil" %>

<%
    if (!AuthUtil.requireLogin(request, response)) {
        return;
    }

    String usuario = request.getParameter("usuario");
    String deviceId = request.getParameter("id");

    if (usuario == null || usuario.trim().isEmpty()) {
        response.sendRedirect("tassta.jsp");
        return;
    }

    int totalCanales = 0;

    String serie = "";
    String perfilWhatsapp = "";
%>

<!DOCTYPE html>
<html>

    <head>

        <title>Detalle Usuario Tassta</title>

        <link rel="stylesheet" href="devices.css">
        <link rel="stylesheet" href="tassta.css">

    </head>

    <body>

        <div class="header">

            <h2>Detalle Usuario Tassta</h2>

            <a href="deviceDetail.jsp?id=<%=deviceId%>">
                Regresar
            </a>

        </div>

        <div class="container">

            <div class="card">
                <%
                    try (Connection conn = BDconexion.getConnection()) {

                        PreparedStatement ps1 = conn.prepareStatement(
                                "SELECT "
                                + "di.Num_Serie, "
                                + "di.Perfil_WhatsApp, "
                                + "COUNT(uc.canal) AS total_canales "
                                + "FROM usuarios_canales uc "
                                + "LEFT JOIN dispositivos_inventario di "
                                + "ON di.UsuarioTassta = uc.usuario "
                                + "WHERE uc.usuario = ? "
                                + "GROUP BY di.Num_Serie, di.Perfil_WhatsApp"
                        );

                        ps1.setString(1, usuario);

                        ResultSet rs1 = ps1.executeQuery();

                        if (rs1.next()) {

                            serie = rs1.getString("Num_Serie");
                            perfilWhatsapp = rs1.getString("Perfil_WhatsApp");
                            totalCanales = rs1.getInt("total_canales");

                        }

                        rs1.close();
                        ps1.close();

                %>
                <div class="info">

                    <div class="info-item">
                        <b>Usuario</b><br>
                        <%=AuthUtil.html(usuario)%>
                    </div>



                    <div class="info-item">
                        <b>Serie</b><br>
                        <%=serie == null ? "-" : AuthUtil.html(serie)%>
                    </div>

                    <div class="info-item">
                        <b>Perfil WhatsApp</b><br>
                        <%=perfilWhatsapp == null ? "-" : AuthUtil.html(perfilWhatsapp)%>
                    </div>







                    <div class="info-item">
                        <b>Total de canales</b><br>
                        <%=totalCanales%>
                    </div>

                </div>

                <table>

                    <tr>

                        <th>#</th>

                        <th>Canal</th>

                    </tr>

                    <%

                        PreparedStatement ps2 = conn.prepareStatement(
                                "SELECT canal FROM usuarios_canales "
                                + "WHERE usuario=? ORDER BY canal"
                        );

                        ps2.setString(1, usuario);

                        ResultSet rs2 = ps2.executeQuery();

                        int i = 1;

                        while (rs2.next()) {

                    %>

                    <tr>

                        <td><%=i++%></td>

                        <td><%=AuthUtil.html(rs2.getString("canal"))%></td>

                    </tr>

                    <%

                        }

                        rs2.close();
                        ps2.close();

                    } catch (Exception e) {

                        e.printStackTrace();

                    %>

                    <tr>

                        <td colspan="2">

                            Error cargando la información.

                        </td>

                    </tr>

                    <%    }

                    %>

                </table>

            </div>

        </div>

    </body>

</html>