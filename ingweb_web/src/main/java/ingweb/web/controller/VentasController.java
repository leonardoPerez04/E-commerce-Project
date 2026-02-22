package ingweb.web.controller;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import javax.sql.DataSource;
import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("ventasController")
@ViewScoped
public class VentasController implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger log = Logger.getLogger(VentasController.class.getName());

    @Resource(lookup = "java:/ingweb10DS")
    private DataSource dataSource;

    @Inject
    private SessionController sessionController;

    private final List<Venta> ventas = new ArrayList<>();
    private BigDecimal totalIngresos = BigDecimal.ZERO;

    @PostConstruct
    public void init() {
        cargarVentas();
    }

    private void cargarVentas() {

        String sql = """
            SELECT c.id_compra,
                   e.titulo             AS evento,
                   u.correo             AS comprador,
                   c.fecha_compra       AS fecha,
                   SUM(dc.cantidad)     AS cantidad,
                   c.total              AS total
            FROM   Compras          c
            JOIN   Eventos          e  ON c.id_evento  = e.id_evento
            JOIN   Usuarios         u  ON c.id_usuario = u.id_usuario
            LEFT JOIN DetallesCompra dc ON c.id_compra = dc.id_compra
            WHERE  e.id_organizador = ?
            GROUP  BY c.id_compra, e.titulo, u.correo,
                      c.fecha_compra, c.total
            ORDER  BY c.fecha_compra DESC
            """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, sessionController.getUserId());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Venta v = new Venta(
                            rs.getInt("id_compra"),
                            rs.getString("evento"),
                            rs.getString("comprador"),
                            rs.getTimestamp("fecha"),
                            rs.getInt("cantidad"),
                            rs.getBigDecimal("total")
                    );
                    ventas.add(v);
                    totalIngresos = totalIngresos.add(v.getTotal());
                }
            }

        } catch (SQLException e) {
            log.log(Level.SEVERE, "Error al cargar ventas", e);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "No se pudieron cargar las ventas", null));
        }
    }

    /* -------- getters para JSF -------- */
    public List<Venta> getVentas()       { return ventas; }
    public BigDecimal getTotalIngresos() { return totalIngresos; }

    /* DTO */
    public static class Venta implements Serializable {
        private final int idCompra;
        private final String evento;
        private final String comprador;
        private final Date fecha;
        private final int cantidad;
        private final BigDecimal total;

        public Venta(int idCompra, String evento, String comprador,
                     Date fecha, int cantidad, BigDecimal total) {
            this.idCompra  = idCompra;
            this.evento    = evento;
            this.comprador = comprador;
            this.fecha     = fecha;
            this.cantidad  = cantidad;
            this.total     = total;
        }
        public int getIdCompra()   { return idCompra; }
        public String getEvento()  { return evento; }
        public String getComprador(){ return comprador; }
        public Date getFecha()     { return fecha; }
        public int getCantidad()   { return cantidad; }
        public BigDecimal getTotal(){ return total; }
    }
}
