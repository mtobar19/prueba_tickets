/**
 * Controlador compartido de los paneles de tickets (administrador, técnico y usuario).
 *
 * Cada panel invoca TicketsPanel.init({...}) declarando únicamente sus diferencias:
 * etiqueta del usuario, mensaje de tabla vacía, columnas y acciones habilitadas.
 */
const TicketsPanel = (() => {

    const URL_DASHBOARD = "/api/v1/dashboard/data";
    const URL_TICKETS = "/api/v1/tickets";

    const BADGES_PRIORIDAD = {
        CRITICA: "bg-danger",
        ALTA: "bg-warning text-dark",
        MEDIA: "bg-info text-dark",
        BAJA: "bg-success"
    };

    const ESTADOS = [
        { valor: "ABIERTO", etiqueta: "Abierto" },
        { valor: "EN_PROCESO", etiqueta: "En Proceso" },
        { valor: "RESUELTO", etiqueta: "Resuelto" },
        { valor: "CERRADO", etiqueta: "Cerrado" }
    ];

    let config = {};
    let ticketsGlobales = [];

    function elemento(id) {
        return document.getElementById(id);
    }

    function valorDe(id) {
        const campo = elemento(id);
        return campo ? campo.value : "";
    }

    function mostrarModal(id) {
        new bootstrap.Modal(elemento(id)).show();
    }

    function ocultarModal(id) {
        const instancia = bootstrap.Modal.getInstance(elemento(id));
        if (instancia) {
            instancia.hide();
        }
    }

    function cargarDashboard() {
        TicketsAuth.apiFetch(URL_DASHBOARD, { method: "GET" })
            .then(res => res.json())
            .then(data => {
                elemento("lblUsuario").textContent = config.etiquetaUsuario + ": " + data.username;
                ticketsGlobales = data.tickets || [];
                renderizarTabla(ticketsGlobales);
            })
            .catch(err => {
                console.error(err);
                TicketsAuth.cerrarSesion();
            });
    }

    function celdaPrioridad(ticket) {
        const badge = BADGES_PRIORIDAD[ticket.prioridad] || "bg-secondary";
        return `<td class="text-center"><span class="badge ${badge}">${ticket.prioridad || 'MEDIA'}</span></td>`;
    }

    function celdaEstado(ticket) {
        const opciones = ESTADOS
            .map(e => `<option value="${e.valor}" ${ticket.estado === e.valor ? 'selected' : ''}>${e.etiqueta}</option>`)
            .join("");
        return `
                    <td class="text-center">
                        <select class="form-select form-select-sm" onchange="cambiarEstado(${ticket.id}, this.value)">
                            ${opciones}
                        </select>
                    </td>`;
    }

    function celdaAcciones(ticket) {
        const botones = [
            `<button class="btn btn-sm btn-info text-white btn-action" onclick="obtenerDetalle(${ticket.id})" title="Ver Detalle"><i class="bi bi-eye"></i></button>`
        ];
        if (config.permiteEditar) {
            botones.push(`<button class="btn btn-sm btn-secondary text-white btn-action" onclick="prepararEdicion(${ticket.id})" title="Editar"><i class="bi bi-pencil"></i></button>`);
        }
        if (config.permiteAsignar) {
            botones.push(`<button class="btn btn-sm btn-warning text-dark btn-action" onclick="abrirModalAsignar(${ticket.id})" title="Asignar Técnico"><i class="bi bi-person-plus"></i></button>`);
        }
        if (config.permiteEliminar) {
            botones.push(`<button class="btn btn-sm btn-danger text-white btn-action" onclick="eliminarTicket(${ticket.id})" title="Eliminar"><i class="bi bi-trash"></i></button>`);
        }
        return `<td class="text-center"><div class="d-flex justify-content-center gap-1 flex-nowrap">${botones.join("")}</div></td>`;
    }

    function renderizarTabla(lista) {
        const tbody = elemento("tablaTicketsBody");
        tbody.innerHTML = "";
        if (lista.length === 0) {
            tbody.innerHTML = `<tr><td colspan="${config.columnas}" class="text-center text-muted py-4">${config.mensajeSinTickets}</td></tr>`;
            return;
        }
        tbody.innerHTML = lista.map(t => {
            const estado = config.permiteCambiarEstado ? celdaEstado(t) : "";
            return `<tr><td>${t.id}</td><td>${t.titulo}</td><td>${t.descripcion}</td>${celdaPrioridad(t)}${estado}${celdaAcciones(t)}</tr>`;
        }).join("");
    }

    function filtrarTickets() {
        const texto = valorDe("inputBuscar").toLowerCase();
        const estadoFiltro = valorDe("filtroEstado");
        const prioridadFiltro = valorDe("filtroPrioridad");
        const filtrados = ticketsGlobales.filter(t => {
            const coincideTexto = t.id.toString().includes(texto)
                || (t.titulo && t.titulo.toLowerCase().includes(texto))
                || (t.descripcion && t.descripcion.toLowerCase().includes(texto));
            const coincideEstado = !estadoFiltro || t.estado === estadoFiltro;
            const coincidePrioridad = !prioridadFiltro || t.prioridad === prioridadFiltro;
            return coincideTexto && coincideEstado && coincidePrioridad;
        });
        renderizarTabla(filtrados);
    }

    function prepararCreacion() {
        const titulo = elemento("modalTituloLabel");
        if (titulo) {
            titulo.textContent = "Crear Nuevo Ticket";
        }
        elemento("formTicket").reset();
        const idTicket = elemento("inputIdTicket");
        if (idTicket) {
            idTicket.value = "";
        }
    }

    function prepararEdicion(id) {
        const ticket = ticketsGlobales.find(t => t.id === id);
        if (!ticket) {
            return;
        }
        elemento("modalTituloLabel").textContent = `Editar Ticket #${ticket.id}`;
        elemento("inputIdTicket").value = ticket.id;
        elemento("inputTitulo").value = ticket.titulo;
        elemento("inputCategoria").value = ticket.categoria || "CONECTIVIDAD";
        elemento("inputDescripcion").value = ticket.descripcion;
        mostrarModal("modalTicket");
    }

    function obtenerDetalle(id) {
        const ticket = ticketsGlobales.find(t => t.id === id);
        if (!ticket) {
            return;
        }
        elemento("detId").textContent = ticket.id;
        elemento("detTitulo").textContent = ticket.titulo;
        elemento("detCategoria").textContent = ticket.categoria || "N/A";
        elemento("detEstado").textContent = ticket.estado;
        elemento("detDescripcion").textContent = ticket.descripcion;
        mostrarModal("modalDetalle");
    }

    function guardarTicket(evento) {
        evento.preventDefault();
        const id = valorDe("inputIdTicket");
        const payload = {
            titulo: valorDe("inputTitulo"),
            descripcion: valorDe("inputDescripcion"),
            categoria: valorDe("inputCategoria")
        };
        TicketsAuth.apiFetchJson(id ? `${URL_TICKETS}/${id}` : URL_TICKETS, {
            method: id ? "PUT" : "POST",
            body: JSON.stringify(payload)
        }).then(res => {
            if (res.ok) {
                ocultarModal("modalTicket");
                cargarDashboard();
            } else {
                alert(config.mensajeErrorGuardar);
            }
        });
    }

    function recargarSiCorrecto(mensajeError) {
        return respuesta => {
            if (respuesta.ok) {
                cargarDashboard();
            } else {
                alert(mensajeError);
            }
        };
    }

    function cambiarEstado(id, estado) {
        TicketsAuth.apiFetch(`${URL_TICKETS}/${id}/estado?estado=${estado}`, { method: "PATCH" })
            .then(recargarSiCorrecto("Error al cambiar estado"));
    }

    function eliminarTicket(id) {
        if (!confirm("¿Estás seguro de eliminar este ticket?")) {
            return;
        }
        TicketsAuth.apiFetch(`${URL_TICKETS}/${id}`, { method: "DELETE" })
            .then(recargarSiCorrecto("Error al eliminar ticket"));
    }

    function abrirModalAsignar(id) {
        alert("Función para asignar técnico al ticket #" + id);
    }

    function init(configuracionPanel) {
        config = {
            columnas: 6,
            mensajeSinTickets: "No hay tickets registrados.",
            mensajeErrorGuardar: "Error al procesar ticket",
            permiteCambiarEstado: false,
            permiteEditar: false,
            permiteAsignar: false,
            permiteEliminar: false,
            ...configuracionPanel
        };

        elemento("formTicket").addEventListener("submit", guardarTicket);

        window.onload = () => {
            if (!TicketsAuth.obtenerToken()) {
                TicketsAuth.irALogin();
            } else {
                cargarDashboard();
            }
        };
    }

    return {
        init,
        filtrarTickets,
        prepararCreacion,
        prepararEdicion,
        obtenerDetalle,
        cambiarEstado,
        eliminarTicket,
        abrirModalAsignar
    };
})();

// Expuestos de forma global porque las plantillas los invocan desde atributos onclick/onchange.
window.filtrarTickets = TicketsPanel.filtrarTickets;
window.prepararCreacion = TicketsPanel.prepararCreacion;
window.prepararEdicion = TicketsPanel.prepararEdicion;
window.obtenerDetalle = TicketsPanel.obtenerDetalle;
window.cambiarEstado = TicketsPanel.cambiarEstado;
window.eliminarTicket = TicketsPanel.eliminarTicket;
window.abrirModalAsignar = TicketsPanel.abrirModalAsignar;
