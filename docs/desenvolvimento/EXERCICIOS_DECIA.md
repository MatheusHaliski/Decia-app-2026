# 20 exercícios de evolução do DECIA

Use uma branch por exercício e dados fictícios. Os exercícios são propostas de implementação independentes. Os nomes de campos, rotas e colunas são sugestões. Confira os contratos e as permissões existentes antes de alterar cada fluxo.

## Sequência de trabalho

Para o primeiro exercício, por exemplo, rode `git switch -c exercicio/01-resumo`. Use `git status --short` e `git diff` para conferir as alterações à medida que avança.

1. **Modelo de dados** — em `ws-domain`, defina campo, tipo, regra e comportamento de registros antigos.
2. **Tela** — implemente o campo ou componente React em `components/` e na página correspondente de `app/`. Use tokens de tema e preserve navegação por teclado, contraste e responsividade.
3. **Rota frontend** — ligue a página do App Router ao cliente HTTP existente. Quando o fluxo passar pelo BFF, siga o padrão de `app/bff/`.
4. **Rota backend** — defina método, caminho, parâmetros, respostas e autorização. Ao alterar o contrato, siga o fluxo OpenAPI e de geração de tipos do README.
5. **Controller** — em `ws-web`, adapte os DTOs, valide o formato e delegue ao caso de uso.
6. **Service e repository** — em `ws-application`, aplique autorização e regras de negócio. Ajuste o adaptador em `ws-infrastructure/persistence-mysql` quando houver persistência.
7. **Banco** — confira a tabela e os mapeamentos reais. Para mudanças de esquema, crie uma nova migração Flyway com a próxima versão livre em `ws-infrastructure/persistence-mysql/src/main/resources/db/migration/`. Rode a migração em uma base com dados anteriores e também em uma base vazia.

Camadas sem mudança precisam de verificação. Por exemplo, um filtro pode exigir consulta e índice, sem coluna nova. Ao final, confira a tela após recarregar e teste tanto o caso inválido quanto a autorização quando o fluxo for privado.

## MySQL local no GitHub Codespaces

Abra um Codespace da branch de trabalho e rode os comandos na raiz do repositório. Verifique primeiro se o daemon está acessível:

```bash
docker info --format '{{.ServerVersion}}'
docker compose version
```

