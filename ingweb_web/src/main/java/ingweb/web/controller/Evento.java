package ingweb.web.controller;

import java.io.Serializable;
import java.time.LocalDateTime;
/**
 * @author Pérez López Leonardo
 * @version 1.0
 * Clase que representa un evento.*/
public class Evento implements Serializable {
    /**private que sirve para mantener la version de la clase cuando se haya modificado.*/
    private static final long serialVersionUID = 1L;
/**Donde vamos almacenar todos los datos de un evento.*/
    private int id;
    private String titulo;
    private LocalDateTime fecha;
    private String lugar;
/**Método que sirve para llenar los datos de un evento desde la base de datos y almacenarlos en sus respectivas variables.**/
    public Evento(int id, String titulo, LocalDateTime fecha, String lugar) {
        this.id = id;
        this.titulo = titulo;
        this.fecha = fecha;
        this.lugar = lugar;
    }
/**Getters y setters de las variables de un evento.**/
    public int getId() { return id; }
    public String getTitulo() { return titulo; }
    public LocalDateTime getFecha() { return fecha; }
    public String getLugar() { return lugar; }
}
