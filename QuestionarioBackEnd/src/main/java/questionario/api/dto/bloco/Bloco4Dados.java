package questionario.api.dto.bloco;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import questionario.api.dto.Pendencia;
import questionario.domain.catalogo.Catalogo;
import questionario.domain.catalogo.Edital;
import questionario.domain.enums.Publico;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bloco 4: outros procedimentos em fila, fora das tabelas dos editais. Entram na quantidade total, mas não no valor
 * (não têm preço no edital). Linhas em branco são descartadas; linha começada tem que ser completada para o envio.
 */
public record Bloco4Dados(
        @Size(max = 50, message = "No máximo 50 procedimentos") @Valid List<Outro> outros,
        Long version,
        LocalDateTime atualizadoEm) implements BlocoDados<Bloco4Dados> {

    public record Outro(
            @Sigtap String sigtap,
            @Size(max = 200, message = "Máximo de 200 caracteres") String procedimento,
            Publico publico,
            @Contagem Integer quantidade) {

        Outro normalizado() {
            return new Outro(Normaliza.txt(sigtap), Normaliza.txt(procedimento), publico, quantidade);
        }

        boolean vazia() {
            return !Normaliza.preenchido(sigtap, procedimento, publico, quantidade);
        }
    }

    public static Bloco4Dados vazio() {
        return new Bloco4Dados(List.of(), null, null);
    }

    @Override
    public Bloco4Dados comControle(Long novaVersao, LocalDateTime novoAtualizadoEm) {
        return new Bloco4Dados(outros, novaVersao, novoAtualizadoEm);
    }

    @Override
    public Bloco4Dados normalizado() {
        return new Bloco4Dados(Normaliza.lista(outros, Outro::normalizado).stream().filter(o -> !o.vazia()).toList(),
                version, atualizadoEm);
    }

    /**
     * Procedimento que já está na tabela do edital do mesmo público (adulto ou criança) vai na parte 2 ou 3, não aqui:
     * senão o paciente entra duas vezes no total. Só se confere com o público escolhido, porque um procedimento do
     * edital pediátrico pode ser, para adultos, um "outro" de verdade (e vice-versa).
     */
    @Override
    public void validarRegras() {
        if (outros == null) return;
        Map<String, String> erros = new LinkedHashMap<>();
        for (int i = 0; i < outros.size(); i++) {
            Outro o = outros.get(i);
            if (o == null || o.publico() == null || Normaliza.vazio(o.sigtap())) continue;
            Edital edital = o.publico() == Publico.CRIANCA ? Edital.PEDIATRICO : Edital.ADULTO;
            String parte = edital == Edital.PEDIATRICO ? "3 (crianças)" : "2 (adultos)";
            String campo = "outros[" + i + "].sigtap";
            Catalogo.buscar(edital, o.sigtap().strip()).ifPresent(p -> erros.putIfAbsent(campo,
                    "Este procedimento já está na tabela do edital (" + p.nome() + "). Informe a quantidade na parte "
                            + parte + "."));
        }
        Normaliza.lancarSeHouver(erros);
    }

    @Override
    public List<Pendencia> pendencias() {
        List<Pendencia> lista = new ArrayList<>();
        if (outros == null) return lista;
        for (int i = 0; i < outros.size(); i++) {
            Outro o = outros.get(i);
            if (o == null || o.vazia()) continue;
            String p = "outros[" + i + "].";
            String r = "Procedimento " + (i + 1) + ": ";
            Normaliza.exigir(lista, 4, p + "procedimento", r + "informe o nome do procedimento", o.procedimento());
            Normaliza.exigir(lista, 4, p + "publico", r + "diga se é adulto ou criança", o.publico());
            if (o.quantidade() == null || o.quantidade() == 0) {
                lista.add(Pendencia.obrigatorio(4, p + "quantidade", r + "informe quantos pacientes aguardam"));
            }
        }
        return lista;
    }
}
