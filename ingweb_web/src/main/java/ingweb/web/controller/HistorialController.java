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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
/**
 * @author Pérez López Leonardo
 * Controlller para ver el historial de eventos de un usuario ASISTENTE
 * @version 1.0*/
@Named("historialController")
@ViewScoped
public class HistorialController implements Serializable {
    /**private que sirve para mantener la version de la clase cuando se haya modificado.**/
    private static final long serialVersionUID = 1L;
    /**private que sirve para crear un objeto de tipo Logger para poder usarlo en la clase.**/
    private static final Logger logger = Logger.getLogger(HistorialController.class.getName());
/**Establecemos la conexion con la base de datos.**/
    @Resource(lookup = "java:/ingweb10DS")
    private DataSource dataSource;
/**Inject para SessionController, que nos permite obtener el id del usuario.**/
    @Inject
    private SessionController sessionController;
/**Almacena los eventos del historial.**/
    private List<HistorialItem> historial;
/**Construct de la clase HistorialController, que carga los eventos del historial.**/
    @PostConstruct
    public void init() {
        cargarHistorial();
    }
/**Metedo que permite cargar los eventos del historial.**/
    private void cargarHistorial() {
        /**Define el historial como una lista de HistorialItem, donde cada HistorialItem contiene los datos de un evento del historial.**/
        historial = new ArrayList<>();
        /**Consulta para obtener todos las compras de un usuario ASISTENTE*/
        String sql = "SELECT DISTINCT e.id_evento, e.titulo, e.fecha, e.lugar, bv.fecha_validacion " +
                "FROM BoletosValidados bv " +
                "JOIN Compras c ON bv.id_compra = c.id_compra " +
                "JOIN Eventos e ON c.id_evento = e.id_evento " +
                "WHERE c.id_usuario = ? AND bv.validado = TRUE " +
                "ORDER BY bv.fecha_validacion DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sessionController.getUserId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    historial.add(new HistorialItem(
                            rs.getInt("id_evento"),
                            rs.getString("titulo"),
                            rs.getTimestamp("fecha"),
                            rs.getString("lugar"),
                            rs.getTimestamp("fecha_validacion")
                    ));
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error cargando historial", e);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "No se pudo cargar tu historial.", null));
        }
    }
/**Método que permite obtener el historial de eventos del usuario ASISTENTE.*/
    public List<HistorialItem> getHistorial() {
        return historial;
    }
/**Método que permite obtener los datos de un evento del historial.*/
    public static class HistorialItem implements Serializable {
        private final int eventoId;
        private final String titulo;
        private final Timestamp fechaEvento;
        private final String lugar;
        private final Timestamp fechaValidacion;
/**Método que permite obtener los datos de un evento del historial.*/
        public HistorialItem(int eventoId, String titulo, Timestamp fechaEvento, String lugar, Timestamp fechaValidacion) {
            this.eventoId = eventoId;
            this.titulo = titulo;
            this.fechaEvento = fechaEvento;
            this.lugar = lugar;
            this.fechaValidacion = fechaValidacion;
        }
/**Getters y Setters de los datos de un evento del historial.**/
        public int getEventoId() { return eventoId; }
        public String getTitulo() { return titulo; }
        public Timestamp getFechaEvento() { return fechaEvento; }
        public String getLugar() { return lugar; }
        public Timestamp getFechaValidacion() { return fechaValidacion; }
    }
}
