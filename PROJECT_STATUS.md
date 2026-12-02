# WoodLogix — estado do projeto

**Referência:** branch `feature/arquitetura-nova`. A etapa de APIs HTTP dos recursos Application existentes foi concluída.

**Verificação de testes registrada em:** 10 nov. 2026.

Este documento descreve o que foi encontrado no código, na persistência e nos testes. A existência de uma tela, entidade ou repositório, por si só, não significa que um fluxo de produto esteja completo. As instruções de contribuição e arquitetura permanecem em `.github/`; este arquivo registra o estado funcional, lacunas e evidências.

## Registro da etapa — tipos fundamentais do domínio comercial

Foram adicionados ao `woodlogix-core` os tipos fundamentais independentes para a futura modelagem de propostas: `CurrencyCode`, `Money`, `ProposalId`, `ProposalVersionNumber`, `ProposalLineId`, `UnitOfMeasure`, `ValidityPeriod`, `CustomerSnapshot` e `ProposalItemSnapshot`. Eles validam identificadores, moedas, precisão `BigDecimal`, unidades, validade e dados mínimos de itens e cliente sem depender de Spring, JPA, SQLite, HTTP, JavaFX, catálogos ou `EstimateDraft`.

Testes unitários cobrem construções válidas e inválidas, igualdade numérica de `Money` com preservação de escala, operações monetárias entre moedas compatíveis, formatos canônicos de versões, períodos de validade, snapshots e imutabilidade. Os tipos de entrada e snapshot para descontos percentuais/fixos (percentuais de 0 a 100), tratamento tributário, referências opcionais de catálogo, `ProposalDraft` e `ProposalSnapshot` foram adicionados ao Core; eles apenas validam e preservam dados, sem calcular. O agregado `Proposal` e `ProposalVersion` agora coordenam drafts, revisões identificadas, emissão, substituição, estados do ciclo de vida e vínculo opcional de `SaleId`; `ProposalCalculationResult` transporta resultados calculados identificados sem implementar o motor comercial.

A implementação dos tipos e agregados fundamentais de Proposal está no Core. Os casos de uso de Proposal foram integrados à Application, e a persistência inicial foi implementada no Server pela migração V2. A API HTTP já permite criar propostas, consultá-las por ID e listá-las por projeto. A integração HTTP no Desktop já possui DTOs, cliente, mapper e serviço remoto. Permanecem fora do escopo atual a integração completa com a interface Desktop, o motor comercial de cálculo e o fluxo completo de emissão, histórico de versões e snapshots.

## 1. Visão geral

WoodLogix é uma aplicação desktop local para apoiar a gestão de pequenas marcenarias. O público-alvo são profissionais que precisam organizar clientes, ambientes, projetos comerciais, insumos e estimativas de custo sem depender de um servidor remoto.

O problema que pretende resolver é a dispersão de informações operacionais e comerciais e a dificuldade de obter uma estimativa de materiais e custos a partir das peças, ferragens e parâmetros informados. O escopo implementado é menor que um ERP: não há, por exemplo, módulos de estoque, compras ou faturamento.

### Premissas de desenvolvimento e validação

O projeto está em desenvolvimento em ambiente local e ainda não está em produção. Não existem usuários externos ou ambiente de produção a preservar. Bancos e dados locais podem ser recriados quando necessário, mediante orientação explícita.

Testes e validações devem ser proporcionais à funcionalidade e ao estágio atual do projeto, priorizando cenários que comprovem o comportamento necessário para a etapa em andamento. Evitar auditorias gerais, testes redundantes, cenários artificiais e validações preventivas voltadas a funcionalidades futuras. Não antecipar complexidade de produção sem necessidade concreta.

Antes de preparar prompts ou implementar uma tarefa, consultar a documentação relevante. Manter o escopo mínimo necessário para resolver cada tarefa e evitar alterações fora do objetivo solicitado.

## 2. Tecnologias

| Tecnologia | Uso observado |
|---|---|
| Java 17 | Versão de compilação configurada no Maven e usada na execução JavaFX verificada. |
| Maven | Build multi-módulo; artefatos versionados como `1.1.0-SNAPSHOT`. |
| JavaFX / FXML / CSS | Aplicação desktop e suas telas; JavaFX `17.0.2`. |
| Spring Boot | Versão `3.5.16`; o Desktop mantém seu contexto local sem web e o Server possui controllers HTTP implementados para Materials, EdgeBanding, Hardware, Customer, Environment, SalesPipeline e ProjectWorkpiece, testados com banco SQLite temporário. CustomerController, a contagem de clientes do Dashboard e o pipeline de vendas via `RemoteSalesPipelineService` já consultam o Server por HTTP. `SalesPipelineService` permanece local nos fluxos que ainda dependem dele, especialmente Pricing; `EstimateDraftService` continua local e não foi migrado para HTTP. O modo compartilhado com PostgreSQL ainda não está implementado. |
| Spring Data JPA / Hibernate | Repositórios e persistência; dialeto SQLite via `hibernate-community-dialects`. |
| SQLite | Banco de dados local, configurável. Driver `sqlite-jdbc` `3.42.0.0`. |
| Flyway | Migração inicial versionada do schema SQLite; versão `11.7.2` gerenciada pelo Spring Boot. |
| Apache PDFBox | Geração e leitura de propostas PDF; versão `3.0.5`. |
| Jackson | Serialização dos DTOs de transporte; gerenciado pelo BOM Spring Boot no Server e também no Desktop. |
| MapStruct | Geração em compilação dos mapeadores HTTP no Server e Desktop; versão `1.5.5.Final`, sem geração/reflexão de mapeamento em runtime. |
| JUnit 5, Mockito e Spring Boot Test | Testes unitários e de integração existentes. |
| Lombok | Redução pontual de código repetitivo. |

