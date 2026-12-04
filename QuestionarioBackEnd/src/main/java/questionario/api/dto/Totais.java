package questionario.api.dto;

import questionario.api.dto.bloco.Bloco2Dados;
import questionario.api.dto.bloco.Bloco3Dados;
import questionario.api.dto.bloco.Bloco4Dados;
import questionario.api.dto.bloco.FilaDoEdital;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Totais do questionário (seção "Envio da resposta" do formulário). Os valores somam só os procedimentos dos editais,
 * pela tabela do CISBAF; os "outros procedimentos" entram na quantidade total, mas não no valor.
 */
public record Totais(
        int adultos,
        BigDecimal valorAdultos,
        int criancas,
        BigDecimal valorCriancas,
        int outros,
        int total,
        BigDecimal valorTotal) {

    public static Totais de(Bloco2Dados adultos, Bloco3Dados criancas, Bloco4Dados outros) {
        int a = FilaDoEdital.pacientes(Bloco2Dados.EDITAL, adultos.itens());
        int c = FilaDoEdital.pacientes(Bloco3Dados.EDITAL, criancas.itens());
        BigDecimal va = FilaDoEdital.valor(Bloco2Dados.EDITAL, adultos.itens());
        BigDecimal vc = FilaDoEdital.valor(Bloco3Dados.EDITAL, criancas.itens());
        int o = outros.outros() == null ? 0 : outros.outros().stream()
                .filter(Objects::nonNull).map(Bloco4Dados.Outro::quantidade).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).sum();
        return new Totais(a, va, c, vc, o, a + c + o, va.add(vc));
    }
}
