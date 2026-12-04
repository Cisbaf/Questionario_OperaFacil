package questionario.service.excel;

import questionario.api.dto.RespostasResponse;
import questionario.api.dto.Totais;
import questionario.api.dto.bloco.Bloco1Dados;
import questionario.api.dto.bloco.Bloco4Dados;
import questionario.api.dto.bloco.FilaDoEdital;
import questionario.api.dto.bloco.ItemFila;
import questionario.domain.catalogo.Edital;
import questionario.domain.catalogo.Procedimento;
import questionario.domain.enums.FonteInformacao;

import java.util.ArrayList;
import java.util.List;

/** Transforma as respostas de um município nas tabelas do formulário (Excel e PDF de um município). */
final class TabelasDoQuestionario {

    private TabelasDoQuestionario() {
    }

    static List<Tabela> de(RespostasResponse r) {
        List<Tabela> t = new ArrayList<>();
        Bloco1Dados b1 = r.bloco1();
        t.add(Tabela.nova("1 Identificação do município", "Município", "Data de referência da fila", "Fonte da informação",
                        "Responsável pelo preenchimento", "Cargo ou setor", "E-mail", "Telefone")
                .linha(b1.municipio(), b1.dataReferencia(), fonte(b1), b1.responsavel(), b1.cargoSetor(), b1.email(), b1.telefone()));
        t.add(fila("2 Adultos (maiores de 14 anos)", Edital.ADULTO, r.bloco2().itens()));
        t.add(fila("3 Crianças (de 4 meses a 14 anos)", Edital.PEDIATRICO, r.bloco3().itens()));
        t.add(outros(r.bloco4()));
        t.add(Tabela.nova("5 Observações", "Observações").linha(r.bloco5().observacoes()));
        t.add(totais(r.totais()));
        return t;
    }

    static String fonte(Bloco1Dados b) {
        if (b.fonte() == null) return null;
        if (b.fonte() == FonteInformacao.OUTRA) return "Outra" + (vazio(b.fonteOutra()) ? "" : ": " + b.fonteOutra());
        return b.fonte().rotulo();
    }

    private static Tabela fila(String titulo, Edital edital, List<ItemFila> itens) {
        Tabela t = Tabela.nova(titulo + " · " + edital.nome(), "Grupo", "Código SIGTAP", "Procedimento", "Quantidade",
                "Valor unitário", "Valor total");
        for (FilaDoEdital.Linha l : FilaDoEdital.linhas(edital, itens)) {
            Procedimento p = l.procedimento();
            t.linha(p.grupo(), p.sigtapFormatado(), p.nome(), l.quantidade(), new Reais(p.valor()), new Reais(l.valorTotal()));
        }
        t.linha("Total", null, null, FilaDoEdital.pacientes(edital, itens), null, new Reais(FilaDoEdital.valor(edital, itens)));
        return t;
    }

    private static Tabela outros(Bloco4Dados b) {
        Tabela t = Tabela.nova("4 Outros procedimentos em fila", "Código SIGTAP", "Procedimento", "Público", "Quantidade");
        for (Bloco4Dados.Outro o : b.outros() == null ? List.<Bloco4Dados.Outro>of() : b.outros()) {
            t.linha(Procedimento.formatar(o.sigtap()), o.procedimento(), o.publico() == null ? null : o.publico().rotulo(),
                    o.quantidade());
        }
        return t;
    }

    static Tabela totais(Totais x) {
        return Tabela.nova("Totais", "Adultos em fila", "Valor adultos", "Crianças em fila", "Valor crianças",
                        "Outros procedimentos", "Total de pacientes", "Valor total (editais)")
                .linha(x.adultos(), new Reais(x.valorAdultos()), x.criancas(), new Reais(x.valorCriancas()), x.outros(),
                        x.total(), new Reais(x.valorTotal()));
    }

    static boolean vazio(String s) {
        return s == null || s.isBlank();
    }
}
