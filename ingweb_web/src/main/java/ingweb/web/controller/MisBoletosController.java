package ingweb.web.controller;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import javax.sql.DataSource;
import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
/**Controller para la vista de boletos.
 * @author Pérez López Leonardo
 * @version 1.0*/
@Named("misBoletosController")
@ViewScoped
public class MisBoletosController implements Serializable {
    /**private que sirve para mantener la version de la clase cuando se haya modificado.**/
    private static final long serialVersionUID = 1L;
    /**private que sirve para crear un objeto de tipo Logger para poder usarlo en la clase.**/
    private static final Logger logger = Logger.getLogger(MisBoletosController.class.getName());
/**private que sirve para establecer la conexion con la base de datos.**/
    @Resource(lookup = "java:/ingweb10DS")
    private DataSource dataSource;
/**private que sirve para obtener el id del usuario.**/
    @Inject
    private SessionController sessionController;
/**private que sirve para almacenar los boletos del usuario.**/
    private List<Ticket> tickets;
/**public que sirve para cargar los boletos del usuario.**/
    @PostConstruct
    public void init() {
        cargarTickets();
    }
/**private que sirve para cargar los boletos del usuario.**/
    private void cargarTickets() {
        tickets = new ArrayList<>();
        /**Consulta para obtener todos los boletos de un usuario.**/
        String sql = "SELECT c.id_compra, e.titulo, tb.nombre AS tipo, dc.cantidad, dc.subtotal, c.fecha_compra " +
                "FROM Compras c " +
                "JOIN DetallesCompra dc ON c.id_compra = dc.id_compra " +
                "JOIN Eventos e ON c.id_evento = e.id_evento " +
                "JOIN TiposBoletos tb ON dc.id_tipo = tb.id_tipo " +
                "WHERE c.id_usuario = ? " +
                "ORDER BY c.fecha_compra DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sessionController.getUserId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tickets.add(new Ticket(
                            rs.getInt("id_compra"),
                            rs.getString("titulo"),
                            rs.getString("tipo"),
                            rs.getInt("cantidad"),
                            rs.getBigDecimal("subtotal"),
                            rs.getTimestamp("fecha_compra")
                    ));
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error cargando boletos", e);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "No se pudieron cargar tus boletos", null));
        }
    }
/**public que sirve para obtener los boletos del usuario.**/
    public List<Ticket> getTickets() {
        return tickets;
    }
/**Método que sirve para obtener los datos de un boleto del usuario.**/
    public static class Ticket implements Serializable {
        private final int compraId;
        private final String titulo;
        private final String tipo;
        private final int cantidad;
        private final BigDecimal subtotal;
        private final Timestamp fechaCompra;
/**Método que para llenar los datos de un boleto del usuario.**/
        public Ticket(int compraId, String titulo, String tipo, int cantidad, BigDecimal subtotal, Timestamp fechaCompra) {
            this.compraId = compraId;
            this.titulo = titulo;
            this.tipo = tipo;
            this.cantidad = cantidad;
            this.subtotal = subtotal;
            this.fechaCompra = fechaCompra;
        }
        /**Getters y Setters de los datos de un boleto del usuario.**/
        public int getCompraId() { return compraId; }
        public String getTitulo() { return titulo; }
        public String getTipo() { return tipo; }
        public int getCantidad() { return cantidad; }
        public BigDecimal getSubtotal() { return subtotal; }
        public Timestamp getFechaCompra() { return fechaCompra; }
    }
}
