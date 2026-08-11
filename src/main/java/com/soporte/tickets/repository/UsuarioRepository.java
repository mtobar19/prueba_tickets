package com.soporte.tickets.repository;

import com.soporte.tickets.entity.Rol;
import com.soporte.tickets.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio de acceso a datos para la entidad Usuario.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Usuario> findByRol(Rol rol);

    /**
     * Consulta JPQL: Obtiene los usuarios de soporte técnico ordenados de menor a mayor
     * número de tickets asignados que aún están abiertos (ABIERTO o EN_PROCESO).
     */
    @Query("SELECT u FROM Usuario u WHERE u.rol = com.soporte.tickets.entity.Rol.SOPORTE " +
            "ORDER BY (SELECT COUNT(t) FROM Ticket t WHERE t.tecnico.id = u.id AND t.estado IN (com.soporte.tickets.entity.EstadoTicket.ABIERTO, com.soporte.tickets.entity.EstadoTicket.EN_PROCESO)) ASC")
    List<Usuario> findTecnicosConMenosCarga();

    /**
     * Consulta JPQL: Cuenta la cantidad total de tickets activos que tiene asignados un técnico determinado.
     */
    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.tecnico.id = :tecnicoId AND t.estado IN (com.soporte.tickets.entity.EstadoTicket.ABIERTO, com.soporte.tickets.entity.EstadoTicket.EN_PROCESO)")
    Long contarTicketsActivosPorTecnico(@Param("tecnicoId") Long tecnicoId);
}