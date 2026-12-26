<div align="center">

# 🛠️ Sistema FL Papelaria

### Gestão de equipamentos, atendimento técnico, ordens de serviço, vendas e financeiro

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-19-DD0031?style=for-the-badge&logo=angular&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)

![MySQL](https://img.shields.io/badge/MySQL-Dados_relacionais-4479A1?logo=mysql&logoColor=white)
![MongoDB](https://img.shields.io/badge/MongoDB-Auditoria-47A248?logo=mongodb&logoColor=white)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-Eventos-FF6600?logo=rabbitmq&logoColor=white)

**Uma aplicação para acompanhar a operação técnica e comercial, da abertura do atendimento ao recebimento e à análise financeira.**

[Funcionalidades](#-funcionalidades) · [Arquitetura](#-arquitetura) · [Execução](#-execução-local-com-docker) · [Qualidade](#-testes-e-qualidade) · [Documentação](#-documentação-adicional)

</div>

---

## ✨ Sobre o projeto

O **Sistema FL Papelaria** reúne cadastros de clientes, empresas e equipamentos com agenda, atendimentos, manutenções, ordens de serviço, orçamentos, vendas e controle financeiro.

A interface utiliza **Angular**, **Angular Material** e **Bootstrap**. A API em **Spring Boot** concentra validações, permissões e transações. Os dados operacionais ficam no **MySQL**, a auditoria utiliza **MongoDB** e os eventos comerciais são processados com **RabbitMQ**.

O projeto também serve como ambiente de prática em desenvolvimento Full Stack, com autenticação, integração entre módulos, testes automatizados e execução local por containers.

## 🚀 Funcionalidades

| Área | Recursos |
| --- | --- |
| 🏢 **Cadastros** | Clientes, empresas, fornecedores e equipamentos; consulta de CNPJ para clientes e fornecedores |
| 🛠️ **Atendimentos** | Portal do cliente vinculado à empresa com contrato; abertura automática de OS e acompanhamento integrado |
| 🔧 **Manutenções** | Registro de serviços e histórico por equipamento |
| 📋 **Ordens de serviço** | Lista e quadro Kanban, prioridades baixa (verde), média (amarela) e alta (vermelha), movimentação entre status e conclusão após o recebimento na venda vinculada |
| 👥 **Executores** | Principal definido na abertura ou ao iniciar a OS pelo quadro; secundários editáveis |
| 📅 **Agenda** | Organização de compromissos e atendimentos no calendário |
| 🧾 **Comercial** | Produtos, serviços, orçamentos, vendas, descontos e múltiplas formas de pagamento |
| 📦 **Compras** | Fornecedores, consulta de produtos por código ou nome, cadastro e entrada de estoque, conta a pagar e pagamento já realizado |
| 💳 **Financeiro** | Contas a pagar e receber, baixas parciais, estornos, fluxo de caixa e DRE gerencial |
| 💰 **Caixa** | Recebimentos de vendas e OS por forma de pagamento, troco e fechamentos |
| 📊 **Indicadores** | Dashboard e relatórios para acompanhamento da operação |
| 🔐 **Acesso** | Autenticação JWT, renovação de sessão e permissões por perfil |
| 📨 **Eventos** | Notificações, auditoria e integração assíncrona do fluxo comercial |

O perfil **CLIENTE** acessa exclusivamente os chamados da empresa vinculada. Com contrato vigente, informa apenas a descrição e imagens opcionais. O chamado gera uma OS em **Aguardando atendimento**, inicialmente sem executor, com a descrição informada e prioridade alta definida automaticamente; as imagens ficam disponíveis como evidências da OS. A equipe atualiza a OS e o chamado acompanha essas alterações. Após o término do contrato, o histórico continua disponível, sem abertura de novos chamados. A abertura pelo fluxo interno foi desativada. Novos orçamentos são abertos pela OS. Enquanto o orçamento estiver em aberto ou reaberto, a OS fica bloqueada para avançar no atendimento ou na venda. A equipe pode decidir pelo orçamento da OS e o cliente pode aprová-lo ou reprová-lo na tela do chamado. A venda vinculada é aberta pela OS.

Atendimentos e OS concentram os dados operacionais. A venda vinculada pode ser salva como **rascunho** durante o atendimento, com serviços, peças e valores previstos, exibidos na impressão da OS. O rascunho não gera recebimentos, financeiro ou baixa de estoque. Ao concluir uma OS finalizada, a mesma venda pode receber novos itens; o pagamento, a baixa das peças e a conclusão da OS são gravados na mesma transação. Cancelar apenas o recebimento preserva o rascunho e a OS em Finalizado. Cancelar a OS cancela seu rascunho sem excluir os itens. No cancelamento por um perfil autorizado, o sistema estorna o recebimento nos controles internos, devolve ao estoque as peças baixadas e preserva o histórico da venda e dos pagamentos.

### Importar XML

O módulo **Importar XML** tem entrada própria no menu, com as opções **Cliente**, **Fornecedor** e **Nota de compra**. As duas primeiras importam apenas o cadastro escolhido. A opção de compra lê uma NF-e modelo 55 emitida pelo fornecedor e mostra uma prévia antes de confirmar. O emitente é vinculado ao cadastro de fornecedores e o destinatário ao cadastro de clientes ou empresas pelo CPF/CNPJ. Cadastros encontrados são reutilizados, e os ausentes são criados na confirmação.

O código de barras comercial da NF-e identifica os produtos no catálogo. Itens encontrados mantêm seus dados e recebem a quantidade importada no estoque. Itens com GTIN ainda ausente do catálogo são cadastrados com esse código. Para itens sem GTIN, a prévia permite selecionar um produto cadastrado. Os dados cadastrais são editáveis antes de importar, e os valores fiscais são lidos da nota. A confirmação registra a entrada de estoque e gera um título em aberto pelo total da NF-e, com o vencimento conferido pelo usuário. As duplicatas do XML são exibidas na prévia como referência. Reenviar uma chave de NF-e já registrada recupera a compra existente sem repetir a entrada ou o lançamento financeiro.

### Envios de venda e retries

Criação de venda, conversão de orçamento legado, salvamento de rascunho da OS e edição exigem um UUID no cabeçalho `Idempotency-Key`. Cada confirmação usa uma chave própria. O PDV guarda a chave e o conteúdo enviado na sessão da aba até receber o resultado. Em uma falha transitória, a tela repete o envio até duas vezes com a mesma chave e os mesmos dados. Se a confirmação continuar pendente, o usuário pode retomá-la pela tela, inclusive após recarregar a aba.

O MySQL reserva a chave com uma restrição única dentro da mesma transação que grava a venda, os pagamentos, a movimentação de estoque aplicável e os eventos de saída. Repetir a operação confirmada devolve a venda existente. Reutilizar a chave para outra ação, outro usuário ou dados diferentes retorna HTTP 409. Se a transação falhar, o UUID pode ser reenviado porque a reserva também é revertida. O banco permite uma venda ativa por OS e uma venda por orçamento.

Para uma futura emissão fiscal, o identificador da venda deve vincular uma única emissão a ela, inclusive quando o evento for entregue novamente. No PDV avulso, um UUID novo representa outra operação, mesmo quando os itens são iguais.

### 💳 Destaque: módulo financeiro

As compras são a entrada principal de produtos: ao confirmar, o sistema reutiliza o cadastro selecionado ou cria o produto, soma a quantidade ao estoque e gera uma conta a pagar na categoria **Compra de estoque**. A opção **Compra já paga** registra a baixa integral com data e forma de pagamento. Compras aceitam fornecedor e documento opcionais. **Cadastrar produto** grava somente o catálogo e o estoque que a empresa já possui, sem gerar compra ou conta a pagar. O preço de custo informado entra no lucro das vendas enquanto o produto não tiver uma compra confirmada; depois, vale o custo da última compra. A consulta dos produtos existentes continua disponível para conferência.

Compras confirmadas têm itens e valores preservados. O cancelamento estorna a entrada e cancela a conta vinculada; exige estoque suficiente e o estorno prévio de pagamentos existentes. Identificadores de operação evitam duplicidade em reenvios. A regra de entrada foi separada para reutilização na futura importação XML, com campo de chave de NF-e e proteção contra nota repetida.

- Contas manuais com categoria, competência, vencimento e vínculo opcional com fornecedor.
- Contas a receber integradas às vendas finalizadas e às OS finalizadas ou concluídas.
- Tratamento de vendas vinculadas a OS para evitar duplicidade nos totais financeiros.
- Baixas parciais, ajuste de vencimento e estorno de baixas manuais com motivo e histórico.
- Fluxo de caixa pela data dos recebimentos e pagamentos, com saldo anterior e projeção das pendências.
- DRE mensal por competência, com receitas, descontos, custos, despesas e resultado.
- Custo registrado nos novos itens de venda; custos antigos estimados ficam sinalizados no DRE.
- Acesso financeiro disponível aos perfis **ADMIN**, **DEV** e **COMERCIAL**.

O recebimento de OS utiliza o modal de pagamento ao tentar passar de **Finalizado** para **Concluído**. Permite combinar formas de pagamento, conceder desconto e gerar troco em dinheiro. Ao cancelar o modal, a OS permanece em **Finalizado**.

## 🏗️ Arquitetura

```mermaid
flowchart TB
    U[Usuário / Navegador] --> FE[Angular servido pelo Nginx]
    FE -->|Proxy /api| API[Spring Boot]
    API --> SQL[(MySQL)]
    API --> MONGO[(MongoDB / Auditoria)]
    API <-->|Eventos comerciais| MQ[RabbitMQ]
    BK[Backup agendado] --> SQL
    BK --> MONGO
    BK --> FILES[Arquivos locais de backup]
```

### Responsabilidades por camada

- **Angular:** navegação, formulários, quadro de OS, calendário e relatórios.
- **Nginx:** entrega da aplicação web e encaminhamento das chamadas `/api` para o backend.
- **Spring Boot:** regras de negócio, autenticação, autorização, validação e transações.
- **MySQL:** cadastros, atendimentos, operações comerciais, pagamentos e contas financeiras.
- **MongoDB:** registros de auditoria.
- **RabbitMQ:** eventos comerciais, com publicação apoiada pelo padrão outbox.
- **Backup:** cópias agendadas dos bancos nos diretórios definidos no Compose.

## 🧰 Stack tecnológica

| Camada | Tecnologias |
| --- | --- |
| Front-end | Angular 19, TypeScript, Angular Material, Bootstrap, FullCalendar, Quill |
| API | Java 21 como versão de compilação, Spring Boot 3.5.7, Spring Security, Spring JDBC/JPA |
| Dados | MySQL, MongoDB |
| Integração | RabbitMQ, Spring AMQP, REST, JWT |
| Relatórios | Chart.js, jsPDF, html2canvas |
| Testes | JUnit 5, Mockito, Spring Security Test, JaCoCo, Jasmine, Karma |
| Infraestrutura | Docker, Docker Compose, Nginx, cron |

O Dockerfile do backend usa a imagem `openjdk:25-ea-oracle` para executar o JAR compilado pelo Maven.

## 📂 Organização do repositório

```text
sistema-fl-informatica/
├── back-end/              # API Spring Boot, regras e testes Java
├── front-end/             # Aplicação Angular e configuração Nginx
├── db/                    # Imagem MySQL e inicialização do banco
├── ndb/                   # Imagem MongoDB e inicialização
├── mensageria/            # Imagem RabbitMQ com painel de administração
├── backup/                # Scripts e agendamento dos backups
├── docker-compose.yaml    # Serviços, redes e volumes locais
└── README.md
```

## 🐳 Execução local com Docker

### Pré-requisitos

- Git e Docker Engine ou Docker Desktop com Compose.
- JDK compatível com Java 21 e Maven para gerar o JAR do backend.
- Portas `4200`, `8080`, `3306`, `27017`, `5672` e `15672` disponíveis.
- Diretórios de backup ajustados ao ambiente: o Compose atual monta `C:/banco_sistema` e `D:/banco_sistema`.

```bash
# Na raiz do repositório sistema-fl-informatica

# Preencha as credenciais e os diretórios de backup no arquivo local.
cp .env.example .env

# O Dockerfile do backend copia o JAR de target.
cd back-end
mvn clean -DskipTests package
cd ..

docker compose up -d --build
```

### Sistema FL Papelaria

O Compose usa o projeto `sistema-fl-informatica`, com volumes próprios e backups na subpasta `fl-informatica`. Para o Google Calendar, registre a URL de retorno do novo ambiente.

O seletor de tema no login, no menu superior e no portal salva a preferência neste navegador. Os componentes Material e os estilos compartilhados usam a paleta de `front-end/src/design-system.css` e as classes de `front-end/src/styles.css`.

Em **Produtos → Conferir**, edite um código adicional por linha e salve os vínculos sem movimentar estoque. No cadastro ou na compra, leia o código. Se for desconhecido, escolha **Vincular a produto existente**, pesquise pelo nome e selecione o produto. O sistema mantém o código lido como adicional. Para um item realmente novo, escolha **Cadastrar novo produto**. Eles serão vinculados ao confirmar a entrada. Para desvincular um código, remova a linha na ficha. O código principal permanece no histórico da compra.

### Descrição de produtos

Em compras e cadastros, escolha a categoria e a marca nas listas ou use **Nova categoria** e **Nova marca** para incluir uma opção. A descrição reúne os campos preenchidos na ordem categoria, marca, fornecedor principal, código de referência e CEST, seguidos das observações. Em produtos novos, o fornecedor da compra é usado quando o principal estiver vazio. A entrada de estoque de um produto existente preserva a ficha. Para editar os dados, use **Produtos → Conferir → Salvar ficha**.

Em bancos com o esquema anterior, aplique `db/migracao.sql` para atualizar a estrutura e separar os dados das descrições já importadas. A migração mantém o texto original. Uma instalação limpa já cria `produtos`, `produto_codigos` e `servicos` pelo `db/init.sql`.

Produtos e serviços usam sequências independentes de códigos numéricos. A interface exibe pelo menos seis dígitos. Após importar os 26 serviços originais, o próximo código será `000453`. Vendas e orçamentos identificam o serviço por `codigo_servico` e mantêm o preço registrado na operação.

### Importação do catálogo anterior

O `db/init.sql` deixa o catálogo vazio. Para carregar o catálogo anterior, execute [db/insert-produtos.sql](db/insert-produtos.sql) inteiro uma única vez. O arquivo seleciona `sistema_fl_informatica`, insere 982 produtos e 864 vínculos de códigos de barras e mostra as contagens após o `COMMIT`. Os 34 códigos repetidos permanecem apenas nas descrições. Para incluir os 26 serviços, execute também [db/insert-servicos.sql](db/insert-servicos.sql).

No PowerShell, use UTF-8 também na saída para o Docker. O Windows PowerShell pode substituir acentos por `?` antes de o MySQL receber o SQL. Execute o bloco abaixo apenas ao importar em um catálogo vazio.

```powershell
& {
  $OutputEncoding = [System.Text.UTF8Encoding]::new($false)
  foreach ($arquivo in 'db/insert-produtos.sql', 'db/insert-servicos.sql') {
    Get-Content -Raw -Encoding UTF8 -LiteralPath $arquivo -ErrorAction Stop |
      docker compose exec -T mysql sh -c 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD exec mysql --user=root --default-character-set=utf8mb4'
    if ($LASTEXITCODE -ne 0) { throw "Falha ao executar $arquivo" }
  }
}
```

Para conferir o catálogo em outra conexão, execute

```sql
SELECT @@hostname AS servidor, @@port AS porta,
       (SELECT COUNT(*) FROM sistema_fl_informatica.produtos) AS produtos,
       (SELECT COUNT(*) FROM sistema_fl_informatica.produto_codigos) AS vinculos;
```

Os dois scripts contêm os dados e dispensam o TXT, o XLS e a migração. Execute cada script com interrupção no primeiro erro e use `ROLLBACK` em caso de falha. Para bases que já têm cadastros, avalie o importador anterior [db/importar-produtos.sql](db/importar-produtos.sql), que ignora códigos internos existentes.

A categoria SERVIÇO vai para serviços. Os demais registros vão para produtos, com NCM opcional de oito dígitos. O código interno é o principal. EAN / GTIN e Código Extra são vínculos adicionais. Os 34 códigos repetidos da lista original ficam apenas nas descrições. Novos vínculos podem compartilhar um código entre produtos.

### Endereços locais

| Serviço | Endereço |
| --- | --- |
| Interface web | http://localhost:4200 |
| API Spring Boot | http://localhost:8080/api |
| API pelo proxy Nginx | http://localhost:4200/api |
| Swagger da API | http://localhost:8080/api/swagger-ui.html |
| RabbitMQ Management | http://localhost:15672 |
| MySQL | `localhost:3306` |
| MongoDB | `localhost:27017` |

Em um volume MySQL vazio, o Docker executa `db/init.sql`, que define o esquema completo. Toda mudança de esquema deve atualizar o `init.sql` e ter uma migração correspondente para volumes existentes.

Ao criar ou alterar uma migração, atualize e teste o `init.sql` sozinho em um banco vazio. A carga inicial inclui apenas dados de controle, como o usuário master, a trava do catálogo e os tipos de agendamento. Mantenha produtos, serviços, clientes, movimentações e demais dados operacionais em scripts separados.

### Acesso administrativo local aos bancos

O serviço MySQL usa `C.utf8` para aceitar acentos no terminal interativo. Em um container antigo, abra uma sessão com `docker exec -it -e LANG=C.utf8 -e LC_ALL=C.utf8 sistema-fl-informatica-mysql mysql --default-character-set=utf8mb4 -u root -p`. Para aplicar o ajuste permanentemente, execute `docker compose up -d --no-deps mysql` com o Compose atualizado. O banco ficará indisponível por alguns instantes durante a recriação do container.

Use Docker Compose 2.30 ou superior. Configure `FL_MYSQL_ADMIN_USERNAME` e `FL_MONGO_ADMIN_USERNAME` no `.env`. O padrão é `fl_admin`. Use até 32 caracteres, começando por uma letra, seguidos de letras sem acento, números ou sublinhados. Reserve `root` e o nome da conta inicial do MongoDB para a administração original.

Defina `FL_MYSQL_ADMIN_PASSWORD` e `FL_MONGO_ADMIN_PASSWORD` no arquivo privado `.env`. Cada senha pode ser uma frase curta em uma linha, com letras, números, espaços e símbolos. Use senhas diferentes e difíceis de adivinhar. Coloque o valor entre aspas simples para preservar caracteres como `$` e `#`. As senhas hexadecimais existentes continuam válidas. Não publique o `.env`.

Ao iniciar os serviços com `docker compose up -d mysql mongodb`, o Compose executa os comandos `post_start` em volumes novos ou existentes. Eles criam a conta se estiver ausente e verificam o acesso. A senha vazia desativa o provisionamento naquele banco. As contas têm privilégios administrativos globais e acesso restrito ao próprio container. Alterar o nome cria uma nova conta sem remover a anterior. Trocar a senha no arquivo não altera a senha no banco e pode causar falha na verificação. Essas contas são independentes das credenciais do backend e do backup.

Na raiz do projeto, execute o comando desejado e informe a senha correspondente no prompt.

```powershell
docker compose exec mysql sh -c 'exec mysql --default-character-set=utf8mb4 --protocol=socket -u "$FL_MYSQL_ADMIN_USERNAME" -p "$MYSQL_DATABASE"'
docker compose exec mongodb sh -c 'exec mongosh --host 127.0.0.1 --username "$FL_MONGO_ADMIN_USERNAME" --authenticationDatabase admin --password'
```

No MongoDB, selecione a base da aplicação com `use sistema_fl_informatica_auditoria`. Para encerrar qualquer sessão, digite `exit`.

### Acompanhar e atualizar os serviços

```bash
docker compose ps
docker compose logs -f back-end front-end

# Após alterações no backend, gere novamente o JAR.
cd back-end
mvn clean -DskipTests package
cd ..

docker compose up -d --build --no-deps back-end front-end

# Encerra os serviços preservando os volumes de dados.
docker compose down
```

### Atualizar um banco existente

Faça um backup, pare o backend e aplique [a migração](db/migracao.sql) ao volume MySQL existente antes de subir a versão que depende dela. Confira se os códigos de serviço são numéricos, positivos e únicos antes de migrar. A migração converte os vínculos de serviços em orçamentos, vendas e registros de OS. Atualize o frontend e o backend juntos para usar os novos campos.

```powershell
$OutputEncoding = [System.Text.UTF8Encoding]::new($false)
Get-Content -Raw -Encoding UTF8 db/migracao.sql |
  docker compose exec -T mysql sh -c 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD exec mysql --user=root --database=sistema_fl_informatica --default-character-set=utf8mb4'
```

### Backups

O serviço `backup` executa cópias de **MySQL e MongoDB** no início de cada hora, no fuso `America/Sao_Paulo`. O agendamento está em [`backup/crontab`](backup/crontab), e a rotina em [`backup/backup.sh`](backup/backup.sh).

## 🔐 Segurança e autenticação

A API usa **Spring Security** com **JWT**, tokens de acesso e renovação, cookies **HttpOnly** e encerramento de sessão. O frontend consulta o perfil autenticado para controlar a navegação, enquanto o backend aplica as permissões das operações.

Os módulos utilizam os perfis **ADMIN**, **DEV**, **COMERCIAL** e **USER**, conforme a operação. Usuários comuns podem cadastrar fornecedores e finalizar ou cancelar OS; a conclusão com recebimento exige perfil autorizado.

As configurações de desenvolvimento estão no Compose e em `back-end/src/main/resources/application.yaml`. Para publicar uma instância, configure credenciais próprias, `JWT_SECRET`, HTTPS e políticas de cookies e CORS adequadas ao domínio.

## ✅ Testes e qualidade

| Componente | Verificações |
| --- | --- |
| Backend | Regras de negócio, autenticação, autorização, pagamentos, executores e persistência |
| Frontend | Componentes, formulários, navegação, quadro de OS e operações financeiras |
| Integração | Cenários MySQL em schemas temporários e testes específicos de MongoDB |

```bash
# Backend: executar em back-end.
mvn test

# Testes e verificação da meta de cobertura JaCoCo.
mvn verify

# Frontend: executar em front-end, com Chrome/Chromium instalado.
npm ci
npm test -- --watch=false --browsers=ChromeHeadless

# Build de produção do frontend.
npm run build
```

O JaCoCo configura uma meta de **90% de cobertura de linhas** no backend, excluindo repositórios e a classe de inicialização. Os relatórios são gerados em `back-end/target/site/jacoco` e `front-end/coverage`. Testes integrados condicionais dependem das variáveis de ambiente declaradas nas respectivas classes de teste.

## 🔄 CI/CD e observabilidade

A rotina de atualização local consiste em compilar o backend, construir as imagens e atualizar os serviços afetados pelo Compose. Os comandos de testes e build acima podem compor as etapas de uma pipeline de integração contínua.

O acompanhamento do ambiente utiliza o estado dos containers, os logs dos serviços, o histórico de auditoria e o painel do RabbitMQ. A publicação de eventos via outbox mantém os eventos comerciais associados às transações de origem para processamento posterior.

## 🖼️ Interface

A interface combina navegação lateral escura com detalhes dourados, formulários padronizados e telas responsivas. O quadro de OS organiza os cartões pelos status existentes, com arraste pelo cartão inteiro, indicação de executores e alternância para a lista.

Na aplicação local, os principais pontos de entrada são **Dashboard**, **Agenda**, **Ordens de Serviço**, **Vendas** e **Financeiro**. As colunas de OS finalizadas e canceladas exibem os registros do mês corrente.

## 📚 Documentação adicional

- [Swagger da API local](http://localhost:8080/api/swagger-ui.html) — endpoints e contratos HTTP, com o backend em execução.
- [`front-end/README.md`](front-end/README.md) — comandos do Angular CLI.
- [`docker-compose.yaml`](docker-compose.yaml) — serviços, portas, variáveis e volumes.
- [`back-end/pom.xml`](back-end/pom.xml) — dependências, compilação, testes e cobertura Java.
- [`front-end/package.json`](front-end/package.json) — dependências e scripts da aplicação web.
- [`backup/backup.sh`](backup/backup.sh) — rotina de cópia dos bancos.

## 👨‍💻 Autor

Desenvolvido por **[Kalleo Leandro](https://github.com/KalleoLeandro)**, com foco na gestão da operação técnica e comercial e na prática de desenvolvimento Full Stack.

<div align="center">

---

[⬆ Voltar ao topo](#-sistema-fl-informática)

</div>

## Integração da agenda com o Google Calendar

1. Crie uma agenda dedicada no Google Calendar e copie o **ID da agenda** em suas configurações. A conta que fará a autorização precisa ter permissão de escrita nessa agenda.
2. No Google Cloud, ative a **Google Calendar API** e crie um cliente OAuth do tipo **Aplicativo da Web**. Cadastre a URI de redirecionamento utilizada pelo front-end. No Compose local padrão, use `http://localhost:4200/api/agendamento/google/callback` e abra o sistema por `http://localhost:4200`.
3. Preencha as variáveis `GOOGLE_*` indicadas em `.env.example` no `.env` privado do ambiente. Use 32 bytes aleatórios em Base64 para `GOOGLE_TOKEN_KEY`, por exemplo com `node -e "process.stdout.write(require('node:crypto').randomBytes(32).toString('base64'))"`. Guarde a chave junto dos segredos do ambiente para que os tokens gravados continuem utilizáveis após a restauração do banco.
4. Se estiver atualizando um volume MySQL existente, aplique `db/migracao.sql` ao banco antes de atualizar os serviços.
5. Recrie o backend para carregar a configuração. Abra a **Agenda** como **ADMIN** ou **DEV**, clique em **Conectar Google Calendar** e conclua a autenticação e o consentimento na aba do Google. Ao voltar para a agenda, acompanhe o número de pendências até zerar.

O MySQL guarda a cópia local e a fila de alterações. A duração inicial para registros antigos é uma hora, no fuso `America/Sao_Paulo`. O backend envia a fila em lotes e traz eventos comuns avulsos da agenda configurada, incluindo alterações e cancelamentos. Uma alteração local ainda pendente prevalece sobre alterações remotas ao mesmo evento. Recorrências e eventos especiais do Google ficam fora da sincronização.

A troca do ID da agenda após vincular uma conta exige uma nova migração dos vínculos. Se o Google revogar a autorização, use **Reconectar Google Calendar**. Em um projeto OAuth externo ainda em modo *Testing*, o Google emite refresh tokens de sete dias para o escopo utilizado pela integração.

- [OAuth para aplicativos de servidor web](https://developers.google.com/identity/protocols/oauth2/web-server)
- [Ativação da API e credenciais](https://developers.google.com/workspace/calendar/api/quickstart/java)
