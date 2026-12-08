package questionario.api.dto.bloco;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import questionario.api.dto.Pendencia;
import questionario.domain.enums.FonteInformacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bloco 1: identificação do município. Nada é obrigatório no rascunho; o envio exige todos os campos (a "outra fonte"
 * só quando a fonte é OUTRA). O município tem que estar na lista configurada
 * ({@code app.levantamento.municipios}): isso é conferido no controller, que conhece a lista.
 */
public record Bloco1Dados(
        @Size(max = 150, message = "Máximo de 150 caracteres") String municipio,
        LocalDate dataReferencia,
        FonteInformacao fonte,
        @Size(max = 150, message = "Máximo de 150 caracteres") String fonteOutra,
        @Size(max = 150, message = "Máximo de 150 caracteres") String responsavel,
        @Size(max = 150, message = "Máximo de 150 caracteres") String cargoSetor,
        @Size(max = 150, message = "Máximo de 150 caracteres")
        @Email(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "E-mail inválido") String email,
        @Size(max = 30, message = "Máximo de 30 caracteres")
        @Pattern(regexp = "^[0-9 ()+\\-]*$", message = "Use apenas números, espaços, parênteses, + e -") String telefone,
        Long version,
        LocalDateTime atualizadoEm) implements BlocoDados<Bloco1Dados> {

    /** A fila é de agora: data de referência mais antiga que isso é erro de digitação. */
    static final int ANOS_DATA_REFERENCIA = 2;

    public static Bloco1Dados vazio() {
        return new Bloco1Dados(null, null, null, null, null, null, null, null, null, null);
    }

    @Override
    public Bloco1Dados comControle(Long novaVersao, LocalDateTime novoAtualizadoEm) {
        return new Bloco1Dados(municipio, dataReferencia, fonte, fonteOutra, responsavel, cargoSetor, email, telefone,
                novaVersao, novoAtualizadoEm);
    }

    @Override
    public Bloco1Dados normalizado() {
        return new Bloco1Dados(Normaliza.txt(municipio), dataReferencia, fonte,
                fonte == FonteInformacao.OUTRA ? Normaliza.txt(fonteOutra) : null,
                Normaliza.txt(responsavel), Normaliza.txt(cargoSetor), Normaliza.txt(email), Normaliza.txt(telefone),
                version, atualizadoEm);
    }

    @Override
    public void validarRegras() {
        Map<String, String> erros = new LinkedHashMap<>();
        Normaliza.naoFutura(erros, "dataReferencia", dataReferencia);
        Normaliza.naoAntiga(erros, "dataReferencia", dataReferencia, ANOS_DATA_REFERENCIA);
        Normaliza.telefoneComDdd(erros, "telefone", telefone);
        Normaliza.lancarSeHouver(erros);
    }

    @Override
    public List<Pendencia> pendencias() {
        List<Pendencia> lista = new ArrayList<>();
        Normaliza.exigir(lista, 1, "municipio", "Escolha o município", municipio);
        Normaliza.exigir(lista, 1, "dataReferencia", "Informe a data de referência da fila", dataReferencia);
        Normaliza.exigir(lista, 1, "fonte", "Escolha a fonte da informação", fonte);
        if (fonte == FonteInformacao.OUTRA) {
            Normaliza.exigir(lista, 1, "fonteOutra", "Diga qual é a outra fonte da informação", fonteOutra);
        }
        Normaliza.exigir(lista, 1, "responsavel", "Informe o responsável pelo preenchimento", responsavel);
        Normaliza.exigir(lista, 1, "cargoSetor", "Informe o cargo ou setor do responsável", cargoSetor);
        Normaliza.exigir(lista, 1, "email", "Informe o e-mail para contato", email);
        Normaliza.exigir(lista, 1, "telefone", "Informe o telefone para contato", telefone);
        return lista;
    }
}