As versões estão declaradas no `pom.xml` raiz e nos POMs dos módulos.

## 3. Arquitetura

### Implementação atual

- **`woodlogix-core`** contém modelos de domínio, enums e cálculos (`PricingEngine`, `EdgeBandingCalculator`). Não depende de Spring, JavaFX ou JPA.
- **`woodlogix-application`** contém os casos de uso dos catálogos de ferragens, materiais e fitas de borda, do cadastro de clientes, do catálogo de ambientes, do pipeline de vendas e do CRUD de peças de projeto, com portas de persistência e transação, sem dependências de Spring, JPA, Jakarta ou JavaFX em produção.
- **`woodlogix-server`** é um módulo Spring Boot Web dependente de Application e Core, sem dependência de Desktop. Contém DTOs e mapeadores MapStruct, uma cópia independente do grafo JPA completo, adapters, configuração SQLite/Flyway, `TransactionPort` e composição dos casos de uso. Possui controllers HTTP para Materials, EdgeBanding, Hardware, Customer, Environment, SalesPipeline e ProjectWorkpiece, com endpoints implementados e testados somente com SQLite temporário. A persistência é independente; o caminho `woodlogix.database.path` é obrigatório, a configuração IntelliJ `WoodLogix Server` ativa o perfil `local` e usa explicitamente `woodlogix-server/data/woodlogix-server.db`, separado de `woodlogix-desktop/woodlogix_workshop.db`. A V1 está duplicada byte a byte para manter o mesmo checksum. O Server está conectado parcialmente à interface Desktop por HTTP; o modo compartilhado com PostgreSQL ainda não está implementado.
- **`woodlogix-desktop`** continua sendo a aplicação JavaFX, com controladores, serviços, entidades JPA, repositórios Spring Data, configuração SQLite/Flyway e a cópia original da V1. Sua persistência permanece ativa para os fluxos ainda locais. A infraestrutura HTTP é registrada no contexto Spring por `ApiClientConfiguration`; `CustomerService` usa `CustomerApiClient`, enquanto `LocalCustomerService` e `EnvironmentService` preservam acessos locais necessários a fluxos ainda não migrados. `SalesPipelineService` permanece local nos fluxos que ainda dependem dele, especialmente Pricing; `EstimateDraftService` continua local e não foi migrado para HTTP. `DashboardController` usa `RemoteSalesPipelineService` para consultar o pipeline de vendas; `EnvironmentController` e `KanbanController` usam as fachadas HTTP correspondentes. A URL base usa a propriedade configurável `woodlogix.api.base-url` (padrão `http://127.0.0.1:8080/api/v1/`).
- **Contratos de transporte:** os DTOs estão duplicados nos módulos Server e Desktop, sem módulo compartilhado. JSON de referência e testes de serialização/desserialização nos dois módulos verificam equivalência estrutural, enums por nome, campos opcionais nulos, listas vazias e `BigDecimal`. O teste do Desktop também verifica tolerância a campos adicionais. Os mapeadores MapStruct são gerados no build e não acessam serviços, fachadas ou repositórios. `ApiHttpClientTest` verifica requests/responses JSON, erros HTTP, timeout, indisponibilidade e interrupção; `ApiClientsTest` verifica os endpoints tipados, métodos HTTP, codificação de caminhos e query parameters, enquanto `ApiClientConfigurationTest` verifica a URI configurável, validação e criação dos clients sem beans duplicados. Os clients preservam as exceções da infraestrutura e não possuem retry, fallback ou sincronização com SQLite.
- **Serviços** coordenam operações como CRUD, validações, relações e transações. **Repositórios** estendem interfaces Spring Data JPA; não há DAOs JDBC manuais no fluxo atual.
- **Integração JavaFX/Spring:** `WoodLogixDesktopLauncher` inicia `AppLauncher`; o contexto Spring é aberto no ciclo de vida JavaFX e encerrado em `stop()`. O `FXMLLoader` obtém controladores pelo contexto.
- **Trabalho assíncrono:** operações de interface que consultam ou alteram dados usam `UiTaskRunner`, com `Task` em executor próprio e atualização da interface nos callbacks JavaFX.
- **Persistência local atual:** o Desktop continua usando `DatabaseConfiguration`, que cria o diretório do banco e configura SQLite e chaves estrangeiras. O caminho padrão está em `config.properties` e pode ser substituído por configuração externa, propriedade de sistema ou `WOODLOGIX_DATABASE_PATH`. O Server usa configuração própria e exige um caminho explícito, sem default compartilhado com o Desktop.
- **Schema SQLite:** Desktop e Server possuem cópias byte a byte da `V1__initial_sqlite_schema.sql`, com chaves estrangeiras físicas; ambos configuram Hibernate com `ddl-auto=validate`. A migração de bancos não vazios sem histórico Flyway ainda não foi implementada. O Server só foi testado contra bancos temporários.
- **Interface e idioma:** as rotas atuais são Dashboard, Clientes, Ambientes, Catálogo de insumos, Orçamento e Funil de vendas. Os bundles `messages.properties`, `messages_en_US.properties` e `messages_es_ES.properties` fornecem os textos; o idioma é selecionado por `woodlogix.ui.locale`.

### Direção arquitetural aprovada — parcialmente implementada

A aplicação terá uma única base de código, com casos de uso e regras compartilhados:

