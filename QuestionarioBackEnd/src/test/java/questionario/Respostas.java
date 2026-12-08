package questionario;

import questionario.domain.catalogo.Catalogo;
import questionario.domain.catalogo.Edital;

import java.util.Map;
import java.util.stream.Collectors;

/** Corpos de PUT usados em mais de um teste: um questionário preenchido de ponta a ponta. */
final class Respostas {

    private Respostas() {
    }

    static final String B1 = """
            {"municipio":"Nova Iguaçu","dataReferencia":"2026-11-30","fonte":"SISREG","fonteOutra":"não vale",
             "responsavel":"  Maria da Silva ","cargoSetor":"Coordenação de Regulação","email":"maria@saude.gov.br",
             "telefone":"(21) 99999-0000","version":null}""";

    /** Colecistectomia x3 (R$ 10.362,30) e vasectomia x2 (R$ 5.850,00): 5 pacientes, R$ 42.786,90. O resto com 0. */
    static final String B2 = fila(Edital.ADULTO, Map.of("0409040240", 2, "0407030026", 3));

    /** Adenoidectomia x4 (R$ 5.330,00) e postectomia pediátrica x1 (R$ 4.850,00): 5 pacientes, R$ 26.170,00. O resto com 0. */
    static final String B3 = fila(Edital.PEDIATRICO, Map.of("0404010016", 4, "0409050083", 1));

    /** Só duas linhas preenchidas: as outras ficam em branco (vale no rascunho, vira pendência no envio). */
    static final String B2_PARCIAL = """
            {"itens":[{"sigtap":"0409040240","quantidade":2},{"sigtap":"0407030026","quantidade":3}],"version":null}""";

    /** Todas as linhas do edital, com 0 onde a quantidade não foi dada (como o envio exige). */
    private static String fila(Edital edital, Map<String, Integer> quantidades) {
        return Catalogo.doEdital(edital).stream()
                .map(p -> "{\"sigtap\":\"" + p.sigtap() + "\",\"quantidade\":" + quantidades.getOrDefault(p.sigtap(), 0) + "}")
                .collect(Collectors.joining(",", "{\"itens\":[", "],\"version\":null}"));
    }

    /** Um procedimento fora dos editais (7 pacientes) e uma linha em branco, que é descartada. */
    static final String B4 = """
            {"outros":[{"sigtap":"0408050896","procedimento":"Artroplastia de joelho","publico":"ADULTO","quantidade":7},
                       {"sigtap":null,"procedimento":"  ","publico":null,"quantidade":null}],"version":null}""";

    static final String B5 = """
            {"observacoes":"  Fila de ginecologia desatualizada desde agosto. ","version":null}""";
}
