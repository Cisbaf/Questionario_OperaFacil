package questionario.service.excel;

import questionario.api.dto.Totais;
import questionario.api.dto.bloco.Bloco1Dados;
import questionario.api.dto.bloco.Bloco4Dados;
import questionario.api.dto.bloco.FilaDoEdital;
import questionario.api.dto.bloco.ItemFila;
import questionario.domain.catalogo.Catalogo;
import questionario.domain.catalogo.Edital;
import questionario.domain.catalogo.Procedimento;
import questionario.service.AdminService;
import questionario.service.AdminService.Lido;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * O que vai para o Excel e para o PDF: um título e uma lista de tabelas (o nome da aba vira o título da tabela).
 * Um município: as tabelas do formulário. Consolidado: o resumo por município e, para cada edital, a matriz
 * procedimento × município (quantidades), com o total de pacientes e o valor de cada procedimento.
 */
record Documentos(String titulo, String subtitulo, List<Tabela> tabelas, String nomeArquivo) {

    static Documentos porMunicipio(Lido lido) {
        String municipio = lido.respostas().bloco1().municipio();
        String quando = lido.questionario().getEnviadoEm() != null
                ? "Enviado em " + Formato.dataHora(lido.questionario().getEnviadoEm())
                : "Em preenchimento (iniciado em " + Formato.dataHora(lido.questionario().getCriadoEm()) + ")";
        return new Documentos(
                municipio == null || municipio.isBlank() ? "(sem município)" : municipio.strip(),
                "Opera Fácil · fila de cirurgias eletivas · " + quando,
                TabelasDoQuestionario.de(lido.respostas()),
                "opera-facil-" + slug(municipio, lido.questionario().getPublicId()));
    }

    /** O mesmo conteúdo, como comprovante para o município guardar: título próprio e o código da resposta. */
    static Documentos comprovante(Lido lido) {
        Documentos base = porMunicipio(lido);
        return new Documentos("Comprovante de envio · " + base.titulo(),
                base.subtitulo() + " · código " + lido.questionario().getPublicId(), base.tabelas(),
                "comprovante-" + base.nomeArquivo());
    }

    static Documentos consolidado(List<Lido> lidos, Set<String> repetidos, String filtro) {
        List<Tabela> tabelas = new ArrayList<>();
        List<String> nomes = nomesDasColunas(lidos);

        Tabela resumo = Tabela.nova("Resumo por município", "Município", "Situação", "Enviado em", "Data de referência",
                "Fonte da informação", "Responsável", "E-mail", "Telefone", "Adultos", "Valor adultos", "Crianças",
                "Valor crianças", "Outros", "Total de pacientes", "Valor total (editais)", "Pendências",
                "Município repetido", "Código do questionário");
        int adultos = 0, criancas = 0, outros = 0;
        BigDecimal valorAdultos = BigDecimal.ZERO, valorCriancas = BigDecimal.ZERO;
        for (Lido l : lidos) {
            Bloco1Dados b1 = l.respostas().bloco1();
            Totais t = l.respostas().totais();
            boolean repetido = repetidos.contains(AdminService.chave(b1.municipio()));
            resumo.linha(b1.municipio(), status(l), l.questionario().getEnviadoEm(), b1.dataReferencia(),
                    TabelasDoQuestionario.fonte(b1), b1.responsavel(), b1.email(), b1.telefone(), t.adultos(),
                    new Reais(t.valorAdultos()), t.criancas(), new Reais(t.valorCriancas()), t.outros(), t.total(),
                    new Reais(t.valorTotal()), l.pendencias().size(), repetido ? "Sim" : "", l.questionario().getPublicId());
            adultos += t.adultos();
            criancas += t.criancas();
            outros += t.outros();
            valorAdultos = valorAdultos.add(t.valorAdultos());
            valorCriancas = valorCriancas.add(t.valorCriancas());
        }
        resumo.linha("Total", null, null, null, null, null, null, null, adultos, new Reais(valorAdultos), criancas,
                new Reais(valorCriancas), outros, adultos + criancas + outros, new Reais(valorAdultos.add(valorCriancas)),
                null, null, null);
        tabelas.add(resumo);

        tabelas.add(matriz("Adultos por procedimento · Opera Fácil Adulto", Edital.ADULTO, lidos, nomes,
                l -> l.respostas().bloco2().itens()));
        tabelas.add(matriz("Crianças por procedimento · Opera Fácil Pediátrico", Edital.PEDIATRICO, lidos, nomes,
                l -> l.respostas().bloco3().itens()));

        Tabela o = Tabela.nova("Outros procedimentos em fila", "Município", "Código SIGTAP", "Procedimento", "Público",
                "Quantidade");
        for (Lido l : lidos) {
            Bloco4Dados b4 = l.respostas().bloco4();
            for (Bloco4Dados.Outro x : b4.outros() == null ? List.<Bloco4Dados.Outro>of() : b4.outros()) {
                o.linha(l.respostas().bloco1().municipio(), Procedimento.formatar(x.sigtap()), x.procedimento(),
                        x.publico() == null ? null : x.publico().rotulo(), x.quantidade());
            }
        }
        tabelas.add(o);

        Tabela obs = Tabela.nova("Observações", "Município", "Observações");
        for (Lido l : lidos) {
            if (!TabelasDoQuestionario.vazio(l.respostas().bloco5().observacoes())) {
                obs.linha(l.respostas().bloco1().municipio(), l.respostas().bloco5().observacoes());
            }
        }
        tabelas.add(obs);

        String quais = switch (filtro) {
            case "ENVIADO" -> "só respostas enviadas";
            case "RASCUNHO" -> "só respostas em preenchimento";
            default -> "todas as respostas";
        };
        return new Documentos("Opera Fácil · consolidado da fila de cirurgias eletivas",
                lidos.size() + " município(s): " + quais, tabelas, "opera-facil-consolidado-" + filtro.toLowerCase());
    }