- **`woodlogix-core`:** domínio e regras puras, sem dependências de infraestrutura.
- **`woodlogix-application`:** casos de uso, coordenação e portas; depende de Core e não de Spring ou JPA. Casos de uso compostos expressarão atomicidade por uma porta de transação implementada pela infraestrutura.
- **`woodlogix-server`:** depende de Application e Core, não de Desktop. A infraestrutura de persistência SQLite/JPA e a composição dos casos de uso foram reproduzidas para testes isolados; as APIs HTTP de Materials, EdgeBanding, Hardware, Customer, Environment, SalesPipeline e ProjectWorkpiece estão implementadas e testadas, com integração parcial ao Desktop. `EstimateDraft` foi deliberadamente adiado por usar o identificador global `active`, sem isolamento multiusuário e sem modelo definitivo de drafts.
- **`woodlogix-desktop`:** JavaFX, apresentação e infraestrutura do cliente HTTP. O Desktop ainda utiliza diretamente Application e persistência JPA nos fluxos locais; `CustomerService` usa `CustomerApiClient`, enquanto `LocalCustomerService` mantém os acessos JPA necessários aos fluxos locais restantes. `EnvironmentController` usa `RemoteEnvironmentService`, `KanbanController` usa `CustomerService`, `RemoteEnvironmentService` e `RemoteSalesPipelineService`, e `DashboardController` usa `RemoteSalesPipelineService` para o pipeline. `SalesPipelineService` permanece local nos fluxos que ainda dependem dele, especialmente Pricing; `EstimateDraftService` continua local e não foi migrado para HTTP.

No **modo individual**, o fluxo aprovado é JavaFX → HTTP → Spring Boot local → SQLite, sem internet ou sincronização entre instalações. A direção é executar o servidor na mesma JVM, restrito a loopback; sua viabilidade, empacotamento e consumo de recursos ainda precisam ser comprovados.

No **modo compartilhado**, JavaFX acessará via HTTP um Spring Boot central na empresa, conectado a PostgreSQL. O acesso não dependerá obrigatoriamente de nuvem ou internet.

Esses fluxos são **decisões de arquitetura, não funcionalidades disponíveis em sua totalidade**: Application contém os casos de uso; o Server possui DTOs, mapeadores, persistência e as APIs HTTP dos sete recursos concluídos, testadas com banco temporário. CustomerController, a contagem de clientes do Dashboard, EnvironmentController, KanbanController e o pipeline de vendas do Dashboard usam serviços HTTP. `SalesPipelineService` permanece local nos fluxos que ainda dependem dele, especialmente Pricing; `EstimateDraftService` continua local e não foi migrado para HTTP. Não se deve iniciar os dois módulos escrevendo no mesmo arquivo SQLite, nem enviar IDs Server para serviços locais. A próxima etapa é migrar os consumidores locais restantes de SalesPipeline e, só então, remover a separação temporária e os eventos locais ainda necessários.

## 4. Funcionalidades

Legenda:

- **Implementado e testado:** há comportamento e testes automatizados correspondentes; isso não implica cobertura completa da interface.
- **Implementado, cobertura insuficiente:** há fluxo funcional, mas não testes automatizados suficientes para afirmar o comportamento ponta a ponta.
- **Parcialmente implementado:** há apenas parte do fluxo ou persistência sem uma funcionalidade de usuário completa.
- **Planejado, não implementado:** reservado a itens que aparecem como planejados em fonte de projeto. Não foi encontrada uma lista formal de roadmap no repositório nem issue de produto aberta; por isso, as sugestões da seção 8 não são compromissos já aprovados.

