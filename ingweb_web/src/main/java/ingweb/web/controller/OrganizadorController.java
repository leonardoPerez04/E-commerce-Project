package ingweb.web.controller;


import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import javax.sql.DataSource;
import java.io.Serializable;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.application.FacesMessage;
import java.sql.Timestamp;
import java.util.Date;
import jakarta.faces.view.ViewScoped;
import java.math.BigDecimal;
/**
 * Controller que sirve para gestionar los eventos de un organizador, así como su página principal
 * @author <NAME>
 *@version 1.0*/

@Named("organizadorController")
@ViewScoped
public class OrganizadorController implements Serializable {
    /**private que sirve para mantener la version de la clase cuando se haya modificado.**/
    private static final Logger logger = Logger.getLogger(OrganizadorController.class.getName());
    /**private que sirve para crear un objeto de tipo Logger para poder usarlo en la clase.**/
    private static final long serialVersionUID = 1L;
/**private que sirve para estabelecer la conexion con la base de datos.**/
    @Resource(lookup = "java:/ingweb10DS")
    private DataSource dataSource;
/**private que sirve para obtener el objeto de tipo SessionController para poder usarlo en la clase.**/
    @Inject
    private SessionController sessionController;

/**privates para almacenar los eventos cargados desde la base de datos y los almacena en una lista de eventos.**/
    private List<Evento> eventos;


    private String tipoNombre;
    private BigDecimal tipoPrecio;
    private Integer tipoCupo;


    private final List<TipoBoletoDTO> tiposNuevos = new ArrayList<>();

    private String nuevoTitulo;
    private String nuevaDescripcion;
    private String nuevoLugar;
    private int nuevoCupoTotal;
    private Date nuevaFecha;

    private int editarId;
    private String editarTitulo;
    private String editarDescripcion;
    private Date editarFecha;          // usando java.util.Date como en crearEvento
    private String editarLugar;
    private int editarCupoTotal;
/**Construct que carga todos los eventos desde la base de datos y los almacena en la lista de eventos.**/
    @PostConstruct
    public void init() {

        eventos = new ArrayList<>();
        cargarEventos();
    }

    public static class TipoBoletoDTO implements Serializable {
        private final String nombre;
        private final BigDecimal precio;
        private final Integer cupo;
        public TipoBoletoDTO(String n, BigDecimal p, Integer c) {
            this.nombre = n; this.precio = p; this.cupo = c;
        }
        public String getNombre()  { return nombre; }
        public BigDecimal getPrecio() { return precio; }
        public Integer getCupo()   { return cupo; }
    }

    public void agregarTipoBoleto() {
        if (tipoNombre == null || tipoPrecio == null || tipoCupo == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN,
                            "Debes indicar nombre, precio y cupo", null));
            return;
        }
        tiposNuevos.add(new TipoBoletoDTO(tipoNombre, tipoPrecio, tipoCupo));
        tipoNombre = null;
        tipoPrecio = null;
        tipoCupo   = null;
    }

    public void eliminarTipoBoleto(int index) {
        if (index >=0 && index < tiposNuevos.size()) {
            tiposNuevos.remove(index);
        }
    }
    public List<TipoBoletoDTO> getTiposNuevos() {
        return tiposNuevos;
    }
    public String      getTipoNombre() { return tipoNombre; }
    public void        setTipoNombre(String tipoNombre) { this.tipoNombre = tipoNombre; }
    public BigDecimal  getTipoPrecio() { return tipoPrecio; }
    public void        setTipoPrecio(BigDecimal tipoPrecio) { this.tipoPrecio = tipoPrecio; }
    public Integer     getTipoCupo()   { return tipoCupo; }
    public void        setTipoCupo(Integer tipoCupo) { this.tipoCupo = tipoCupo; }

