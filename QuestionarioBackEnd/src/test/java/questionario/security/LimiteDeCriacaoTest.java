package questionario.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import questionario.exception.MuitasRequisicoesException;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LimiteDeCriacaoTest {

    @Test
    @DisplayName("Conta por IP numa janela de 1 hora")
    void janela() {
        LoginServiceTest.RelogioDeTeste relogio = new LoginServiceTest.RelogioDeTeste();
        LimiteDeCriacao limite = new LimiteDeCriacao(3, relogio);
        for (int i = 0; i < 3; i++) limite.registrar("1.1.1.1");
        assertThatThrownBy(() -> limite.registrar("1.1.1.1")).isInstanceOf(MuitasRequisicoesException.class);
        assertThatCode(() -> limite.registrar("2.2.2.2")).doesNotThrowAnyException();

        relogio.agora = relogio.agora.plus(Duration.ofMinutes(61));
        assertThatCode(() -> limite.registrar("1.1.1.1")).doesNotThrowAnyException();
    }
}
