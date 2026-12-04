package questionario.api.dto.bloco;

import jakarta.validation.constraints.Size;
import questionario.api.dto.Pendencia;

import java.time.LocalDateTime;
import java.util.List;

/** Bloco 5: observações livres sobre a fila (opcional). */
public record Bloco5Dados(
        @Size(max = 4000, message = "Máximo de 4000 caracteres") String observacoes,
        Long version,
        LocalDateTime atualizadoEm) implements BlocoDados<Bloco5Dados> {

    public static Bloco5Dados vazio() {
        return new Bloco5Dados(null, null, null);
    }

    @Override
    public Bloco5Dados comControle(Long novaVersao, LocalDateTime novoAtualizadoEm) {
        return new Bloco5Dados(observacoes, novaVersao, novoAtualizadoEm);
    }

    @Override
    public Bloco5Dados normalizado() {
        return new Bloco5Dados(Normaliza.txt(observacoes), version, atualizadoEm);
    }

    @Override
    public void validarRegras() {
    }

    @Override
    public List<Pendencia> pendencias() {
        return List.of();
    }
}