    /** Municípios por tabela no PDF: com mais que isso a matriz não cabe no A4 deitado sem quebrar os nomes. */
    static final int MUNICIPIOS_POR_TABELA_PDF = 7;

    /**
     * O consolidado arrumado para o PDF. As tabelas do Excel são largas demais para uma folha: o resumo vira dois
     * (números e contatos) e cada matriz procedimento × município vira o total por procedimento mais blocos de até
     * {@value #MUNICIPIOS_POR_TABELA_PDF} municípios.
     */
    Documentos paraPdf() {
        List<Tabela> saida = new ArrayList<>();
        for (Tabela t : tabelas) {
            if (t.aba().equals("Resumo por município")) {
                Tabela numeros = projetar(t, "Resumo por município", 0, 1, 2, 3, 8, 9, 10, 11, 12, 13, 14, 15);
                for (int i = 0; i < t.linhas().size(); i++) {
                    List<Object> origem = t.linhas().get(i);
                    if (origem.get(0) == null) numeros.linhas().get(i).set(0, "(sem município)");
                    else if ("Sim".equals(origem.get(16))) numeros.linhas().get(i).set(0, origem.get(0) + " (repetido)");
                }
                saida.add(numeros);
                Tabela contatos = projetar(t, "Contatos e fonte da informação", 0, 5, 6, 7, 4);
                contatos.linhas().removeIf(l -> "Total".equals(l.get(0)));
                contatos.linhas().forEach(l -> { if (l.get(0) == null) l.set(0, "(sem município)"); });
                saida.add(contatos);
            } else if (t.colunas().size() > 4 && t.colunas().get(3).equals("Valor unitário")) {
                int n = t.colunas().size();
                saida.add(projetar(t, t.aba() + " · total", 0, 1, 2, 3, n - 2, n - 1));
                int municipios = n - 6;
                int partes = (municipios + MUNICIPIOS_POR_TABELA_PDF - 1) / MUNICIPIOS_POR_TABELA_PDF;
                for (int parte = 0; parte < partes; parte++) {
                    int inicio = 4 + parte * MUNICIPIOS_POR_TABELA_PDF;
                    int fim = Math.min(4 + municipios, inicio + MUNICIPIOS_POR_TABELA_PDF);
                    int[] colunas = new int[1 + fim - inicio];
                    colunas[0] = 2;
                    for (int c = inicio; c < fim; c++) colunas[1 + c - inicio] = c;
                    String titulo = t.aba() + " · por município" + (partes > 1 ? " (" + (parte + 1) + " de " + partes + ")" : "");
                    Tabela bloco = projetar(t, titulo, colunas);
                    bloco.linhas().forEach(l -> { if (l.get(0) == null) l.set(0, "Total"); });
                    saida.add(bloco);
                }
            } else {
                saida.add(t);
            }
        }
        return new Documentos(titulo, subtitulo, saida, nomeArquivo);
    }

