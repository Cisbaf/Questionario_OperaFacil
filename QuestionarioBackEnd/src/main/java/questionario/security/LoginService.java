package questionario.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import questionario.exception.CredenciaisInvalidasException;
import questionario.exception.LoginBloqueadoException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Confere o e-mail e a senha do admin unico. O bloqueio e por IP: depois de {@value #MAX_FALHAS} erros seguidos, aquele
 * IP fica {@value #BLOQUEIO_MINUTOS} minutos sem tentar, e o admin, em outro lugar, continua entrando. Antes o contador
 * era um so, e cinco erros de qualquer pessoa trancavam o admin.
 *
 * <p>Como o IP vem do cabecalho repassado pelo Next, quem consegue forja-lo poderia trocar de IP a cada tentativa. Por
 * isso ha tambem um teto geral: {@value #MAX_FALHAS_GERAL} erros em {@value #BLOQUEIO_MINUTOS} minutos, somando todos
 * os IPs, bloqueiam o login de todos pelo mesmo tempo. Em memoria: reiniciar o backend zera os contadores.
 */
@Service
public class LoginService {

    static final int MAX_FALHAS = 5;
    static final int MAX_FALHAS_GERAL = 50;
    static final int BLOQUEIO_MINUTOS = 15;
    private static final Duration BLOQUEIO = Duration.ofMinutes(BLOQUEIO_MINUTOS);
    /** Acima disso, IPs sem bloqueio ativo sao esquecidos, para a memoria nao crescer sem fim. */
    private static final int MAXIMO_DE_IPS = 10_000;

    private final AdminProperties admin;
    private final PasswordEncoder encoder;
    private final String senhaCodificada;
    private final Clock relogio;

    private final Map<String, Tentativas> porIp = new HashMap<>();
    private final Deque<Instant> falhasRecentes = new ArrayDeque<>();
    private Instant bloqueioGeralAte;

    @Autowired
    public LoginService(AdminProperties admin, PasswordEncoder encoder) {
        this(admin, encoder, Clock.systemUTC());
    }

    LoginService(AdminProperties admin, PasswordEncoder encoder, Clock relogio) {
        this.admin = admin;
        this.encoder = encoder;
        this.relogio = relogio;
        this.senhaCodificada = admin.configurado() ? encoder.encode(admin.password()) : null;
    }

    /** Devolve o e-mail do admin se estiver certo; senao lanca 401 (ou 429 se este IP, ou o login, estiver bloqueado). */
    public synchronized String entrar(String email, String senha, String ip) {
        Instant agora = relogio.instant();
        String chave = ip == null || ip.isBlank() ? "desconhecido" : ip;
        Tentativas doIp = porIp.get(chave);
        exigirLiberado(doIp == null ? null : doIp.bloqueadoAte, agora);
        exigirLiberado(bloqueioGeralAte, agora);

        boolean certo = admin.configurado()
                && iguais(admin.email().strip(), email == null ? "" : email.strip())
                && encoder.matches(senha == null ? "" : senha, senhaCodificada);
        if (!certo) {
            registrarFalha(chave, agora);
            throw new CredenciaisInvalidasException();
        }
        porIp.remove(chave);
        return admin.email().strip();
    }

    private void registrarFalha(String chave, Instant agora) {
        if (porIp.size() > MAXIMO_DE_IPS) {
            porIp.values().removeIf(t -> t.bloqueadoAte == null || t.bloqueadoAte.isBefore(agora));
        }
        Tentativas doIp = porIp.computeIfAbsent(chave, k -> new Tentativas());
        if (++doIp.falhas >= MAX_FALHAS) {
            doIp.bloqueadoAte = agora.plus(BLOQUEIO);
            doIp.falhas = 0;
        }
        Instant inicio = agora.minus(BLOQUEIO);
        while (!falhasRecentes.isEmpty() && falhasRecentes.peekFirst().isBefore(inicio)) falhasRecentes.pollFirst();
        falhasRecentes.addLast(agora);
        if (falhasRecentes.size() >= MAX_FALHAS_GERAL) {
            bloqueioGeralAte = agora.plus(BLOQUEIO);
            falhasRecentes.clear();
        }
    }

    private static void exigirLiberado(Instant bloqueadoAte, Instant agora) {
        if (bloqueadoAte != null && agora.isBefore(bloqueadoAte)) {
            throw new LoginBloqueadoException(Duration.between(agora, bloqueadoAte).toMinutes() + 1);
        }
    }

    private static boolean iguais(String a, String b) {
        return MessageDigest.isEqual(a.toLowerCase().getBytes(StandardCharsets.UTF_8), b.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    private static final class Tentativas {
        int falhas;
        Instant bloqueadoAte;
    }
}
