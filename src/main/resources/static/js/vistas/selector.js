// Componente reutilizable: buscador de producto por codigo o nombre (IH-02)
import { get } from '../api.js';
import { esc, cant, unidad, pesos } from '../ui.js';

/**
 * Convierte un contenedor en un buscador de productos. Llama a alElegir(producto).
 */
export function selectorProducto(contenedor, alElegir, { placeholder = 'Código o nombre del producto', mostrarPrecio = true } = {}) {
  contenedor.innerHTML = `<input type="search" autocomplete="off" placeholder="${esc(placeholder)}" class="sel-q">
    <div class="resultados sel-res"></div>`;
  const q = contenedor.querySelector('.sel-q');
  const res = contenedor.querySelector('.sel-res');
  let lista = [];
  let temporizador;
  const pintar = () => {
    res.innerHTML = lista.map((r, i) => `<button type="button" class="resultado" data-i="${i}"><span><strong>${esc(r.producto.nombre)}</strong><br>
      <small class="sub">${esc(r.producto.codigo)} · stock ${cant(r.producto.stockActual)} ${unidad(r.producto.unidadMedida)}</small></span>
      ${mostrarPrecio ? `<span>${pesos(r.producto.precioVenta)}</span>` : ''}</button>`).join('');
  };
  const buscar = async () => {
    const texto = q.value.trim();
    if (!texto) { lista = []; pintar(); return; }
    lista = (await get('/catalogo/productos?q=' + encodeURIComponent(texto))).slice(0, 8);
    const exacto = lista.find(r => r.producto.codigo === texto);
    if (exacto) { elegir(exacto.producto); return; }
    pintar();
    return lista;
  };
  const elegir = p => { lista = []; pintar(); q.value = p.nombre; alElegir(p); };
  q.addEventListener('input', () => { clearTimeout(temporizador); temporizador = setTimeout(buscar, 250); });
  q.addEventListener('keydown', ev => {
    if (ev.key === 'Enter') { ev.preventDefault(); clearTimeout(temporizador); buscar().then(l => { if (l && l.length === 1) elegir(l[0].producto); }); }
    if (ev.key === 'ArrowDown') { const b = res.querySelector('button'); if (b) { ev.preventDefault(); b.focus(); } }
  });
  res.addEventListener('click', ev => { const b = ev.target.closest('[data-i]'); if (b) elegir(lista[Number(b.dataset.i)].producto); });
  return { enfocar: () => q.focus(), limpiar: () => { q.value = ''; lista = []; pintar(); } };
}
