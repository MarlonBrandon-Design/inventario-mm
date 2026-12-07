package co.manantial.inventario.modelo.catalogo;

/**
 * Semaforo de IU-03.
 * ROJO: stock en cero o con lote caducado. AMARILLO: stock en o bajo el minimo, lote proximo a vencer
 * o perecedero en exceso. VERDE: estado optimo.
 */
public enum EstadoStock { ROJO, AMARILLO, VERDE }
