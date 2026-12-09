const API = '/api/v1';
const CLAVE_TOKEN = 'autobaterias.token';
const ROL_ADMINISTRADORA = 'ADMINISTRADORA';

const RESULTADOS = {
    OTORGADA: ['Otorgada', 'vigente'],
    OTORGADA_POR_EXCEPCION: ['Otorgada por excepción', 'excepcion'],
    RECHAZADA: ['Rechazada', 'vencida']
};

const $ = (selector, raiz = document) => raiz.querySelector(selector);
const pesos = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 2, minimumFractionDigits: 0 });

let ventaSeleccionada = null;

function leerSesion() {
    const token = sessionStorage.getItem(CLAVE_TOKEN);
    if (!token) return null;
    const bytes = Uint8Array.from(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')), c => c.charCodeAt(0));
    const { sub, rol } = JSON.parse(new TextDecoder().decode(bytes));
    return { token, usuario: sub, rol };
}

async function pedir(ruta, cuerpo) {
    const sesion = leerSesion();
    const opciones = { headers: {} };
    if (sesion) opciones.headers.Authorization = `Bearer ${sesion.token}`;
    if (cuerpo) {
        opciones.method = 'POST';
        opciones.headers['Content-Type'] = 'application/json';
        opciones.body = JSON.stringify(cuerpo);
    }
    let respuesta;
    try {
        respuesta = await fetch(API + ruta, opciones);
    } catch {
        throw new Error('No hay conexión con el servidor');
    }
    const datos = await respuesta.json().catch(() => null);
    if (respuesta.status === 401 && sesion) cerrarSesion();
    if (!respuesta.ok) throw new Error(datos?.mensaje ?? `Error ${respuesta.status}`);
    return datos;
}

function avisar(elemento, mensaje, correcto = false) {
    elemento.textContent = mensaje ?? '';
    elemento.hidden = !mensaje;
    elemento.classList.toggle('correcto', correcto);
}

function hoy() {
    const fecha = new Date();
    return [fecha.getFullYear(), fecha.getMonth() + 1, fecha.getDate()].map(n => String(n).padStart(2, '0')).join('-');
}

function fechaLegible(fecha) {
    return fecha.slice(0, 10).split('-').reverse().join('/') + (fecha.length > 10 ? ` ${fecha.slice(11, 16)}` : '');
}

function dias(cantidad) {
    return cantidad === 1 ? '1 día' : `${cantidad} días`;
}

function etiqueta(texto, clase) {
    const elemento = document.createElement('span');
    elemento.className = `etiqueta ${clase}`;
    elemento.textContent = texto;
    return elemento;
}

function pintarFilas(cuerpo, filas, vacio) {
    const columnas = [...$('thead tr', cuerpo.closest('table')).cells];
    if (!filas.length) {
        const fila = document.createElement('tr');
        const celda = fila.insertCell();
        celda.colSpan = columnas.length;
        celda.className = 'vacio';
        celda.textContent = vacio;
        cuerpo.replaceChildren(fila);
        return;
    }
    cuerpo.replaceChildren(...filas.map(valores => {
        const fila = document.createElement('tr');
        valores.forEach((valor, i) => {
            const celda = fila.insertCell();
            celda.className = columnas[i].className;
            celda.append(valor ?? '');
        });
        return fila;
    }));
}

function datosDe(formulario) {
    return Object.fromEntries([...new FormData(formulario)].map(([clave, valor]) => [clave, valor.trim() || null]));
}

async function enviar(formulario, aviso, accion) {
    const boton = $('button', formulario);
    boton.disabled = true;
    avisar(aviso);
    try {
        await accion();
    } catch (error) {
        avisar(aviso, error.message);
    } finally {
        boton.disabled = false;
    }
}

function mostrarAplicacion() {
    const sesion = leerSesion();
    $('#vista-ingreso').hidden = Boolean(sesion);
    $('#vista-aplicacion').hidden = !sesion;
    if (!sesion) return;
    $('#sesion').textContent = sesion.usuario;
    document.querySelectorAll('input[type=date]').forEach(campo => {
        campo.max = hoy();
        campo.value = hoy();
    });
    abrirSeccion('garantias');
}

function cerrarSesion() {
    sessionStorage.removeItem(CLAVE_TOKEN);
    location.reload();
}

const CARGADORES = {
    ventas: cargarOpcionesBateria,
    clientes: cargarClientes,
    baterias: cargarBaterias,
    historial: cargarHistorial
};

async function abrirSeccion(nombre) {
    document.querySelectorAll('.contenido > section').forEach(seccion => { seccion.hidden = seccion.id !== nombre; });
    document.querySelectorAll('nav button').forEach(boton => {
        if (boton.dataset.seccion === nombre) boton.setAttribute('aria-current', 'page');
        else boton.removeAttribute('aria-current');
    });
    const aviso = $('.aviso', document.getElementById(nombre));
    avisar(aviso);
    try {
        await CARGADORES[nombre]?.();
    } catch (error) {
        avisar(aviso, error.message);
    }
}

async function cargarClientes() {
    const clientes = await pedir('/clientes');
    pintarFilas($('#filas-clientes'), clientes.map(c => [c.cedula, c.nombreCompleto, c.direccion, c.correo, c.telefono]),
        'Todavía no hay clientes registrados');
}

async function cargarBaterias() {
    const baterias = await pedir('/baterias');
    pintarFilas($('#filas-baterias'), baterias.filter(b => b.activo).map(b => [
        b.codigo, b.modelo, b.nombreMarca, pesos.format(b.precio), `${b.mesesGarantia} meses`, String(b.existencias)
    ]), 'Todavía no hay baterías registradas');
}

async function cargarOpcionesBateria() {
    const baterias = await pedir('/baterias');
    $('#formulario-venta select').replaceChildren(...baterias.filter(b => b.activo).map(b =>
        new Option(`${b.codigo} · ${b.modelo} (${b.mesesGarantia} meses, quedan ${b.existencias})`, b.codigo)));
}

async function cargarHistorial() {
    const solicitudes = await pedir('/garantias');
    pintarFilas($('#filas-historial'), solicitudes.map(s => [
        `#${s.ventaId}`, etiqueta(...RESULTADOS[s.resultado]), String(s.diasVencimiento), s.motivoRechazo ?? 'Garantía vigente',
        fechaLegible(s.fechaHoraRegistro), s.usuario
    ]), 'Todavía no hay solicitudes de garantía');
}

async function buscarCompras(cedula) {
    $('#compras').hidden = true;
    $('#dictamen').hidden = true;
    const ventas = await pedir(`/ventas?cedula=${encodeURIComponent(cedula)}`);
    const cliente = await pedir(`/clientes/${encodeURIComponent(cedula)}`);
    $('#titulo-compras').textContent = `Compras de ${cliente.nombreCompleto}`;
    pintarFilas($('#filas-compras'), ventas.map(venta => {
        const boton = document.createElement('button');
        boton.textContent = 'Atender';
        boton.setAttribute('aria-label', `Atender garantía de la venta ${venta.id}`);
        boton.addEventListener('click', () => seleccionarVenta(venta));
        return [
            `#${venta.id}`, `${venta.codigoBateria} · ${venta.nombreBateria}`, fechaLegible(venta.fechaVenta),
            fechaLegible(venta.fechaLimiteGarantia),
            venta.garantiaVigente ? etiqueta('Vigente', 'vigente') : etiqueta('Vencida', 'vencida'), boton
        ];
    }));
    $('#compras').hidden = false;
}

function seleccionarVenta(venta) {
    ventaSeleccionada = venta;
    $('#titulo-dictamen').textContent = `Venta #${venta.id}, garantía hasta el ${fechaLegible(venta.fechaLimiteGarantia)}`;
    $('#resultado').hidden = true;
    $('#formulario-decision').reset();
    avisar($('#aviso-dictamen'));
    $('#dictamen').hidden = false;
    $('#dictamen').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

function fechaSolicitud() {
    return $('#formulario-validacion').elements.fechaSolicitud.value;
}

function mostrarValidacion(validacion) {
    const vigente = validacion.estado === 'VIGENTE';
    const estado = $('#estado-garantia');
    estado.textContent = vigente ? 'Vigente' : 'Vencida';
    estado.className = vigente ? 'vigente' : 'vencida';
    const esAdministradora = leerSesion().rol === ROL_ADMINISTRADORA;
    let detalle;
    if (vigente) detalle = `Quedan ${dias(validacion.diasRestantes)} de garantía.`;
    else if (!validacion.permitirExcepcion) detalle = `Venció hace ${dias(validacion.diasTranscurridos)}. Supera el máximo de 8 días: no admite excepción y la solicitud queda rechazada.`;
    else if (esAdministradora) detalle = `Venció hace ${dias(validacion.diasTranscurridos)}. Puede autorizar una excepción hasta los 8 días.`;
    else detalle = `Venció hace ${dias(validacion.diasTranscurridos)}. Solo la administradora puede autorizar una excepción.`;
    $('#detalle-garantia').textContent = detalle;
    $('#otorgar').hidden = !validacion.permitirOtorgar;
    $('#excepcion').hidden = !validacion.permitirExcepcion || !esAdministradora;
    $('#formulario-decision').hidden = !vigente && !validacion.permitirExcepcion;
    $('#campo-motivo').firstChild.textContent = vigente ? 'Motivo (solo si se rechaza)' : 'Observación o motivo (obligatorio)';
    $('#resultado').hidden = false;
    $('#dictamen').scrollIntoView({ behavior: 'smooth', block: 'end' });
}

async function decidir(ruta, campoMotivo) {
    const aviso = $('#aviso-dictamen');
    const botones = document.querySelectorAll('.acciones button');
    const cuerpo = { ventaId: ventaSeleccionada.id, fechaSolicitud: fechaSolicitud() };
    if (campoMotivo) cuerpo[campoMotivo] = $('#formulario-decision').elements.motivo.value.trim();
    avisar(aviso);
    botones.forEach(boton => { boton.disabled = true; });
    try {
        const solicitud = await pedir(ruta, cuerpo);
        $('#formulario-decision').hidden = true;
        avisar(aviso, `${RESULTADOS[solicitud.resultado][0]} por ${solicitud.autorizadoPor} el ${fechaLegible(solicitud.fechaHoraRegistro)}`, true);
    } catch (error) {
        avisar(aviso, error.message);
    } finally {
        botones.forEach(boton => { boton.disabled = false; });
        aviso.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }
}

$('#formulario-ingreso').addEventListener('submit', evento => {
    evento.preventDefault();
    const formulario = evento.currentTarget;
    enviar(formulario, $('.aviso', formulario), async () => {
        const { username, password } = formulario.elements;
        const { token } = await pedir('/auth/login', { username: username.value, password: password.value });
        sessionStorage.setItem(CLAVE_TOKEN, token);
        formulario.reset();
        mostrarAplicacion();
    });
});

$('#salir').addEventListener('click', cerrarSesion);
$('nav').addEventListener('click', evento => {
    const seccion = evento.target.dataset.seccion;
    if (seccion) abrirSeccion(seccion);
});

$('#formulario-busqueda').addEventListener('submit', evento => {
    evento.preventDefault();
    const formulario = evento.currentTarget;
    enviar(formulario, $('#aviso-busqueda'), () => buscarCompras(formulario.elements.cedula.value.trim()));
});

$('#formulario-validacion').addEventListener('submit', evento => {
    evento.preventDefault();
    $('#resultado').hidden = true;
    enviar(evento.currentTarget, $('#aviso-dictamen'), async () =>
        mostrarValidacion(await pedir('/garantias/validar', { ventaId: ventaSeleccionada.id, fechaSolicitud: fechaSolicitud() })));
});

$('#formulario-decision').addEventListener('submit', evento => evento.preventDefault());
$('#formulario-validacion').elements.fechaSolicitud.addEventListener('change', () => { $('#resultado').hidden = true; });
$('#otorgar').addEventListener('click', () => decidir('/garantias/otorgar'));
$('#excepcion').addEventListener('click', () => decidir('/garantias/excepciones', 'observacion'));
$('#rechazar').addEventListener('click', () => decidir('/garantias/rechazos', 'motivo'));

function registrar(selector, ruta, exito, recargar) {
    $(selector).addEventListener('submit', evento => {
        evento.preventDefault();
        const formulario = evento.currentTarget;
        const aviso = $('.aviso', formulario.parentElement);
        enviar(formulario, aviso, async () => {
            const creado = await pedir(ruta, datosDe(formulario));
            formulario.querySelectorAll('input:not([type=date])').forEach(campo => { campo.value = ''; });
            avisar(aviso, exito(creado), true);
            await recargar();
        });
    });
}

registrar('#formulario-venta', '/ventas',
    v => `Venta #${v.id} registrada por ${v.registradoPor}. Garantía hasta el ${fechaLegible(v.fechaLimiteGarantia)}`, cargarOpcionesBateria);
registrar('#formulario-cliente', '/clientes', c => `${c.nombreCompleto} quedó registrado como cliente`, cargarClientes);
registrar('#formulario-bateria', '/baterias', b => `Batería ${b.codigo} registrada`, cargarBaterias);

mostrarAplicacion();
