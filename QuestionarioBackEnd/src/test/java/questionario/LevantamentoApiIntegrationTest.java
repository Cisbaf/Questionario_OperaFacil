package questionario;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A capa que o município vê, vinda das propriedades do perfil "test". */
@SpringBootTest
@ActiveProfiles("test")
class LevantamentoApiIntegrationTest {

    @Autowired
    WebApplicationContext context;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    @DisplayName("Ao subir, o levantamento aberto reflete as propriedades (chamada, título, prazo, contato e municípios)")
    void capaVemDasPropriedades() throws Exception {
        mvc.perform(get("/api/levantamentos/ativo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Levantamento de Teste"))
                .andExpect(jsonPath("$.chamada").value("Planejamento de Teste"))
                .andExpect(jsonPath("$.prazoDevolucao").value("2026-12-20"))
                .andExpect(jsonPath("$.enviarPara").value("diretoriatec@cisbaf.org.br"))
                // Sem vazios nem repetidos, na ordem escrita.
                .andExpect(jsonPath("$.municipios.length()").value(9))
                .andExpect(jsonPath("$.municipios[0]").value("Nova Iguaçu"))
                .andExpect(jsonPath("$.municipios[1]").value("Mesquita"))
                .andExpect(jsonPath("$.municipios[2]").value("Japeri"));
    }

    @Test
    @DisplayName("O id interno do levantamento não sai na API")
    void idInternoNaoSai() throws Exception {
        mvc.perform(get("/api/levantamentos/ativo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.status").doesNotExist());
    }
}
