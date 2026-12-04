package questionario.api.dto.bloco;

import questionario.domain.catalogo.Catalogo;
import questionario.domain.catalogo.Edital;
import questionario.domain.catalogo.Procedimento;
import questionario.exception.DadosInvalidosException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Regras comuns aos Blocos 2 (adultos) e 3 (crianças): uma linha por procedimento do edital, na ordem da tabela, só com
 * a quantidade. Valor unitário e totais vêm sempre do {@link Catalogo}, nunca do que o navegador mandou.
 */
public final class FilaDoEdital {

    /** Um procedimento do edital com a quantidade informada (vazio conta como zero). */
    public record Linha(Procedimento procedimento, int quantidade) {
        public BigDecimal valorTotal() {
            return procedimento.valor().multiply(BigDecimal.valueOf(quantidade));
        }
    }

    private FilaDoEdital() {
    }

    static List<ItemFila> vazias(Edital edital) {
        return Catalogo.doEdital(edital).stream().map(p -> new ItemFila(p.sigtap(), null)).toList();
    }

    /** Uma linha por procedimento do edital, na ordem da tabela; o que faltar fica vazio. */
    static List<ItemFila> normalizar(Edital edital, List<ItemFila> recebidas) {
        Map<String, Integer> porSigtap = new LinkedHashMap<>();
        if (recebidas != null) {
            for (ItemFila item : recebidas) {
                if (item != null && item.sigtap() != null) porSigtap.putIfAbsent(item.sigtap(), item.quantidade());
            }
        }
        return Catalogo.doEdital(edital).stream()
                .map(p -> new ItemFila(p.sigtap(), porSigtap.get(p.sigtap())))
                .toList();
    }

    /** 400 para procedimento fora do edital ou repetido (o front nunca manda isso). */
    static void validar(Edital edital, List<ItemFila> itens) {
        if (itens == null) return;
        Map<String, String> erros = new LinkedHashMap<>();
        List<String> vistos = new ArrayList<>();
        for (int i = 0; i < itens.size(); i++) {
            ItemFila item = itens.get(i);
            if (item == null || item.sigtap() == null) continue;
            if (Catalogo.buscar(edital, item.sigtap()).isEmpty()) {
                erros.putIfAbsent("itens[" + i + "].sigtap", "Procedimento fora da tabela do edital");
            } else if (vistos.contains(item.sigtap())) {
                erros.putIfAbsent("itens", "Há uma linha repetida");
            }
            vistos.add(item.sigtap());
        }
        if (!erros.isEmpty()) throw new DadosInvalidosException(erros);
    }

    /** As linhas com o procedimento completo (nome, grupo, valor), na ordem da tabela. */
    public static List<Linha> linhas(Edital edital, List<ItemFila> itens) {
        Map<String, Integer> porSigtap = new LinkedHashMap<>();
        if (itens != null) {
            for (ItemFila item : itens) {
                if (item != null && item.sigtap() != null && item.quantidade() != null) {
                    porSigtap.putIfAbsent(item.sigtap(), item.quantidade());
                }
            }
        }
        return Catalogo.doEdital(edital).stream()
                .map(p -> new Linha(p, porSigtap.getOrDefault(p.sigtap(), 0)))
                .toList();
    }

    public static int pacientes(Edital edital, List<ItemFila> itens) {
        return linhas(edital, itens).stream().mapToInt(Linha::quantidade).sum();
    }

    public static BigDecimal valor(Edital edital, List<ItemFila> itens) {
        return linhas(edital, itens).stream().map(Linha::valorTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
