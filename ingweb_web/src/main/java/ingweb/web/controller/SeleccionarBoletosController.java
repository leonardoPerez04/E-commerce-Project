package ingweb.web.controller;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import javax.sql.DataSource;
import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controlador que permite al asistente seleccionar y comprar boletos
 * para un evento concreto.
 *
 * Flujo:
 *   1.  Se recibe idEvento (y opcionalmente preTipo) vía <f:viewParam>.
 *   2.  Se cargan los tipos de boleto disponibles para el evento.
 *   3.  El usuario escoge tipo y cantidad (1-5) → confirmarSeleccion().
 *   4.  El método valida límite de 5 boletos por usuario/evento, cupo disponible
 *       y realiza la compra en una transacción:
 *          • INSERT en Compras  (encabezado)
 *          • INSERT en DetallesCompra  (detalle de tipo + cantidad)
 *          • UPDATE en TiposBoletos (descontar cupo)
 */
@Named("seleccionarBoletosController")
@ViewScoped
public class SeleccionarBoletosController implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger log = Logger.getLogger(SeleccionarBoletosController.class.getName());

    /* ---------- Inyección de recursos ---------- */
    @Resource(lookup = "java:/ingweb10DS")
    private DataSource dataSource;

    @Inject                       // lo usas ya en otros controllers
    private SessionController session;

    /* ---------- Parámetros recibidos por URL ---------- */
    private int     idEvento;     // obligatorio
    private Integer preTipo;      // opcional (id_tipo pre-seleccionado)

    /* ---------- Propiedades para la vista ---------- */
    private final List<VerEventoAsistenteController.TipoBoleto> tipos = new ArrayList<>();
    private Integer selectedTipoId;   // bound al <h:selectOneMenu>
    private Integer cantidad;         // bound al <h:inputText>

    /* ---------- Carga inicial ---------- */
    @PostConstruct
    public void init() {
        cargarTipos();

        // Si venía un tipo “pre-seleccionado” desde el botón Comprar, aplicarlo
        if (preTipo != null) {
            tipos.stream()
                    .filter(t -> t.getIdTipo() == preTipo)
                    .findFirst()
                    .ifPresent(t -> selectedTipoId = preTipo);
        }
    }

    /** Trae de BD todos los tipos de boleto del evento. */
    private void cargarTipos() {
        String sql = "SELECT id_tipo, nombre, precio, cupo FROM TiposBoletos WHERE id_evento = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idEvento);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tipos.add(new VerEventoAsistenteController.TipoBoleto(
                            rs.getInt("id_tipo"),
                            rs.getString("nombre"),
                            rs.getBigDecimal("precio"),
                            rs.getInt("cupo")));
                }
            }
        } catch (SQLException e) {
            log.log(Level.SEVERE, "Error cargando tipos de boleto", e);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "No se pudieron cargar los tipos de boleto", null));
        }
    }

    /* ------------------------------------------------------------------ */
    /* ----------------------  Acción principal  ------------------------ */
    /* ------------------------------------------------------------------ */

    /**
     * Confirma la selección, valida reglas de negocio y registra la compra.
     * @return redirección a “Mis Boletos” o null si hay error.
     */
    public String confirmarSeleccion() {

        /* ---- Validaciones de entrada ---- */
        if (selectedTipoId == null || cantidad == null || cantidad <= 0) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN,
                            "Selecciona un tipo de boleto y una cantidad válida", null));
            return null;
        }
        if (cantidad > 5) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN,
                            "Máximo 5 boletos por compra", null));
            return null;
        }

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);       // --- INICIA TRANSACCIÓN ---

            /* 1) Bloqueo y lectura de cupo + precio */
            int cupoDisponible;
            BigDecimal precioUnit;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT cupo, precio FROM TiposBoletos WHERE id_tipo = ? FOR UPDATE")) {
                ps.setInt(1, selectedTipoId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Tipo de boleto inexistente");
                    cupoDisponible = rs.getInt("cupo");
                    precioUnit     = rs.getBigDecimal("precio");
                }
            }

            if (cupoDisponible < cantidad) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_ERROR,
                                "No hay cupo suficiente", null));
                conn.rollback();
                return null;
            }

            /* 2) Verificar que el usuario no exceda 5 boletos totales (evento) */
            int yaComprados;
            String sumSQL = """
                SELECT COALESCE(SUM(dc.cantidad),0)
                FROM Compras c
                JOIN DetallesCompra dc ON c.id_compra = dc.id_compra
                WHERE c.id_usuario = ? AND c.id_evento = ?
                """;
            try (PreparedStatement ps = conn.prepareStatement(sumSQL)) {
                ps.setInt(1, session.getUserId());
                ps.setInt(2, idEvento);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    yaComprados = rs.getInt(1);
                }
            }
            if (yaComprados + cantidad > 5) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_ERROR,
                                "Superas el límite de 5 boletos por evento", null));
                conn.rollback();
                return null;
            }

            /* 3) Insertar ENCABEZADO en Compras */
            long idCompra;
            BigDecimal total = precioUnit.multiply(BigDecimal.valueOf(cantidad));
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO Compras (id_usuario, id_evento, total) VALUES (?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {

                ps.setInt       (1, session.getUserId());
                ps.setInt       (2, idEvento);
                ps.setBigDecimal(3, total);
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    idCompra = keys.getLong(1);
                }
            }

            /* 4) Insertar DETALLE */
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO DetallesCompra (id_compra, id_tipo, cantidad, subtotal) "
                            + "VALUES (?,?,?,?)")) {

                ps.setLong      (1, idCompra);
                ps.setInt       (2, selectedTipoId);
                ps.setInt       (3, cantidad);
                ps.setBigDecimal(4, total);
                ps.executeUpdate();
            }

            /* 5) Actualizar cupo */
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE TiposBoletos SET cupo = cupo - ? WHERE id_tipo = ?")) {
                ps.setInt(1, cantidad);
                ps.setInt(2, selectedTipoId);
                ps.executeUpdate();
            }

            conn.commit();               // --- FIN TRANSACCIÓN OK ---

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO,
                            "Compra realizada correctamente", null));
            return "/basic/misBoletos?faces-redirect=true";

        } catch (SQLException e) {
            log.log(Level.SEVERE, "Error al procesar la compra", e);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "Error al procesar la compra", null));
            return null;
        }
    }

    /* ---------- Getters & Setters para JSF ---------- */

    public int getIdEvento() { return idEvento; }
    public void setIdEvento(int idEvento) { this.idEvento = idEvento; }

    public Integer getPreTipo() { return preTipo; }
    public void setPreTipo(Integer preTipo) { this.preTipo = preTipo; }

    public List<VerEventoAsistenteController.TipoBoleto> getTipos() { return tipos; }

    public Integer getSelectedTipoId() { return selectedTipoId; }
    public void setSelectedTipoId(Integer selectedTipoId) { this.selectedTipoId = selectedTipoId; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
}
