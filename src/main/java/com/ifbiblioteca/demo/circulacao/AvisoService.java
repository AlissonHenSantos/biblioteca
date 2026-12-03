package com.ifbiblioteca.demo.circulacao;

import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifbiblioteca.demo.config.BibliotecaProperties;
import com.ifbiblioteca.demo.notificacao.NotificacaoService;
import com.ifbiblioteca.demo.notificacao.TipoNotificacao;

/** RF24: avisos de vencimento proximo e de atraso (um por emprestimo/vencimento). */
@Service
public class AvisoService {

    private final EmprestimoRepository emprestimos;
    private final NotificacaoService notificacoes;
    private final PrazoService prazos;
    private final BibliotecaProperties props;

    public AvisoService(EmprestimoRepository emprestimos, NotificacaoService notificacoes, PrazoService prazos,
            BibliotecaProperties props) {
        this.emprestimos = emprestimos;
        this.notificacoes = notificacoes;
        this.prazos = prazos;
        this.props = props;
    }

    @Transactional
    public int gerarAvisos() {
        Instant agora = prazos.agora();
        int enviados = 0;
        Instant ate = agora.plus(Duration.ofHours(props.avisoVencimentoHoras()));
        for (Emprestimo e : emprestimos.ativosVencendoEntre(agora, ate)) {
            if (notificacoes.notificar(e.getUsuario().getId(), TipoNotificacao.VENCIMENTO_PROXIMO,
                    "emprestimo:" + e.getId() + ":" + e.getVencimento().getEpochSecond(),
                    "O empréstimo de \"" + e.getExemplar().getLivro().getTitulo() + "\" vence em "
                            + prazos.formatar(e.getVencimento()) + ". Renove online ou devolva no balcão.")) {
                enviados++;
            }
        }
        for (Emprestimo e : emprestimos.ativosVencidos(agora)) {
            if (notificacoes.notificar(e.getUsuario().getId(), TipoNotificacao.ATRASO,
                    "emprestimo:" + e.getId() + ":atraso",
                    "O empréstimo de \"" + e.getExemplar().getLivro().getTitulo() + "\" venceu em "
                            + prazos.formatar(e.getVencimento())
                            + ". Novas solicitações e renovações ficam bloqueadas até a devolução.")) {
                enviados++;
            }
        }
        return enviados;
    }
}
