package questionario;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import questionario.config.LevantamentoProperties;
import questionario.repository.LevantamentoRepository;
import questionario.service.LevantamentoService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sincronização propriedades → levantamento aberto. H2 próprio ("capasync"), porque estes testes mudam a capa; o
 * {@code @AfterEach} devolve a capa de teste para não deixar rastro.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:capasync;MODE=MySQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class LevantamentoSincronizacaoIntegrationTest {

    @Autowired
    WebApplicationContext context;
    @Autowired
    LevantamentoService service;
    @Autowired
    LevantamentoRepository repository;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @AfterEach
    void restauraCapaDeTeste() {
        service.sincronizar();
    }

    @Test
    @DisplayName("Sincronizar de novo (reiniciar o servidor) não cria outro levantamento")
    void naoDuplica() {
        service.sincronizar();
        service.sincronizar();

        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Mudar a propriedade e reiniciar atualiza o levantamento aberto, sem criar outro")
    void atualizaSemCriar() throws Exception {
        service.sincronizar(new LevantamentoProperties(
                "Capa nova", "Planejamento 2028", "2027-01-15", "outro@cisbaf.org.br", null));

        mvc.perform(get("/api/levantamentos/ativo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Capa nova"))
                .andExpect(jsonPath("$.chamada").value("Planejamento 2028"))
                .andExpect(jsonPath("$.prazoDevolucao").value("2027-01-15"))
                .andExpect(jsonPath("$.enviarPara").value("outro@cisbaf.org.br"));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Propriedades em branco: título e chamada padrão, prazo e contato \"a definir\" (nulos)")
    void emBrancoUsaPadrao() throws Exception {
        service.sincronizar(new LevantamentoProperties("", "", "", "", ""));

        mvc.perform(get("/api/levantamentos/ativo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value(LevantamentoProperties.TITULO_PADRAO))
                .andExpect(jsonPath("$.chamada").value(LevantamentoProperties.CHAMADA_PADRAO))
                .andExpect(jsonPath("$.prazoDevolucao").doesNotExist())
                .andExpect(jsonPath("$.enviarPara").doesNotExist());
    }

    @Test
    @DisplayName("Propriedade inválida falha antes de gravar: a capa anterior continua intacta")
    void propriedadeInvalidaNaoGravaNada() throws Exception {
        assertThatThrownBy(() -> service.sincronizar(new LevantamentoProperties(
                "Não pode gravar", null, "20/12/2026", null, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("prazo-devolucao");

        mvc.perform(get("/api/levantamentos/ativo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Levantamento de Teste"));
    }
}
