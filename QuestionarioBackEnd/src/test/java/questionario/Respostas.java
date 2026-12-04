package questionario;

/** Corpos de PUT usados em mais de um teste: um questionário preenchido de ponta a ponta. */
final class Respostas {

    private Respostas() {
    }

    static final String B1 = """
            {"municipio":"Nova Iguaçu","dataReferencia":"2026-11-30","fonte":"SISREG","fonteOutra":"não vale",
             "responsavel":"  Maria da Silva ","cargoSetor":"Coordenação de Regulação","email":"maria@saude.gov.br",
             "telefone":"(21) 99999-0000","version":null}""";

    /** Colecistectomia x3 (R$ 10.362,30) e vasectomia x2 (R$ 5.850,00): 5 pacientes, R$ 42.786,90. */
    static final String B2 = """
            {"itens":[{"sigtap":"0409040240","quantidade":2},{"sigtap":"0407030026","quantidade":3}],"version":null}""";

    /** Adenoidectomia x4 (R$ 5.330,00) e postectomia pediátrica x1 (R$ 4.850,00): 5 pacientes, R$ 26.170,00. */
    static final String B3 = """
            {"itens":[{"sigtap":"0404010016","quantidade":4},{"sigtap":"0409050083","quantidade":1}],"version":null}""";

    /** Um procedimento fora dos editais (7 pacientes) e uma linha em branco, que é descartada. */
    static final String B4 = """
            {"outros":[{"sigtap":"0408050896","procedimento":"Artroplastia de joelho","publico":"ADULTO","quantidade":7},
                       {"sigtap":null,"procedimento":"  ","publico":null,"quantidade":null}],"version":null}""";

    static final String B5 = """
            {"observacoes":"  Fila de ginecologia desatualizada desde agosto. ","version":null}""";
}
