package questionario.api.dto.bloco;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import questionario.api.dto.Pendencia;
import questionario.domain.catalogo.Edital;

import java.time.LocalDateTime;
import java.util.List;

/** Bloco 3: crianças (de 4 meses a 14 anos), procedimentos do edital Opera Fácil Pediátrico. Para o envio toda linha precisa de número (0 quando não há fila). */
public record Bloco3Dados(
        @Size(max = 100, message = "Há linhas demais") @Valid List<ItemFila> itens,
        Long version,
        LocalDateTime atualizadoEm) implements BlocoDados<Bloco3Dados> {

    public static final Edital EDITAL = Edital.PEDIATRICO;

    public static Bloco3Dados vazio() {
        return new Bloco3Dados(FilaDoEdital.vazias(EDITAL), null, null);
    }

    @Override
    public Bloco3Dados comControle(Long novaVersao, LocalDateTime novoAtualizadoEm) {
        return new Bloco3Dados(itens, novaVersao, novoAtualizadoEm);
    }

    @Override
    public Bloco3Dados normalizado() {
        return new Bloco3Dados(FilaDoEdital.normalizar(EDITAL, itens), version, atualizadoEm);
    }

    @Override
    public void validarRegras() {
        FilaDoEdital.validar(EDITAL, itens);
    }

    @Override
    public List<Pendencia> pendencias() {
        return FilaDoEdital.pendencias(3, EDITAL, itens);
    }
}
