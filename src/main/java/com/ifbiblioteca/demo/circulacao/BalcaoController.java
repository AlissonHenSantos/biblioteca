package com.ifbiblioteca.demo.circulacao;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.DevolucaoRequest;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.DevolucaoResposta;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.EmprestimoDiretoRequest;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.EmprestimoDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.PenalidadeAcaoRequest;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.PenalidadeDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.Pendencias;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.RetiradaRequest;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.SolicitacaoDto;
import com.ifbiblioteca.demo.circulacao.CirculacaoDtos.UsuarioDetalhe;
import com.ifbiblioteca.demo.comum.Pagina;
import com.ifbiblioteca.demo.usuario.UsuarioAtual;

import jakarta.validation.Valid;

/** Acoes de balcao (SERVIDOR e ADMINISTRADOR; regra aplicada no SecurityConfig). */
@RestController
public class BalcaoController {

    private final CirculacaoService circulacao;
    private final ConsultaService consultas;
    private final UsuarioAtual atual;

    public BalcaoController(CirculacaoService circulacao, ConsultaService consultas, UsuarioAtual atual) {
        this.circulacao = circulacao;
        this.consultas = consultas;
        this.atual = atual;
    }

    @PostMapping("/balcao/retiradas")
    @ResponseStatus(HttpStatus.CREATED)
    public EmprestimoDto retirada(@Valid @RequestBody RetiradaRequest r) {
        return circulacao.confirmarRetirada(r.tombo(), r.solicitacaoId(), atual.id());
    }

    @PostMapping("/balcao/devolucoes")
    public DevolucaoResposta devolucao(@Valid @RequestBody DevolucaoRequest r) {
        return circulacao.registrarDevolucao(r, atual.id());
    }

    @PostMapping("/balcao/emprestimos")
    @ResponseStatus(HttpStatus.CREATED)
    public EmprestimoDto emprestimoDireto(@Valid @RequestBody EmprestimoDiretoRequest r) {
        return circulacao.emprestimoDireto(r.tombo(), r.usuarioId(), atual.id());
    }

    @GetMapping("/solicitacoes")
    public Pagina<SolicitacaoDto> solicitacoes(@RequestParam(defaultValue = "") String busca,
            @RequestParam(required = false) List<SituacaoSolicitacao> situacao,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return consultas.buscarSolicitacoes(busca, situacao, pagina, tamanho);
    }

    @GetMapping("/emprestimos")
    public Pagina<EmprestimoDto> emprestimos(@RequestParam(defaultValue = "") String busca,
            @RequestParam(defaultValue = "ATIVOS") ConsultaService.FiltroEmprestimo situacao,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return consultas.buscarEmprestimos(busca, situacao, pagina, tamanho);
    }

    @GetMapping("/usuarios")
    public Pagina<UsuarioDetalhe> usuarios(@RequestParam(defaultValue = "") String busca,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return consultas.buscarUsuarios(busca, pagina, tamanho);
    }

    @GetMapping("/usuarios/{id}/pendencias")
    public Pendencias pendencias(@PathVariable UUID id) {
        return consultas.pendencias(id);
    }

    @PatchMapping("/penalidades/{id}")
    public PenalidadeDto resolverPenalidade(@PathVariable Long id, @Valid @RequestBody PenalidadeAcaoRequest r) {
        return circulacao.resolverPenalidade(id, r, atual.id());
    }
}