| Área | Estado real e evidências |
|---|---|
| **Dashboard** | **Parcialmente migrado para HTTP.** `DashboardController` obtém a contagem de clientes e o pipeline via `CustomerService` e `RemoteSalesPipelineService` HTTP de forma assíncrona; `EstimateDraft` e seu indicador continuam locais. `DashboardControllerHttpTest` cobre consultas remotas, contagem de oportunidades por etapa, pipeline vazio, preservação dos dados visíveis em falhas e uso local do rascunho; a cobertura não valida a renderização visual completa nem a execução real em thread secundária. |
| **Clientes** | **CustomerController migrado para HTTP; consumidores locais preservados temporariamente.** `CustomerService` usa `CustomerApiClient` e `CustomerMapper` para cadastro, edição, exclusão e busca remotos. `LocalCustomerService` preserva os acessos JPA dos fluxos locais restantes. `CustomerChangedEvent` e `CustomerChangeNotifierAdapter` permanecem para os fluxos locais; CustomerController atualiza sua tabela pelos callbacks de sucesso e não depende mais do evento local. Os testes de persistência JPA continuam cobrindo o serviço local; `CustomerServiceHttpTest` cobre delegação, mapeamento, preservação de IDs e propagação de falhas. `CustomerControllerHttpTest` e `DashboardControllerHttpTest` verificam callbacks e atualização dos controles com runner síncrono; não cobrem a execução real em thread secundária nem o comportamento completo de `UiTaskRunner`. |
| **Materiais / chapas** | **Implementado e testado no serviço/persistência; listagem, criação, atualização e exclusão HTTP implementadas sem integração com a interface.** `MaterialCatalog`, `MaterialCatalogPort`, `MaterialInput`, `MaterialRow`, `MaterialNotFoundException` e `MaterialInUseException` residem em Application; `MaterialCatalogAdapter` e o controller HTTP permanecem no Server; `MaterialService`, `MaterialController`, `PricingController` e `PricingWorkpiece` da aplicação desktop permanecem no Desktop. `GET /api/v1/materials` retorna materiais ordenados; `POST` cria e retorna status 201; `PUT` atualiza pelo caso de uso existente e retorna status 200; `DELETE /api/v1/materials/{id}` retorna 204, 404 para ID inexistente ou 409 quando o material possui referências. Testes MockMvc usam SQLite temporário e cobrem atualização, preservação de ID, persistência via GET, exclusão, validação, corpo JSON `null`, ID inexistente, referências em projeto e rascunho e integridade do banco. A exclusão mantém as verificações de referências e a transação do caso de uso. |
| **Ferragens** | **Implementado e testado no serviço/persistência e na API HTTP; interface sem cobertura automatizada.** `HardwareCatalog`, `HardwareCatalogPort`, `HardwareInput`, `HardwareRow`, `HardwareNotFoundException`, `HardwareInUseException` e `DeleteHardware` residem em Application; `HardwareCatalogAdapter`, `HardwareDeletionAdapter`, `HardwareController` e `HardwareMapper` permanecem no Server; `HardwareService` permanece no Desktop. `GET /api/v1/hardwares`, `POST /api/v1/hardwares`, `PUT /api/v1/hardwares/{id}` e `DELETE /api/v1/hardwares/{id}` retornam, respectivamente, 200, 201, 200 e 204; IDs inexistentes retornam 404, dados inválidos 400 e referências em rascunhos 409. Testes MockMvc usam SQLite temporário e cobrem ordenação, persistência, atualização com preservação do ID, exclusão, validação, JSON `null`, IDs inexistentes, referência em rascunho e integridade do banco. Não há referência de ferragens em peças de projeto no modelo atual. |
| **Ambientes** | **Controlador migrado para HTTP; persistência local preservada para consumidores restantes.** `EnvironmentController` e Kanban usam serviços HTTP para clientes e ambientes nas telas migradas, sempre com IDs do Server. `DashboardController` usa `RemoteSalesPipelineService` para o pipeline. `SalesPipelineService` permanece local nos fluxos que ainda dependem dele, especialmente Pricing; `EstimateDraftService` continua local e não foi migrado para HTTP. `EnvironmentService` continua disponível para os consumidores locais restantes. `EnvironmentController` não publica eventos locais; `RemoteEnvironmentService` e `EnvironmentControllerHttpTest` cobrem a fachada, carregamento remoto, criação, substituição e falhas sem atualização fictícia. |
| **Orçamentos e cálculos** | **Cálculo implementado e testado em escopo limitado; fluxo de orçamento implementado com cobertura parcial de UI.** `PricingController` monta peças, seleciona projeto e insumos, mantém parâmetros e ferragens, atualiza o resumo e salva/restaura um rascunho ativo. O CRUD de peças de projeto e o caso de uso de salvar/restaurar o rascunho estão em Application (`ProjectWorkpiece` e `EstimateDraft`); `ProjectWorkpieceService` e `EstimateDraftService` permanecem como fachadas Desktop, e os adapters JPA também permanecem no Desktop. `EstimateDraftService` continua local e não foi migrado para HTTP. `EstimateDraft` valida quantidades, dimensões, parâmetros, margem e a exigência de fita quando há arestas antes de chamar o port; a entidade mantém validação defensiva de limites numéricos. O caso de uso coordena escrita REQUIRED e leitura read-only por `TransactionPort`; o adapter mantém a substituição integral das coleções e `saveAndFlush`. O rascunho persiste IDs de catálogo, não snapshots; ao restaurar, a interface usa os valores atuais dos catálogos. O modelo local `PricingWorkpiece` e a precificação continuam no Desktop. Testes JavaFX cobrem cenários específicos de seleção e restauração, não o fluxo completo. O caso de uso e sua persistência já existem, mas a API HTTP de `EstimateDraft` foi deliberadamente adiada: o modelo global (`"active"`) não possui isolamento por usuário ou projeto e é inadequado para exposição no modo compartilhado. A exposição HTTP deverá ser reconsiderada quando existir um modelo seguro de rascunho por proposta/projeto ou quando a arquitetura comercial `Proposal`/`ProposalVersion` estiver implementada. Não existe entidade de orçamento final/histórico de versões. |
| **Fitas de borda** | **Implementado e testado em cálculo, persistência e API HTTP, com cobertura limitada de UI.** `EdgeBandingCatalog`, `EdgeBandingCatalogPort`, `EdgeBandingInput`, `EdgeBandingRow`, `EdgeBandingNotFoundException` e `EdgeBandingInUseException` residem em Application; `EdgeBandingCatalogAdapter`, `EdgeBandingController` e `EdgeBandingMapper` permanecem no Server; `EdgeBandingService`, `PricingController` e `PricingWorkpiece` permanecem no Desktop. `GET`, `POST`, `PUT` e `DELETE /api/v1/edge-bandings` retornam, respectivamente, 200, 201, 200 e 204; IDs inexistentes retornam 404, dados inválidos 400 e referências em projeto/rascunho 409. Testes MockMvc usam SQLite temporário e cobrem ordenação, persistência, atualização com preservação do ID, exclusão, validação, JSON `null`, IDs inexistentes, referências em projeto e rascunho e integridade do banco. A quantidade linear decorre das arestas selecionadas, dimensões e quantidade da peça; o custo usa metros lineares e preço cadastrado. Isso não representa um plano de corte ou uma estimativa de sobras de fita. |
| **Pipeline de vendas** | **Implementado e testado no caso de uso/persistência e na API HTTP; Kanban e Dashboard usam HTTP.** `KanbanController` usa `CustomerService`, `RemoteEnvironmentService` e `RemoteSalesPipelineService` com IDs do Server; `DashboardController` usa `RemoteSalesPipelineService` para o pipeline. `SalesPipelineService` permanece local nos fluxos que ainda dependem dele, especialmente Pricing. `EstimateDraftService` é uma fachada independente, continua local e não foi migrado para HTTP. A exportação do PDF recebe o projeto remoto já carregado e mantém a geração/arquivamento local. |
| **Proposal** | **Persistência inicial e API HTTP implementadas no Server; integração HTTP no Desktop implementada sem interface JavaFX.** O agregado com draft inicial pode ser criado, consultado por ID e listado por projeto via `/api/v1/proposals` e `/api/v1/sales-projects/{projectId}/proposals`. O Desktop possui DTOs, `ProposalApiClient`, `ProposalMapper` e `RemoteProposalService` para esses contratos. `ProposalVersion`, emissão, snapshots, edição persistente do draft e exclusão permanecem fora do escopo. |
| **Peças de projeto** | **Implementado e testado no caso de uso/persistência e na API HTTP; exclusão HTTP não exposta intencionalmente.** `ProjectWorkpiece`, `ProjectWorkpiecePort`, `ProjectWorkpieceInput`, `ProjectWorkpieceRow` e `ProjectWorkpieceNotFoundException` residem em Application; `ProjectWorkpieceAdapter`, `ProjectWorkpieceController` e `ProjectWorkpieceMapper` permanecem no Server. A API expõe `GET /api/v1/project-workpieces`, `GET /api/v1/sales-projects/{projectId}/workpieces`, `POST /api/v1/project-workpieces` e `PUT /api/v1/project-workpieces/{id}`, com 200, 201 e 404 conforme aplicável. GET por projeto inexistente retorna lista vazia conforme o Application; erros de projeto, material, fita e peça inexistentes usam contratos 404 estruturados, e dados inválidos usam 400 com `validation.workpiece-invalid`. DELETE permanece fora da API porque o ciclo de vida do ID armazenado nos snapshots de estimativa ainda não foi definido e a V1 não possui FK para essa referência. Testes MockMvc com SQLite temporário cobrem listagem, criação com/sem fita, atualização com preservação de ID e relacionamentos, referências inexistentes, validações, JSON nulo/malformado, persistência, isolamento de outros registros e `PRAGMA foreign_key_check`. |
| **Propostas em PDF** | **Implementado e testado com cobertura limitada.** `ProposalPdfService` gera PDF de uma página com dados de cliente/projeto, etapa e valor informado no projeto; a geração também pode receber um `SalesProjectRow` já carregado, enquanto a operação legada por ID continua consultando `SalesPipelineService`. Há testes de exportação e conteúdo em inglês e espanhol, além de teste integrado de exportação. O PDF usa o valor comercial do projeto; não calcula nem incorpora o resultado de `PricingEngine` ou o detalhamento do rascunho. |
| **Persistência** | **Implementada e testada em integração no Desktop; infraestrutura duplicada e testada isoladamente no Server.** A aplicação Desktop continua usando seu SQLite/JPA. O Server possui cópia do grafo JPA, Flyway, adapters e composição, validada com bancos temporários; não está conectado à UI nem ao banco de produção. Relacionamentos, FKs, rollback e bloqueios de exclusão são cobertos pelos testes dos dois módulos. A transferência do banco real e o tratamento de bancos sem histórico Flyway continuam pendentes. `FurnitureItemEntity`, `FurniturePartEntity` e seus repositórios representam dados de móveis/partes e há teste direto de persistência, mas não foi encontrado serviço ou tela de cadastro para completar esse fluxo: **parcialmente implementado como funcionalidade de produto**. |

