package com.soporte.tickets.repository;

import com.soporte.tickets.entity.Categoria;
import com.soporte.tickets.entity.EstadoTicket;
import com.soporte.tickets.entity.Prioridad;
import com.soporte.tickets.entity.Ticket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    /**
     * Consulta JPQL de Filtrado Multicriterio Dinámico (Unificada):
     * Permite filtrar tickets por Estado, Prioridad, Categoría y/o Usuario creador de forma independiente.
     * Si algún parámetro se pasa como NULL, se ignora automáticamente en la consulta.
     */
    @Query("SELECT t FROM Ticket t WHERE " +
        "(:estado IS NULL OR t.estado = :estado) AND " +
        "(:categoria IS NULL OR t.categoria = :categoria) AND " +
        "(:prioridad IS NULL OR t.prioridad = :prioridad) AND " +
        "(:usuarioId IS NULL OR t.usuario.id = :usuarioId) AND " +
        "t.eliminado = false")
    Page<Ticket> filtrarTickets(
        @Param("estado") EstadoTicket estado,
        @Param("categoria") Categoria categoria,
        @Param("prioridad") Prioridad prioridad,
        @Param("usuarioId") Long usuarioId,
        Pageable pageable
    );

    Optional<Ticket> findByCodigoTicket(String codigoTicket);

    // Métodos con Paginación
    Page<Ticket> findByUsuario_Id(Long usuarioId, Pageable pageable);
    Page<Ticket> findByTecnico_Id(Long tecnicoId, Pageable pageable);

    // 🟢 NUEVOS MÉTODOS EN LISTA (Ideales para las tablas de los Dashboards web)
    List<Ticket> findByUsuario_IdAndEliminadoFalse(Long usuarioId);
    List<Ticket> findByTecnico_IdAndEliminadoFalse(Long tecnicoId);
    List<Ticket> findByEliminadoFalse();

    List<Ticket> findByProcesadoPorIaFalse();

    @Query("SELECT DISTINCT t FROM Ticket t " +
            "LEFT JOIN FETCH t.usuario " +
            "LEFT JOIN FETCH t.tecnico " +
            "WHERE t.id = :id AND t.eliminado = false")
    Optional<Ticket> findByIdConRelaciones(@Param("id") Long id);

    @Query("SELECT t FROM Ticket t WHERE t.estado NOT IN (com.soporte.tickets.entity.EstadoTicket.RESUELTO, com.soporte.tickets.entity.EstadoTicket.CERRADO) AND t.fechaCreacion <= :fechaLimite AND t.eliminado = false")
    List<Ticket> findTicketsVencidosSla(@Param("fechaLimite") LocalDateTime fechaLimite);

    @Query("SELECT t.estado, COUNT(t) FROM Ticket t WHERE t.eliminado = false GROUP BY t.estado")
    List<Object[]> contarTicketsPorEstado();
}