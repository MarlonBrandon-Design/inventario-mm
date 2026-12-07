package co.manantial.inventario.modelo.catalogo;

public enum TipoMovimiento {
    ENTRADA, SALIDA_VENTA, MERMA, AJUSTE_POSITIVO, AJUSTE_NEGATIVO, APERTURA_PADRE, APERTURA_HIJO;

    /** true si el movimiento suma al stock. */
    public boolean suma() {
        return this == ENTRADA || this == AJUSTE_POSITIVO || this == APERTURA_HIJO;
    }
}
