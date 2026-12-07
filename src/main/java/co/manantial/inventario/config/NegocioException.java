package co.manantial.inventario.config;

/**
 * Error de una regla de negocio. El codigo permite a la Vista reaccionar
 * (por ejemplo REQUIERE_APERTURA para ofrecer abrir un empaque Padre).
 */
public class NegocioException extends RuntimeException {

    private final String codigo;
    private final transient Object datos;

    public NegocioException(String codigo, String mensaje) {
        this(codigo, mensaje, null);
    }

    public NegocioException(String codigo, String mensaje, Object datos) {
        super(mensaje);
        this.codigo = codigo;
        this.datos = datos;
    }

    public String getCodigo() { return codigo; }
    public Object getDatos() { return datos; }
}
