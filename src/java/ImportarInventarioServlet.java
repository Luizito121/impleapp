import conexion.BDconexion;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Date;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import com.opencsv.CSVReader;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import seguridad.AuthUtil;

@WebServlet("/importarInventario")
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024 * 2,
    maxFileSize = 1024 * 1024 * 30,
    maxRequestSize = 1024 * 1024 * 35
)
public class ImportarInventarioServlet extends HttpServlet {

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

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
        int actualizados = 0;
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
            con.setAutoCommit(true);

            String sql =
                "INSERT INTO dispositivos_inventario (" +
                "Id_Control,N_Control,CanalPTT,Num_Serie,Privilegios,Telefono," +
                "Identificador_SCP,Zona,GrupoScal,Fecha_Registro,Ambiente,Agrupacion," +
                "Area,Usuario,Modelo,IMEI,Cargador,Bateria_1,Bateria_2,Accesorios," +
                "Activo,Reemplazo,Baja,ICC_ID,Usuario_Registro,Puerto_PTT," +
                "Contrasena_PTT,N_InventarioDisp,N_InventarioBat1,N_InventarioBat2," +
                "N_InventarioCabUSB,N_InventarioElimi,IMEI_2,SubDir,Tipo,No_Factura," +
                "Asignado,Nivel_1,Nivel_2,Nivel_3,Nivel_4,N_InventarioBodyCam," +
                "Asignacion_Fisica,UsuarioTassta,ContrasenaTassta,Perfil_WhatsApp," +
                "Vigencia_SCP,Vigencia_MDM" +
                ") VALUES (" +
                "?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?" +
                ") ON DUPLICATE KEY UPDATE " +
                "Id_Control=VALUES(Id_Control)," +
                "N_Control=VALUES(N_Control)," +
                "CanalPTT=VALUES(CanalPTT)," +
                "Privilegios=VALUES(Privilegios)," +
                "Telefono=VALUES(Telefono)," +
                "Identificador_SCP=VALUES(Identificador_SCP)," +
                "Zona=VALUES(Zona)," +
                "GrupoScal=VALUES(GrupoScal)," +
                "Fecha_Registro=VALUES(Fecha_Registro)," +
                "Ambiente=VALUES(Ambiente)," +
                "Agrupacion=VALUES(Agrupacion)," +
                "Area=VALUES(Area)," +
                "Usuario=VALUES(Usuario)," +
                "Modelo=VALUES(Modelo)," +
                "IMEI=VALUES(IMEI)," +
                "Cargador=VALUES(Cargador)," +
                "Bateria_1=VALUES(Bateria_1)," +
                "Bateria_2=VALUES(Bateria_2)," +
                "Accesorios=VALUES(Accesorios)," +
                "Activo=VALUES(Activo)," +
                "Reemplazo=VALUES(Reemplazo)," +
                "Baja=VALUES(Baja)," +
                "ICC_ID=VALUES(ICC_ID)," +
                "Usuario_Registro=VALUES(Usuario_Registro)," +
                "Puerto_PTT=VALUES(Puerto_PTT)," +
                "Contrasena_PTT=VALUES(Contrasena_PTT)," +
                "N_InventarioDisp=VALUES(N_InventarioDisp)," +
                "N_InventarioBat1=VALUES(N_InventarioBat1)," +
                "N_InventarioBat2=VALUES(N_InventarioBat2)," +
                "N_InventarioCabUSB=VALUES(N_InventarioCabUSB)," +
                "N_InventarioElimi=VALUES(N_InventarioElimi)," +
                "IMEI_2=VALUES(IMEI_2)," +
                "SubDir=VALUES(SubDir)," +
                "Tipo=VALUES(Tipo)," +
                "No_Factura=VALUES(No_Factura)," +
                "Asignado=VALUES(Asignado)," +
                "Nivel_1=VALUES(Nivel_1)," +
                "Nivel_2=VALUES(Nivel_2)," +
                "Nivel_3=VALUES(Nivel_3)," +
                "Nivel_4=VALUES(Nivel_4)," +
                "N_InventarioBodyCam=VALUES(N_InventarioBodyCam)," +
                "Asignacion_Fisica=VALUES(Asignacion_Fisica)," +
                "UsuarioTassta=VALUES(UsuarioTassta)," +
                "ContrasenaTassta=VALUES(ContrasenaTassta)," +
                "Perfil_WhatsApp=VALUES(Perfil_WhatsApp)," +
                "Vigencia_SCP=VALUES(Vigencia_SCP)," +
                "Vigencia_MDM=VALUES(Vigencia_MDM)";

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