### Cálculo de consumo atualmente implementado

`PricingEngine` soma a área das peças por material, aplica o percentual de desperdício e arredonda o resultado para cima em chapas inteiras por material. O custo de chapas usa esse número multiplicado pelo preço cadastrado. O custo base soma chapas, fitas, ferragens e horas estimadas multiplicadas pela soma das taxas horária e de máquinas. O preço sugerido divide o custo base por `1 - margem/100`; a margem precisa ser não negativa e menor que 100%.

O consumo de chapas é **estimativa por área**, não otimização de corte: o código não posiciona peças em chapas nem verifica encaixe geométrico. Os testes cobrem exemplos desta regra de área, não resultados de nesting/corte.

## 5. Testes

Executado para este registro:

```text
mvn -o -pl woodlogix-server -am '-Dtest=MaterialControllerIntegrationTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
BUILD SUCCESS
10 testes de integração MockMvc: 0 falhas, 0 erros, 0 ignorados

mvn -o test
BUILD SUCCESS
235 testes: 0 falhas, 0 erros, 0 ignorados

git diff --check
BUILD SUCCESS
Sem erros de whitespace

mvn -o -pl woodlogix-server,woodlogix-desktop -am -DskipTests compile
BUILD SUCCESS
MapStruct gerou e compilou os mapeadores dos dois módulos

mvn -o -pl woodlogix-server,woodlogix-desktop -am '-Dtest=ApiMapperTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
BUILD SUCCESS
10 testes de mapeadores (Server 5, Desktop 5): 0 falhas, 0 erros, 0 ignorados

mvn -o test
BUILD SUCCESS
202 testes (core 7, application 59, server 10, desktop 126): 0 falhas, 0 erros, 0 ignorados

mvn -o -pl woodlogix-server,woodlogix-desktop -am '-Dtest=TransportDtoJsonTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
BUILD SUCCESS
9 testes de contratos JSON (Server 4, Desktop 5): 0 falhas, 0 erros, 0 ignorados

mvn -o test
BUILD SUCCESS
192 testes (core 7, application 59, server 5, desktop 121): 0 falhas, 0 erros, 0 ignorados

mvn -o -pl woodlogix-server -am '-Dtest=WoodLogixServerApplicationTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
BUILD SUCCESS
1 teste: contexto Spring Boot iniciado com Tomcat em porta aleatória, sem banco de dados

mvn -o test
BUILD SUCCESS
183 testes (core 7, application 59, server 1, desktop 116): 0 falhas, 0 erros, 0 ignorados

mvn -o -pl woodlogix-server -am -DskipTests package
BUILD FAILURE
Reempacotamento não concluído: dependências do spring-boot-maven-plugin ausentes do cache offline
  (incluindo spring-boot-buildpack-platform:3.5.16 e spring-boot-loader-tools:3.5.16)
Não foi verificado um JAR executável; não alteramos versões nem tentamos baixar dependências

mvn -o -pl woodlogix-desktop -am '-Dtest=EnvironmentAndSalesPipelineServiceTest,DeletionErrorTranslationTest,EnvironmentCatalogIntegrationTest,DeletionAndPipelineCharacterizationTest,PersistenceRepositoryTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
BUILD SUCCESS
57 testes selecionados no Desktop: 0 falhas, 0 erros, 0 ignorados

mvn -o test
BUILD SUCCESS
182 testes (core 7, application 59, desktop 116): 0 falhas, 0 erros, 0 ignorados

mvn -o -pl woodlogix-application,woodlogix-desktop -am '-Dtest=EstimateDraftTest,EnvironmentAndDraftCharacterizationTest,PersistenceRepositoryTest,PricingControllerMaterialTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
BUILD SUCCESS
42 testes selecionados (application 8, desktop 34): 0 falhas, 0 erros, 0 ignorados

mvn -o test
BUILD SUCCESS
178 testes (core 7, application 59, desktop 112): 0 falhas, 0 erros, 0 ignorados
```

