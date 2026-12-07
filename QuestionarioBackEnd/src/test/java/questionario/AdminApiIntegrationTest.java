package questionario;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.io.ByteArrayInputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Admin: acesso (publico x admin), login, lista, visao completa, Excel e PDF. Usa a cadeia de filtros do Spring Security. */
@SpringBootTest
@ActiveProfiles("test")
class AdminApiIntegrationTest {

    private static final Pattern PUBLIC_ID = Pattern.compile("\"publicId\"\\s*:\\s*\"([^\"]+)\"");
    private static final String LOGIN_CERTO = "{\"email\":\"admin@teste.local\",\"senha\":\"senha-de-teste\"}";

    @Autowired
    WebApplicationContext context;
    @Autowired
    FilterChainProxy seguranca;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(seguranca).build();
    }

    // ---------- apoio ----------

    private String entrar() throws Exception {
        String cookie = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_CERTO))
                .andExpect(status().isOk()).andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(cookie).isNotNull();
        return cookie.substring(cookie.indexOf('=') + 1, cookie.indexOf(';'));
    }

    private ResultActions comToken(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req, String token) throws Exception {
        return mvc.perform(req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private String iniciar() throws Exception {
        String corpo = mvc.perform(post("/api/questionarios")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Matcher m = PUBLIC_ID.matcher(corpo);
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    private void salvarBloco(String id, int bloco, String corpo) throws Exception {
        mvc.perform(put("/api/questionarios/" + id + "/blocos/" + bloco).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk());
    }

    private void preencherTudo(String id, String municipio) throws Exception {
        salvarBloco(id, 1, Respostas.B1.replace("Nova Iguaçu", municipio));
        salvarBloco(id, 2, Respostas.B2);
        salvarBloco(id, 3, Respostas.B3);
        salvarBloco(id, 4, Respostas.B4);
        salvarBloco(id, 5, Respostas.B5);
    }

    private void enviar(String id) throws Exception {
        mvc.perform(post("/api/questionarios/" + id + "/enviar")).andExpect(status().isOk());
    }

    private static Sheet aba(Workbook wb, String nome) {
        Sheet sheet = wb.getSheet(nome);
        assertThat(sheet).as("aba '%s' (existem: %s)", nome, abas(wb)).isNotNull();
        return sheet;
    }

    private static String abas(Workbook wb) {
        StringBuilder sb = new StringBuilder();
        for (Sheet s : wb) sb.append(s.getSheetName()).append(" | ");
        return sb.toString();
    }

    private static String texto(Sheet s, int linha, int coluna) {
        var row = s.getRow(linha);
        var cell = row == null ? null : row.getCell(coluna);
        return cell == null ? "" : cell.getStringCellValue();
    }

    // ---------- acesso ----------

    @Test
    @DisplayName("Sem login: /api/admin/** e /api/auth/validate dão 401; o questionário segue público (abre, salva e envia)")
    void matrizDeAcesso() throws Exception {
        mvc.perform(get("/api/admin/questionarios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/questionarios/qualquer")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/questionarios/excel")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/questionarios/qualquer/excel")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/validate")).andExpect(status().isUnauthorized());

        // regressão: o município continua sem login
        mvc.perform(get("/api/levantamentos/ativo")).andExpect(status().isOk());
        String id = iniciar();
        salvarBloco(id, 1, Respostas.B1);
        mvc.perform(get("/api/questionarios/" + id + "/blocos/1")).andExpect(status().isOk());
        mvc.perform(get("/api/questionarios/" + id + "/pendencias")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Token inválido, adulterado ou sem o prefixo Bearer não abre a área do admin")
    void tokenRuim() throws Exception {
        String token = entrar();
        comToken(get("/api/admin/questionarios"), token + "x").andExpect(status().isUnauthorized());
        comToken(get("/api/admin/questionarios"), "lixo").andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/questionarios").header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isUnauthorized());
        comToken(get("/api/admin/questionarios"), token).andExpect(status().isOk());
    }

    // ---------- login ----------

    @Test
    @DisplayName("Login certo: 200, cookie auth_token HTTP-only; /validate responde com o token; logout apaga o cookie")
    void loginCerto() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_CERTO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@teste.local"))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.startsWith("auth_token="),
                        org.hamcrest.Matchers.containsString("HttpOnly"),
                        org.hamcrest.Matchers.containsString("SameSite=Lax"),
                        org.hamcrest.Matchers.containsString("Path=/"))));
        comToken(get("/api/auth/validate"), entrar()).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@teste.local"));
        mvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Max-Age=0")));
    }

    @Test
    @DisplayName("Login errado (senha ou e-mail): 401 com a mesma mensagem; campos em branco: 400")
    void loginErrado() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@teste.local\",\"senha\":\"errada\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("E-mail ou senha inválidos"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"outro@teste.local\",\"senha\":\"senha-de-teste\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("E-mail ou senha inválidos"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"\",\"senha\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.email").exists()).andExpect(jsonPath("$.fields.senha").exists());
        mvc.perform(post("/api/auth/login")).andExpect(status().isBadRequest());
    }

    // ---------- lista e visão completa ----------

    @Test
    @DisplayName("Lista: município repetido e sem município aparecem destacados; totais por município; filtros por status")
    void lista() throws Exception {
        String a = iniciar(), b = iniciar(), c = iniciar();
        salvarBloco(a, 1, "{\"municipio\":\"Duque de Caxias\",\"version\":null}");
        salvarBloco(a, 2, Respostas.B2);
        salvarBloco(b, 1, "{\"municipio\":\"Duque de Caxias\",\"version\":null}");
        String token = entrar();

        comToken(get("/api/admin/questionarios"), token).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.publicId=='" + a + "')].municipioRepetido").value(true))
                .andExpect(jsonPath("$[?(@.publicId=='" + a + "')].municipio").value("Duque de Caxias"))
                .andExpect(jsonPath("$[?(@.publicId=='" + b + "')].municipioRepetido").value(true))
                .andExpect(jsonPath("$[?(@.publicId=='" + c + "')].semMunicipio").value(true))
                .andExpect(jsonPath("$[?(@.publicId=='" + c + "')].blocosSalvos").value(0))
                .andExpect(jsonPath("$[?(@.publicId=='" + a + "')].blocosSalvos").value(2))
                .andExpect(jsonPath("$[?(@.publicId=='" + a + "')].totalBlocos").value(5))
                .andExpect(jsonPath("$[?(@.publicId=='" + a + "')].totais.adultos").value(5))
                .andExpect(jsonPath("$[?(@.publicId=='" + a + "')].totais.valorTotal").value(42786.90))
                .andExpect(jsonPath("$[?(@.publicId=='" + a + "')].status").value("RASCUNHO"));
        comToken(get("/api/admin/questionarios?status=ENVIADO"), token).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.publicId=='" + a + "')]").isEmpty());
        comToken(get("/api/admin/questionarios?status=rascunho"), token).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.publicId=='" + a + "')]").isNotEmpty());
        comToken(get("/api/admin/questionarios?status=INVENTADO"), token).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Lista: um questionário completo e enviado tem 5 blocos completos e nenhuma pendência")
    void listaCompleto() throws Exception {
        String id = iniciar();
        preencherTudo(id, "Belford Roxo");
        enviar(id);
        comToken(get("/api/admin/questionarios?status=ENVIADO"), entrar()).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.publicId=='" + id + "')].blocosCompletos").value(5))
                .andExpect(jsonPath("$[?(@.publicId=='" + id + "')].pendencias").value(0))
                .andExpect(jsonPath("$[?(@.publicId=='" + id + "')].status").value("ENVIADO"))
                .andExpect(jsonPath("$[?(@.publicId=='" + id + "')].totais.total").value(17))
                .andExpect(jsonPath("$[?(@.publicId=='" + id + "')].enviadoEm").isNotEmpty());
    }

    @Test
    @DisplayName("Visão completa: respostas dos 5 blocos, totais e pendências; link inexistente dá 404")
    void detalhe() throws Exception {
        String id = iniciar();
        salvarBloco(id, 1, "{\"municipio\":\"Mesquita\",\"version\":null}");
        String token = entrar();
        comToken(get("/api/admin/questionarios/" + id), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.respostas.bloco1.municipio").value("Mesquita"))
                .andExpect(jsonPath("$.respostas.bloco2.itens").isArray())
                .andExpect(jsonPath("$.respostas.totais.total").value(0))
                .andExpect(jsonPath("$.pendencias").isNotEmpty());
        comToken(get("/api/admin/questionarios/nao-existe"), token).andExpect(status().isNotFound());
        comToken(get("/api/admin/questionarios/nao-existe/excel"), token).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Apagar: some da lista e o link deixa de abrir")
    void apagar() throws Exception {
        String id = iniciar();
        preencherTudo(id, "Queimados");
        String token = entrar();
        comToken(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/admin/questionarios/" + id), token)
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/questionarios/" + id)).andExpect(status().isNotFound());
        comToken(get("/api/admin/questionarios"), token).andExpect(jsonPath("$[?(@.publicId=='" + id + "')]").isEmpty());
    }

    // ---------- Excel e PDF ----------

    /** Linha do titulo de uma tabela dentro da aba unica (o cabecalho vem logo abaixo e os dados depois dele). */
    private static int tituloDe(Sheet s, String titulo) {
        for (int i = 0; i <= s.getLastRowNum(); i++) {
            var row = s.getRow(i);
            if (row != null && row.getCell(0) != null && row.getCell(0).getCellType() == org.apache.poi.ss.usermodel.CellType.STRING
                    && titulo.equals(row.getCell(0).getStringCellValue())) return i;
        }
        throw new AssertionError("tabela '" + titulo + "' não encontrada na aba");
    }

    private static String pdfTexto(byte[] pdf) throws Exception {
        var reader = new com.lowagie.text.pdf.PdfReader(pdf);
        var extrator = new com.lowagie.text.pdf.parser.PdfTextExtractor(reader);
        StringBuilder sb = new StringBuilder();
        for (int p = 1; p <= reader.getNumberOfPages(); p++) sb.append(extrator.getTextFromPage(p)).append('\n');
        return sb.toString();
    }

    private static double numero(Sheet s, int linha, int coluna) {
        return s.getRow(linha).getCell(coluna).getNumericCellValue();
    }

    @Test
    @DisplayName("Excel de um município: tabelas do formulário numa aba só; quantidades e R$ como números")
    void excelDeUmMunicipio() throws Exception {
        String id = iniciar();
        preencherTudo(id, "Nilópolis");
        byte[] bytes = comToken(get("/api/admin/questionarios/" + id + "/excel"), entrar())
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString("opera-facil-nilopolis-")))
                .andReturn().getResponse().getContentAsByteArray();

        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(1);
            Sheet s = aba(wb, "Opera Fácil");
            assertThat(texto(s, 0, 0)).isEqualTo("Nilópolis");

            int ident = tituloDe(s, "1 Identificação do município");
            assertThat(texto(s, ident + 2, 0)).isEqualTo("Nilópolis");
            assertThat(s.getRow(ident + 2).getCell(1).getLocalDateTimeCellValue().toLocalDate().toString()).isEqualTo("2026-11-30");
            assertThat(texto(s, ident + 2, 2)).isEqualTo("SISREG");

            int adultos = tituloDe(s, "2 Adultos (maiores de 14 anos) · Opera Fácil Adulto");
            assertThat(texto(s, adultos + 1, 3)).isEqualTo("Quantidade");
            assertThat(texto(s, adultos + 2, 1)).isEqualTo("04.07.03.002-6");
            assertThat(texto(s, adultos + 2, 2)).isEqualTo("Colecistectomia");
            assertThat(numero(s, adultos + 2, 3)).isEqualTo(3.0);
            assertThat(numero(s, adultos + 2, 5)).isEqualTo(31086.90);
            assertThat(s.getRow(adultos + 2).getCell(5).getCellStyle().getDataFormatString()).contains("R$");
            int totalAdultos = adultos + 2 + 34; // 34 procedimentos e depois a linha de total
            assertThat(texto(s, totalAdultos, 0)).isEqualTo("Total");
            assertThat(numero(s, totalAdultos, 3)).isEqualTo(5.0);
            assertThat(numero(s, totalAdultos, 5)).isEqualTo(42786.90);

            int outros = tituloDe(s, "4 Outros procedimentos em fila");
            assertThat(texto(s, outros + 2, 0)).isEqualTo("04.08.05.089-6");
            assertThat(texto(s, outros + 2, 1)).isEqualTo("Artroplastia de joelho");
            assertThat(numero(s, outros + 2, 3)).isEqualTo(7.0);

            int totais = tituloDe(s, "Totais");
            assertThat(numero(s, totais + 2, 5)).isEqualTo(17.0);
            assertThat(numero(s, totais + 2, 6)).isEqualTo(68956.90);
            tituloDe(s, "3 Crianças (de 4 meses a 14 anos) · Opera Fácil Pediátrico");
            tituloDe(s, "5 Observações");
        }
    }

    @Test
    @DisplayName("Excel consolidado: só enviados por padrão, com 'todos' entram rascunhos; matriz procedimento x município")
    void excelConsolidado() throws Exception {
        String enviado = iniciar(), rascunho = iniciar();
        preencherTudo(enviado, "Japeri");
        enviar(enviado);
        salvarBloco(rascunho, 1, "{\"municipio\":\"Mesquita\",\"version\":null}");
        String token = entrar();

        byte[] soEnviados = comToken(get("/api/admin/questionarios/excel"), token).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString("consolidado-enviado")))
                .andReturn().getResponse().getContentAsByteArray();
        byte[] todos = comToken(get("/api/admin/questionarios/excel?status=TODOS"), token).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(soEnviados))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(1);
            Sheet s = aba(wb, "Opera Fácil");
            assertThat(texto(s, 0, 0)).isEqualTo("Opera Fácil · consolidado da fila de cirurgias eletivas");
            int resumo = tituloDe(s, "Resumo por município");
            assertThat(texto(s, resumo + 1, 0)).isEqualTo("Município");
            int codigo = s.getRow(resumo + 1).getLastCellNum() - 1;
            assertThat(texto(s, resumo + 1, codigo)).isEqualTo("Código do questionário");
            java.util.List<String> codigos = new java.util.ArrayList<>();
            int linhaDele = -1;
            for (int i = resumo + 2; !texto(s, i, 0).equals("Total"); i++) {
                codigos.add(texto(s, i, codigo));
                if (texto(s, i, codigo).equals(enviado)) linhaDele = i;
            }
            assertThat(codigos).contains(enviado).doesNotContain(rascunho);
            assertThat(texto(s, linhaDele, 1)).isEqualTo("Enviado");
            assertThat(numero(s, linhaDele, 13)).isEqualTo(17.0);

            int matriz = tituloDe(s, "Adultos por procedimento · Opera Fácil Adulto");
            var cab = s.getRow(matriz + 1);
            assertThat(texto(s, matriz + 1, 2)).isEqualTo("Procedimento");
            assertThat(texto(s, matriz + 1, cab.getLastCellNum() - 2)).isEqualTo("Total de pacientes");
            assertThat(texto(s, matriz + 1, cab.getLastCellNum() - 1)).isEqualTo("Valor total");
            assertThat(texto(s, matriz + 2, 2)).isEqualTo("Colecistectomia");
            tituloDe(s, "Crianças por procedimento · Opera Fácil Pediátrico");
            tituloDe(s, "Outros procedimentos em fila");
        }
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(todos))) {
            Sheet s = aba(wb, "Opera Fácil");
            int resumo = tituloDe(s, "Resumo por município");
            int codigo = s.getRow(resumo + 1).getLastCellNum() - 1;
            int linha = -1;
            for (int i = resumo + 2; !texto(s, i, 0).equals("Total"); i++) {
                if (texto(s, i, codigo).equals(rascunho)) linha = i;
            }
            assertThat(linha).isGreaterThan(0);
            assertThat(texto(s, linha, 1)).isEqualTo("Rascunho");
        }
    }

    @Test
    @DisplayName("PDF de um município e consolidado: application/pdf, paisagem, com título e tabelas; sem login dá 401")
    void pdf() throws Exception {
        String id = iniciar();
        preencherTudo(id, "Queimados"); // outro município: o mesmo município não envia duas vezes
        enviar(id);
        mvc.perform(get("/api/admin/questionarios/" + id + "/pdf")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/questionarios/pdf")).andExpect(status().isUnauthorized());
        String token = entrar();

        byte[] um = comToken(get("/api/admin/questionarios/" + id + "/pdf"), token).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString("opera-facil-queimados-")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(um, 0, 5, java.nio.charset.StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");
        try (var leitor = new com.lowagie.text.pdf.PdfReader(um)) {
            assertThat(leitor.getPageSize(1).getWidth()).as("PDF em paisagem").isGreaterThan(leitor.getPageSize(1).getHeight());
        }
        assertThat(pdfTexto(um)).contains("Queimados").contains("Colecistectomia").contains("R$ 42.786,90")
                .contains("Artroplastia de joelho");

        byte[] todos = comToken(get("/api/admin/questionarios/pdf?status=TODOS"), token).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString("opera-facil-consolidado-todos.pdf")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(pdfTexto(todos)).contains("consolidado da fila").contains("Queimados");
        comToken(get("/api/admin/questionarios/pdf?status=INVENTADO"), token).andExpect(status().isBadRequest());
        comToken(get("/api/admin/questionarios/nao-existe/pdf"), token).andExpect(status().isNotFound());
    }

    private static java.util.List<String> coluna(Sheet s, int coluna) {
        java.util.List<String> valores = new java.util.ArrayList<>();
        for (int i = 1; i <= s.getLastRowNum(); i++) valores.add(texto(s, i, coluna));
        return valores;
    }

    @Test
    @DisplayName("Reabrir: a resposta enviada volta a rascunho, aceita alteração e envia de novo; rascunho dá 409")
    void reabrir() throws Exception {
        String id = iniciar();
        preencherTudo(id, "Paracambi");
        String token = entrar();
        comToken(post("/api/admin/questionarios/" + id + "/reabrir"), token).andExpect(status().isConflict());
        enviar(id);
        mvc.perform(post("/api/admin/questionarios/" + id + "/reabrir")).andExpect(status().isUnauthorized());

        comToken(post("/api/admin/questionarios/" + id + "/reabrir"), token).andExpect(status().isNoContent());
        mvc.perform(get("/api/questionarios/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RASCUNHO"))
                .andExpect(jsonPath("$.enviadoEm").doesNotExist());
        mvc.perform(get("/api/questionarios/" + id + "/blocos/5")).andExpect(status().isOk());
        String b5 = mvc.perform(get("/api/questionarios/" + id + "/blocos/5")).andReturn().getResponse().getContentAsString();
        String versao = b5.replaceAll("(?s).*\"version\"\\s*:\\s*(\\d+).*", "$1");
        salvarBloco(id, 5, "{\"observacoes\":\"Corrigido\",\"version\":" + versao + "}");
        enviar(id);
    }

    @Test
    @DisplayName("Comprovante público: rascunho dá 409; depois do envio, PDF com o título de comprovante e o código")
    void comprovante() throws Exception {
        String id = iniciar();
        preencherTudo(id, "Seropédica");
        mvc.perform(get("/api/questionarios/" + id + "/comprovante")).andExpect(status().isConflict());
        enviar(id);
        byte[] pdf = mvc.perform(get("/api/questionarios/" + id + "/comprovante")).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString("comprovante-opera-facil-seropedica-")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(pdfTexto(pdf)).contains("Comprovante de envio").contains("Seropédica").contains(id.substring(0, 8));
        mvc.perform(get("/api/questionarios/nao-existe/comprovante")).andExpect(status().isNotFound());
    }
}
