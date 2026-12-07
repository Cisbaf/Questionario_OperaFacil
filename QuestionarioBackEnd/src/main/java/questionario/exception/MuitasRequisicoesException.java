package questionario.exception;

/** Limite de tentativas estourado (429): criar questionários demais seguidos, por exemplo. */
public class MuitasRequisicoesException extends RuntimeException {
    public MuitasRequisicoesException(String mensagem) {
        super(mensagem);
    }
}
