<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.sql.*" %>
<%@ page import="conexion.BDconexion" %>
<%@ page import="seguridad.AuthUtil" %>

<%
    if (!AuthUtil.requireLogin(request, response)) {
        return;
    }

    String csrfToken = AuthUtil.csrfToken(request);
%>

<!DOCTYPE html>

<html>

    <head>

        <title>Usuarios Tassta</title>

        <link rel="stylesheet" href="devices.css">
        <link rel="stylesheet" href="tassta.css">
        <link rel="stylesheet"
              href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.0/css/all.min.css">


    </head>

    <body>

        <header class="header">

            <div>
                Sistema Usuarios Tassta
            </div>

            <div class="search-box">

                <i class="fas fa-search"></i>

                <input
                    id="searchInput"
                    type="text"
                    placeholder="Buscar usuario...">

            </div>

            <div>

                <a
                    href="dashboard.jsp"
                    class="btn-header">

                    Dashboard

                </a>

            </div>

        </header>

        <main>

            <h2>Usuarios Tassta</h2>

            <table id="tasstaTable">

                <tr>

                    <th>Usuario</th>

                    <th>Serie</th>

                    <th>Perfil WhatsApp</th>

                    <th>Total Canales</th>

                    <th>Estado</th>

                    <th>Detalle</th>

                </tr>

                <%
                    try (Connection conn = BDconexion.getConnection()) {
                        String sql
                                = "SELECT "
                                + "uc.usuario, "
                                + "COUNT(uc.canal) AS total_canales, "
                                + "di.Num_Serie, "
                                + "di.Perfil_WhatsApp "
                                + "FROM usuarios_canales uc "
                                + "LEFT JOIN dispositivos_inventario di "
                                + "ON di.UsuarioTassta = uc.usuario "
                                + "GROUP BY "
                                + "uc.usuario, di.Num_Serie, di.Perfil_WhatsApp "
                                + "ORDER BY uc.usuario";

                        PreparedStatement ps = conn.prepareStatement(sql);

                        ResultSet rs = ps.executeQuery();

                        while (rs.next()) {

                %>
                <%    String serie = rs.getString("Num_Serie");
                    String perfil = rs.getString("Perfil_WhatsApp");
                %>
                <tr>

                    <td>

                        <%=AuthUtil.html(rs.getString("usuario"))%>

                    </td>

                    <td>

                        <%=serie == null ? "-" : AuthUtil.html(serie)%>

                    </td>

                    <td>

                        <%=perfil == null ? "-" : AuthUtil.html(perfil)%>

                    </td>

                    <td>

                        <%=rs.getInt("total_canales")%>

                    </td>

                    <td>

                        <% if (serie == null) { %>

                        <span class="estado-rojo">

                            Sin inventario

                        </span>

                        <% } else { %>

                        <span class="estado-verde">

                            Relacionado

                        </span>

                        <% }%>

                    </td>

                    <td>

                        <a
                            class="usuario-link"
                            href="tasstaDetail.jsp?usuario=<%=java.net.URLEncoder.encode(rs.getString("usuario"), "UTF-8")%>">

                            Ver detalle

                        </a>

                    </td>

                </tr>

                <%

                        }

                        rs.close();
                        ps.close();

                    } catch (Exception e) {

                        e.printStackTrace();

                    }

                %>

            </table>

        </main>

        <script>

            document.getElementById("searchInput").addEventListener("keyup", function () {

                let texto = this.value.toLowerCase();

                let filas = document.querySelectorAll("#tasstaTable tr");

                for (let i = 1; i < filas.length; i++) {

                    let contenido = filas[i].innerText.toLowerCase();

                    filas[i].style.display = contenido.includes(texto) ? "" : "none";

                }

            });

        </script>

    </body>

</html>