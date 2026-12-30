package com.serratec.alterdata.gitvideos.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.serratec.alterdata.gitvideos.model.PasswordResetToken;
import com.serratec.alterdata.gitvideos.model.Usuario;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByToken(String token);

    void deleteByUsuario(Usuario usuario);
}