# IFSISTEM – Módulo Biblioteca (backend)

Spring Boot 4.2 · Java 21 · Spring Security 7 (resource server) · JPA/Hibernate 7 · Flyway · PostgreSQL (Supabase).

O backend **não tem login próprio**: valida o access token JWT (RS256) do `ifsistem-auth` pelo JWKS e usa o `sub` como identidade.
A claim `perfil` vira `ROLE_<PERFIL>`; ADMINISTRADOR tem tudo o que SERVIDOR tem.

## Rodar

```bash
./mvnw test                                    # suíte (H2, JWT simulado, não depende do auth real)
./mvnw spring-boot:run -Dspring-boot.run.profiles=local   # H2 em memória, porta 8080
```

## Variáveis de ambiente (Render)

| Variável | Obrigatória | Exemplo / padrão |
|---|---|---|
| `DATABASE_URL` | sim | `jdbc:postgresql://aws-0-<região>.pooler.supabase.com:5432/postgres?sslmode=require` (Session pooler) |
| `DATABASE_USERNAME` | sim | `postgres.<ref-do-projeto>` |
| `DATABASE_PASSWORD` | sim | — |
| `AUTH_URL` | não | `https://ifsistem-auth.onrender.com` |
| `FRONT_ORIGINS` | sim em produção | `https://<dominio-front>.vercel.app` (vírgula para várias). `http://localhost:*` já é liberado |
| `FIM_EXPEDIENTE` | não | `18:00` (vencimentos valem até esse horário, fuso America/Sao_Paulo) |
| `JOBS_HABILITADOS` | não | `true` |
| `PORT` | definido pelo Render | `8080` |

Remover, se existirem: `JWT_SECRET`, `ADMIN_*`.

Deploy no Render: Web Service com runtime **Docker** (usa o `Dockerfile` da raiz) e Health Check Path `/health`.
Manter acordado: cron-job.org chamando `GET /health` com `*/5 7-18 * * 1-5`.

## Endpoints

Todos em JSON com `Authorization: Bearer <token>`, exceto `/health`. Erros sempre como `{"status": 4xx, "erro": "..."}`.
Listagens paginadas com `pagina` (0..) e `tamanho` (máx. 100) → `{conteudo, pagina, tamanho, totalElementos, totalPaginas}`.

**Leitor (qualquer autenticado)**

| Método e rota | Função |
|---|---|
| `GET /livros?q=&isbn=&categoriaId=&disponivel=&ordenar=titulo\|autores\|ano\|recentes&direcao=` | Busca (RF08) |
| `GET /livros/{id}` | Ficha: exemplares, disponíveis, previsão de devolução, tamanho da fila (RF09) |
| `GET /categorias` | Categorias |
| `POST /solicitacoes` `{livroId, retiradaAte?}` | Solicita e reserva um exemplar pela janela de retirada (RF10/RF11) |
| `DELETE /solicitacoes/{id}` | Cancela antes da retirada — dono ou balcão (RF13) |
| `POST` / `DELETE /livros/{id}/fila` | Entra/sai da fila de espera (RF12) |
| `GET /meus/emprestimos` | Ativos, reservas, fila, penalidades, bloqueio e histórico (RF18) |
| `POST /emprestimos/{id}/renovacao` | Renova (só o titular) (RF17) |
| `GET /meus/notificacoes`, `PATCH /meus/notificacoes/{id}/lida` | Avisos dentro do sistema (RF24) |

**Balcão (SERVIDOR, ADMINISTRADOR)**

| Método e rota | Função |
|---|---|
| `POST/PUT/DELETE /livros`, `POST /livros/{id}/reativacao` | Acervo; DELETE = inativação lógica (RF03) |
| `POST /exemplares`, `PUT /exemplares/{id}`, `GET /exemplares?tombo=` | Exemplares (RF04) |
| `PATCH /exemplares/{id}/situacao`, `GET /exemplares/{id}/historico`, `DELETE /exemplares/{id}` (baixa) | Situação com histórico (RF05) |
| `POST/PUT/DELETE /categorias` | Categorias (RF06) |
| `GET /solicitacoes?busca=&situacao=` | Reservas a retirar |
| `POST /balcao/retiradas` `{tombo, solicitacaoId?}` | Confirma retirada e inicia o prazo (RF14) |
| `POST /balcao/devolucoes` `{tombo, estadoConservacao?, enviarParaManutencao?, observacao?}` | Devolução, atraso/penalidade, atende a fila (RF15/RF20) |
| `POST /balcao/emprestimos` `{tombo, usuarioId}` | Empréstimo direto (RF16) |
| `GET /emprestimos?busca=<nome ou CPF>&situacao=ATIVOS\|ATRASADOS\|DEVOLVIDOS\|TODOS` | Consulta geral (RF19) |
| `GET /usuarios?busca=`, `GET /usuarios/{id}/pendencias` | Leitores do espelho local e pendências (RF19) |
| `PATCH /penalidades/{id}` `{acao: QUITAR\|DISPENSAR, justificativa}` | Quitação/dispensa (RF22) |
| `GET /dashboard` | Painel operacional (RF25) |
| `GET /relatorios/{mais-emprestados\|atrasos\|acervo-por-categoria}?de=&ate=&formato=csv` | Relatórios e CSV (RF26) |
| `GET /auditoria` | Auditoria das ações de balcão (RF28) |
| `GET /politicas` · `PUT /politicas/{PERFIL}` (só ADMINISTRADOR) | Políticas por perfil sem deploy (RF27) |

Gestão de usuários e troca de senha **não** estão aqui: o front chama o `ifsistem-auth` direto.
`/usuarios` deste backend é só busca no espelho local (leitura).

## Regras implementadas

- Limite simultâneo conta empréstimos ativos + reservas prontas. Valores iniciais da seção 6 (penalidade semeada como `NENHUMA` até a biblioteca decidir).
- Bloqueio (RF21): empréstimo em atraso, multa pendente ou suspensão vigente impedem solicitar, entrar na fila, renovar e retirar.
- Renovação negada com fila aguardando, atraso ou limite atingido. Novo vencimento = hoje + prazo, no fim do expediente.
- Exemplar liberado (devolução, cancelamento, expiração, fim de manutenção) vai para o primeiro da fila apto; senão fica disponível.
- Concorrência (RNF09): reserva por troca atômica de situação (`UPDATE ... WHERE situacao = 'DISPONIVEL'`) e travas pessimistas no balcão — testado com duas solicitações simultâneas.
- Jobs internos: expiração de reservas (1 min) e avisos de vencimento/atraso (30 min); idempotentes, seguros após reinício.

## Ainda não implementado

- RF07 (importação CSV) e RF23 (perda/dano com conduta) — prioridade B.
- RNF16 (Swagger/OpenAPI) — decidir público ou protegido.
- RNF14 (backup): agendar `pg_dump "$DATABASE_URL_PG" -Fc -f biblioteca-$(date +%F).dump` fora do Render (ex.: GitHub Actions).
- Envio por e-mail/push das notificações (canal a definir; hoje ficam em `/meus/notificacoes`).
