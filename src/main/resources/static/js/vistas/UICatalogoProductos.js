// UICatalogoProductos: CU Gestionar productos (RF-03) y estructura Padre-Hijo (RF-04)
import { get, post, put } from '../api.js';
import { t } from '../i18n.js';
import { esc, pesos, cant, unidad, chipEstado, tabla, abrirModal, cerrarModal, aviso, mostrarError, leerFormulario, confirmar } from '../ui.js';

export async function render(cont) {
  let pestana = 'productos';
  cont.innerHTML = `<h1>${t('catalogo')}</h1>
    <div class="pestanas"><button class="activa" data-tab="productos">${t('productos')}</button><button data-tab="categorias">${t('categorias')}</button></div>
    <div id="vista"></div>`;
  cont.querySelectorAll('[data-tab]').forEach(b => b.onclick = () => {
    pestana = b.dataset.tab;
    cont.querySelectorAll('[data-tab]').forEach(x => x.classList.toggle('activa', x === b));
    pestana === 'productos' ? productos(cont.querySelector('#vista')) : categorias(cont.querySelector('#vista'));
  });
  await productos(cont.querySelector('#vista'));
}

async function productos(v) {
  const [categorias, proveedores] = await Promise.all([get('/catalogo/categorias'), get('/compras/proveedores')]);
  v.innerHTML = `<div class="fila" style="margin-bottom:12px"><label style="flex:3">${t('buscar')}<input type="search" id="q" placeholder="${t('buscarProducto')}"></label>
    <label class="check" style="flex:0 0 auto"><input type="checkbox" id="inactivos"> Mostrar inactivos</label>
    <button class="btn primario" id="nuevo">+ ${t('nuevo')} producto</button></div><div id="lista"></div>`;
  let lista = [];
  const cargar = async () => {
    lista = await get(`/catalogo/productos?q=${encodeURIComponent(v.querySelector('#q').value)}&soloActivos=${!v.querySelector('#inactivos').checked}`);
    v.querySelector('#lista').innerHTML = tabla([
      { t: t('estado'), html: r => r.producto.activo ? chipEstado(r.estado, r.motivoEstado) : '<span class="chip gris">Inactivo</span>' },
      { t: t('codigo'), v: r => r.producto.codigo }, { t: t('nombre'), v: r => r.producto.nombre },
      { t: t('categoria'), v: r => r.producto.categoriaNombre },
      { t: t('precioCompra'), num: true, v: r => pesos(r.producto.precioCompra) },
      { t: t('precioVenta'), num: true, v: r => pesos(r.producto.precioVenta) },
      { t: t('stock'), num: true, v: r => `${cant(r.producto.stockActual)} ${unidad(r.producto.unidadMedida)}` },
      { t: 'Mín / Máx', num: true, v: r => `${cant(r.producto.stockMinimo)} / ${cant(r.producto.stockMaximo)}` },
      { t: 'Padre', v: r => r.producto.productoPadreNombre ? `${r.producto.productoPadreNombre} ×${cant(r.producto.factorConversion)}` : '' },
      { t: t('acciones'), html: (r) => `<button class="btn enlace" data-ed="${r.producto.id}">${t('editar')}</button>
        <button class="btn enlace" data-act="${r.producto.id}" data-v="${!r.producto.activo}">${r.producto.activo ? t('inactivar') : t('activar')}</button>` }
    ], lista);
  };
  let temporizador;
  v.querySelector('#q').oninput = () => { clearTimeout(temporizador); temporizador = setTimeout(cargar, 250); };
  v.querySelector('#inactivos').onchange = cargar;
  v.querySelector('#nuevo').onclick = () => formulario(null, categorias, proveedores, lista, cargar);
  v.querySelector('#lista').onclick = async ev => {
    const ed = ev.target.closest('[data-ed]');
    if (ed) formulario(lista.find(r => r.producto.id === Number(ed.dataset.ed)).producto, categorias, proveedores, lista, cargar);
    const act = ev.target.closest('[data-act]');
    if (act) {
      const activar = act.dataset.v === 'true';
      if (!activar && !await confirmar('¿Inactivar el producto? Se conserva su historial y deja de aparecer en ventas.', { aceptar: t('inactivar'), peligro: true })) return;
      try { await post(`/catalogo/productos/${act.dataset.act}/activo`, { activo: activar }); cargar(); } catch (e) { mostrarError(e); }
    }
  };
  await cargar();
}

