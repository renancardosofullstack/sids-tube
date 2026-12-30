package com.serratec.alterdata.gitvideos.security;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/** Conta tentativas em memória, por chave, dentro de uma janela de tempo. */
@Component
public class LimitadorTentativas {

    private static final long JANELA_MS = Duration.ofMinutes(15).toMillis();
    private static final int MAXIMO_DE_CHAVES = 10_000;

    private record Janela(long inicio, int total) {}

    private final Map<String, Janela> tentativas = new ConcurrentHashMap<>();

    public static String chave(String tipo, String email, String ip) {
        String normalizado = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return tipo + "|" + normalizado + "|" + (ip == null ? "" : ip);
    }

    public boolean bloqueado(String chave, int limite) {
        Janela janela = tentativas.get(chave);
        return janela != null && !expirou(janela) && janela.total() >= limite;
    }

    public void registrar(String chave) {
        if (tentativas.size() >= MAXIMO_DE_CHAVES) {
            tentativas.values().removeIf(this::expirou);
            if (tentativas.size() >= MAXIMO_DE_CHAVES) {
                tentativas.clear();
            }
        }
        tentativas.compute(chave, (k, atual) -> atual == null || expirou(atual)
                ? new Janela(System.currentTimeMillis(), 1)
                : new Janela(atual.inicio(), atual.total() + 1));
    }

    public void limpar(String chave) {
        tentativas.remove(chave);
    }

    private boolean expirou(Janela janela) {
        return System.currentTimeMillis() - janela.inicio() > JANELA_MS;
    }
}