Grupos existentes:

- `woodlogix-core/.../PricingEngineTest.java` — 7 testes de área, comprimento/custo de fita, agrupamento e arredondamento de chapas, desperdício, custo base, preço/margem e entradas inválidas.
- `woodlogix-application/.../DeleteHardwareTest.java` — verifica a ordem da exclusão, referências, ID inexistente e propagação de falhas sem Spring ou JPA.
- `woodlogix-application/.../HardwareCatalogTest.java` — verifica criação, validações, atualização, listagem e falhas do catálogo sem Spring ou JPA.
- `woodlogix-application/.../MaterialCatalogTest.java` — verifica validações, catálogo, exclusão, referências e falhas sem Spring ou JPA.
- `woodlogix-application/.../EdgeBandingCatalogTest.java` — verifica validações, CRUD, transações, ordem da exclusão, referências e propagação de falhas sem Spring ou JPA.
- `woodlogix-application/.../CustomerCatalogTest.java` — 6 testes: validação restrita ao nome, CRUD, busca, ordem da exclusão e notificação, propagação de falhas sem Spring ou JPA.
- `woodlogix-desktop/.../CustomerCatalogIntegrationTest.java` — 9 testes: CRUD e busca, validação da fachada, notificações `AFTER_COMMIT` somente após commit (inclusive com transação externa) e ausentes em rollback, FK física real em `project_environments`, `sales_projects` e `furniture_items`, falha que não é FK propagada, rollback após falha de flush com comparação do estado persistido, em SQLite temporário migrado.
- `woodlogix-application/.../EnvironmentCatalogTest.java` — 15 testes: normalização, deduplicação, sincronização e resultado (`environments`, `changed` e `requestedCount`), retornos antecipados, referências, notificação e propagação de falhas, sem Spring ou JPA.
- `woodlogix-application/.../SalesPipelineTest.java` — 7 testes: listagem de todas as etapas, validação de cliente/ambiente e associação, criação, movimentação, IDs inexistentes, validação do input e propagação de falhas, sem Spring ou JPA.
- `woodlogix-application/.../ProjectWorkpieceTest.java` — 6 testes: CRUD, IDs inexistentes, delegação de ordenação/consultas, transações REQUIRED/read-only, rows com material e fita opcional e propagação de falhas, sem Spring ou JPA.
- `woodlogix-application/.../EstimateDraftTest.java` — 8 testes: invariantes de taxas e margem, quantidades, dimensões e fita obrigatória antes do port; transações de escrita e leitura, retorno vazio e propagação de falhas sem Spring ou JPA.
- `woodlogix-desktop/.../EnvironmentCatalogIntegrationTest.java` — 10 testes: CRUD, sincronização e supressão de log em retornos antecipados, validação e não encontrado, `AFTER_COMMIT` após commit/ausente em rollback/com transação externa, FK física em `furniture_parts`, `furniture_items` e `sales_projects`, bloqueio por pré-checagem, rollback após flush e falha que não é FK propagada, em SQLite temporário migrado.
- `woodlogix-desktop/.../MaterialCatalogIntegrationTest.java` — verifica CRUD, ordenação, FK real e rollback em SQLite temporário migrado.
- `woodlogix-desktop/.../EdgeBandingCatalogIntegrationTest.java` — 9 testes: CRUD, ordenação, pré-checagem de referências, FK física real em `project_workpieces` e `project_estimate_workpieces`, rollback após falha de flush, falha que não é FK propagada sem conversão, em SQLite temporário migrado.
- `woodlogix-desktop/.../PricingControllerMaterialTest.java` — verifica cenários JavaFX de materiais e peças e restauração de valores atuais de materiais, fitas e ferragens, com serviços simulados; exige ambiente gráfico JavaFX.
- `woodlogix-desktop/.../HardwareCatalogIntegrationTest.java` — verifica catálogo, precisão dos valores testados e rollback após flush em SQLite temporário migrado.
- `woodlogix-desktop/.../HardwareDeletionIntegrationTest.java` — verifica a exclusão por meio da fachada, FK real, transações e rollback após flush em SQLite temporário migrado.
- `woodlogix-desktop/.../PersistenceRepositoryTest.java` — 22 testes de integração com Spring e SQLite temporário (`@TempDir`), cobrindo persistência de relações, CRUD e restrições de clientes, ambientes, insumos, ferragens, peças de projeto e rascunho; também pesquisa, dados inválidos, movimento de projeto e exportação PDF.
- `woodlogix-desktop/.../ProjectWorkpieceIntegrationTest.java` — 5 testes em SQLite temporário migrado com Flyway: criação/atualização/ordenação e mapeamento de rows, valores atuais dos catálogos, validação e IDs inexistentes, rollback após flush e tradução da falha de integridade na exclusão sem conversão de outras falhas.
- `woodlogix-desktop/.../ProposalPdfServiceTest.java` — 4 testes de conteúdo/exportação PDF e mensagens/currency em inglês e espanhol.
- `woodlogix-server/.../MaterialControllerIntegrationTest.java` — testa com MockMvc, Flyway e SQLite temporário a listagem, criação, atualização e exclusão: status/content-type, campos, ordenação, precisão decimal, persistência, preservação de ID, exclusão 204, relacionamentos de projeto e rascunho bloqueados com 409, preço zero, campos inválidos, corpo JSON `null` e ID inexistente com `ApiErrorResponse`; confirma o caminho do banco de teste e a integridade referencial após bloqueios.
- `woodlogix-server/.../WoodLogixServerApplicationTest.java` — inicia o contexto com `RANDOM_PORT` e confirma que um servidor HTTP embarcado recebeu uma porta, sem configurar ou exigir banco de dados.
- `woodlogix-server/.../TransportDtoJsonTest.java` e `woodlogix-desktop/.../TransportDtoJsonTest.java` — validam serialização/desserialização dos contratos DTO contra fixtures JSON equivalentes, incluindo valores decimais, enums, nulos e coleções; o Desktop verifica também campos extras.
- `woodlogix-server/.../ApiMapperTest.java` e `woodlogix-desktop/.../ApiMapperTest.java` — exercitam as implementações geradas pelo MapStruct sem inicializar Spring nem usar `Mappers.getMapper`; verificam conversões de tipos, `BigDecimal`, nulos, coleções, pipeline completo/ordenado e rascunho ausente.
- `woodlogix-desktop/.../ConfigLoaderTest.java` — 1 teste de configuração externa.
- `woodlogix-desktop/.../DeletionAndPipelineCharacterizationTest.java` — 16 testes de caracterização em SQLite temporário: exclusões com FKs reais, associações do pipeline, ordenação por etapa/data, movimentação sem alterar outros campos e rollback de criação após flush.
- `woodlogix-desktop/.../EnvironmentAndDraftCharacterizationTest.java` — caracteriza sincronização de ambientes e rascunhos; cobre referências ausentes, validações, projeto opcional, fita ausente/obrigatória, substituição de filhos, listas vazias e rollback após flush real com SQLite temporário migrado via Flyway.
- `woodlogix-desktop/.../SqliteMigrationTest.java` — testa aplicação e reabertura da migração, recusa de banco não vazio sem histórico e validação de schema.
- `woodlogix-desktop/.../DeletionErrorTranslationTest.java` — 5 testes: verifica reconhecimento seletivo de violações de FK SQLite, tradução restrita a exclusões pontuais e em lote, e propagação de erros de criação e não-FK.
- `woodlogix-desktop/.../EnvironmentAndSalesPipelineServiceTest.java` — 4 testes: verifica delegação das consultas auxiliares das fachadas aos catálogos de Application, preservação das rows retornadas e tratamento de ID de cliente nulo ou em branco.

