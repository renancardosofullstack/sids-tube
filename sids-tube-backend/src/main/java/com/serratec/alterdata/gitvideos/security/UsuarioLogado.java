package com.serratec.alterdata.gitvideos.security;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.serratec.alterdata.gitvideos.enums.Role;

/** Regras de acesso baseadas em quem está logado, nunca em IDs enviados pelo cliente. */
public final class UsuarioLogado {

    private UsuarioLogado() {}

    public static boolean isGestor(UserDetailsImpl usuario) {
        return usuario != null && usuario.getRole() == Role.GESTOR;
    }

    public static boolean isDonoOuGestor(UserDetailsImpl usuario, Long donoId) {
        return usuario != null && (isGestor(usuario) || usuario.getId().equals(donoId));
    }

    public static void exigirDonoOuGestor(UserDetailsImpl usuario, Long donoId) {
        if (!isDonoOuGestor(usuario, donoId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado");
        }
    }
}
