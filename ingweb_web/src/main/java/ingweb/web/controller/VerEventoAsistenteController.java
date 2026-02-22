package ingweb.web.controller;

import jakarta.annotation.Resource;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;

import javax.sql.DataSource;
import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("verEventoAsistenteController")
@ViewScoped
public class VerEventoAsistenteController implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Logger logger = Logger.getLogger(VerEventoAsistenteController.class.getName());
/**Establecemos la conexion con la base de datos.*/
    @Resource(lookup = "java:/ingweb10DS")
    private DataSource dataSource;
/**privates para almacenar los datos del evento y los tipos de boleto.*/
    private int idEvento;
    private Evento evento;
    private List<TipoBoleto> tipos;
/**public para cargar los datos del evento y los tipos de boleto.*/
    public void loadEvento() {
        tipos = new ArrayList<>();
        /**1) Cargo datos del evento.*/
        String sqlE = "SELECT id_evento, titulo, descripcion, fecha, lugar FROM Eventos WHERE id_evento = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlE)) {
            ps.setInt(1, idEvento);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    evento = new Evento(
                            rs.getInt("id_evento"),
                            rs.getString("titulo"),
                            rs.getString("descripcion"),
                            rs.getTimestamp("fecha"),
                            rs.getString("lugar")
                    );
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "Error cargando evento", ex);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "No se pudo cargar detalles del evento", null));
            return;
        }

        /**Cargo tipos de boleto del evento.*/
        String sqlT = "SELECT id_tipo, nombre, precio, cupo FROM TiposBoletos WHERE id_evento = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlT)) {
            ps.setInt(1, idEvento);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tipos.add(new TipoBoleto(
                            rs.getInt("id_tipo"),
                            rs.getString("nombre"),
                            rs.getBigDecimal("precio"),
                            rs.getInt("cupo")
                    ));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "Error cargando tipos de boleto", ex);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN,
                            "No se pudieron cargar tipos de boleto", null));
        }
    }
    public String seleccionarBoletos() {
        /**Usa el idEvento que ya cargaste con @ViewParam*/
        return "/basic/seleccionarBoletos?faces-redirect=true&idEvento=" + idEvento;
    }

    /**Getters y Setters de los privados.*/

    public int getIdEvento() { return idEvento; }
    public void setIdEvento(int idEvento) { this.idEvento = idEvento; }

    public Evento getEvento() { return evento; }
    public List<TipoBoleto> getTipos() { return tipos; }

    /**DTO para el Evento.**/
    public static class Evento implements Serializable {
        private final int id;
        private final String titulo, descripcion;
        private final Date fecha;
        private final String lugar;
        public Evento(int id, String titulo, String descripcion, Date fecha, String lugar) {
            this.id = id; this.titulo = titulo; this.descripcion = descripcion;
            this.fecha = fecha; this.lugar = lugar;
        }
        public int getId() { return id; }
        public String getTitulo() { return titulo; }
        public String getDescripcion() { return descripcion; }
        public Date getFecha() { return fecha; }
        public String getLugar() { return lugar; }
    }

    /**DTO para los tipos de boleto.**/
    public static class TipoBoleto implements Serializable {
        private final int idTipo;
        private final String nombre;
        private final BigDecimal precio;
        private final int cupo;
        public TipoBoleto(int idTipo, String nombre, BigDecimal precio, int cupo) {
            this.idTipo = idTipo; this.nombre = nombre;
            this.precio = precio; this.cupo = cupo;
        }
        /**Getters y Setters de las variables de un tipo de boleto.**/
        public int getIdTipo() { return idTipo; }
        public String getNombre() { return nombre; }
        public BigDecimal getPrecio() { return precio; }
        public int getCupo() { return cupo; }
    }
}
