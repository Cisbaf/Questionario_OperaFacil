package questionario.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

/**
 * Capa do levantamento e lista de municípios ({@code app.levantamento.*}). É a fonte da verdade: ao subir, o
 * {@code LevantamentoService} grava a capa no levantamento aberto. Data no formato AAAA-MM-DD; vazio significa
 * "a definir". Municípios: nomes separados por vírgula; vazio usa a lista padrão dos municípios consorciados.
 */
@ConfigurationProperties(prefix = "app.levantamento")
public record LevantamentoProperties(
        String titulo,
        String chamada,
        String prazoDevolucao,
        String enviarPara,
        String municipios) {

    public static final String TITULO_PADRAO = "Levantamento da fila de cirurgias eletivas do Programa Opera Fácil";
    public static final String CHAMADA_PADRAO = "Planejamento 2027";

    /** Municípios consorciados do CISBAF (confirmar com a Diretoria Técnica). Troque por LEVANTAMENTO_MUNICIPIOS. */
    public static final List<String> MUNICIPIOS_PADRAO = List.of(
            "Belford Roxo", "Duque de Caxias", "Guapimirim", "Itaguaí", "Japeri", "Magé", "Mesquita", "Nilópolis",
            "Nova Iguaçu", "Paracambi", "Queimados", "São João de Meriti", "Seropédica");

    public String tituloOuPadrao() {
        return semBranco(titulo) != null ? semBranco(titulo) : TITULO_PADRAO;
    }

    public String chamadaOuPadrao() {
        return semBranco(chamada) != null ? semBranco(chamada) : CHAMADA_PADRAO;
    }

    public String enviarParaOuNulo() {
        return semBranco(enviarPara);
    }

    public LocalDate prazo() {
        String texto = semBranco(prazoDevolucao);
        if (texto == null) return null;
        try {
            return LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            throw new IllegalStateException(
                    "app.levantamento.prazo-devolucao inválida ('" + texto + "'): use o formato AAAA-MM-DD");
        }
    }

    /** Lista na ordem em que foi escrita, sem vazios nem repetidos. */
    public List<String> listaDeMunicipios() {
        if (semBranco(municipios) == null) return MUNICIPIOS_PADRAO;
        return Arrays.stream(municipios.split(",")).map(String::strip).filter(m -> !m.isEmpty()).distinct().toList();
    }

    /** Falha com mensagem clara se a data estiver ilegível. */
    public void validar() {
        prazo();
    }

    private static String semBranco(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
