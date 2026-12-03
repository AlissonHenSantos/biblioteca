package com.ifbiblioteca.demo.circulacao;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.ifbiblioteca.demo.politica.TipoPenalidade;

/** RF21: atraso em aberto, multa pendente ou suspensao vigente bloqueiam solicitacoes, fila e renovacoes. */
@Service
public class BloqueioService {

    private final EmprestimoRepository emprestimos;
    private final PenalidadeRepository penalidades;
    private final PrazoService prazos;

    public BloqueioService(EmprestimoRepository emprestimos, PenalidadeRepository penalidades, PrazoService prazos) {
        this.emprestimos = emprestimos;
        this.penalidades = penalidades;
        this.prazos = prazos;
    }

    public Optional<String> motivo(UUID usuarioId) {
        Instant agora = prazos.agora();
        if (emprestimos.existsByUsuarioIdAndDevolvidoEmIsNullAndVencimentoBefore(usuarioId, agora)) {
            return Optional.of("Há empréstimo em atraso. Devolva o exemplar para voltar a solicitar ou renovar.");
        }
        if (penalidades.existsByUsuarioIdAndTipoAndSituacao(usuarioId, TipoPenalidade.MULTA,
                SituacaoPenalidade.PENDENTE)) {
            return Optional.of("Há multa pendente. Procure o balcão da biblioteca.");
        }
        Instant ate = penalidades.suspensaoVigenteAte(usuarioId, agora);
        if (ate != null) {
            return Optional.of("Suspensão vigente até " + prazos.formatar(ate) + ".");
        }
        return Optional.empty();
    }
}
