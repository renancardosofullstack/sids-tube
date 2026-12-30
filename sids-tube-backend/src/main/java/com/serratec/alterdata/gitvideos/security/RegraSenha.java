package com.serratec.alterdata.gitvideos.security;

import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class RegraSenha {

    private static final int MINIMO = 8;
    // O BCrypt só considera os primeiros 72 bytes
    private static final int MAXIMO_BYTES = 72;

    private RegraSenha() {}

    public static void validar(String senha) {
        if (senha == null || senha.length() < MINIMO
                || senha.getBytes(StandardCharsets.UTF_8).length > MAXIMO_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A senha deve ter de " + MINIMO + " a " + MAXIMO_BYTES + " caracteres");
        }
    }
}
