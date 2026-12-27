package com.academia.repository;

import com.academia.domain.Assinatura;
import com.academia.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    boolean existsByMatricula(String matricula);
    boolean existsByEmail(String email);
    Optional<Usuario> findByEmail(String email);
    boolean existsByCpfCnpj(String cpfCnpj);
}
