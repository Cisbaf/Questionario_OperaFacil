package questionario.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import questionario.exception.MuitasRequisicoesException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Quantos questionários um mesmo IP pode iniciar por hora. O link é público e cada "Iniciar" grava uma linha no banco
 * e na lista do admin; sem limite, qualquer um enche a lista de questionários vazios. Uma secretaria de verdade inicia
 * poucos; o padrão (20 por hora) sobra para uma equipe inteira atrás do mesmo IP. Em memória: reiniciar zera.
 */
@Component
public class LimiteDeCriacao {

    static final Duration JANELA = Duration.ofHours(1);
    /** Acima disso, os IPs sem criação recente são esquecidos, para a memória não crescer sem fim. */
    private static final int MAXIMO_DE_IPS = 10_000;

    private final int porHora;
    private final Clock relogio;
    private final Map<String, Deque<Instant>> criacoes = new HashMap<>();

    @Autowired
    public LimiteDeCriacao(@Value("${app.limites.questionarios-por-hora:20}") int porHora) {
        this(porHora, Clock.systemUTC());
    }

    LimiteDeCriacao(int porHora, Clock relogio) {
        this.porHora = porHora;
        this.relogio = relogio;
    }

    /** Conta mais uma criação deste IP; 429 se ele já chegou ao limite da última hora. */
    public synchronized void registrar(String ip) {
        Instant agora = relogio.instant();
        Instant inicio = agora.minus(JANELA);
        if (criacoes.size() > MAXIMO_DE_IPS) {
            criacoes.values().removeIf(d -> d.isEmpty() || d.peekLast().isBefore(inicio));
        }
        Deque<Instant> doIp = criacoes.computeIfAbsent(ip, k -> new ArrayDeque<>());
        while (!doIp.isEmpty() && doIp.peekFirst().isBefore(inicio)) doIp.pollFirst();
        if (doIp.size() >= porHora) {
            long minutos = Duration.between(agora, doIp.peekFirst().plus(JANELA)).toMinutes() + 1;
            throw new MuitasRequisicoesException(
                    "Muitos preenchimentos iniciados a partir desta rede. Tente de novo em " + minutos + " minuto(s)"
                            + " ou continue pelo link de um preenchimento já iniciado.");
        }
        doIp.addLast(agora);
    }
}