/**Método que sirve para cargar los eventos de la base de datos*/
    private void cargarEventos() {
        String sql = "SELECT id_evento, titulo, fecha, lugar FROM Eventos WHERE id_organizador = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, sessionController.getUserId());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {

                    eventos.add(new Evento(
                            rs.getInt("id_evento"),
                            rs.getString("titulo"),
                            rs.getTimestamp("fecha").toLocalDateTime(),
                            rs.getString("lugar")
                    ));
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error al cargar eventos", e);
        }
    }

/**getter para obtener los eventos de la lista de eventos.**/
    public List<Evento> getEventos() {
        return eventos;
    }
/**public String que sirve para guardar un nuevo evento en la base de datos.**/
public String guardarEvento() {

    String sqlEvento = """
            INSERT INTO Eventos (titulo, descripcion, fecha, lugar, cupo_total, id_organizador)
            VALUES (?,?,?,?,?,?)
            """;

    try (Connection conn = dataSource.getConnection();
         // Indicamos que queremos la PK generada
         PreparedStatement stmtEvt =
                 conn.prepareStatement(sqlEvento, PreparedStatement.RETURN_GENERATED_KEYS)) {

        stmtEvt.setString   (1, nuevoTitulo);
        stmtEvt.setString   (2, nuevaDescripcion);
        stmtEvt.setTimestamp(3, new Timestamp(nuevaFecha.getTime()));
        stmtEvt.setString   (4, nuevoLugar);
        stmtEvt.setInt      (5, nuevoCupoTotal);
        stmtEvt.setInt      (6, sessionController.getUserId());

        int filas = stmtEvt.executeUpdate();
        if (filas == 0) throw new SQLException("No se insertó el evento");

        // ① Tomamos el id_evento recién creado
        int idEvento;
        try (ResultSet keys = stmtEvt.getGeneratedKeys()) {
            if (keys.next()) idEvento = keys.getInt(1);
            else throw new SQLException("No se obtuvo id_evento");
        }

        // ② Insertamos los tipos de boleto, si los hay
        if (!tiposNuevos.isEmpty()) {
            String sqlBoleto = """
                   INSERT INTO TiposBoletos (id_evento, nombre, precio, cupo)
                   VALUES (?,?,?,?)
                   """;
            try (PreparedStatement stmtBol = conn.prepareStatement(sqlBoleto)) {
                for (TipoBoletoDTO t : tiposNuevos) {
                    stmtBol.setInt       (1, idEvento);
                    stmtBol.setString    (2, t.getNombre());
                    stmtBol.setBigDecimal(3, t.getPrecio());
                    stmtBol.setInt       (4, t.getCupo());
                    stmtBol.addBatch();
                }
                stmtBol.executeBatch();
            }
        }

        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO,
                        "Evento creado correctamente", null));

        // Limpieza de estado local
        eventos.clear();        cargarEventos();
        tiposNuevos.clear();    // dejamos la lista vacía
        return "/basic/principalOrganizador?faces-redirect=true";

    } catch (SQLException e) {
        logger.log(Level.SEVERE, "Error al crear evento", e);
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR,
                        "No se pudo crear el evento", null));
        return null;
    }
}
/**public String que redirige al usuario a la vista de crear evento.**/
    public String crearEvento() {
        return "/basic/crearEvento?faces-redirect=true";
    }
/**public void que elimina un evento de la base de datos.**/
    public void eliminarEvento(int idEvento) {
        String sql = "DELETE FROM Eventos WHERE id_evento = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, idEvento);
            int affectedRows = stmt.executeUpdate();

            if (affectedRows > 0) {
                eventos.clear();
                cargarEventos();
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error al eliminar evento", e);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error al eliminar evento", null));
        }
    }
/**public String que sirve para editar un evento de la base de datos.**/
    public String editarEvento(int idEvento) {
        String sql = "SELECT titulo, descripcion, fecha, lugar, cupo_total "
                + "FROM Eventos WHERE id_evento = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, idEvento);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    // Carga los campos del bean
                    this.editarId = idEvento;
                    this.editarTitulo = rs.getString("titulo");
                    this.editarDescripcion = rs.getString("descripcion");
                    this.editarFecha = rs.getTimestamp("fecha");
                    this.editarLugar = rs.getString("lugar");
                    this.editarCupoTotal = rs.getInt("cupo_total");
                    return "/basic/editarEvento?faces-redirect=true";
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error al cargar evento para edición", e);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "No se pudo cargar el evento", null));
        }
        return null;
    }
