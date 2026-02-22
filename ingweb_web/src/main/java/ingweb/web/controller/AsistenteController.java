package ingweb.web.controller;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.view.ViewScoped;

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
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
/**
 * @author Pérez Lépez Leonardo
 * Controlador para la vista de eventos.
 * @version 1.0*/

/**Este bean sirve para controlar todo lo relacionado con la pagina principal del Asistente*/
@Named("asistenteController")
@ViewScoped
public class AsistenteController implements Serializable {
    /**Sirve para mantener la version de la clase cuando se haya modificado.**/
    private static final long serialVersionUID = 1L;
    /**Sirve para crear un objeto de tipo Logger para poder usarlo en la clase.**/
    private static final Logger logger = Logger.getLogger(AsistenteController.class.getName());
/**Sirve para establecer la conexion con la base de datos.*/
    @Resource(lookup = "java:/ingweb10DS")
    private DataSource dataSource;
/**Lista donde se incluyen todos los eventos cargados desde la base de datos.*/
    private List<Evento> eventos;
/**Construct que carga todos los eventos desde la base de datos y los almacena en la lista de eventos.**/
    @PostConstruct
    public void init() {
        eventos = new ArrayList<>();
        cargarEventos();
    }

/**Metodo que permite recargar los eventos desde la base de datos al momento más actual*/
    public void recargar() {
        cargarEventos();
    }

/**Metodo para cargar los eventos desde la base de datos y los almacena en la lista de eventos.**/
    private void cargarEventos() {
        eventos.clear();
        String sql = "SELECT e.id_evento, e.titulo, e.descripcion, e.fecha, e.lugar " +
                "FROM Eventos e ORDER BY e.fecha";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                eventos.add(new Evento(
                        rs.getInt("id_evento"),
                        rs.getString("titulo"),
                        rs.getString("descripcion"),
                        rs.getTimestamp("fecha"),  // Timestamp es java.util.Date
                        rs.getString("lugar")
                ));
            }
            logger.info("Eventos cargados: " + eventos.size());
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error al cargar eventos", e);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "Error al cargar eventos", null));
        }
    }
/**Metodo que permite obtener los eventos de la lista de eventos*/
    public List<Evento> getEventos() {
        return eventos;
    }

/**Metodo que permite obtener el evento de la lista de eventos según su id*/
    public static class Evento implements Serializable {
        private static final long serialVersionUID = 1L;
/**Variables para almacenar los datos de un evento.**/
        private final int id;
        private final String titulo;
        private final String descripcion;
        private final Date fecha;
        private final String lugar;
/**Metodo constructor que recibe los datos de un evento y los almacena en sus respectivas variables.**/
        public Evento(int id, String titulo, String descripcion,
                      Date fecha, String lugar) {
            this.id = id;
            this.titulo = titulo;
            this.descripcion = descripcion;
            this.fecha = fecha;
            this.lugar = lugar;
        }
/**Getters y Setters de las variables de un evento.**/
        public int getId() { return id; }
        public String getTitulo() { return titulo; }
        public String getDescripcion() { return descripcion; }
        public Date getFecha() { return fecha; }
        public String getLugar() { return lugar; }
    }
}

