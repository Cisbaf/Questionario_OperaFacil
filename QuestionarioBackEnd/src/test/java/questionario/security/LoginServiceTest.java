package questionario.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import questionario.exception.CredenciaisInvalidasException;
import questionario.exception.LoginBloqueadoException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginServiceTest {

    static final class RelogioDeTeste extends Clock {
        Instant agora = Instant.parse("2026-12-07T12:00:00Z");

        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return agora; }
    }

    private final RelogioDeTeste relogio = new RelogioDeTeste();
    private final LoginService login = new LoginService(
            new AdminProperties("admin@teste.local", "senha-certa", "segredo-de-teste-com-mais-de-32-caracteres", 1, false),
            new BCryptPasswordEncoder(4), relogio);

    private void errar(String ip) {
        assertThatThrownBy(() -> login.entrar("admin@teste.local", "errada", ip)).isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    @DisplayName("Erros de um IP não trancam o admin em outro IP; o bloqueio passa depois de 15 minutos")
    void bloqueioPorIp() {
        for (int i = 0; i < LoginService.MAX_FALHAS; i++) errar("1.1.1.1");
        assertThatThrownBy(() -> login.entrar("admin@teste.local", "senha-certa", "1.1.1.1")).isInstanceOf(LoginBloqueadoException.class);
        assertThat(login.entrar("admin@teste.local", "senha-certa", "2.2.2.2")).isEqualTo("admin@teste.local");

        relogio.agora = relogio.agora.plus(Duration.ofMinutes(LoginService.BLOQUEIO_MINUTOS + 1));
        assertThat(login.entrar("admin@teste.local", "senha-certa", "1.1.1.1")).isEqualTo("admin@teste.local");
    }

    @Test
    @DisplayName("Teto geral: muitos erros vindos de IPs diferentes bloqueiam o login de todos")
    void tetoGeral() {
        for (int i = 0; i < LoginService.MAX_FALHAS_GERAL; i++) errar("10.0.0." + i);
        assertThatThrownBy(() -> login.entrar("admin@teste.local", "senha-certa", "9.9.9.9")).isInstanceOf(LoginBloqueadoException.class);
    }

    @Test
    @DisplayName("Acertar zera os erros do IP")
    void acertoZera() {
        for (int i = 0; i < LoginService.MAX_FALHAS - 1; i++) errar("3.3.3.3");
        login.entrar("admin@teste.local", "senha-certa", "3.3.3.3");
        errar("3.3.3.3");
        assertThat(login.entrar("admin@teste.local", "senha-certa", "3.3.3.3")).isEqualTo("admin@teste.local");
    }
}