function formulario(p, categorias, proveedores, lista, recargar) {
  const padres = lista.map(r => r.producto).filter(x => !x.productoPadreId && (!p || x.id !== p.id));
  const sel = (valor, actual) => String(valor) === String(actual ?? '') ? 'selected' : '';
  const m = abrirModal(`<h3>${p ? t('editar') : t('nuevo')} producto</h3>
    <form class="rejilla">
      <div class="rejilla f2">
        <label>${t('codigo')} (código de barras / SKU)<input name="codigo" required maxlength="40" value="${esc(p?.codigo ?? '')}"></label>
        <label>${t('nombre')}<input name="nombre" required maxlength="120" value="${esc(p?.nombre ?? '')}"></label>
        <label>${t('categoria')}<select name="categoriaId" required>${categorias.filter(c => c.activa).map(c => `<option value="${c.id}" ${sel(c.id, p?.categoriaId)}>${esc(c.nombre)}</option>`).join('')}</select></label>
        <label>${t('proveedor')}<select name="proveedorId"><option value="">—</option>${proveedores.map(x => `<option value="${x.id}" ${sel(x.id, p?.proveedorId)}>${esc(x.empresaMarca)}</option>`).join('')}</select></label>
        <label>${t('unidad')}<select name="unidadMedida">${['UNIDAD', 'KG', 'L'].map(u => `<option ${sel(u, p?.unidadMedida ?? 'UNIDAD')}>${u}</option>`).join('')}</select></label>
        <div><label class="check"><input type="checkbox" name="esFraccionado" ${p?.esFraccionado ? 'checked' : ''}> Se vende a granel (por peso, 3 decimales)</label>
          <label class="check"><input type="checkbox" name="esPerecedero" ${p?.esPerecedero ? 'checked' : ''}> Perecedero</label></div>
        <label>${t('precioCompra')}<input type="number" name="precioCompra" min="1" step="1" required value="${p?.precioCompra ?? ''}"></label>
        <label>${t('precioVenta')}<input type="number" name="precioVenta" min="1" step="1" required value="${p?.precioVenta ?? ''}"></label>
        <label>${t('stockMin')}<input type="number" name="stockMinimo" min="0" step="0.001" required value="${p?.stockMinimo ?? 0}"></label>
        <label>${t('stockMax')}<input type="number" name="stockMaximo" min="0" step="0.001" required value="${p?.stockMaximo ?? 0}"></label>
        ${p ? '' : `<label>${t('stockInicial')} (opcional)<input type="number" name="stockInicial" min="0" step="0.001" value=""></label>
        <label>${t('vencimientoStockInicial')}<input type="date" name="fechaVencimiento" value=""></label>`}
      </div>
      <fieldset style="border:1px solid var(--borde);border-radius:8px"><legend>Fraccionamiento Padre-Hijo (opcional)</legend>
        <div class="rejilla f2">
          <label>Producto padre (empaque mayorista)<select name="productoPadreId"><option value="">Ninguno</option>
            ${padres.map(x => `<option value="${x.id}" ${sel(x.id, p?.productoPadreId)}>${esc(x.nombre)}</option>`).join('')}</select></label>
          <label>Factor de conversión (unidades de este producto por 1 padre)<input type="number" name="factorConversion" min="0.001" step="0.001" value="${p?.factorConversion ?? ''}"></label>
        </div></fieldset>
      <div id="f-error"></div>
      <div class="acciones"><button type="button" class="btn secundario" data-cerrar>${t('cancelar')}</button><button class="btn primario">${t('guardar')}</button></div>
    </form>`, { ancho: true });
  m.querySelector('form').onsubmit = async ev => {
    ev.preventDefault();
    const d = leerFormulario(ev.target);
    d.categoriaId = Number(d.categoriaId);
    d.proveedorId = d.proveedorId ? Number(d.proveedorId) : null;
    d.productoPadreId = d.productoPadreId ? Number(d.productoPadreId) : null;
    d.activo = p ? p.activo : true;
    try {
      if (p) await put('/catalogo/productos/' + p.id, d); else await post('/catalogo/productos', d);
      cerrarModal(); aviso(t('guardado'), 'ok'); recargar();
    } catch (e) { m.querySelector('#f-error').innerHTML = `<div class="mensaje error">${esc(e.message)}</div>`; }
  };
}

async function categorias(v) {
  const lista = await get('/catalogo/categorias');
  v.innerHTML = `<div class="acciones" style="margin:0 0 12px"><button class="btn primario" id="nueva">+ Nueva categoría</button></div>` + tabla([
    { t: t('nombre'), v: c => c.nombre }, { t: 'Descripción', v: c => c.descripcion || '' },
    { t: t('estado'), html: c => c.activa ? '<span class="chip VERDE">Activa</span>' : '<span class="chip gris">Inactiva</span>' },
    { t: '', html: c => `<button class="btn enlace" data-ed="${c.id}">${t('editar')}</button>` }
  ], lista);
  const form = c => {
    const m = abrirModal(`<h3>Categoría</h3><form class="rejilla">
      <label>${t('nombre')}<input name="nombre" required maxlength="60" value="${esc(c?.nombre ?? '')}"></label>
      <label>Descripción<input name="descripcion" maxlength="200" value="${esc(c?.descripcion ?? '')}"></label>
      ${c ? `<label class="check"><input type="checkbox" name="activa" ${c.activa ? 'checked' : ''}> Activa</label>` : ''}
      <div class="acciones"><button type="button" class="btn secundario" data-cerrar>${t('cancelar')}</button><button class="btn primario">${t('guardar')}</button></div></form>`);
    m.querySelector('form').onsubmit = async ev => {
      ev.preventDefault();
      const d = leerFormulario(ev.target);
      try {
        if (c) await put('/catalogo/categorias/' + c.id, d); else await post('/catalogo/categorias', d);
        cerrarModal(); categorias(v);
      } catch (e) { mostrarError(e); }
    };
  };
  v.querySelector('#nueva').onclick = () => form(null);
  v.querySelectorAll('[data-ed]').forEach(b => b.onclick = () => form(lista.find(c => c.id === Number(b.dataset.ed))));
}
