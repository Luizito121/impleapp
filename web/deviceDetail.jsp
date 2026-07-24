<%@ page import="java.sql.*" %>
<%@ page import="java.util.ArrayList" %>
<%@ page import="java.util.List" %>
<%@ page import="org.json.JSONObject" %>
<%@ page import="conexion.BDconexion" %>
<%@ page import="seguridad.AuthUtil" %>
<%@ page import="java.net.URLEncoder" %>
<%
    if (!AuthUtil.requireLogin(request, response)) {
        return;
    }
    String id = request.getParameter("id");
    JSONObject device = null;
    String botonesHTML = "";
    String passCode = "";
    String invPrivilegios = "";
    String invTelefono = "";
    String invAmbiente = "";
    String invDisp = "";
    String invUsuarioTassta = "";
    String invPerfil = "";
    String invBody = "";
    String invScp = "";
    String serial = "";
    List<JSONObject> apps = new ArrayList<>();
    List<JSONObject> playApps = new ArrayList<>();
    boolean loadError = false;
    long groupId = 0;
    try (Connection conn = BDconexion.getConnection()) {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT raw_json FROM scalefusion_raw WHERE device_id = ? ORDER BY fecha_sync DESC LIMIT 1"
        )) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    device = new JSONObject(rs.getString("raw_json"));
                    JSONObject group = device.optJSONObject("group");
                    serial = device.optString("serial_no");
                    if (group != null) {
                        String groupName = group.optString("name");

                        try (PreparedStatement ps2 = conn.prepareStatement(
                                "SELECT id, botones, PassCode FROM scalefusion_groups WHERE name = ? LIMIT 1"
                        )) {
                            ps2.setString(1, groupName);
                            try (ResultSet rs2 = ps2.executeQuery()) {
                                if (rs2.next()) {
                                    groupId = rs2.getLong("id");
                                    botonesHTML = rs2.getString("botones");
                                    passCode = rs2.getString("PassCode");
                                }
                            }

                        }
                    }
                }
            }
        }
        PreparedStatement psInv = conn.prepareStatement(
                "SELECT * FROM dispositivos_inventario WHERE Num_Serie=? LIMIT 1"
        );
        psInv.setString(1, serial);
        ResultSet rsInv = psInv.executeQuery();
        if (rsInv.next()) {
            invPrivilegios = rsInv.getString("Privilegios");
            invTelefono = rsInv.getString("Telefono");
            invAmbiente = rsInv.getString("Ambiente");
            invDisp = rsInv.getString("N_InventarioDisp");
            invUsuarioTassta = rsInv.getString("UsuarioTassta");
            invPerfil = rsInv.getString("Perfil_WhatsApp");
            invBody = rsInv.getString("N_InventarioBodyCam");
            invScp = rsInv.getString("Identificador_SCP");
        }

        rsInv.close();
        psInv.close();
        try (PreparedStatement psApps = conn.prepareStatement(
                "SELECT a.package_name,a.app_name,a.version,a.release_notes,a.icon_url,COALESCE(ga.visible,0) AS visible,COALESCE(ga.enabled,0) AS enabled FROM scalefusion_apps a LEFT JOIN scalefusion_group_apps ga ON ga.app_id=a.id AND ga.group_id=? ORDER BY a.app_name ASC"
        )) {
            psApps.setLong(1, groupId);
            try (ResultSet rsApps = psApps.executeQuery()) {
                while (rsApps.next()) {
                    JSONObject app = new JSONObject();
                    app.put("package_name", rsApps.getString("package_name"));
                    app.put("app_name", rsApps.getString("app_name"));
                    app.put("version", rsApps.getString("version"));
                    app.put("release_notes", rsApps.getString("release_notes") == null ? "" : rsApps.getString("release_notes"));
                    app.put("icon_url", rsApps.getString("icon_url") == null ? "" : rsApps.getString("icon_url"));
                    app.put("visible", rsApps.getInt("visible"));
                    app.put("enabled", rsApps.getInt("enabled"));
                    apps.add(app);
                }
            }
        }
        try (PreparedStatement psPlay = conn.prepareStatement(
                "SELECT package_name, app_name, version, icon_url "
                + "FROM scalefusion_play_apps "
                + "ORDER BY app_name ASC"
        )) {
            try (ResultSet rsPlay = psPlay.executeQuery()) {
                while (rsPlay.next()) {
                    JSONObject app = new JSONObject();
                    app.put("package_name", rsPlay.getString("package_name"));
                    app.put("app_name", rsPlay.getString("app_name"));
                    app.put("version", rsPlay.getString("version"));
                    app.put("icon_url", rsPlay.getString("icon_url"));
                    playApps.add(app);
                }
            }
        }
    } catch (Exception e) {
        loadError = true;
        getServletContext().log("Error cargando detalle de dispositivo", e);
    }
    if (passCode == null || passCode.isEmpty()) {
        passCode = "Sin informacion";
    }
