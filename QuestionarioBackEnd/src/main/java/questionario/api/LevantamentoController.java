package questionario.api;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import questionario.api.dto.LevantamentoResponse;
import questionario.config.LevantamentoProperties;
import questionario.service.LevantamentoService;

@RestController
@RequestMapping("/api/levantamentos")
@RequiredArgsConstructor
public class LevantamentoController {

    private final LevantamentoService service;
    private final LevantamentoProperties properties;

    /** Capa do levantamento (título, prazo, contato) e a lista de municípios. 404 se não houver levantamento aberto. */
    @GetMapping("/ativo")
    public LevantamentoResponse ativo() {
        return LevantamentoResponse.from(service.ativo(), properties.listaDeMunicipios());
    }
}