**Lacunas de teste:** a cobertura JavaFX é limitada aos cenários de materiais e peças descritos acima; não cobre navegação completa, arrastar e soltar, atualização visual de resumo ou fechamento com alterações pendentes. Os testes do motor não validam aproveitamento real de chapas, ampla precisão monetária, regras de marcenaria de um móvel completo ou arredondamentos em vários cenários de produção. A exportação PDF não tem cobertura de paginação ou de integração com os valores calculados do orçamento.

## 6. Limitações e riscos técnicos

### Encerramento da etapa de APIs HTTP dos recursos Application

A etapa de APIs HTTP dos recursos Application existentes está encerrada. Foram concluídas e testadas as APIs de **Materials**, **EdgeBanding**, **Hardware**, **Customer**, **Environment**, **SalesPipeline** e **ProjectWorkpiece**. Não existem outros recursos com casos de uso em Application prontos aguardando apenas a criação de um controller HTTP.

`EstimateDraft` foi deliberadamente adiado porque utiliza o identificador global `"active"`, não possui isolamento entre usuários ou projetos e ainda depende da definição de um modelo definitivo de drafts. `FurnitureItem` e `FurniturePart` permanecem como infraestrutura de persistência e não constituem recursos Application prontos para exposição REST.

O agregado `Proposal` e o rascunho inicial estão definidos no Core e integrados à Application e ao Server. A persistência inicial usa a V2 do SQLite e a API HTTP expõe criação, consulta por ID e listagem por projeto. O Desktop possui a integração HTTP de transporte para esses contratos, sem tela JavaFX associada. `ProposalVersion`, emissão, snapshots e motor comercial permanecem fora do escopo implementado.

