package ingweb.web.controller;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;

import java.io.Serializable;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named(value = "echoController")
@RequestScoped
public class EchoController implements Serializable {
    private static final Logger logger =Logger.getLogger(EchoController.class.getName());

    private String texto;


    public void envio(){
        logger.log(Level.INFO, "Enviando texto ");
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }
}