/**public String que sirve para actualizar un evento de la base de datos.**/
    public String actualizarEvento() {
        String sql = "UPDATE Eventos SET titulo = ?, descripcion = ?, fecha = ?, lugar = ?, cupo_total = ? "
                + "WHERE id_evento = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, editarTitulo);
            stmt.setString(2, editarDescripcion);
            stmt.setTimestamp(3, new Timestamp(editarFecha.getTime()));
            stmt.setString(4, editarLugar);
            stmt.setInt(5, editarCupoTotal);
            stmt.setInt(6, editarId);

            int filas = stmt.executeUpdate();
            if (filas > 0) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Evento actualizado", null));
                // Refresca el listado
                eventos.clear();
                cargarEventos();
                return "/basic/principalOrganizador?faces-redirect=true";
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error al actualizar evento", e);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "No se pudo actualizar el evento", null));
        }
        return null;
    }
/**public void que sirve para cargar los datos de un evento en los campos del bean.**/
    public void prepararEdicion() {
        if (editarId <= 0) {
            return; // nada que cargar
        }
        String sql = "SELECT titulo, descripcion, fecha, lugar, cupo_total "
                + "FROM Eventos WHERE id_evento = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, editarId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    editarTitulo      = rs.getString("titulo");
                    editarDescripcion= rs.getString("descripcion");
                    editarFecha      = rs.getTimestamp("fecha");
                    editarLugar      = rs.getString("lugar");
                    editarCupoTotal  = rs.getInt("cupo_total");
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error al preparar edición", e);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "No se pudo cargar los datos del evento", null));
        }
    }
/**Getters y Setters de los campos del bean.**/
    public int getEditarId() { return editarId; }
    public void setEditarId(int editarId) { this.editarId = editarId; }

    public String getEditarTitulo() { return editarTitulo; }
    public void setEditarTitulo(String editarTitulo) { this.editarTitulo = editarTitulo; }

    public String getEditarDescripcion() { return editarDescripcion; }
    public void setEditarDescripcion(String editarDescripcion) { this.editarDescripcion = editarDescripcion; }

    public Date getEditarFecha() { return editarFecha; }
    public void setEditarFecha(Date editarFecha) { this.editarFecha = editarFecha; }

    public String getEditarLugar() { return editarLugar; }
    public void setEditarLugar(String editarLugar) { this.editarLugar = editarLugar; }

    public int getEditarCupoTotal() { return editarCupoTotal; }
    public void setEditarCupoTotal(int editarCupoTotal) { this.editarCupoTotal = editarCupoTotal; }

    public String getNuevoTitulo() {
        return nuevoTitulo;
    }

    public void setNuevoTitulo(String nuevoTitulo) {
        this.nuevoTitulo = nuevoTitulo;
    }

    public String getNuevaDescripcion() {
        return nuevaDescripcion;
    }

    public void setNuevaDescripcion(String nuevaDescripcion) {
        this.nuevaDescripcion = nuevaDescripcion;
    }

    public Date getNuevaFecha() {
        return nuevaFecha;
    }
    public void setNuevaFecha(Date nuevaFecha) {
        this.nuevaFecha = nuevaFecha;
    }

    public String getNuevoLugar() {
        return nuevoLugar;
    }

    public void setNuevoLugar(String nuevoLugar) {
        this.nuevoLugar = nuevoLugar;
    }

    public int getNuevoCupoTotal() {
        return nuevoCupoTotal;
    }

    public void setNuevoCupoTotal(int nuevoCupoTotal) {
        this.nuevoCupoTotal = nuevoCupoTotal;
    }

}

