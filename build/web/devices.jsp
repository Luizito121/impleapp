<%@ page import="java.sql.*" %>
<%@ page import="org.json.JSONObject" %>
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
<title>Dispositivos</title>

<link rel="stylesheet" href="devices.css">
<link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.0/css/all.min.css">

<style>
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #34495e;
  color: white;
  padding: 12px 25px;
  position: fixed;
  width: 100%;
  top: 0;
}

.search-box {
  display: flex;
  align-items: center;
  background: #2c3e50;
  padding: 8px 14px;
  border-radius: 25px;
  transition: 0.3s;
}

.search-box:focus-within {
  background: #1f2d3d;
  box-shadow: 0 0 0 2px #3498db;
}

.search-box i {
  color: #ecf0f1;
  margin-right: 8px;
  font-size: 14px;
}

.search-box input {
  border: none;
  outline: none;
  background: transparent;
  color: white;
  width: 220px;
}

.search-box input::placeholder {
  color: #bdc3c7;
}

.btn-header {
  margin-left: 10px;
  padding: 8px 14px;
  border-radius: 6px;
  text-decoration: none;
  background: #5d6d7e;
  color: white;
}

.btn-header.primary {
  background: #3498db;
}

.header-form {
  display:inline;
}

.header-form button {
  border:0;
  cursor:pointer;
  font:inherit;
}

main {
  padding: 90px 30px;
}
</style>

</head>

<body>

<header class="header">
  <div class="header-left">
    Sistema de Dispositivos - Scalefusion
  </div>

  <div class="header-center">
    <div class="search-box">
      <i class="fas fa-search"></i>
      <input type="text" id="searchInput" placeholder="Buscar dispositivo...">
    </div>
  </div>

  <div class="header-right">
    <a href="dashboard.jsp" class="btn-header">Dashboard</a>
    <form class="header-form" action="syncDevices" method="post">
      <input type="hidden" name="csrfToken" value="<%= AuthUtil.html(csrfToken) %>">
      <button type="submit" class="btn-header primary">Sincronizar</button>
    </form>
  </div>
</header>

<main>

<h2>Dispositivos Scalefusion</h2>

<table id="devicesTable">

<tr>
<th>Nombre</th>
<th>Modelo</th>
<th>Fabricante</th>
<th>Android</th>
<th>Bateria</th>
<th>CPU</th>
<th>RAM</th>
<th>IP</th>
<th>Ubicacion</th>
</tr>

<%
try (Connection conn = BDconexion.getConnection();
     Statement stmt = conn.createStatement();
     ResultSet rs = stmt.executeQuery("SELECT raw_json FROM scalefusion_raw")) {

    while (rs.next()) {
        JSONObject device = new JSONObject(rs.getString("raw_json"));
        JSONObject location = device.optJSONObject("location");
        String address = location != null ? location.optString("address") : "";
        long id = device.optLong("id");
        int battery = device.optInt("battery_status");
%>

<tr>
<td>
<a href="deviceDetail.jsp?id=<%= id %>" class="device-link">
<%= AuthUtil.html(device.optString("name")) %>
</a>
</td>
<td><%= AuthUtil.html(device.optString("model")) %></td>
<td><%= AuthUtil.html(device.optString("make")) %></td>
<td><%= AuthUtil.html(device.optString("os_version")) %></td>
<td class="<%= battery > 70 ? "battery-good" : battery > 30 ? "battery-medium" : "battery-low" %>">
<%= battery %>%
</td>
<td><%= device.optInt("cpu_usage") %>%</td>
<td><%= device.optInt("ram_usage") %></td>
<td><%= AuthUtil.html(device.optString("ip_address")) %></td>
<td><%= AuthUtil.html(address) %></td>
</tr>

<%
    }

} catch (Exception e) {
    getServletContext().log("Error cargando dispositivos", e);
    out.println("<tr><td colspan='9'>Error cargando dispositivos</td></tr>");
}
%>

</table>

</main>

<footer>
  &copy; 2026 - Monitoreo de dispositivos
</footer>

<script>
document.getElementById("searchInput").addEventListener("keyup", function() {
    let filter = this.value.toLowerCase();
    let rows = document.querySelectorAll("#devicesTable tr");

    for (let i = 1; i < rows.length; i++) {
        let text = rows[i].innerText.toLowerCase();
        rows[i].style.display = text.includes(filter) ? "" : "none";
    }
});
</script>

</body>
</html>
