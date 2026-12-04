package questionario.domain.catalogo;

/** Os dois editais do Programa Opera Fácil. Cada um tem a sua tabela de procedimentos e valores. */
public enum Edital {
    ADULTO("Opera Fácil Adulto", "Adultos (maiores de 14 anos)",
            "Edital de Chamamento Público nº 005/2025"),
    PEDIATRICO("Opera Fácil Pediátrico", "Crianças (de 4 meses a 14 anos)",
            "Edital de cirurgias pediátricas eletivas");

    private final String nome;
    private final String publico;
    private final String referencia;

    Edital(String nome, String publico, String referencia) {
        this.nome = nome;
        this.publico = publico;
        this.referencia = referencia;
    }

    public String nome() {
        return nome;
    }

    public String publico() {
        return publico;
    }

    public String referencia() {
        return referencia;
    }
}
