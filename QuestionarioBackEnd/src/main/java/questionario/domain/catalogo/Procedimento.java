package questionario.domain.catalogo;

import java.math.BigDecimal;

/**
 * Um procedimento de um edital: código SIGTAP (10 números, sem pontos), nome, grupo (especialidade) e valor unitário da
 * tabela do CISBAF. O mesmo SIGTAP pode aparecer nos dois editais com valores diferentes, por isso a chave é
 * (edital, sigtap).
 */
public record Procedimento(Edital edital, String grupo, String sigtap, String nome, BigDecimal valor) {

    /** "0407030026" vira "04.07.03.002-6", como na tabela do edital. */
    public String sigtapFormatado() {
        return formatar(sigtap);
    }

    public static String formatar(String sigtap) {
        if (sigtap == null || !sigtap.matches("\\d{10}")) return sigtap;
        return sigtap.substring(0, 2) + "." + sigtap.substring(2, 4) + "." + sigtap.substring(4, 6) + "."
                + sigtap.substring(6, 9) + "-" + sigtap.substring(9);
    }
}
