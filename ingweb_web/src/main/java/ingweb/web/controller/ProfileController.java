package ingweb.web.controller;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.Serializable;
import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.faces.view.ViewScoped;
/**
 *@author Pérez López Leonardo
 * @version 1.0
 * Controlller para ver el perfil de un usuario ORGANIZADOR*/
@Named("profileController")
@ViewScoped
public class ProfileController implements Serializable {
    /**private que sirve para mantener la version de la clase cuando se haya modificado.**/
    private static final Logger logger = Logger.getLogger(ProfileController.class.getName());
    /**private que sirve para crear un objeto de tipo Logger para poder usarlo en la clase.**/
    private static final long serialVersionUID = 1L;
/**Establecemos la conexion con la base de datos.**/
    @Resource(lookup = "java:/ingweb10DS")
    private DataSource dataSource;
/**Obtenemos el objeto SessionController para poder obtener el id del usuario.**/
    @Inject
    private SessionController sessionController;
/**privates para almacenar los datos del usuario.**/
    private int userId;
    private String nombre;
    private String correo;
    private String contrasena;
/**private que sirve para almacenar si los datos del usuario han sido actualizados o no.**/
    private boolean datosActualizados = false;
    /**public que sirve para obtener si los datos del usuario han sido actualizados o no.**/
    public boolean isDatosActualizados() {
        return datosActualizados;
    }
/**Construct de la clase ProfileController, que carga los datos del usuario.**/
    @PostConstruct
    public void init() {
        userId = sessionController.getUserId();
        cargarPerfil();
    }
/**private que carga los datos del usuario.**/
    private void cargarPerfil() {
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
/**public que actualiza los datos del usuario.**/
    public String actualizarPerfil() {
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
/**public que elimina la cuenta del usuario.**/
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

    /**Getter y Setter de los datos del usuario.**/

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
}
