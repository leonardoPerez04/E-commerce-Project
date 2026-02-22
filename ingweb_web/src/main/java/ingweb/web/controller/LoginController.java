package ingweb.web.controller;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import javax.sql.DataSource;
import java.io.Serializable;
import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;
/**
 * @author Pérez Lépez Leonardo
 * @version 1.0*/
/**
 * Bean que controla el proceso de login y registro de usuarios.
 * Se conecta al DataSource configurado en WildFly.
 */
@Named(value = "loginController")
@RequestScoped
public class LoginController implements Serializable {
    private static final Logger logger = Logger.getLogger(LoginController.class.getName());

    @Resource(lookup = "java:/ingweb10DS")
    private DataSource dataSource;

    /** Todos los datos introducidos por el usuario en el formulario de login*/
    private String correo;
    private String contrasena;
    private String mensaje;
    private String rol;
    private String nombre;

    /** Inject para tener un control en la sesión de cada usuario
     * viene del controller SessionController*/
    @Inject
    private SessionController sessionController;
    /** Construct para inicializar el bean*/
    @PostConstruct
    public void init() {
        logger.info("LoginController inicializado.");
    }

    /** Método para recuperar la contraseña de un usuario en caso de que no recuerde cual sea*/
    public String recuperarContrasena(){
        /** Consulta para obtener la contraseña respecto al correo introducido por el usuario*/
        String sql = "SELECT contrasena FROM Usuarios WHERE correo = ?";
/** Iniciamos una conexión a la base de datos y la ejecutamos con el preparedStatement*/
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, correo);
            ResultSet rs = stmt.executeQuery();
/** Si el usuario tiene una contraseña se muestra, si no se muestra un mensaje de error*/
            if (rs.next()) {
                String pass = rs.getString("contrasena");
                mensaje = "Tu contraseña registrada es: " + pass;
            } else {
                mensaje = "No se encontró un usuario con ese correo.";
            }
/** Para notificar que hubo un error en la consulta, se utiliza el catch y se muestra un mensaje de error*/
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error al recuperar contraseña", e);
            mensaje = "Error del sistema. Intenta más tarde.";
        }

        return null;
    }
/**Metodo para registrar un nuevo usuario en la base de datos*/
    public String registrarUsuario(){
        /**Consulta para registrar un nuevo usuario en la base de datos, utilizando preparedStatement*/
        String sql = "INSERT INTO Usuarios (nombre, correo, contrasena, rol) VALUES (?, ?, ?, ?)";
/**Iniciamos una conexion a la base de datos y la ejecutamos con el preparedStatement*/
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
/**Asignamos cada dato correspondiente del usuario a la base de datos
 * si el registro fue exitoso se muestra un mensaje de exito, sino se muestra un mensaje de error*/
            stmt.setString(1, nombre);
            stmt.setString(2, correo);
            stmt.setString(3, contrasena);
            stmt.setString(4, rol);

            stmt.executeUpdate();
            mensaje = "Registro exitoso. Ahora puedes iniciar sesión.";
            return "login?faces-redirect=true";

        } catch (SQLIntegrityConstraintViolationException e) {
            mensaje = "El correo ya está registrado.";
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error al registrar usuario", e);
            mensaje = "Error del sistema. Intenta más tarde.";
        }

        return null;
    }

/**Método para iniciar sesión en la base de datos, utilizando preparedStatement
 * si la sesion es correcta, te envia a cada página principal dependiendo del rol*/
    public String login() {
        String sql = "SELECT id_usuario, rol FROM Usuarios WHERE correo = ? AND contrasena = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, correo);
            stmt.setString(2, contrasena);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    // Primera y única vez que avanzamos el cursor
                    int id = rs.getInt("id_usuario");
                    String rolDb = rs.getString("rol");

                    // Guardamos en sesión
                    sessionController.setUserId(id);
                    sessionController.setCorreo(correo);
                    sessionController.setRol(rolDb);

                    logger.info("Inicio de sesión exitoso para el rol: " + rolDb);

                    // Redirigimos según rol
                    if ("ORGANIZADOR".equals(rolDb)) {
                        return "/basic/principalOrganizador?faces-redirect=true";
                    } else if ("ASISTENTE".equals(rolDb)) {
                        return "/basic/principalAsistente?faces-redirect=true";
                    }
                } else {
                    // Si no hay filas, credenciales incorrectas
                    mensaje = "Correo o contraseña incorrectos";
                    logger.warning("Intento fallido de inicio de sesión.");
                }
            }

        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error en login", e);
            mensaje = "Error del sistema. Intenta más tarde.";
        }
        // Si llegamos aquí, permanecemos en login.xhtml y vemos el mensaje
        return null;
    }

/**Getter y Setter de los atributos de la clase LoginController*/
    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }
}
