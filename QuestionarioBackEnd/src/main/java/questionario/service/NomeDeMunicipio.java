package questionario.service;

import java.text.Normalizer;

/** Compara nomes de município sem ligar para acento, maiúscula e pontuação ("Nilópolis" = "nilopolis"). */
public final class NomeDeMunicipio {

    private NomeDeMunicipio() {
    }

    public static String chave(String municipio) {
        if (municipio == null) return "";
        String semAcento = Normalizer.normalize(municipio, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return semAcento.toLowerCase().replaceAll("[^a-z0-9]+", " ").strip();
    }
}
