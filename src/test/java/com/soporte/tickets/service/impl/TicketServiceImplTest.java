package com.soporte.tickets.service.impl;

import com.soporte.tickets.dto.request.TicketCreateRequest;
import com.soporte.tickets.dto.response.TicketResponse;
import com.soporte.tickets.entity.Categoria;
import com.soporte.tickets.entity.EstadoTicket;
import com.soporte.tickets.entity.Prioridad;
import com.soporte.tickets.entity.Rol;
import com.soporte.tickets.entity.Ticket;
import com.soporte.tickets.entity.Usuario;
import com.soporte.tickets.exception.ResourceNotFoundException;
import com.soporte.tickets.mapper.TicketMapper;
import com.soporte.tickets.repository.TicketRepository;
import com.soporte.tickets.repository.UsuarioRepository;
import com.soporte.tickets.service.IaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceImplTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private IaService iaService;

    @Mock
    private TicketMapper ticketMapper;

    @InjectMocks
    private TicketServiceImpl ticketService;

    private Usuario solicitante;
    private Usuario tecnico;
    private TicketCreateRequest request;

    @BeforeEach
    void setUp() {
        solicitante = Usuario.builder().id(1L).nombre("Ana").email("ana@test.com").rol(Rol.USUARIO).build();
        tecnico = Usuario.builder().id(2L).nombre("Beto").email("beto@test.com").rol(Rol.SOPORTE).build();

        request = TicketCreateRequest.builder()
                .titulo("Internet caido")
                .descripcion("No hay conexion en el piso 2")
                .categoria(Categoria.CONECTIVIDAD)
                .build();
    }

    private Ticket ticketExistente() {
        return Ticket.builder()
                .id(10L)
                .titulo("Titulo previo")
                .descripcion("Descripcion previa")
                .categoria(Categoria.SOFTWARE)
                .prioridad(Prioridad.BAJA)
                .estado(EstadoTicket.ABIERTO)
                .usuario(solicitante)
                .build();
    }

    @Test
    @DisplayName("crearTicket construye el ticket, lo enriquece con IA y lo asigna al técnico con menos carga")
    void deberiaCrearTicketYAsignarTecnicoDisponible() {
        when(usuarioRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(solicitante));
        when(usuarioRepository.findTecnicosConMenosCarga()).thenReturn(List.of(tecnico));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ticketMapper.toResponse(any(Ticket.class))).thenReturn(new TicketResponse());

        TicketResponse response = ticketService.crearTicket(request, "ana@test.com");

        assertNotNull(response);
        ArgumentCaptor<Ticket> captor = ArgumentCaptor.forClass(Ticket.class);
        verify(ticketRepository).save(captor.capture());
        Ticket guardado = captor.getValue();
        assertEquals("Internet caido", guardado.getTitulo());
        assertEquals(Categoria.CONECTIVIDAD, guardado.getCategoria());
        assertSame(solicitante, guardado.getUsuario());
        assertSame(tecnico, guardado.getTecnico());
        assertEquals(EstadoTicket.ABIERTO, guardado.getEstado());
        verify(iaService).clasificarYEnriquecerTicket(any(Ticket.class));
    }

    @Test
    @DisplayName("crearTicket deja el ticket sin técnico cuando no hay personal disponible")
    void deberiaCrearTicketSinTecnicoCuandoNoHayDisponibles() {
        when(usuarioRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(solicitante));
        when(usuarioRepository.findTecnicosConMenosCarga()).thenReturn(List.of());
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        ticketService.crearTicket(request, "ana@test.com");

        ArgumentCaptor<Ticket> captor = ArgumentCaptor.forClass(Ticket.class);
        verify(ticketRepository).save(captor.capture());
        assertEquals(null, captor.getValue().getTecnico());
        assertEquals(EstadoTicket.ABIERTO, captor.getValue().getEstado());
    }

    @Test
    @DisplayName("crearTicket falla cuando el email del solicitante no existe")
    void deberiaFallarCrearTicketConUsuarioInexistente() {
        when(usuarioRepository.findByEmail("fantasma@test.com")).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> ticketService.crearTicket(request, "fantasma@test.com"));

        assertTrue(ex.getMessage().contains("fantasma@test.com"));
        verify(ticketRepository, never()).save(any());
    }

    @Test
    @DisplayName("obtenerPorId retorna el ticket mapeado cuando existe")
    void deberiaObtenerTicketPorId() {
        Ticket ticket = ticketExistente();
        TicketResponse esperado = new TicketResponse();
        when(ticketRepository.findByIdConRelaciones(10L)).thenReturn(Optional.of(ticket));
        when(ticketMapper.toResponse(ticket)).thenReturn(esperado);

        assertSame(esperado, ticketService.obtenerPorId(10L));
    }

    @Test
    @DisplayName("obtenerPorId lanza ResourceNotFoundException cuando el ticket no existe")
    void deberiaFallarObtenerTicketInexistente() {
        when(ticketRepository.findByIdConRelaciones(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> ticketService.obtenerPorId(99L));
    }

    @Test
    @DisplayName("actualizarTicket sobrescribe los datos y vuelve a ejecutar la IA")
    void deberiaActualizarTicket() {
        Ticket ticket = ticketExistente();
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        ticketService.actualizarTicket(10L, request);

        assertEquals("Internet caido", ticket.getTitulo());
        assertEquals("No hay conexion en el piso 2", ticket.getDescripcion());
        assertEquals(Categoria.CONECTIVIDAD, ticket.getCategoria());
        verify(iaService).clasificarYEnriquecerTicket(ticket);
    }

    @Test
    @DisplayName("actualizarTicket falla cuando el ticket no existe")
    void deberiaFallarActualizarTicketInexistente() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> ticketService.actualizarTicket(99L, request));
    }

    @Test
    @DisplayName("actualizarTicketPorUsuario permite editar al propietario del ticket")
    void deberiaPermitirActualizarAlPropietario() {
        Ticket ticket = ticketExistente();
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(usuarioRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(solicitante));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        ticketService.actualizarTicketPorUsuario(10L, request, "ana@test.com");

        assertEquals("Internet caido", ticket.getTitulo());
        verify(iaService).clasificarYEnriquecerTicket(ticket);
    }

    @Test
    @DisplayName("actualizarTicketPorUsuario permite editar tickets ajenos al personal técnico")
    void deberiaPermitirActualizarAlPersonalTecnico() {
        Ticket ticket = ticketExistente();
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(usuarioRepository.findByEmail("beto@test.com")).thenReturn(Optional.of(tecnico));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        ticketService.actualizarTicketPorUsuario(10L, request, "beto@test.com");

        assertEquals("Internet caido", ticket.getTitulo());
    }

    @Test
    @DisplayName("actualizarTicketPorUsuario rechaza a un usuario que no es dueño del ticket")
    void deberiaRechazarActualizacionDeUsuarioAjeno() {
        Ticket ticket = ticketExistente();
        Usuario otroUsuario = Usuario.builder().id(3L).email("otro@test.com").rol(Rol.USUARIO).build();
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(usuarioRepository.findByEmail("otro@test.com")).thenReturn(Optional.of(otroUsuario));

        assertThrows(AccessDeniedException.class,
                () -> ticketService.actualizarTicketPorUsuario(10L, request, "otro@test.com"));

        verify(ticketRepository, never()).save(any());
        verify(iaService, never()).clasificarYEnriquecerTicket(any());
    }

    @Test
    @DisplayName("actualizarTicketPorUsuario falla cuando el usuario autenticado no existe")
    void deberiaFallarActualizarPorUsuarioInexistente() {
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticketExistente()));
        when(usuarioRepository.findByEmail("fantasma@test.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> ticketService.actualizarTicketPorUsuario(10L, request, "fantasma@test.com"));
    }

    @Test
    @DisplayName("listarTickets delega los filtros al repositorio y mapea la página resultante")
    void deberiaListarTicketsFiltrados() {
        Pageable pageable = PageRequest.of(0, 10);
        Ticket ticket = ticketExistente();
        when(ticketRepository.filtrarTickets(EstadoTicket.ABIERTO, Categoria.SOFTWARE, Prioridad.BAJA, 1L, pageable))
                .thenReturn(new PageImpl<>(List.of(ticket)));
        when(ticketMapper.toResponse(ticket)).thenReturn(new TicketResponse());

        Page<TicketResponse> pagina = ticketService.listarTickets(
                EstadoTicket.ABIERTO, Categoria.SOFTWARE, Prioridad.BAJA, 1L, pageable);

        assertEquals(1, pagina.getTotalElements());
        verify(ticketMapper).toResponse(ticket);
    }

    @Test
    @DisplayName("cambiarEstado aplica la transición y registra el historial")
    void deberiaCambiarEstadoDelTicket() {
        Ticket ticket = ticketExistente();
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(usuarioRepository.findAll()).thenReturn(List.of(solicitante));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        ticketService.cambiarEstado(10L, EstadoTicket.EN_PROCESO);

        assertEquals(EstadoTicket.EN_PROCESO, ticket.getEstado());
        assertEquals(1, ticket.getHistorial().size());
    }

    @Test
    @DisplayName("cambiarEstado propaga el error de una transición no permitida")
    void deberiaFallarTransicionNoPermitida() {
        Ticket ticket = ticketExistente();
        ticket.setEstado(EstadoTicket.CERRADO);
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(usuarioRepository.findAll()).thenReturn(List.of(solicitante));

        assertThrows(IllegalStateException.class, () -> ticketService.cambiarEstado(10L, EstadoTicket.ABIERTO));
        verify(ticketRepository, never()).save(any());
    }

    @Test
    @DisplayName("cambiarEstado falla cuando no hay usuarios registrados para auditar el cambio")
    void deberiaFallarCambiarEstadoSinUsuariosRegistrados() {
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticketExistente()));
        when(usuarioRepository.findAll()).thenReturn(List.of());

        assertThrows(ResourceNotFoundException.class, () -> ticketService.cambiarEstado(10L, EstadoTicket.EN_PROCESO));
    }

    @Test
    @DisplayName("asignarTecnico asocia el técnico y pasa el ticket a EN_PROCESO")
    void deberiaAsignarTecnico() {
        Ticket ticket = ticketExistente();
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(tecnico));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        ticketService.asignarTecnico(10L, 2L);

        assertSame(tecnico, ticket.getTecnico());
        assertEquals(EstadoTicket.EN_PROCESO, ticket.getEstado());
    }

    @Test
    @DisplayName("asignarTecnico rechaza usuarios que no son personal técnico")
    void deberiaRechazarAsignacionDeUsuarioSinRolTecnico() {
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticketExistente()));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(solicitante));

        assertThrows(IllegalArgumentException.class, () -> ticketService.asignarTecnico(10L, 1L));
        verify(ticketRepository, never()).save(any());
    }

    @Test
    @DisplayName("asignarTecnico falla cuando el técnico no existe")
    void deberiaFallarAsignarTecnicoInexistente() {
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticketExistente()));
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> ticketService.asignarTecnico(10L, 99L));
    }

    @Test
    @DisplayName("eliminarTicket realiza una baja lógica")
    void deberiaEliminarTicketDeFormaLogica() {
        Ticket ticket = ticketExistente();
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));

        ticketService.eliminarTicket(10L);

        assertTrue(ticket.getEliminado());
        verify(ticketRepository, times(1)).save(ticket);
    }

    @Test
    @DisplayName("eliminarTicket falla cuando el ticket no existe")
    void deberiaFallarEliminarTicketInexistente() {
        when(ticketRepository.findById(eq(99L))).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> ticketService.eliminarTicket(99L));
    }
}
