package questionario.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import questionario.api.dto.bloco.Bloco1Dados;
import questionario.api.dto.bloco.Bloco2Dados;
import questionario.api.dto.bloco.Bloco3Dados;
import questionario.api.dto.bloco.Bloco4Dados;
import questionario.api.dto.bloco.Bloco5Dados;
import questionario.config.LevantamentoProperties;
import questionario.exception.DadosInvalidosException;
import questionario.service.BlocosJsonService;

import java.util.Map;

/** Os 5 blocos. Público: quem tem o link (publicId) lê e grava. O corpo do PUT é o bloco inteiro mais a {@code version}. */
@RestController
@RequestMapping("/api/questionarios/{publicId}/blocos")
@RequiredArgsConstructor
public class BlocosJsonController {

    private final BlocosJsonService service;
    private final LevantamentoProperties levantamento;

    @GetMapping("/1")
    public Bloco1Dados ler1(@PathVariable String publicId) {
        return service.ler(publicId, 1, Bloco1Dados.class, Bloco1Dados::vazio);
    }

    /** O município tem que ser um dos da lista configurada (a tela só oferece esses). */
    @PutMapping("/1")
    public Bloco1Dados salvar1(@PathVariable String publicId, @Valid @RequestBody Bloco1Dados corpo) {
        String municipio = corpo.municipio() == null ? null : corpo.municipio().strip();
        if (municipio != null && !municipio.isEmpty() && !levantamento.listaDeMunicipios().contains(municipio)) {
            throw new DadosInvalidosException(Map.of("municipio", "Escolha um município da lista"));
        }
        return service.salvar(publicId, 1, Bloco1Dados.class, corpo);
    }

    @GetMapping("/2")
    public Bloco2Dados ler2(@PathVariable String publicId) {
        return service.ler(publicId, 2, Bloco2Dados.class, Bloco2Dados::vazio);
    }

    @PutMapping("/2")
    public Bloco2Dados salvar2(@PathVariable String publicId, @Valid @RequestBody Bloco2Dados corpo) {
        return service.salvar(publicId, 2, Bloco2Dados.class, corpo);
    }

    @GetMapping("/3")
    public Bloco3Dados ler3(@PathVariable String publicId) {
        return service.ler(publicId, 3, Bloco3Dados.class, Bloco3Dados::vazio);
    }

    @PutMapping("/3")
    public Bloco3Dados salvar3(@PathVariable String publicId, @Valid @RequestBody Bloco3Dados corpo) {
        return service.salvar(publicId, 3, Bloco3Dados.class, corpo);
    }

    @GetMapping("/4")
    public Bloco4Dados ler4(@PathVariable String publicId) {
        return service.ler(publicId, 4, Bloco4Dados.class, Bloco4Dados::vazio);
    }

    @PutMapping("/4")
    public Bloco4Dados salvar4(@PathVariable String publicId, @Valid @RequestBody Bloco4Dados corpo) {
        return service.salvar(publicId, 4, Bloco4Dados.class, corpo);
    }

    @GetMapping("/5")
    public Bloco5Dados ler5(@PathVariable String publicId) {
        return service.ler(publicId, 5, Bloco5Dados.class, Bloco5Dados::vazio);
    }

    @PutMapping("/5")
    public Bloco5Dados salvar5(@PathVariable String publicId, @Valid @RequestBody Bloco5Dados corpo) {
        return service.salvar(publicId, 5, Bloco5Dados.class, corpo);
    }
}
