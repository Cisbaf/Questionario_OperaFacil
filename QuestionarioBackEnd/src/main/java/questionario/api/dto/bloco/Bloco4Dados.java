package questionario.api.dto.bloco;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import questionario.api.dto.Pendencia;
import questionario.domain.enums.Publico;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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

    @Override
    public void validarRegras() {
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
