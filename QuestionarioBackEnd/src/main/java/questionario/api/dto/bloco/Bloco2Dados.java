package questionario.api.dto.bloco;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import questionario.api.dto.Pendencia;
import questionario.domain.catalogo.Edital;

import java.time.LocalDateTime;
import java.util.List;

/** Bloco 2: adultos (maiores de 14 anos), procedimentos do edital Opera Fácil Adulto. Para o envio toda linha precisa de número (0 quando não há fila). */
public record Bloco2Dados(
        @Size(max = 100, message = "Há linhas demais") @Valid List<ItemFila> itens,
        Long version,
        LocalDateTime atualizadoEm) implements BlocoDados<Bloco2Dados> {

    public static final Edital EDITAL = Edital.ADULTO;

    public static Bloco2Dados vazio() {
        return new Bloco2Dados(FilaDoEdital.vazias(EDITAL), null, null);
    }

    @Override
    public Bloco2Dados comControle(Long novaVersao, LocalDateTime novoAtualizadoEm) {
        return new Bloco2Dados(itens, novaVersao, novoAtualizadoEm);
    }

    @Override
    public Bloco2Dados normalizado() {
        return new Bloco2Dados(FilaDoEdital.normalizar(EDITAL, itens), version, atualizadoEm);
    }

    @Override
    public void validarRegras() {
        FilaDoEdital.validar(EDITAL, itens);
    }

    @Override
    public List<Pendencia> pendencias() {
        return FilaDoEdital.pendencias(2, EDITAL, itens);
    }
}