                    setTexto(ps, 1, get(c, 0));
                    setTexto(ps, 2, get(c, 1));
                    setTexto(ps, 3, get(c, 2));
                    setTexto(ps, 4, get(c, 3));
                    setTexto(ps, 5, get(c, 4));
                    setTexto(ps, 6, get(c, 5));
                    setTexto(ps, 7, get(c, 6));
                    setTexto(ps, 8, get(c, 7));
                    setTexto(ps, 9, get(c, 8));
                    setFecha(ps,10, get(c, 9));
                    setTexto(ps,11, get(c,10));
                    setTexto(ps,12, get(c,11));
                    setTexto(ps,13, get(c,12));
                    setTexto(ps,14, get(c,13));
                    setTexto(ps,15, get(c,14));
                    setTexto(ps,16, get(c,15));
                    setTexto(ps,17, get(c,16));
                    setTexto(ps,18, get(c,17));
                    setTexto(ps,19, get(c,18));
                    setTexto(ps,20, get(c,19));
                    setTexto(ps,21, get(c,20));
                    setTexto(ps,22, get(c,21));
                    setTexto(ps,23, get(c,22));
                    setTexto(ps,24, get(c,23));
                    setTexto(ps,25, get(c,24));
                    setTexto(ps,26, get(c,25));
                    setTexto(ps,27, get(c,26));
                    setTexto(ps,28, get(c,27));
                    setTexto(ps,29, get(c,28));
                    setTexto(ps,30, get(c,29));
                    setTexto(ps,31, get(c,30));
                    setTexto(ps,32, get(c,31));
                    setTexto(ps,33, get(c,32));
                    setTexto(ps,34, get(c,33));
                    setTexto(ps,35, get(c,34));
                    setTexto(ps,36, get(c,35));
                    setTexto(ps,37, get(c,36));
                    setTexto(ps,38, get(c,37));
                    setTexto(ps,39, get(c,38));
                    setTexto(ps,40, get(c,39));
                    setTexto(ps,41, get(c,40));
                    setTexto(ps,42, get(c,41));
                    setTexto(ps,43, get(c,42));
                    setTexto(ps,44, get(c,43));
                    setTexto(ps,45, get(c,44));
                    setTexto(ps,46, get(c,45));
                    setFecha(ps,47, get(c,46));
                    setFecha(ps,48, get(c,47));

                    int r = ps.executeUpdate();

                    if (r == 1) {
                        insertados++;
                    } else if (r == 2) {
                        actualizados++;
                    } else {
                        actualizados++;
                    }

                } catch (Exception ex) {

                    errores++;

                    System.out.println("====================================");
                    System.out.println("ERROR FILA: " + fila);
                    System.out.println("SERIE: " + get(c,3));
                    System.out.println("USUARIO: " + get(c,13));
                    System.out.println("DETALLE: " + ex.getMessage());
                    System.out.println("====================================");
                }
            }

            ps.close();
            reader.close();
            con.close();

            response.sendRedirect(
                "dashboard.jsp?ok=1" +
                "&ins=" + insertados +
                "&upd=" + actualizados +
                "&err=" + errores
            );

        } catch (Exception e) {

            e.printStackTrace();

            try { if (reader != null) reader.close(); } catch (Exception x) {}
            try { if (con != null) con.close(); } catch (Exception x) {}

            response.sendRedirect("dashboard.jsp?error=1");
        }
    }

    private String get(String[] c, int i) {

        if (c == null) return null;
        if (i >= c.length) return null;

        return limpiar(c[i]);
    }

    private String limpiar(String valor) {

        if (valor == null) return null;

        valor = valor.trim().replace("\"", "");

        if (valor.isEmpty()) return null;
        if (valor.equalsIgnoreCase("null")) return null;
        if (valor.equals(",")) return null;

        return valor;
    }

    private void setTexto(PreparedStatement ps, int pos, String valor) throws Exception {

        if (valor == null) {
            ps.setNull(pos, Types.VARCHAR);
        } else {
            ps.setString(pos, valor);
        }
    }

    private void setFecha(PreparedStatement ps, int pos, String valor) throws Exception {

        Date fecha = convertirFecha(valor);

        if (fecha == null) {
            ps.setNull(pos, Types.DATE);
        } else {
            ps.setDate(pos, fecha);
        }
    }

    private Date convertirFecha(String valor) {

        try {

            if (valor == null) return null;

            valor = valor.trim();

            if (valor.contains(" ")) {
                valor = valor.substring(0, 10);
            }

            LocalDate ld = LocalDate.parse(valor, FORMATO);

            return Date.valueOf(ld);

        } catch (Exception e) {
            return null;
        }
    }

    private boolean filaVacia(String[] c) {

        if (c == null) return true;

        for (String x : c) {
            if (x != null && !x.trim().isEmpty()) {
                return false;
            }
        }

        return true;
    }
}
