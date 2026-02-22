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
import java.util.logging.Level;
import java.util.logging.Logger;
/**
 * @author Pérez López Leonardo
 * Controlller para ver el perfil de un usuario ASISTENTE
 * @version 1.0*/
@Named("perfilAsistenteController")
@ViewScoped
public class PerfilAsistenteController implements Serializable {
    /**private que sirve para mantener la version de la clase cuando se haya modificado.**/
    private static final long serialVersionUID = 1L;
    /**private que sirve para crear un objeto de tipo Logger para poder usarlo en la clase.**/
    private static final Logger logger = Logger.getLogger(PerfilAsistenteController.class.getName());
/**Establecemos la conexion con la base de datos.**/
    @Resource(lookup = "java:/ingweb10DS")
    private DataSource dataSource;
/**private que sirve para obtener el id del usuario.**/
    @Inject
    private SessionController sessionController;
/**privates que sirven para almacenar los datos del usuario.**/
    private int userId;
    private String nombre;
    private String correo;
    private String contrasena;
    private String mensaje;
/**Construct de la clase PerfilAsistenteController, que carga los datos del usuario.**/
    @PostConstruct
    public void init() {
        userId = sessionController.getUserId();
        cargarUsuario();
    }
    /**private que sirve para almacenar si los datos del usuario han sido actualizados o no.**/
    private boolean datosActualizados = false;
    /**public que sirve para obtener si los datos del usuario han sido actualizados o no.**/
    public boolean isDatosActualizados() {
        return datosActualizados;
    }
/**Sirve para cargar los datos del usuario.**/
    private void cargarUsuario() {
        String sql = "SELECT nombre, correo, contrasena FROM Usuarios WHERE id_usuario = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    nombre     = rs.getString("nombre");
                    correo     = rs.getString("correo");
                    contrasena = rs.getString("contrasena");
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error al cargar perfil", e);
            FacesContext.getCurrentInstance()
                    .addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "No se pudo cargar tu perfil", null));
        }
    }
/**Sirve para guardar los cambios realizados en los datos del usuario.**/
    public String guardarCambios() {
        String sql = "UPDATE Usuarios SET nombre=?, correo=?, contrasena=? WHERE id_usuario = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, nombre);
            stmt.setString(2, correo);
            stmt.setString(3, contrasena);
            stmt.setInt(4, userId);

            int filas = stmt.executeUpdate();
            if (filas > 0) {
                // Actualizar correo en sesión
                sessionController.setCorreo(correo);
                FacesContext.getCurrentInstance()
                        .addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                                "Perfil actualizado", null));
                datosActualizados = true;
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error al actualizar perfil", e);
            FacesContext.getCurrentInstance()
                    .addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "No se pudo actualizar tu perfil", null));
        }
        return null; // recarga la misma vista
    }
/**Sirve para eliminar la cuenta del usuario.**/
    public String eliminarCuenta() {
        String sql = "DELETE FROM Usuarios WHERE id_usuario = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            int filas = stmt.executeUpdate();
            if (filas > 0) {
                // invalidar sesión y volver al login
                return sessionController.logout();
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error al eliminar cuenta", e);
            FacesContext.getCurrentInstance()
                    .addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "No se pudo eliminar tu cuenta", null));
        }
        return null;
    }

    /**Getters y Setters de los datos del usuario.**/
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    public String getMensaje() { return mensaje; }

}