%>
<!DOCTYPE html>
<html>
    <head>
        <title>Detalle Dispositivo</title>
        <link rel="stylesheet" href="devices.css">
        <link rel="stylesheet" href="deviceDetail.css">
        <link rel="stylesheet" href="https://unpkg.com/leaflet/dist/leaflet.css"/>
    </head>
    <body>
        <header class="header">
            <div class="header-left">Detalle del dispositivo</div>
            <div class="header-right">
                <a href="devices.jsp" class="btn-header">Volver</a>
            </div>
        </header>
        <main>
            <% if (loadError) { %>
            <h3 style="color:red;">Error cargando informacion del dispositivo</h3>
            <% } else if (device != null) {%>
            <div class="grid-container">
                <div class="card">
                    <div class="card-title">Informacion General</div>
                    <div class="row"><span class="label">Nombre</span><span class="value"><%= AuthUtil.html(device.optString("name"))%></span></div>
                    <div class="row"><span class="label">Modelo</span><span class="value"><%= AuthUtil.html(device.optString("model"))%></span></div>
                    <div class="row"><span class="label">Fabricante</span><span class="value"><%= AuthUtil.html(device.optString("make"))%></span></div>
                    <div class="row"><span class="label">Android</span><span class="value"><%= AuthUtil.html(device.optString("os_version"))%></span></div>
                    <div class="row"><span class="label">Build</span><span class="value"><%= AuthUtil.html(device.optString("build_version"))%></span></div>
                </div>
                <div class="card">
                    <div class="card-title">Estado</div>
                    <div class="row"><span class="label">Estado</span><span class="value"><%= AuthUtil.html(device.optString("device_status"))%></span></div>
                    <div class="row"><span class="label">Bloqueado</span><span class="value"><%= device.optBoolean("locked") ? "Si" : "No"%></span></div>
                    <div class="row">
                        <span class="label">Licencia</span>
                        <span class="<%= device.optBoolean("licence_active") ? "green" : "red"%>">
                            <%= device.optBoolean("licence_active") ? "Activa" : "Inactiva"%>
                        </span>
                    </div>
                    <div class="row"><span class="label">Ultima conexion</span><span class="value"><%= AuthUtil.html(device.optString("last_connected_at"))%></span></div>
                </div>
                <div class="card">
                    <div class="card-title">Rendimiento</div>
                    <%
                        int battery = device.optInt("battery_status");
                        String batteryColor = battery > 70 ? "bar-green" : battery > 30 ? "bar-orange" : "bar-red";
                        int cpu = device.optInt("cpu_usage");
                        String cpuColor = cpu < 50 ? "bar-green" : cpu < 80 ? "bar-orange" : "bar-red";
                    %>
                    <div class="row"><span class="label">Bateria</span><span class="metric"><%= battery%>%</span></div>
                    <div class="progress"><div class="progress-bar <%= batteryColor%>" style="width:<%= battery%>%"></div></div>
                    <br>
                    <div class="row"><span class="label">CPU</span><span class="metric"><%= cpu%>%</span></div>
                    <div class="progress"><div class="progress-bar <%= cpuColor%>" style="width:<%= cpu%>%"></div></div>
                    <div class="row"><span class="label">RAM</span><span class="value"><%= device.optInt("ram_usage")%> MB</span></div>
                </div>
                <%
                    JSONObject storage = device.optJSONObject("storage_info");
                    if (storage != null) {
                %>
                <div class="card">
                    <div class="card-title">Organizacion</div>
                    <%
                        JSONObject group = device.optJSONObject("group");
                        if (group != null) {
                    %>
                    <div class="row"><span class="label">Grupo</span><span class="value"><%= AuthUtil.html(group.optString("name"))%></span></div>
                        <% } %>
                        <%
                            JSONObject profile = device.optJSONObject("profile");
                            if (profile != null) {
                        %>
                    <div class="row"><span class="label">Perfil</span><span class="value"><%= AuthUtil.html(profile.optString("name"))%></span></div>
                        <% }%>
                </div>
                <% }%>
                <div class="card">
                    <div class="card-title">Identificadores</div>
                    <div class="row"><span class="label">IMEI</span><span class="value"><%= AuthUtil.html(device.optString("imei_no"))%></span></div>
                    <div class="row"><span class="label">Serial</span><span class="value"><%= AuthUtil.html(device.optString("serial_no"))%></span></div>
                    <div class="row"><span class="label">Android ID</span><span class="value"><%= AuthUtil.html(device.optString("android_id"))%></span></div>
                    <div class="card-title">Almacenamiento</div>
                    <div class="row"><span class="label">Total</span><span class="value"><%= storage.optInt("total_internal_storage")%> MB</span></div>
                    <div class="row"><span class="label">Disponible</span><span class="value"><%= storage.optInt("total_internal_storage_avbl")%> MB</span></div>
                </div>
                <%
                    JSONObject location = device.optJSONObject("location");
                    if (location != null) {
                        double lat = location.optDouble("lat");
                        double lng = location.optDouble("lng");
                %>
                <div class="card">
                    <div class="card-title">Ubicacion</div>
                    <div class="row"><span class="label">Direccion</span><span class="value"><%= AuthUtil.html(location.optString("address"))%></span></div>
                    <div id="map"></div>
                </div>
                <script src="https://unpkg.com/leaflet/dist/leaflet.js"></script>
                <script>
                    var map = L.map('map').setView([<%= lat%>, <%= lng%>], 15);
                    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png').addTo(map);
                    L.marker([<%= lat%>, <%= lng%>]).addTo(map);
                </script>
                <% }%>
                <div class="card">
                    <div class="card-title">Botones</div>
                    <div class="row">
                        <%= (botonesHTML != null && !botonesHTML.isEmpty())
                                ? botonesHTML
                                : "Sin configuración"%>
                    </div>
                    <br>
                    <div class="card-title">Configuraciones</div>
                    <div class="row"><span class="label">Codigo de salida</span><span class="value"><%= AuthUtil.html(passCode)%></span></div>
                </div>
                <div class="card">
                    <div class="card-title">Inventario</div>
                    <div class="row">
                        <span class="label">Telefono</span>
                        <span class="value"><%= AuthUtil.html(invTelefono)%></span>
                    </div>
                    <div class="row">
                        <span class="label">Ambiente</span>
                        <span class="value"><%= AuthUtil.html(invAmbiente)%></span>
                    </div>
                    <div class="row">
                        <span class="label">Dispositivo</span>
                        <span class="value"><%= AuthUtil.html(invDisp)%></span>
                    </div>
                    <div class="row">
                        <span class="label">Alias</span>
                        <span class="value"><%= AuthUtil.html(invPerfil)%></span>
                    </div>
                    <div class="row">
                        <span class="label">Bodycam</span>
                        <span class="value"><%= AuthUtil.html(invBody)%></span>
                    </div>
                    <div class="row">
                        <span class="label">Identificador SCP</span>
                        <span class="value"><%= AuthUtil.html(invScp)%></span>
                    </div>
                </div>
                <div class="card">
                    <div class="card-title">Tassta</div>
                    <div class="row">
                        <span class="label">Usuario</span>
                        <span class="value"><%= AuthUtil.html(invUsuarioTassta)%></span>
                    </div>
                    <div class="row">
                        <span class="label">Prioridad</span>
                        <span class="value"><%= AuthUtil.html(invPrivilegios)%></span>
                    </div>
                    <div class="row">
                        <span class="label">Perfil</span>
                        <span class="value"><%= AuthUtil.html(invPerfil)%></span>
                    </div>
                    <br>
                    <a class="btn-tassta"
                       href="tasstaDetail.jsp?usuario=<%= URLEncoder.encode(invUsuarioTassta, "UTF-8")%>&id=<%= id%>">
                        Ver Canales Tassta
                    </a>
                </div>
            </div>
        </div>
        <br>
        <div class="card">
            <div class="card-title">Aplicaciones</div>
            <table class="apps-table">
                <tr>
                    <th>Icono</th>
                    <th>Nombre</th>
                    <th>Version</th>
                    <th>Habilitado</th>
                    <th>Visible</th>
                    <th>Notas</th>
                </tr>
                <% for (JSONObject app : apps) {%>
                <tr>
                    <td><img src="<%= AuthUtil.safeUrl(app.optString("icon_url"))%>" class="app-icon" alt=""></td>
                    <td><%= AuthUtil.html(app.optString("app_name"))%></td>
                    <td><%= AuthUtil.html(app.optString("version"))%></td>
                    <td><%= app.optInt("enabled") == 1 ? "True" : "FALSE"%></td>
                    <td><%= app.optInt("visible") == 1 ? "TRUE" : "FALSE"%></td>
                    <td class="notes">
                        <%= app.optString("release_notes").isEmpty() ? "Sin notas" : app.optString("release_notes")%>
                    </td>
                </tr>
                <% }%>
                <% for (JSONObject app : playApps) {%>
                <tr>
                    <td>
                        <img src="<%= AuthUtil.safeUrl(app.optString("icon_url"))%>"
                             class="app-icon"
                             alt="">
                    </td>
                    <td>
                        <%= AuthUtil.html(app.optString("app_name"))%>
                    </td>
                    <td>
                        <%= AuthUtil.html(app.optString("version"))%>
                    </td>
                    <td>-</td>
                    <td>-</td>
                    <td>Google Play</td>
                </tr>
                <% } %>
            </table>
        </div>
        <% } else { %>
        <h3 style="color:red;">No se encontro informacion del dispositivo</h3>
        <% }%>
    </main>
    <footer>
        &copy; 2026 - Monitoreo de dispositivos
    </footer>
</body>
</html>