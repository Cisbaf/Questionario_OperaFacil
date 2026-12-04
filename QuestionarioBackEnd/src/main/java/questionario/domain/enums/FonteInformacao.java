package questionario.domain.enums;

/** De onde o município tirou os números da fila (Bloco 1). Os textos são os mesmos do front (lib/rotulos.ts). */
public enum FonteInformacao {
    SER("SER – Sistema Estadual de Regulação"),
    SISREG("SISREG"),
    SISTEMA_PROPRIO("Sistema próprio do município"),
    PLANILHA_LOCAL("Planilha ou controle local"),
    OUTRA("Outra");

    private final String rotulo;

    FonteInformacao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
