<%@ page import="java.sql.*" %>
<%@ page import="org.json.JSONObject" %>
<%@ page import="conexion.BDconexion" %>
<%@ page import="seguridad.AuthUtil" %>

<%
    if (!AuthUtil.requireLogin(request, response)) {
        return;
    }

    int contador = 0;
%>

<!DOCTYPE html>
<html>
<head>
<title>Consulta Firmware</title>
<link rel="stylesheet" href="devices.css">
</head>

<body>

<div class="header">
    <div class="header-left">
        Dispositivos con Firmware 95.06
    </div>

    <div class="header-right">
        <a href="dashboard.jsp" class="btn-header">Volver</a>
    </div>
</div>

<main>

<table>
<tr>
<th>Nombre</th>
<th>Modelo</th>
<th>Fabricante</th>
<th>Android</th>
<th>Build Version</th>
<th>Serial</th>
<th>IMEI</th>
</tr>

<%
try (Connection conn = BDconexion.getConnection();
     Statement stmt = conn.createStatement();
     ResultSet rs = stmt.executeQuery("SELECT raw_json FROM scalefusion_raw")) {

    while (rs.next()) {
        JSONObject device = new JSONObject(rs.getString("raw_json"));
        String build = device.optString("build_version");

        if (build.contains("95.06")) {
            contador++;
%>

<tr>
<td><%= AuthUtil.html(device.optString("name")) %></td>
<td><%= AuthUtil.html(device.optString("model")) %></td>
<td><%= AuthUtil.html(device.optString("make")) %></td>
<td><%= AuthUtil.html(device.optString("os_version")) %></td>
<td><%= AuthUtil.html(build) %></td>
<td><%= AuthUtil.html(device.optString("serial_no")) %></td>
<td><%= AuthUtil.html(device.optString("imei_no")) %></td>
</tr>

<%
        }
    }

} catch (Exception e) {
    getServletContext().log("Error cargando consulta de firmware", e);
    out.println("<tr><td colspan='7'>Error cargando consulta</td></tr>");
}
%>

</table>

</main>

<footer>
    <div class="footer-left">
        Dispositivos encontrados: <%= contador %>
    </div>

    <div class="footer-right">
        <a href="exportFirmwareCSV" class="btn-header primary">
            Descargar CSV
        </a>
    </div>
</footer>

</body>
</html>