    /** Cópia da tabela só com as colunas pedidas, na ordem pedida. */
    private static Tabela projetar(Tabela t, String titulo, int... colunas) {
        List<String> nomes = new ArrayList<>();
        for (int c : colunas) nomes.add(t.colunas().get(c));
        Tabela nova = new Tabela(titulo, nomes, new ArrayList<>());
        for (List<Object> linha : t.linhas()) {
            List<Object> valores = new ArrayList<>();
            for (int c : colunas) valores.add(c < linha.size() ? linha.get(c) : null);
            nova.linhas().add(valores);
        }
        return nova;
    }

    /** Linhas = procedimentos do edital; colunas = um município cada, depois o total de pacientes e o valor. */
    private static Tabela matriz(String titulo, Edital edital, List<Lido> lidos, List<String> nomes,
                                 Function<Lido, List<ItemFila>> itensDe) {
        List<String> colunas = new ArrayList<>(List.of("Grupo", "Código SIGTAP", "Procedimento", "Valor unitário"));
        colunas.addAll(nomes);
        colunas.add("Total de pacientes");
        colunas.add("Valor total");
        Tabela t = new Tabela(titulo, colunas, new ArrayList<>());

        List<Map<String, Integer>> porMunicipio = new ArrayList<>();
        for (Lido l : lidos) {
            Map<String, Integer> qtd = new HashMap<>();
            FilaDoEdital.linhas(edital, itensDe.apply(l)).forEach(x -> qtd.put(x.procedimento().sigtap(), x.quantidade()));
            porMunicipio.add(qtd);
        }
        int[] totalPorMunicipio = new int[lidos.size()];
        int totalGeral = 0;
        BigDecimal valorGeral = BigDecimal.ZERO;
        for (Procedimento p : Catalogo.doEdital(edital)) {
            List<Object> linha = new ArrayList<>(List.of(p.grupo(), p.sigtapFormatado(), p.nome(), new Reais(p.valor())));
            int total = 0;
            for (int i = 0; i < porMunicipio.size(); i++) {
                int q = porMunicipio.get(i).getOrDefault(p.sigtap(), 0);
                linha.add(q);
                total += q;
                totalPorMunicipio[i] += q;
            }
            BigDecimal valor = p.valor().multiply(BigDecimal.valueOf(total));
            linha.add(total);
            linha.add(new Reais(valor));
            t.linhas().add(linha);
            totalGeral += total;
            valorGeral = valorGeral.add(valor);
        }
        List<Object> rodape = new ArrayList<>(java.util.Arrays.asList("Total", null, null, null));
        for (int q : totalPorMunicipio) rodape.add(q);
        rodape.add(totalGeral);
        rodape.add(new Reais(valorGeral));
        t.linhas().add(rodape);
        return t;
    }

    /** Nome de cada município como cabeçalho de coluna; repetidos ganham " (2)", " (3)"... e vazio vira "(sem município)". */
    private static List<String> nomesDasColunas(List<Lido> lidos) {
        Map<String, Integer> vistos = new HashMap<>();
        List<String> nomes = new ArrayList<>();
        for (Lido l : lidos) {
            String m = l.respostas().bloco1().municipio();
            String base = m == null || m.isBlank() ? "(sem município)" : m.strip();
            int n = vistos.merge(base, 1, Integer::sum);
            nomes.add(n == 1 ? base : base + " (" + n + ")");
        }
        return nomes;
    }

    private static String status(Lido l) {
        return l.questionario().getStatus().name().equals("ENVIADO") ? "Enviado" : "Rascunho";
    }

    /** Nome de arquivo seguro: sem acento, só letras, números e hífen; termina com 8 caracteres do código para dois municípios iguais não baterem no mesmo nome. */
    static String slug(String municipio, String publicId) {
        String chave = AdminService.chave(municipio).replace(' ', '-');
        String curto = publicId.substring(0, 8);
        return chave.isEmpty() ? "sem-municipio-" + curto : chave + "-" + curto;
    }
}
