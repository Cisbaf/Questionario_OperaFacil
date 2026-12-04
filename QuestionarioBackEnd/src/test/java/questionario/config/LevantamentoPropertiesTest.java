package questionario.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Regras da capa (app.levantamento.*) sem subir o Spring: o que é "a definir", o que é erro e o que o erro diz. */
class LevantamentoPropertiesTest {

    @Test
    @DisplayName("Tudo em branco: título e chamada padrão, prazo e contato nulos, lista padrão de municípios")
    void emBranco() {
        LevantamentoProperties props = new LevantamentoProperties("  ", null, "", "   ", " ");
        assertThat(props.tituloOuPadrao()).isEqualTo(LevantamentoProperties.TITULO_PADRAO);
        assertThat(props.chamadaOuPadrao()).isEqualTo(LevantamentoProperties.CHAMADA_PADRAO);
        assertThat(props.prazo()).isNull();
        assertThat(props.enviarParaOuNulo()).isNull();
        assertThat(props.listaDeMunicipios()).isEqualTo(LevantamentoProperties.MUNICIPIOS_PADRAO);
    }

    @Test
    @DisplayName("Valores com espaço nas pontas são aparados; o prazo é lido como data")
    void valoresPreenchidos() {
        LevantamentoProperties props = new LevantamentoProperties(" Meu título ", " 2027 ", "2026-12-20", " a@b.c ", null);
        assertThat(props.tituloOuPadrao()).isEqualTo("Meu título");
        assertThat(props.chamadaOuPadrao()).isEqualTo("2027");
        assertThat(props.prazo()).isEqualTo(LocalDate.of(2026, 12, 20));
        assertThat(props.enviarParaOuNulo()).isEqualTo("a@b.c");
    }

    @Test
    @DisplayName("Prazo fora do formato AAAA-MM-DD: o erro diz qual propriedade e qual valor")
    void prazoInvalido() {
        assertThatThrownBy(() -> new LevantamentoProperties(null, null, "20/12/2026", null, null).validar())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("app.levantamento.prazo-devolucao")
                .hasMessageContaining("20/12/2026");
    }

    @Test
    @DisplayName("Municípios: separados por vírgula, sem vazios nem repetidos, na ordem escrita")
    void municipios() {
        LevantamentoProperties props = new LevantamentoProperties(null, null, null, null, " Magé, ,Japeri,Magé ,Queimados");
        assertThat(props.listaDeMunicipios()).containsExactly("Magé", "Japeri", "Queimados");
    }
}
