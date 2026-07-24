package com.indicadorescredito.clientes.repository;

import com.indicadorescredito.clientes.model.Papel;
import com.indicadorescredito.clientes.model.Usuario;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByUsuario(String usuario);

    boolean existsByUsuarioAndIdNot(String usuario, UUID id);

    long countByPapelAndAtivoTrue(Papel papel);
}