- **Precisão financeira:** entidades e DTOs de persistência usam `BigDecimal`, mas modelos usados por `PricingEngine` usam `double`. `PricingController` converte dimensões e preços persistidos de `BigDecimal` para `double` antes do cálculo. Para valores monetários, essa representação binária pode introduzir diferenças de precisão; os sete testes atuais usam tolerância numérica em exemplos simples e não estabelecem uma política abrangente de precisão/arredondamento.
- **Consumo de chapas:** o cálculo por área não considera geometria, rotação, orientação/veio, espessura do corte, margens ou reaproveitamento de retalhos. O valor não deve ser interpretado como plano de corte ou garantia de quantidade de compra.
- **Escopo do orçamento:** o sistema persiste um rascunho ativo e peças vinculadas a projetos, mas não um histórico de orçamentos emitidos. A proposta PDF exporta o valor comercial salvo no projeto, não o preço sugerido atualizado pelo cálculo do rascunho.
- **Materiais e fitas de borda em peças:** o schema armazena apenas o ID do material e da fita (`edge_banding_id`), não um snapshot histórico de seus valores. As peças exibidas mantêm os valores carregados em memória; após restaurar ou recarregar, são usados os valores atuais do catálogo.
- **Validações:** há validações nos modelos, records, serviços, entidades e na interface, mas elas não são uniformes em todos os caminhos. Os testes cobrem casos concretos; não demonstram uma auditoria completa de todas as combinações/limites.
- **Integridade e evolução do banco:** a V1 do Flyway cria FKs físicas em bancos novos; sua fiscalização depende de `woodlogix.database.foreign-keys=true`, valor padrão configurável. A sincronização de ambientes verifica referências de peças, móveis e projetos; exclusões de clientes e ambientes traduzem violações SQLite de FK reconhecidas. Bancos anteriores sem histórico Flyway não são migrados automaticamente e exigem um plano específico de backup, diagnóstico e migração. Hibernate `validate` não substitui a verificação de FKs físicas.
- **Tratamento de erros:** `UiTaskRunner` registra falhas de operações assíncronas e apresenta mensagem localizada com detalhes técnicos expansíveis. A experiência de erro não tem testes de interface, e operações/exportação não foram verificadas em todas as falhas de sistema de arquivos ou banco.
- **Experiência do usuário:** as telas atuais carregam e a navegação foi verificada, inclusive em janela reduzida, mas a automação não valida acessibilidade, escala de tela, todos os tamanhos, estados de falha nem fluxos completos. `KanbanControllerHttpTest` cobre carregamento remoto, criação, movimentação, exportação do PDF e falha de carregamento usando runner síncrono; não cobre a execução real em thread secundária nem o gesto completo de drag-and-drop.
- **Dados legados de móveis:** entidades e repositórios de móveis/partes permanecem, mas não há fluxo de usuário correspondente identificado; não assumir que cadastro ou projeto completo de móveis esteja disponível.

## 7. Decisões de produto

As decisões de produto e a direção arquitetural aprovada são:

- Manter a experiência **desktop** e a operação individual offline; evoluir para comunicação HTTP com backend local ou central, conforme a seção 3. O backend separado e o modo compartilhado ainda não estão implementados.
- Priorizar necessidades de **pequenas marcenarias**.
- Favorecer simplicidade e facilidade de uso, evitando complexidade arquitetural ou funcionalidades sem necessidade confirmada.
- Priorizar melhorias que reduzam custo, desperdício e tempo administrativo, preservando transparência sobre estimativas e limites dos cálculos.

## 8. Próximas etapas propostas

A direção arquitetural da seção 3 foi aprovada; os itens abaixo são recomendações adicionais baseadas nas lacunas observadas, não compromissos de escopo já aprovados.

### Próxima etapa arquitetural: migração do Desktop para HTTP

1. Inspecionar a inicialização atual do Desktop e do Server.
2. Definir e testar o ciclo de vida do Server local no modo individual.
3. Integrar `ApiHttpClient` à aplicação Desktop.
4. Migrar gradualmente os fluxos da interface para consumir HTTP.
5. Remover gradualmente o acesso direto do Desktop à persistência JPA.
6. Validar o funcionamento individual, o desempenho e o uso de memória em computadores modestos.
7. Planejar a migração segura dos bancos SQLite existentes sem histórico Flyway.

PostgreSQL, autenticação, isolamento multiusuário e o modo compartilhado são etapas posteriores e não são requisitos para iniciar a migração individual.

| Prioridade | Objetivo | Motivo | Critério de aceitação |
|---|---|---|---|
| **P1** | Definir e testar precisão e arredondamento dos valores calculados. | O motor calcula com `double` enquanto valores persistidos são `BigDecimal`; os testes atuais não cobrem escalas e limites financeiros de forma ampla. | Registrar a política de precisão com exemplos aprovados pelo produto; adicionar testes para conversão, acumulação, margem e apresentação sem alterar silenciosamente valores já persistidos. |
| **P1** | Automatizar os principais fluxos de orçamento e rascunho na UI. | Não há testes JavaFX para edição/exclusão de peças, ferragens, resumo, autosave, restauração e fechamento. | Testes reproduzíveis verificam esses fluxos e o comportamento em falha de salvamento, usando banco temporário, sem depender do banco local. |
| **P1** | Tornar explícita a relação entre orçamento calculado e proposta comercial. | Hoje o rascunho e o valor comercial do projeto são dados distintos; o PDF não exporta o resultado calculado. | Definir com o produto o fluxo esperado; testes confirmam que o documento usa os valores e o estado persistidos esperados, ou documentar explicitamente que são independentes. |
| **P2** | Especificar requisitos para uma eventual otimização de corte antes de implementá-la. | A contagem atual é por área e não modela encaixe; não há regra de produção suficiente no código para inferir um algoritmo correto. | Aprovar premissas operacionais da oficina e casos de referência mensuráveis antes de implementar; sem premissas confirmadas, manter a funcionalidade identificada como estimativa por área. |
| **P2** | Decidir o destino do domínio legado de móveis e partes. | Persistência existe e é testada, mas não há serviço/tela de cadastro correspondente encontrado. | Registrar decisão de produto: manter explicitamente como legado/futuro ou definir escopo e critérios de aceitação para um fluxo completo, sem tratar a entidade como funcionalidade disponível. |

## 9. Histórico

- **PR #1 — “feat: enhance UI components and improve layout for better user experience”** foi integrada à `main` no commit `d639fcd`. A referência atual deste documento está na branch indicada no início.
- A integração alterou a navegação, o Dashboard, Clientes, Ambientes, Catálogo, Kanban e Orçamentação, incluindo FXML, CSS, controladores e mensagens localizadas.
- A existência da PR integrada e os testes de build não significam que todos os fluxos de UI foram validados. A suíte automatizada tem cobertura concentrada em domínio, serviços/persistência e PDF; continuam pendentes os testes de interação descritos acima.
