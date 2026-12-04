package questionario.domain.enums;

/** Público de um procedimento informado em "Outros procedimentos" (Bloco 4). */
public enum Publico {
    ADULTO("Adulto (maior de 14 anos)"),
    CRIANCA("Criança (de 4 meses a 14 anos)");

    private final String rotulo;

    Publico(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
