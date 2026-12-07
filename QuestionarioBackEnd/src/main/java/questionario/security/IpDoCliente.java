package questionario.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * IP de quem fez a chamada, para os limites de tentativas. O navegador só fala com o Next (BFF), que repassa o IP do
 * cliente no cabeçalho {@code X-Forwarded-For} (ver proxy-fetch.ts). O backend não fica exposto na internet (no
 * Docker só o front publica porta), então o cabeçalho vem sempre do Next. Sem ele, vale o endereço da conexão.
 */
public final class IpDoCliente {

    private static final int TAMANHO_MAXIMO = 64;

    private IpDoCliente() {
    }

    public static String de(HttpServletRequest request) {
        String encaminhado = request.getHeader("X-Forwarded-For");
        if (encaminhado != null && !encaminhado.isBlank()) {
            String primeiro = encaminhado.split(",")[0].strip();
            if (!primeiro.isEmpty()) return primeiro.length() > TAMANHO_MAXIMO ? primeiro.substring(0, TAMANHO_MAXIMO) : primeiro;
        }
        return request.getRemoteAddr();
    }
}
