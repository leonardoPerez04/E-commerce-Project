package ingweb.web.controller;

import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
/**
 * @author Pérez López Leonardo
 * @version 1.0
 * Controller que sirve para obtener los datos de sesión del usuario que está ingresando*/
@Named("sessionController")
@SessionScoped
public class SessionController implements Serializable {
    private int userId;
    private String correo;
    private String rol;
/**public que sirve para cerrar sesión del usuario*/
    public String logout() {
        FacesContext facesCtx = FacesContext.getCurrentInstance();
        ExternalContext extCtx = facesCtx.getExternalContext();
        extCtx.invalidateSession();
        return "/basic/login?faces-redirect=true";
    }

    // getters y setters
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
}