Se o Codespace responder que o daemon Docker está indisponível, use uma configuração de dev container com a [feature oficial Docker-in-Docker](https://github.com/devcontainers/features/tree/main/src/docker-in-docker) e reconstrua o Codespace. Em um `devcontainer.json` existente, a entrada em `features` é `"ghcr.io/devcontainers/features/docker-in-docker:2": {}`. Com Docker funcionando, gere as senhas apenas na primeira configuração. O bloco preserva as credenciais ao ser repetido.

```bash
(
  set -eu
  umask 077
  config=./.env
  if [ ! -e "$config" ]; then
    (set -C
      printf 'WS_DB_PASSWORD=%s\nWS_DB_ROOT_PASSWORD=%s\nWS_DATA_ENCRYPTION_KEY=%s\n' \
        "$(openssl rand -hex 24)" "$(openssl rand -hex 24)" \
        "$(openssl rand -base64 32)" > "$config"
    )
  fi
  WS_REDIS_PASSWORD=unused-local-profile \
  WS_S3_ACCESS_KEY_ID=unused-local-profile \
  WS_S3_SECRET_ACCESS_KEY=unused-local-profile \
    docker compose --env-file "$config" -f docker-compose.dev.yml up -d --wait mysql
)
docker ps --filter name=ws-mysql --format '{{.Names}} {{.Status}}'
```

Se já existir um `.env`, confira se `WS_DB_PASSWORD` e `WS_DB_ROOT_PASSWORD` estão preenchidas com as senhas do volume existente. O Compose exige valores dos perfis opcionais durante a leitura do arquivo, por isso o comando fornece valores descartáveis apenas para iniciar o MySQL. A porta 3306 fica no loopback do Codespace. Use o terminal integrado para acessar o banco, com a senha de `WS_DB_PASSWORD` digitada no prompt:

```bash
docker exec -it ws-mysql mysql -u workstation -p workstation
```

Com JDK 21 e Maven 3.9+ disponíveis, o comando abaixo inicia a API em modo de desenvolvimento e aplica as migrações. Execute em outro terminal. O exemplo mantém um par JWT de desenvolvimento para que os exercícios com login funcionem. Preserve o `.env` e as chaves enquanto reutilizar a base local. Se o seu `.env` já existia, confira também se ele tem uma chave `WS_DATA_ENCRYPTION_KEY` estável para manter os dados de conta legíveis após reiniciar a API.

```bash
if [ ! -d keys/jwt-codespace ]; then
  bash scripts/keys/generate_jwt_keys.sh keys/jwt-codespace
fi
mvn -B -ntp -DskipTests package
(
  set -a
  . ./.env
  set +a
  export SPRING_PROFILES_ACTIVE=dev
  export WS_JWT_PRIVATE_KEY_PATH="$PWD/keys/jwt-codespace/jwt-private.pem"
  export WS_JWT_PUBLIC_KEY_PATH="$PWD/keys/jwt-codespace/jwt-public.pem"
  java -jar "$(find ws-bootstrap/target -maxdepth 1 -name 'ws-bootstrap-*.jar' -print -quit)"
)
```

Confira a API com `curl -fsS http://127.0.0.1:8080/actuator/health`. Após iniciar a API, execute no cliente MySQL:

```sql
SHOW TABLES;
SELECT version, description, success
FROM flyway_schema_history
ORDER BY installed_rank DESC
LIMIT 10;
```

Rode `docker stop ws-mysql` para parar o banco e repita o bloco de inicialização para reabri-lo. O volume preserva os registros.

Para abrir o frontend, rode `npm ci` e `npm run dev` com Node 22 ou superior. Para os exercícios com login e chamadas da interface à API, abra o Codespace no VS Code Desktop e encaminhe as portas 3000 e 8080 para essas mesmas portas locais. Assim o navegador acessa `http://localhost:3000` e o cliente do app alcança a API em `http://localhost:8080`. Mantenha os encaminhamentos privados. O MySQL fica acessível pelo terminal do Codespace.

## Exercícios

### 1. Resumo curto da tarefa

1. **Modelo** — Em `TaskItem`, adicione um resumo opcional de até 120 caracteres.
2. **Tela** — Em `TaskForm`, acrescente input com contador e mostre o resumo no detalhe.
3. **Rota frontend** — `/tasks/new`, `/tasks/[id]/edit` e `/tasks/[id]`
4. **Rota backend** — `POST /api/tasks`, `PUT /api/tasks/{id}` e `GET /api/tasks/{id}`
5. **Controller** — `TaskController` valida o tamanho e devolve o campo.
6. **Service e repository** — `TaskService` normaliza espaços e `TaskItemRepository` persiste o resumo.
7. **Banco** — Crie coluna anulável e preserve as tarefas anteriores.

**Aceite** — Salvar, editar e limpar funciona após recarregar. Um resumo com 121 caracteres é rejeitado.

### 2. Esforço estimado da tarefa

1. **Modelo** — Modele a estimativa opcional em minutos inteiros de 15 a 4.800 em `TaskItem`.
2. **Tela** — Em `TaskForm`, use um campo numérico com unidade visível e mostre a estimativa no cartão.
3. **Rota frontend** — `/tasks/new`, `/tasks/[id]/edit` e `/tasks`
4. **Rota backend** — Criação, atualização e leitura de `/api/tasks`.
5. **Controller** — `TaskController` converte o campo e rejeita frações ou valores fora da faixa.
6. **Service e repository** — `TaskService` aplica a regra e o repositório persiste e lê o número.
7. **Banco** — Adicione coluna inteira anulável e restrição para a faixa.

**Aceite** — O valor 60 aparece como 1 h. Os valores 14, 15,5 e 4.801 falham.

### 3. Cor dos cartões de tarefa

1. **Modelo** — Em `TaskItem`, adicione uma cor de destaque de uma paleta semântica fechada.
2. **Tela** — Acrescente um seletor acessível no formulário e colore apenas a borda do cartão usando tokens.
3. **Rota frontend** — `/tasks/[id]/edit` e `/tasks`
4. **Rota backend** — `PUT /api/tasks/{id}` e `GET /api/tasks`
5. **Controller** — `TaskController` recebe e devolve o identificador da cor.
6. **Service e repository** — `TaskService` valida a paleta e o repositório mantém a preferência por tarefa.
7. **Banco** — Adicione coluna para a chave da cor. Registros sem escolha usam o tom neutro.

**Aceite** — A cor permanece depois de recarregar e a escolha pode ser identificada sem depender da cor.

### 4. Densidade do layout

1. **Modelo** — Em `UserPreferences`, modele densidade compacta, padrão ou confortável.
2. **Tela** — Em Configurações, acrescente um seletor com prévia. Aplique espaçamento e altura dos cartões no shell.
3. **Rota frontend** — `/settings` e páginas do shell
4. **Rota backend** — `GET/PUT /api/me/preferences`
5. **Controller** — `MeController` aceita o novo valor preservando o contrato das demais preferências.
6. **Service e repository** — `AccountService` preserva as preferências existentes e `UserPreferencesJpaRepository` salva a escolha.
7. **Banco** — Adicione o campo à estrutura de preferências, com padrão para registros anteriores.

**Aceite** — A densidade acompanha a sessão em outra aba e dois perfis podem usar densidades diferentes.

### 5. Formato e tamanho dos cartões

1. **Modelo** — Modele uma preferência de visualização do acervo em `UserPreferences` com lista, cartões pequenos e cartões grandes.
2. **Tela** — Em `Acervo.tsx`, crie um seletor com três botões e adapte grid, tamanho e raio dos cartões.
3. **Rota frontend** — `/tasks`
4. **Rota backend** — `GET/PUT /api/me/preferences`
5. **Controller** — `MeController` valida a opção e retorna a configuração persistida.
6. **Service e repository** — `AccountService` atualiza a preferência do usuário autenticado no repositório de preferências.
7. **Banco** — Persista a chave e defina uma opção padrão para perfis antigos.

**Aceite** — A opção escolhida sobrevive a recarga e os cartões cabem em uma tela estreita.

### 6. Pronúncia no perfil

1. **Modelo** — Em `User`, proponha uma indicação opcional de pronúncia de até 80 caracteres.
2. **Tela** — Na tela de perfil, acrescente o campo de edição e a leitura pelo titular.
3. **Rota frontend** — `/profile`
4. **Rota backend** — `GET/PATCH /api/me`
5. **Controller** — `MeController` inclui o campo no DTO privado.
6. **Service e repository** — `AccountService` valida a alteração e `UserJpaRepository` a persiste no usuário autenticado.
7. **Banco** — Adicione coluna anulável e mantenha registros antigos válidos.

**Aceite** — O titular consegue salvar e limpar. O endpoint público de pessoas não devolve esse dado.

### 7. Visibilidade da bio pública

1. **Modelo** — Modele uma preferência de publicação para exibir ou ocultar a bio existente.
2. **Tela** — Na configuração de publicação, adicione um controle e uma prévia. Ajuste a página pública do perfil.
3. **Rota frontend** — `/profile` e `/u/[username]`
4. **Rota backend** — `GET/PUT /api/me/publication` e `GET /api/people/by-username/{username}`
5. **Controller** — `PublicationController` recebe a preferência e `PeopleController` devolve a projeção pública.
6. **Service e repository** — `PublicationService` grava a configuração e `PeopleService` aplica-a à leitura pública.
7. **Banco** — Estenda o armazenamento de publicação com padrão que preserve a visibilidade anterior.

**Aceite** — Após ocultar, a bio some do HTML e da resposta pública da API, mas continua disponível ao titular.

### 8. Filtro de tarefas com prazo

1. **Modelo** — Modele na consulta do acervo três estados de prazo, todos, com prazo e sem prazo.
2. **Tela** — Adicione um seletor no acervo e exiba estado vazio quando o filtro não trouxer itens.
3. **Rota frontend** — `/tasks?prazo=com` ou `/tasks?prazo=sem`
4. **Rota backend** — `GET /api/tasks?prazo=com|sem`
5. **Controller** — `TaskController` converte a query string em um valor válido.
6. **Service e repository** — `TaskService` e `AcervoQueries` encaminham o filtro ao adaptador, mantendo paginação e permissões.
7. **Banco** — Use a coluna de prazo existente e avalie a consulta com `EXPLAIN` antes de propor índice.

**Aceite** — Recarregar a URL mantém o filtro. A contagem e os itens respeitam a opção selecionada.

### 9. Ordenação por último acesso

1. **Modelo** — Em `TaskItem` ou em uma relação usuário–tarefa, modele o último acesso individual.
2. **Tela** — Inclua a opção de ordenação no acervo e registre a abertura do detalhe.
3. **Rota frontend** — `/tasks?ordem=acesso` e `/tasks/[id]`
4. **Rota backend** — Proponha `POST /api/tasks/{id}/accesses` e estenda a ordenação de `GET /api/tasks`.
5. **Controller** — `TaskController` registra acesso apenas de quem pode ver a tarefa.
6. **Service e repository** — `TaskService` faz upsert por usuário e tarefa. O repositório ordena com critério de desempate.
7. **Banco** — Crie chave única usuário–tarefa e índice compatível se necessário.

**Aceite** — A ordem de uma conta não muda após outra conta abrir a mesma tarefa.

### 10. Categoria da evidência

1. **Modelo** — Em `Evidence`, adicione a categoria opcional relatório, imagem ou outro.
2. **Tela** — No formulário de envio, inclua seletor e exiba etiqueta textual no detalhe da tarefa.
3. **Rota frontend** — `/tasks/[id]`
4. **Rota backend** — `POST/GET /api/tasks/{id}/evidences`
5. **Controller** — `TaskAttachmentController` estende o multipart e o DTO de saída.
6. **Service e repository** — `TaskAttachmentService` valida categoria, mantém as regras de upload e grava pelo `EvidenceRepository`.
7. **Banco** — Adicione a coluna e mantenha válidas as evidências anteriores.

**Aceite** — A etiqueta sobrevive ao reload. Categoria inválida não cria evidência.

### 11. Renomear um anexo

1. **Modelo** — Em `TaskAttachment`, separe o título de exibição do nome original do arquivo.
2. **Tela** — Inclua ação Renomear e formulário inline com foco no campo após abrir.
3. **Rota frontend** — `/tasks/[id]` e `/attachments`
4. **Rota backend** — Proponha `PATCH /api/tasks/{id}/attachments/{attachmentId}` e ajuste as listagens.
5. **Controller** — `TaskAttachmentController` valida o novo título e vincula o anexo à tarefa do caminho.
6. **Service e repository** — `TaskAttachmentService` autoriza a alteração e o repositório atualiza apenas os metadados.
7. **Banco** — Adicione título anulável e use o nome original quando estiver vazio.

**Aceite** — O título muda em ambas as telas e o mesmo conteúdo continua baixável.

### 12. Tamanho do ícone de notificações

1. **Modelo** — Em `UserPreferences`, introduza tamanho pequeno, médio ou grande para o ícone.
2. **Tela** — Crie controle em Configurações e aplique uma classe ao sino do topo, preservando a área clicável.
3. **Rota frontend** — `/settings` e layout do shell
4. **Rota backend** — `GET/PUT /api/me/preferences`
5. **Controller** — `MeController` aceita a chave de tamanho e rejeita valores fora do enum.
6. **Service e repository** — `AccountService` preserva as demais preferências e persiste o tamanho.
7. **Banco** — Adicione a chave ao armazenamento de preferências com padrão médio.

**Aceite** — O ícone muda de tamanho após salvar, o botão segue acessível por teclado e o contador continua legível.

### 13. Arquivar notificações

1. **Modelo** — Em `Notification`, adicione data de arquivamento distinta da leitura.
2. **Tela** — Adicione botão Arquivar e abas Ativas e Arquivadas.
3. **Rota frontend** — `/notifications?aba=arquivadas`
4. **Rota backend** — Proponha `POST /api/notifications/{id}/archive` e filtro na listagem.
5. **Controller** — `NotificationController` separa as duas ações e usa o usuário da sessão.
6. **Service e repository** — `NotificationService` torna o arquivamento idempotente. O repositório filtra arquivadas e ajusta a contagem do sino.
7. **Banco** — Adicione data anulável e avalie índice por destinatário e estado.

**Aceite** — Repetir a ação mantém a mesma data. Outro usuário não consegue arquivar a notificação.

### 14. Fixar uma conversa

1. **Modelo** — Em `DirectConversationParticipant`, adicione uma data de fixação individual.
2. **Tela** — Renderize ação Fixar e uma seção de conversas fixadas no topo.
3. **Rota frontend** — `/messages` e `/messages/[conversationId]`
4. **Rota backend** — Proponha `PUT/DELETE /api/conversations/{id}/pin` e ajuste a listagem.
5. **Controller** — `ConversationController` toma o participante da sessão.
6. **Service e repository** — `ConversationService` verifica a participação. O repositório ordena fixadas primeiro com desempate.
7. **Banco** — Adicione uma coluna na participação da conversa, mantendo conversas existentes desfixadas.

**Aceite** — A fixação aparece somente para quem fez a mudança e duas chamadas repetidas mantêm o estado.

### 15. Responder a uma mensagem

1. **Modelo** — Em `DirectMessageRecord`, modele uma referência opcional à mensagem respondida.
2. **Tela** — Adicione ação Responder, prévia no formulário e citação compacta na bolha.
3. **Rota frontend** — `/messages/[conversationId]`
4. **Rota backend** — `POST/GET /api/conversations/{id}/messages`
5. **Controller** — `ConversationController` aceita o identificador e expõe um DTO resumido de citação.
6. **Service e repository** — `ConversationService` exige mensagem da mesma conversa e respeita a política existente para exclusão. O repositório lê citações em lote.
7. **Banco** — Adicione referência anulável e preserve o comportamento dos registros antigos.

**Aceite** — Uma citação válida aparece após recarregar. Referir mensagem de outra conversa é rejeitado.

### 16. Filtrar participantes por área no diretório

1. **Modelo** — Modele em `DepartmentMembership` o conceito consultável de área de atuação por vínculo.
2. **Tela** — Inclua seletor de área e rótulo nos cartões de membros da página do departamento.
3. **Rota frontend** — `/departments/[slug]?area=...`
4. **Rota backend** — `GET /api/departments/{slug}/members?area=...`
5. **Controller** — `InstitutionController` valida a área e mantém a paginação.
6. **Service e repository** — `InstitutionPageService` filtra membros visíveis e `DepartmentMembershipRepository` aplica a consulta.
7. **Banco** — Reaproveite um campo equivalente se houver. Caso contrário, adicione campo opcional e avalie índice.

**Aceite** — O filtro preserva o departamento e não revela vínculos ocultos.

### 17. Hipótese inicial de uma decisão

1. **Modelo** — Em `Decision`, adicione hipótese inicial opcional de até 500 caracteres.
2. **Tela** — Inclua textarea com contador na criação e exiba o valor na ficha da decisão.
3. **Rota frontend** — `/decia` e `/decia/decisoes/[decisionId]`
4. **Rota backend** — `POST /api/decisions` e `GET /api/decisions/{id}`
5. **Controller** — `DecisionController` adiciona a hipótese aos DTOs sem exigir o campo de clientes antigos.
6. **Service e repository** — `DecisionService` normaliza o texto e `DecisionRepository` o armazena.
7. **Banco** — Crie coluna anulável com tamanho coerente com o contrato.

**Aceite** — A hipótese aparece apenas a quem já pode ler a decisão. Texto longo demais falha.

### 18. Reordenar critérios de decisão

1. **Modelo** — Em `DecisionCriterion`, modele a posição do critério dentro da decisão ou reutilize a posição existente.
2. **Tela** — Crie botões Subir e Descer e preserve o foco depois de cada movimento.
3. **Rota frontend** — `/decia/decisoes/[decisionId]`
4. **Rota backend** — `POST /api/decisions/{id}/commands` com um comando de reordenação.
5. **Controller** — `DecisionController` encaminha a sequência de IDs como um comando tipado.
6. **Service e repository** — `DecisionService` valida a lista, verifica edição concorrente e persiste a ordem em uma transação.
7. **Banco** — Se necessário, crie posição e inicialize a ordem anterior determinística.

**Aceite** — IDs repetidos ou de outra decisão falham sem reordenar nada. A nova ordem permanece após recarga.

### 19. Comparativo de custo das alternativas

1. **Modelo** — Em `DecisionAlternative`, modele custo opcional em BRL com precisão decimal.
2. **Tela** — Adicione campo monetário e exiba alternativas em uma grade comparativa responsiva.
3. **Rota frontend** — `/decia/decisoes/[decisionId]`
4. **Rota backend** — `POST /api/decisions/{id}/commands` e leitura em `GET /api/decisions/{id}`.
5. **Controller** — `DecisionController` mapeia custo com precisão decimal e valida a escala.
6. **Service e repository** — `DecisionService` rejeita custos negativos e o repositório mantém a precisão.
7. **Banco** — Use coluna `DECIMAL` anulável. Um custo ausente continua distinto de zero.

**Aceite** — R$ 123,45 permanece exato após salvar e uma alternativa sem custo aparece como campo vazio.

### 20. Favoritar tarefas no acervo

1. **Modelo** — Modele um favorito por usuário e tarefa, reaproveitando `SavedItem` caso caiba no contrato.
2. **Tela** — Adicione botão de estrela com estado acessível e uma vista de favoritas.
3. **Rota frontend** — `/tasks?favoritas=1` e `/tasks/[id]`
4. **Rota backend** — Proponha `PUT/DELETE /api/tasks/{id}/favorite` e filtro em `GET /api/tasks`.
5. **Controller** — `TaskController` deriva o titular da sessão e delega a ação.
6. **Service e repository** — `TaskService` confirma acesso à tarefa, e o repositório faz inclusão e remoção idempotentes.
7. **Banco** — Garanta unicidade de usuário e tarefa e reaproveite a tabela de itens salvos se o esquema suportar.

**Aceite** — Duas contas têm listas independentes. Favoritar duas vezes cria somente um registro.
