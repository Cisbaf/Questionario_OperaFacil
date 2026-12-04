package questionario.domain.catalogo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Tabela de procedimentos e valores dos editais do Opera Fácil (transcrita do formulário "Levantamento da fila de
 * cirurgias eletivas do Programa Opera Fácil", Planejamento 2027). É a única fonte: a tela, a revisão, o Excel e o PDF
 * leem daqui (o front recebe pela API GET /api/catalogo). Para mudar um valor ou incluir um procedimento, mude aqui.
 */
public final class Catalogo {

    private static final List<Procedimento> ADULTO = new ArrayList<>();
    private static final List<Procedimento> PEDIATRICO = new ArrayList<>();

    static {
        // ---------- Opera Fácil Adulto ----------
        String g = "Cirurgia geral";
        a(g, "04.07.03.002-6", "Colecistectomia", "10362.30");
        a(g, "04.07.03.003-4", "Colecistectomia videolaparoscópica", "13100.00");
        a(g, "04.07.02.028-4", "Hemorroidectomia", "5850.00");
        a(g, "04.07.04.006-4", "Hernioplastia epigástrica", "5850.00");
        a(g, "04.07.04.008-0", "Hernioplastia incisional", "6175.00");
        a(g, "04.07.04.010-2", "Hernioplastia inguinal (unilateral)", "5850.00");
        a(g, "04.07.04.012-9", "Hernioplastia umbilical", "6175.00");
        a(g, "04.07.04.011-0", "Hernioplastia recidivante", "7312.50");
        a(g, "04.07.04.013-7", "Herniorrafia inguinal videolaparoscópica", "8626.00");
        a(g, "04.07.04.015-3", "Herniorrafia umbilical videolaparoscópica", "8626.00");
        a(g, "04.07.04.016-1", "Laparotomia exploradora", "10838.23");

        g = "Urologia";
        a(g, "04.09.05.008-3", "Postectomia (fimose)", "5850.00");
        a(g, "04.16.01.012-1", "Prostatectomia", "8385.29");
        a(g, "04.09.03.004-0", "Ressecção endoscópica de próstata", "14500.00");
        a(g, "04.09.01.017-0", "Instalação/retirada endoscópica de cateter duplo J", "5173.36");
        a(g, "04.09.01.018-9", "Litotripsia", "13750.00");
        a(g, "04.09.04.024-0", "Vasectomia", "5850.00");
        a(g, "04.09.05.007-5", "Plástica total do pênis", "12500.00");
        a(g, "04.09.04.005-3", "Espermatocelectomia", "4850.00");
        a(g, "04.09.04.021-5", "Hidrocele", "4850.00");
        a(g, "04.09.04.023-1", "Varicocele (varicocelectomia)", "5082.80");
        a(g, "04.09.02.012-5", "Uretroplastia (ressecção de corda)", "13500.00");

        g = "Ginecologia";
        a(g, "04.09.06.004-6", "Curetagem semiótica", "5850.00");
        a(g, "04.09.06.011-9", "Histerectomia total", "10886.20");
        a(g, "04.09.06.015-1", "Histerectomia videolaparoscópica", "16340.25");
        a(g, "04.09.06.018-6", "Laqueadura tubária", "6500.00");
        a(g, "04.09.06.019-4", "Miomectomia", "8500.00");
        a(g, "04.09.06.020-8", "Miomectomia videolaparoscópica", "16125.00");
        a(g, "04.09.06.021-6", "Ooforectomia / ooforoplastia", "8500.00");
        a(g, "04.09.06.023-2", "Salpingectomia uni/bilateral", "8500.00");
        a(g, "04.09.07.005-0", "Colpoperineoplastia anterior e posterior", "16500.00");
        a(g, "04.09.07.014-9", "Exérese de cisto vaginal", "4000.00");
        a(g, "04.09.07.015-7", "Exérese de glândula de Bartholin / Skene", "3500.00");

        g = "Cirurgia vascular";
        a(g, "04.06.02.057-4", "Varizes unilateral (com safena)", "8132.00");

        // ---------- Opera Fácil Pediátrico ----------
        g = "Cirurgia pediátrica";
        p(g, "04.09.05.008-3", "Postectomia", "4850.00");
        p(g, "04.09.05.003-2", "Correção de hipospadia (1º tempo)", "6608.86");
        p(g, "04.07.04.009-9", "Hernioplastia inguinal (bilateral)", "5850.00");
        p(g, "04.07.04.012-9", "Hernioplastia umbilical", "5237.06");
        p(g, "04.09.04.021-5", "Tratamento cirúrgico de hidrocele", "3782.70");
        p(g, "04.09.04.012-6", "Orquidopexia bilateral", "7157.78");
        p(g, "04.09.05.007-5", "Plástica total do pênis", "6500.00");

        g = "Oftalmologia";
        p(g, "04.05.02.001-5", "Correção cirúrgica de estrabismo (acima de 2 músculos)", "5255.28");

        g = "Otorrinolaringologia";
        p(g, "04.04.01.003-2", "Amigdalectomia com adenoidectomia", "7698.35");
        p(g, "04.04.01.001-6", "Adenoidectomia", "5330.00");
        p(g, "04.04.01.002-4", "Amigdalectomia", "6713.01");
        p(g, "04.04.01.050-4", "Tratamento cirúrgico de perfuração do septo nasal", "6500.00");
    }

    private Catalogo() {
    }

    private static void a(String grupo, String sigtap, String nome, String valor) {
        ADULTO.add(new Procedimento(Edital.ADULTO, grupo, sigtap.replaceAll("\\D", ""), nome, new BigDecimal(valor)));
    }

    private static void p(String grupo, String sigtap, String nome, String valor) {
        PEDIATRICO.add(new Procedimento(Edital.PEDIATRICO, grupo, sigtap.replaceAll("\\D", ""), nome, new BigDecimal(valor)));
    }

    /** Procedimentos do edital, na ordem da tabela. */
    public static List<Procedimento> doEdital(Edital edital) {
        return List.copyOf(edital == Edital.ADULTO ? ADULTO : PEDIATRICO);
    }

    public static Optional<Procedimento> buscar(Edital edital, String sigtap) {
        return doEdital(edital).stream().filter(p -> p.sigtap().equals(sigtap)).findFirst();
    }
}
