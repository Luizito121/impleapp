<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="conexion.BDconexion" %>
<%@ page import="java.sql.*" %>
<%@ page import="seguridad.AuthUtil" %>

<%
    if (!AuthUtil.requireLogin(request, response)) {
        return;
    }

    String usuario = String.valueOf(request.getSession(false).getAttribute("usuario"));
    String csrfToken = AuthUtil.csrfToken(request);
    int contador = 0;

    try (Connection conn = BDconexion.getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT raw_json FROM scalefusion_raw")) {

        while (rs.next()) {
            contador++;
        }
    }

    String sync = request.getParameter("sync");
%>

<!DOCTYPE html>
<html>
    <head>
        <title>Dashboard</title>
        <link rel="stylesheet" href="dashboard.css">
    </head>

    <body>
        <% if ("ok".equals(sync)) { %>
        <div class="toast success">
            Dispositivos sincronizados correctamente
        </div>
        <% } else if ("error".equals(sync)) { %>
        <div class="toast error">
            No se pudo completar la sincronizacion
        </div>
        <% }%>

        <header class="header">
            <div class="header-left">
                Sistema de Implementacion
            </div>

            <div class="header-right">
                <a class="logout" href="LogoutServlet">Cerrar sesion</a>
            </div>
        </header>

        <div class="container">
            <aside class="sidebar">
                <h3>Menu</h3>

                <ul>
                    <li>
                        <a href="dashboard.jsp">Dashboard</a>
                    </li>

                    <li>
                        <a href="devices.jsp" class="btn-dashboard">Ver dispositivos</a>
                    </li>

                    <li>
                        <form class="sidebar-form" action="syncDevices" method="post">
                            <input type="hidden" name="csrfToken" value="<%= AuthUtil.html(csrfToken)%>">
                            <button type="submit">Sincronizar dispositivos</button>
                        </form>
                    </li>
                    <li>
                        <form class="sidebar-form" action="syncApps" method="post">
                            <input type="hidden" name="csrfToken" value="<%= AuthUtil.html(csrfToken)%>">
                            <button type="submit">Sincronizar Apps</button>
                        </form>
                    </li>


                    <li>
                        <form class="sidebar-form" action="syncGroups" method="post">
                            <input type="hidden" name="csrfToken" value="<%= AuthUtil.html(csrfToken)%>">
                            <button type="submit">Sincronizar grupos</button>
                        </form>
                    </li>
                     <li>
                        <form class="sidebar-form" action="syncPlayApps" method="post">
                            <input type="hidden" name="csrfToken" value="<%= AuthUtil.html(csrfToken)%>">
                            <button type="submit">Sincronizar Apps Play Store</button>
                        </form>
                    </li>
                      <li>
                        <a href="consultaFirmware.jsp">Firmware 95.06</a>
                    </li>
                  <!--  <li>
                        <a href="consultaFirmware.jsp">Consulta Firmware 95.06</a>
                    </li>
                    <li>
                        <a href="Tassta.jsp" class="btn-dashboard">Usuarios/Canales Tassta</a>
                    </li> -->
                </ul>
            </aside>

            <main class="content">
                <h2>Bienvenido <%= AuthUtil.html(usuario)%></h2>

                <br>

                <div class="cards">
                    <div class="card">
                        <h3>Dispositivos</h3>
                        <p><%= contador%></p>
                    </div>

                    <div class="card">
                        <h3>Online</h3>
                        <p>En desarrollo</p>
                    </div>

                    <div class="card">
                        <h3>Offline</h3>
                        <p>En desarrollo</p>
                    </div>

                    <div class="card">
                        <h3>Cargar usuarios Tassta en csv</h3>
                        <form class="card-form"
                              action="importarCanales"
                              method="post"
                              enctype="multipart/form-data">

                            <input type="hidden"
                                   name="csrfToken"
                                   value="<%= AuthUtil.html(csrfToken)%>">

                            <label class="file-label" for="archivoCanales">
                                Seleccionar Canales
                            </label>

                            <span id="nombreCanales" class="file-name">
                                Ningún archivo seleccionado
                            </span>

                            <input
                                id="archivoCanales"
                                type="file"
                                name="archivoCsv"
                                accept=".csv"
                                required>

                            <button type="submit">
                                Importar Canales
                            </button>

                        </form>
                    </div>

                    <div class="card">
                        <h3>Cargar CSV de inventario</h3>
                        <form class="card-form"
                              action="importarInventario"
                              method="post"
                              enctype="multipart/form-data">

                            <input type="hidden"
                                   name="csrfToken"
                                   value="<%= AuthUtil.html(csrfToken)%>">

                            <label class="file-label" for="archivoInventario">
                                Seleccionar Inventario
                            </label>

                            <span id="nombreInventario" class="file-name">
                                Ningún archivo seleccionado
                            </span>

                            <input
                                id="archivoInventario"
                                type="file"
                                name="archivoCsv"
                                accept=".csv"
                                required>

                            <button type="submit">
                                Importar Inventario
                            </button>

                        </form>
                    </div>
                </div>
            </main>
        </div>

        <script>

            document.getElementById("archivoInventario").addEventListener("change", function () {

                document.getElementById("nombreInventario").textContent =
                        this.files.length ? this.files[0].name : "Ningún archivo seleccionado";

            });

            document.getElementById("archivoCanales").addEventListener("change", function () {

                document.getElementById("nombreCanales").textContent =
                        this.files.length ? this.files[0].name : "Ningún archivo seleccionado";

            });

        </script>
    </body>
</html>
