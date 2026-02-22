package ingweb.web.controller;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.faces.context.FacesContext;
import javax.sql.DataSource;
import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
/**
 * @author Pérez López Leonardo
 * @version 1.0
 * Controller para proporcionar al organizador sus estadísticas de eventos.
 * */
@Named("estadisticasController")
@ViewScoped
public class EstadisticasController implements Serializable {
    private static final Logger logger = Logger.getLogger(EstadisticasController.class.getName());
    private static final long serialVersionUID = 1L;
/**Establecemos la conexión con la base de datos.*/
    @Resource(lookup = "java:/ingweb10DS")
    private DataSource dataSource;
/**Inject para tener un control en la sesión del usuario.*/
    @Inject
    private SessionController sessionController;
/**Métodos para obtener los datos de la base de datos.*//**/
    private int totalEventos;
    private int totalBoletosVendidos;
    private BigDecimal totalIngresos;
    private List<EventStat> topEventos;
/**Construct que carga los eventos en un arrayList y carga las estadísticas correspondientes*/
    @PostConstruct
    public void init() {
        topEventos = new ArrayList<>();
        cargarEstadisticas();
    }
/**Metodo para cargar las estadísticas de eventos y boletos vendidos.*/
    private void cargarEstadisticas() {
        int orgId = sessionController.getUserId();

        // Total de eventos
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT COUNT(*) FROM Eventos WHERE id_organizador = ?")) {
            stmt.setInt(1, orgId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) totalEventos = rs.getInt(1);
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error calculando totalEventos", e);
        }

        /**Consulta para obtener el total de ingresos por evento.*/
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT COALESCE(SUM(c.total),0) FROM Compras c " +
                             " JOIN Eventos e ON c.id_evento = e.id_evento " +
                             " WHERE e.id_organizador = ?")) {
            stmt.setInt(1, orgId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) totalIngresos = rs.getBigDecimal(1);
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error calculando totalIngresos", e);
            totalIngresos = BigDecimal.ZERO;
        }

        /**Consulta para obtener el total de boletos vendidos por evento.*/
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT COALESCE(SUM(dc.cantidad),0) FROM DetallesCompra dc " +
                             " JOIN Compras c ON dc.id_compra = c.id_compra " +
                             " JOIN Eventos e ON c.id_evento = e.id_evento " +
                             " WHERE e.id_organizador = ?")) {
            stmt.setInt(1, orgId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) totalBoletosVendidos = rs.getInt(1);
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error calculando totalBoletosVendidos", e);
        }

        /**Consulta para obtener el top 5 de eventos más vendidos y sus ingresos.*/
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT e.titulo, COALESCE(SUM(dc.subtotal),0) AS ingreso, " +
                             "       COALESCE(SUM(dc.cantidad),0) AS vendidos " +
                             " FROM DetallesCompra dc " +
                             " JOIN Compras c ON dc.id_compra = c.id_compra " +
                             " JOIN Eventos e ON c.id_evento = e.id_evento " +
                             " WHERE e.id_organizador = ? " +
                             " GROUP BY e.id_evento, e.titulo " +
                             " ORDER BY ingreso DESC LIMIT 5")) {
            stmt.setInt(1, orgId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    topEventos.add(new EventStat(
                            rs.getString("titulo"),
                            rs.getInt("vendidos"),
                            rs.getBigDecimal("ingreso")
                    ));
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error cargando topEventos", e);
        }
    }

    // Getters
/**Getter y Setters*/
    public int getTotalEventos() { return totalEventos; }
    public int getTotalBoletosVendidos() { return totalBoletosVendidos; }
    public BigDecimal getTotalIngresos() { return totalIngresos; }
    public List<EventStat> getTopEventos() { return topEventos; }
/**Metodo para implementar la sección de estadísticas */
    // DTO para estadísticas de evento
    public static class EventStat implements Serializable {
        private final String titulo;
        private final int vendidos;
        private final BigDecimal ingreso;
        public EventStat(String titulo, int vendidos, BigDecimal ingreso) {
            this.titulo = titulo; this.vendidos = vendidos; this.ingreso = ingreso;
        }
        public String getTitulo() { return titulo; }
        public int getVendidos() { return vendidos; }
        public BigDecimal getIngreso() { return ingreso; }
    }
}
