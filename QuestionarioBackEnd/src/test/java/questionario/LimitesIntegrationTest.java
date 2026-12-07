package questionario;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Limites por IP (o IP vem no X-Forwarded-For que o Next repassa). Contexto próprio, com limite baixo. */
@SpringBootTest(properties = "app.limites.questionarios-por-hora=2")
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LimitesIntegrationTest {

    @Autowired
    WebApplicationContext context;
    @Autowired
    FilterChainProxy seguranca;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(seguranca).build();
    }

    @Test
    @DisplayName("Iniciar: passou do limite por hora, o mesmo IP recebe 429; outro IP continua iniciando")
    void limiteDeCriacao() throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/questionarios").header("X-Forwarded-For", "10.0.0.1")).andExpect(status().isCreated());
        }
        mvc.perform(post("/api/questionarios").header("X-Forwarded-For", "10.0.0.1")).andExpect(status().isTooManyRequests());
        mvc.perform(post("/api/questionarios").header("X-Forwarded-For", "10.0.0.2")).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Login: 5 erros bloqueiam só o IP que errou; o admin entra de outro IP")
    void bloqueioDeLoginPorIp() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").header("X-Forwarded-For", "10.0.0.9").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"admin@teste.local\",\"senha\":\"errada" + i + "\"}")).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").header("X-Forwarded-For", "10.0.0.9").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@teste.local\",\"senha\":\"senha-de-teste\"}")).andExpect(status().isTooManyRequests());
        mvc.perform(post("/api/auth/login").header("X-Forwarded-For", "10.0.0.10").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@teste.local\",\"senha\":\"senha-de-teste\"}")).andExpect(status().isOk());
    }
}
