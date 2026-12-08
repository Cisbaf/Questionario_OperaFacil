package questionario;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Catálogo, os 5 blocos (leitura, gravação, validação, versão), revisão com totais e envio final. */
@SpringBootTest
@ActiveProfiles("test")
class BlocosApiIntegrationTest {

    private static final Pattern PUBLIC_ID = Pattern.compile("\"publicId\"\\s*:\\s*\"([^\"]+)\"");

    @Autowired
    WebApplicationContext context;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private String iniciar() throws Exception {
        String corpo = mvc.perform(post("/api/questionarios")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Matcher m = PUBLIC_ID.matcher(corpo);
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    private ResultActions salvar(String id, int bloco, String corpo) throws Exception {
        return mvc.perform(put("/api/questionarios/" + id + "/blocos/" + bloco)
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private void preencherTudo(String id) throws Exception {
        salvar(id, 1, Respostas.B1).andExpect(status().isOk());
        salvar(id, 2, Respostas.B2).andExpect(status().isOk());
        salvar(id, 3, Respostas.B3).andExpect(status().isOk());
        salvar(id, 4, Respostas.B4).andExpect(status().isOk());
        salvar(id, 5, Respostas.B5).andExpect(status().isOk());
    }

    // ---------- catálogo ----------

    @Test
    @DisplayName("Catálogo: 34 procedimentos de adulto e 12 pediátricos, com SIGTAP formatado e valor da tabela")
    void catalogo() throws Exception {
        mvc.perform(get("/api/catalogo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adulto.procedimentos", hasSize(34)))
                .andExpect(jsonPath("$.pediatrico.procedimentos", hasSize(12)))
                .andExpect(jsonPath("$.adulto.procedimentos[0].grupo").value("Cirurgia geral"))
                .andExpect(jsonPath("$.adulto.procedimentos[0].sigtap").value("0407030026"))
                .andExpect(jsonPath("$.adulto.procedimentos[0].sigtapFormatado").value("04.07.03.002-6"))
                .andExpect(jsonPath("$.adulto.procedimentos[0].nome").value("Colecistectomia"))
                .andExpect(jsonPath("$.adulto.procedimentos[0].valor").value(10362.30))
                .andExpect(jsonPath("$.pediatrico.publico").value("Crianças (de 4 meses a 14 anos)"))
                .andExpect(jsonPath("$.pediatrico.procedimentos[11].nome")
                        .value("Tratamento cirúrgico de perfuração do septo nasal"));
    }

    // ---------- blocos ----------

    @Test
    @DisplayName("Blocos nunca salvos: vazios, com as linhas fixas dos editais e version nula")
    void blocosVazios() throws Exception {
        String id = iniciar();
        mvc.perform(get("/api/questionarios/" + id + "/blocos/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.municipio").doesNotExist())
                .andExpect(jsonPath("$.version").doesNotExist());
        mvc.perform(get("/api/questionarios/" + id + "/blocos/2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.itens", hasSize(34)))
                .andExpect(jsonPath("$.itens[0].sigtap").value("0407030026"))
                .andExpect(jsonPath("$.itens[0].quantidade").doesNotExist());
        mvc.perform(get("/api/questionarios/" + id + "/blocos/3")).andExpect(status().isOk())
                .andExpect(jsonPath("$.itens", hasSize(12)));
        mvc.perform(get("/api/questionarios/" + id + "/blocos/4")).andExpect(status().isOk())
                .andExpect(jsonPath("$.outros", hasSize(0)));
        mvc.perform(get("/api/questionarios/" + id + "/blocos/6")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Bloco 1: textos aparados, \"outra fonte\" só vale com fonte OUTRA, versão sobe a cada salvamento")
    void bloco1() throws Exception {
        String id = iniciar();
        salvar(id, 1, Respostas.B1).andExpect(status().isOk())
                .andExpect(jsonPath("$.municipio").value("Nova Iguaçu"))
                .andExpect(jsonPath("$.responsavel").value("Maria da Silva"))
                .andExpect(jsonPath("$.fonte").value("SISREG"))
                .andExpect(jsonPath("$.fonteOutra").doesNotExist())
                .andExpect(jsonPath("$.dataReferencia").value("2026-11-30"))
                .andExpect(jsonPath("$.version").value(0));
        salvar(id, 1, "{\"municipio\":\"Japeri\",\"fonte\":\"OUTRA\",\"fonteOutra\":\" Hospital X \",\"version\":0}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fonteOutra").value("Hospital X"))
                .andExpect(jsonPath("$.version").value(1));
        mvc.perform(get("/api/questionarios/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.blocos", hasSize(5)))
                .andExpect(jsonPath("$.blocos[0].version").value(1))
                .andExpect(jsonPath("$.blocos[1].version").doesNotExist());
    }

    @Test
    @DisplayName("Bloco 1: município fora da lista, e-mail inválido e data futura dão 400 no campo certo")
    void bloco1Invalido() throws Exception {
        String id = iniciar();
        salvar(id, 1, "{\"municipio\":\"Rio de Janeiro\",\"version\":null}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.municipio").value("Escolha um município da lista"));
        salvar(id, 1, "{\"email\":\"sem-arroba\",\"version\":null}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.email").value("E-mail inválido"));
        salvar(id, 1, "{\"dataReferencia\":\"2999-01-01\",\"version\":null}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.dataReferencia").value("A data não pode ser futura"));
        salvar(id, 1, "{\"fonte\":\"INVENTADA\",\"version\":null}").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Blocos 2 e 3: o servidor completa e ordena as linhas pelo edital; o mesmo SIGTAP vale nos dois editais")
    void tabelasDosEditais() throws Exception {
        String id = iniciar();
        salvar(id, 2, Respostas.B2).andExpect(status().isOk())
                .andExpect(jsonPath("$.itens", hasSize(34)))
                .andExpect(jsonPath("$.itens[0].sigtap").value("0407030026"))
                .andExpect(jsonPath("$.itens[0].quantidade").value(3))
                .andExpect(jsonPath("$.itens[?(@.sigtap=='0409040240')].quantidade").value(2))
                .andExpect(jsonPath("$.itens[1].quantidade").value(0));
        salvar(id, 3, Respostas.B3).andExpect(status().isOk())
                .andExpect(jsonPath("$.itens", hasSize(12)))
                .andExpect(jsonPath("$.itens[0].sigtap").value("0409050083"))
                .andExpect(jsonPath("$.itens[0].quantidade").value(1));
    }

    @Test
    @DisplayName("Blocos 2 e 3: procedimento de outro edital, linha repetida ou quantidade negativa dão 400")
    void tabelasInvalidas() throws Exception {
        String id = iniciar();
        // Colecistectomia é só do edital adulto.
        salvar(id, 3, "{\"itens\":[{\"sigtap\":\"0407030026\",\"quantidade\":1}],\"version\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['itens[0].sigtap']").value("Procedimento fora da tabela do edital"));
        salvar(id, 2, "{\"itens\":[{\"sigtap\":\"0407030026\",\"quantidade\":1},{\"sigtap\":\"0407030026\",\"quantidade\":2}],\"version\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.itens").value("Há uma linha repetida"));
        salvar(id, 2, "{\"itens\":[{\"sigtap\":\"0407030026\",\"quantidade\":-1}],\"version\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['itens[0].quantidade']").exists());
        salvar(id, 2, "{\"itens\":[{\"sigtap\":\"123\",\"quantidade\":1}],\"version\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['itens[0].sigtap']").value("O código SIGTAP tem 10 números"));
    }

    @Test
    @DisplayName("Bloco 4: linhas em branco somem; linha começada e incompleta vira pendência (não impede salvar)")
    void outros() throws Exception {
        String id = iniciar();
        salvar(id, 4, Respostas.B4).andExpect(status().isOk())
                .andExpect(jsonPath("$.outros", hasSize(1)))
                .andExpect(jsonPath("$.outros[0].procedimento").value("Artroplastia de joelho"));
        salvar(id, 4, "{\"outros\":[{\"procedimento\":\"Catarata\"}],\"version\":0}").andExpect(status().isOk());
        mvc.perform(get("/api/questionarios/" + id + "/pendencias")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.campo=='outros[0].publico')].bloco").value(4))
                .andExpect(jsonPath("$[?(@.campo=='outros[0].quantidade')].bloco").value(4));
    }

    @Test
    @DisplayName("Versão desatualizada dá 409 VERSAO_DESATUALIZADA e não grava")
    void conflitoDeVersao() throws Exception {
        String id = iniciar();
        salvar(id, 5, Respostas.B5).andExpect(status().isOk());
        salvar(id, 5, "{\"observacoes\":\"segunda\",\"version\":null}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSAO_DESATUALIZADA"));
        mvc.perform(get("/api/questionarios/" + id + "/blocos/5"))
                .andExpect(jsonPath("$.observacoes").value("Fila de ginecologia desatualizada desde agosto."));
    }

    // ---------- revisão e envio ----------

    @Test
    @DisplayName("Revisão: totais por público e valor só dos editais (os \"outros\" entram só na quantidade)")
    void totais() throws Exception {
        String id = iniciar();
        preencherTudo(id);
        mvc.perform(get("/api/questionarios/" + id + "/respostas")).andExpect(status().isOk())
                .andExpect(jsonPath("$.bloco1.municipio").value("Nova Iguaçu"))
                .andExpect(jsonPath("$.totais.adultos").value(5))
                .andExpect(jsonPath("$.totais.valorAdultos").value(42786.90))
                .andExpect(jsonPath("$.totais.criancas").value(5))
                .andExpect(jsonPath("$.totais.valorCriancas").value(26170.00))
                .andExpect(jsonPath("$.totais.outros").value(7))
                .andExpect(jsonPath("$.totais.total").value(17))
                .andExpect(jsonPath("$.totais.valorTotal").value(68956.90));
    }

    @Test
    @DisplayName("Envio: com pendência dá 409 ENVIO_INCOMPLETO; completo envia; depois disso nenhum bloco aceita gravação")
    void envio() throws Exception {
        String id = iniciar();
        mvc.perform(get("/api/questionarios/" + id + "/pendencias")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(9)))
                .andExpect(jsonPath("$[*].campo").value(org.hamcrest.Matchers.contains("municipio", "dataReferencia",
                        "fonte", "responsavel", "cargoSetor", "email", "telefone", "quantidades", "quantidades")))
                .andExpect(jsonPath("$[7].bloco").value(2))
                .andExpect(jsonPath("$[7].mensagem").value(org.hamcrest.Matchers.containsString("faltam 34 linhas")))
                .andExpect(jsonPath("$[8].bloco").value(3));
        mvc.perform(post("/api/questionarios/" + id + "/enviar")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ENVIO_INCOMPLETO"));

        // Linha em branco não vale como "sem fila": tem que digitar 0.
        salvar(id, 1, Respostas.B1).andExpect(status().isOk());
        salvar(id, 2, Respostas.B2_PARCIAL).andExpect(status().isOk());
        mvc.perform(get("/api/questionarios/" + id + "/pendencias")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].mensagem").value(org.hamcrest.Matchers.containsString("faltam 32 linhas")));

        salvar(id, 2, Respostas.B2.replace("\"version\":null", "\"version\":0")).andExpect(status().isOk());
        salvar(id, 3, Respostas.B3).andExpect(status().isOk());
        mvc.perform(post("/api/questionarios/" + id + "/enviar")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENVIADO"))
                .andExpect(jsonPath("$.enviadoEm").exists());

        salvar(id, 2, Respostas.B2).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUESTIONARIO_ENVIADO"));
        mvc.perform(post("/api/questionarios/" + id + "/enviar")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUESTIONARIO_ENVIADO"));
    }

    @Test
    @DisplayName("Município que já enviou: o segundo questionário dele ganha a pendência DUPLICIDADE e não envia")
    void municipioRepetidoNaoEnviaDuasVezes() throws Exception {
        String primeiro = iniciar();
        salvar(primeiro, 1, Respostas.B1.replace("Nova Iguaçu", "Duque de Caxias")).andExpect(status().isOk());
        salvar(primeiro, 2, Respostas.B2).andExpect(status().isOk());
        salvar(primeiro, 3, Respostas.B3).andExpect(status().isOk());
        mvc.perform(post("/api/questionarios/" + primeiro + "/enviar")).andExpect(status().isOk());

        String segundo = iniciar();
        salvar(segundo, 1, Respostas.B1.replace("Nova Iguaçu", "Duque de Caxias")).andExpect(status().isOk());
        mvc.perform(get("/api/questionarios/" + segundo + "/pendencias")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("DUPLICIDADE"))
                .andExpect(jsonPath("$[0].campo").value("municipio"));
        mvc.perform(post("/api/questionarios/" + segundo + "/enviar")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ENVIO_INCOMPLETO"))
                .andExpect(jsonPath("$.fields['bloco1.municipio']").exists());
        // O que já foi enviado não ganha pendência por causa do segundo.
        mvc.perform(get("/api/questionarios/" + primeiro + "/pendencias")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("Valores absurdos: quantidade acima de 50.000, data de 1901 e telefone sem DDD dão 400")
    void valoresImplausiveis() throws Exception {
        String id = iniciar();
        salvar(id, 2, "{\"itens\":[{\"sigtap\":\"0407030026\",\"quantidade\":50001}],\"version\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['itens[0].quantidade']").value("Use um número inteiro de 0 a 50.000"));
        salvar(id, 2, "{\"itens\":[{\"sigtap\":\"0407030026\",\"quantidade\":50000}],\"version\":null}")
                .andExpect(status().isOk());
        salvar(id, 1, "{\"dataReferencia\":\"1901-01-01\",\"version\":null}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.dataReferencia").value("Use uma data dos últimos 2 anos"));
        salvar(id, 1, "{\"telefone\":\"123\",\"version\":null}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.telefone").exists());
        salvar(id, 1, "{\"telefone\":\"+55 (21) 3333-4444\",\"version\":null}").andExpect(status().isOk());
    }

    @Test
    @DisplayName("Parte 4: procedimento do edital do mesmo público dá 400; o mesmo código para o outro público passa")
    void outrosNaoRepetemOEdital() throws Exception {
        String id = iniciar();
        // Colecistectomia está no edital de adultos.
        salvar(id, 4, "{\"outros\":[{\"sigtap\":\"0407030026\",\"procedimento\":\"Colecistectomia\",\"publico\":\"ADULTO\",\"quantidade\":3}],\"version\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['outros[0].sigtap']").value(org.hamcrest.Matchers.containsString("parte 2 (adultos)")));
        // Para crianças ela não está no edital pediátrico: é um "outro" de verdade.
        salvar(id, 4, "{\"outros\":[{\"sigtap\":\"0407030026\",\"procedimento\":\"Colecistectomia\",\"publico\":\"CRIANCA\",\"quantidade\":3}],\"version\":null}")
                .andExpect(status().isOk());
    }
}
