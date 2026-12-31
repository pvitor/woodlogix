# WoodLogix — estado do projeto

## Resumo para retomada

- **Fase:** desenvolvimento local/offline; a fundação do Balcão 01 é preliminar, não um fluxo comercial concluído.
- **Foco:** orçamento de móveis cadastrados ou personalizados sem cadastro prévio, começando pelo Balcão 01 como primeiro modelo reutilizável.
- **Base documental:** consolidação da direção e do estado (`3ca56ae0`), correções de consistência (`c6b0ee20`) e ajustes de rastreabilidade e retomada (`cda8dd10`, `000e4d7b`).
- **Base técnica:** fundação preliminar do Balcão 01 com composição, API e painel de consulta; há testes técnicos registrados, mas a validação visual e funcional do painel permanece pendente.
- **Próxima ação:** diagnóstico direcionado do Balcão 01 e da integração ao orçamento, considerando os dois caminhos e o cálculo compartilhado (seções 1 e 8).
- **Aprovado:** reutilizar um modelo cadastrado ou orçar um móvel sem cadastro prévio, com configuração simples e detalhes avançados quando necessários, cálculo compartilhado e possibilidade de reutilização posterior (`PRODUCT_WORKFLOWS.md`).
- **Pendências:** definir cadastro, opções, famílias e integração antes das implementações correspondentes; os dois caminhos completos, o configurador e seu motor compartilhado integrado ainda não estão implementados nem validados funcionalmente. Resolver as pendências técnicas antes de liberar fabricação; nenhuma impede o diagnóstico.
- **Restrições:** não antecipar regras ou catálogo genérico, tratar subtotais como preço final ou descartar dados locais sem autorização; testes técnicos não comprovam validação funcional.

**Referência atual:** branch `feature/orcqamento-avulco`; a consolidação documental da direção e do estado do projeto foi registrada no commit `3ca56ae0`, de 31 de dezembro de 2026, sobre a base `1ceb8efa`. O commit posterior `c6b0ee20` trouxe correções de consistência e rastreabilidade documental; ajustes subsequentes constam no resumo acima. O commit `55f76e2` documentou os dois caminhos de orçamento e é a base deste complemento. Esses registros não constituem uma nova execução da suíte ou validação funcional do produto.

**Referência histórica:** a verificação de 9 de dezembro de 2026 na branch `feature/arquitetura-nova` registrou a etapa de APIs HTTP dos recursos Application então existentes e o empacotamento Windows. Os registros históricos abaixo mantêm seus respectivos escopos e não descrevem automaticamente toda a branch atual.

**Encerramento técnico da migração:** a migração arquitetural Desktop → HTTP → Server está concluída no escopo aprovado. O Desktop não possui persistência própria, os casos de uso de Application permanecem independentes de infraestrutura, o Server é o único proprietário da persistência e a distribuição Windows incorpora o lifecycle embutido no mesmo processo. Esta declaração não representa que o produto esteja funcionalmente completo.

Este documento descreve o que foi encontrado no código, na persistência e nos testes. A existência de uma tela, entidade ou repositório, por si só, não significa que um fluxo de produto esteja completo. As instruções de contribuição e arquitetura permanecem em `.github/`; este arquivo registra o estado funcional, lacunas e evidências.

## Registro da etapa — tipos fundamentais do domínio comercial

Foram adicionados ao `woodlogix-core` os tipos fundamentais independentes para a futura modelagem de propostas: `CurrencyCode`, `Money`, `ProposalId`, `ProposalVersionNumber`, `ProposalLineId`, `UnitOfMeasure`, `ValidityPeriod`, `CustomerSnapshot` e `ProposalItemSnapshot`. Eles validam identificadores, moedas, precisão `BigDecimal`, unidades, validade e dados mínimos de itens e cliente sem depender de Spring, JPA, SQLite, HTTP, JavaFX, catálogos ou `EstimateDraft`.

Testes unitários cobrem construções válidas e inválidas, igualdade numérica de `Money` com preservação de escala, operações monetárias entre moedas compatíveis, formatos canônicos de versões, períodos de validade, snapshots e imutabilidade. Os tipos de entrada e snapshot para descontos percentuais/fixos (percentuais de 0 a 100), tratamento tributário, referências opcionais de catálogo, `ProposalDraft` e `ProposalSnapshot` foram adicionados ao Core; eles apenas validam e preservam dados, sem calcular. O agregado `Proposal` e `ProposalVersion` agora coordenam drafts, revisões identificadas, emissão, substituição, estados do ciclo de vida e vínculo opcional de `SaleId`; `ProposalCalculationResult` transporta resultados calculados identificados sem implementar o motor comercial.

A implementação dos tipos e agregados fundamentais de Proposal está no Core. `ProposalCommercialCalculator` calcula resultados comerciais no Core, e `ProposalManagement.calculate()` o utiliza na Application. A persistência inicial foi implementada no Server pela migração V2. A API HTTP permite criar propostas, consultá-las por ID e listá-las por projeto, mas não expõe o cálculo; o Desktop possui DTOs, cliente, mapper e serviço remoto para os contratos expostos. Permanecem incompletos a integração com a interface, o cálculo comercial no fluxo HTTP e o fluxo completo de emissão, histórico de versões e snapshots.

## 1. Visão geral

WoodLogix é uma aplicação desktop local para apoiar a gestão de pequenas marcenarias. O público-alvo são profissionais que precisam organizar clientes, ambientes, projetos comerciais, insumos e estimativas de custo sem depender de um servidor remoto.

O problema que pretende resolver é a dispersão de informações operacionais e comerciais e a dificuldade de obter uma estimativa de materiais e custos a partir das peças, ferragens e parâmetros informados. O escopo implementado é menor que um ERP: não há, por exemplo, módulos de estoque, compras ou faturamento.

### Direcionamento do produto — móveis reutilizáveis

A visão e os fluxos desejados estão em `PRODUCT_VISION.md` e `PRODUCT_WORKFLOWS.md`; as regras de desenvolvimento estão em `DEVELOPMENT_GUARDRAILS.md`. A direção aprovada permite iniciar o orçamento por um modelo cadastrado ou por um móvel personalizado ainda não cadastrado, com possibilidade de reutilização posterior. Ambos devem compartilhar o motor e as regras aplicáveis, produzir recálculo técnico e comercial e esboço ilustrativo e levar a configuração à proposta, preservando o modelo cadastrado quando existir. O esboço não libera fabricação nem substitui projeto executivo.

O **Balcão 01 é o primeiro modelo** nessa direção. Atualmente há uma definição de referência, resolução e composição preliminares, API HTTP e painel Desktop de consulta. Essa fundação técnica e seu painel não constituem cadastro de móvel reutilizável, configuração personalizada, integração ao orçamento ou experiência comercial definitiva. Os valores da composição são parciais e não representam preço final; a fabricação continua sujeita às pendências e validações registradas neste documento.

A próxima etapa é um **diagnóstico direcionado** para transformar a definição técnica do Balcão 01 em modelo cadastrável e reutilizável, integrado ao orçamento existente, considerando também o caminho sem cadastro prévio e o cálculo compartilhado. O diagnóstico deve identificar o que pode ser reaproveitado, as decisões e validações faltantes e a menor sequência de entregas, sem presumir que dimensões arbitrárias, famílias ou novas regras construtivas já estejam aprovadas.

### Leitura dos estados e decisões

Os estados abaixo são dimensões distintas, não etapas automaticamente cumpridas em sequência:

- **Aprovado:** decisão de produto ou técnica confirmada; não significa que esteja implementada.
- **Pendente:** decisão ou validação ainda necessária; não preencher lacunas por suposição.
- **Implementado:** comportamento existe no código, no escopo indicado; componentes isolados não comprovam o fluxo completo.
- **Testado tecnicamente:** há evidência identificada de teste para um comportamento e escopo específicos; não comprova usabilidade.
- **Validado funcionalmente:** há registro de conferência do comportamento no fluxo real de uso, com escopo identificado.
- **Concluído:** resultado esperado e critérios de aceitação da entrega foram atendidos; implementação ou testes isolados não bastam.

**Aprovado — direção do Balcão 01:** cadastrar um móvel reutilizável; selecioná-lo no orçamento; personalizar dimensões e opções na própria tela de orçamento; recalcular peças, materiais, ferragens e custos; atualizar o esboço; preservar o modelo original; e gerar proposta com a configuração utilizada. O esboço é ilustrativo e não libera fabricação. A visão, os fluxos e os guardrails estão nos documentos correspondentes. Para decisões comerciais, consulte `.github/knowledge/propostas-comerciais.md`: seções 3–5 para estrutura e snapshot, 6–8 para regras, estados e PDF, e 10 para decisões pendentes.

**Aprovado — dois caminhos de orçamento:** além do modelo cadastrado, permitir orçamento direto de móvel ainda não cadastrado e sua posterior transformação em modelo reutilizável. A configuração prioriza dados comerciais simples, com definições avançadas quando necessárias; ambos os caminhos devem usar o mesmo motor de cálculo e as regras construtivas aplicáveis, sem duplicação. Detalhes estão em `PRODUCT_WORKFLOWS.md`.

**Aprovado — evolução da fundação:** o Balcão 01 é o primeiro protótipo, não um padrão construtivo obrigatório; capacidades comuns devem ser separadas das regras específicas e permitir evolução para diferentes móveis, sem antecipar abstrações desnecessárias. A capacidade de generalização ainda não foi validada tecnicamente: antes de afirmá-la, verificar conceitualmente a representação de outro móvel com construção diferente, sem implementá-lo nesta etapa (`PRODUCT_WORKFLOWS.md`).

**Implementado — fundação técnica e consulta:** definição de referência, resolução e composição preliminares, API e painel de consulta do Balcão 01. O painel é uma ferramenta técnica independente, não o cadastro nem o fluxo comercial desejado.

**Pendente — implementação e validação:** os dois caminhos completos orientados ao móvel, o configurador e o motor compartilhado integrado entre eles ainda não estão implementados nem validados funcionalmente. O orçamento manual existente e a fundação preliminar não comprovam esses fluxos.

**Testado tecnicamente — escopo registrado:** a seção 8 preserva as execuções anteriores dos testes de composição, API e painel; a seção 5 preserva outras validações históricas. Essas evidências não foram reexecutadas nesta consolidação.

**Validado funcionalmente — escopo registrado:** a seção 5 registra validação manual anterior da distribuição Windows, incluindo clientes, persistência após reinicialização e exportação de PDF. Isso não valida a jornada de móveis reutilizáveis nem a composição preliminar.

**Pendente — Balcão 01:** diagnóstico e decisões sobre cadastro e armazenamento do modelo, dimensões e opções que poderão ser personalizadas, integração com o orçamento e preservação da configuração, recálculo e apresentação na proposta; validação funcional e visual do painel e do fluxo futuro; e as pendências técnicas e de fabricação detalhadas na seção 8.

**Limpar — comportamento técnico observado:** `clearMdf6()` limpa apenas a seleção opcional de MDF6, não toda a composição. **Pendente de UX:** definir o comportamento esperado da ação antes de determinar a correção; nenhuma solução de interface está aprovada neste registro.

**Concluído — fluxo comercial do Balcão 01:** ainda não; não há evidência de atendimento dos critérios de aceitação do fluxo desejado.

### Premissas de desenvolvimento e validação

O WoodLogix está em desenvolvimento local e ainda não está em produção. Não existe um ambiente separado de desenvolvimento nem ambientes de homologação ou staging. Não existem usuários externos, operação comercial ativa ou dados de produção que devam ser preservados neste momento.

O desenvolvimento e os testes são realizados no ambiente local. Bancos de dados e dados locais podem ser recriados ou descartados durante o desenvolvimento quando isso for explicitamente orientado e autorizado pelo responsável. Não existe neste estágio obrigação de preservar dados de produção ou garantir compatibilidade com instalações de usuários externos.

As soluções técnicas devem ser proporcionais à fase atual do projeto. Não implementar mecanismos de complexidade operacional, concorrência distribuída, escalabilidade ou alta disponibilidade sem uma necessidade concreta já identificada. Não antecipar requisitos de produção, ambientes separados, instalação ou operação de usuários externos enquanto o projeto estiver nesta etapa.

Priorizar simplicidade, correção funcional, manutenção e possibilidade de evolução. Migrations e alterações de persistência podem considerar a recriação controlada e autorizada de bancos locais durante o desenvolvimento. Testes devem priorizar regras de negócio, contratos HTTP e fluxos reais da aplicação, evitando complexidade preventiva, auditorias gerais, testes redundantes ou cenários artificiais voltados a funcionalidades futuras.

Requisitos futuros relacionados a produção, ambiente separado, homologação, instalação, operação comercial ou compatibilidade externa devem ser avaliados somente quando o projeto efetivamente se aproximar dessas etapas.

Antes de preparar prompts ou implementar uma tarefa, consultar a documentação relevante. Manter o escopo mínimo necessário para resolver cada tarefa e evitar alterações fora do objetivo solicitado.

## 2. Tecnologias

| Tecnologia | Uso observado |
|---|---|
| Java 17 | Versão de compilação configurada no Maven e usada na execução JavaFX verificada. |
| Maven | Build multi-módulo; artefatos versionados como `1.1.0-SNAPSHOT`. |
| JavaFX / FXML / CSS | Aplicação desktop e suas telas; JavaFX `17.0.2`. |
| Spring Boot | Versão `3.5.16`; o Desktop mantém seu contexto local sem web, inicia o Server embutido em contexto Servlet independente e usa clientes HTTP. O Server possui controllers HTTP para Materials, EdgeBanding, Hardware, Customer, Environment, SalesPipeline e ProjectWorkpiece, testados com banco SQLite temporário. |
| Spring Data JPA / Hibernate | Usados exclusivamente pelo Server para persistência. O Desktop não possui repositórios, entidades ou configuração JPA própria. |
| SQLite | Banco exclusivo do Server, configurável e separado do banco legado do Desktop. |
| Flyway | Migração do schema SQLite usada pelo Server. O Desktop não possui migrações nem configuração Flyway próprias. |
| Apache PDFBox | Geração e leitura de propostas PDF; versão `3.0.5`. |
| Jackson | Serialização dos DTOs de transporte; gerenciado pelo BOM Spring Boot no Server e também no Desktop. |
| MapStruct | Geração em compilação dos mapeadores HTTP no Server e Desktop; versão `1.5.5.Final`, sem geração/reflexão de mapeamento em runtime. |
| JUnit 5, Mockito e Spring Boot Test | Testes unitários e de integração existentes. |
| Lombok | Padrão preferencial sempre que tecnicamente adequado para reduzir código repetitivo em todos os módulos Java, sem substituir validações, invariantes ou requisitos de framework. |

As versões estão declaradas no `pom.xml` raiz e nos POMs dos módulos.

### Diretriz permanente de Lombok

Novas classes e refatorações Java devem avaliar Lombok por padrão. Lombok é adequado para reduzir boilerplate quando as anotações preservarem exatamente os construtores, validações, setters, imutabilidade, identidade e requisitos de JPA ou JavaFX da classe. `@Data` não deve ser aplicado indiscriminadamente. Construtores manuais permanecem obrigatórios, ou devem ser mantidos por justificativa técnica, quando houver lógica, validações, sobrecargas ou inicialização especial. Nenhuma configuração Maven adicional é necessária.

## 3. Arquitetura

### Implementação atual

- **`woodlogix-core`** contém modelos de domínio, enums e cálculos (`PricingEngine`, `EdgeBandingCalculator`). Não depende de Spring, JavaFX ou JPA.
- **`woodlogix-application`** contém os casos de uso dos catálogos de ferragens, materiais e fitas de borda, do cadastro de clientes, do catálogo de ambientes, do pipeline de vendas e do CRUD de peças de projeto, com portas de persistência e transação, sem dependências de Spring, JPA, Jakarta ou JavaFX em produção.
- **`woodlogix-server`** é um módulo Spring Boot Web dependente de Application e Core, sem dependência de Desktop. Contém DTOs, mapeadores MapStruct, o grafo JPA completo usado pelo servidor, adapters, configuração SQLite/Flyway, `TransactionPort` e composição dos casos de uso. Possui controllers HTTP para Materials, EdgeBanding, Hardware, Customer, Environment, SalesPipeline e ProjectWorkpiece, testados com SQLite temporário. O caminho `woodlogix.database.path` é obrigatório e o banco pode iniciar standalone ou embutido pelo Desktop.
- **`woodlogix-desktop`** é a aplicação JavaFX sem infraestrutura própria de persistência JPA/SQLite/Flyway. Os controladores usam `CustomerService`, serviços `Remote*` e `ProposalPdfService` por HTTP. `LocalServerLifecycle` inicia o contexto Spring do Server na mesma JVM, aguarda disponibilidade em `127.0.0.1` e encerra o Server junto com o Desktop. A URL base usa `woodlogix.api.base-url` (padrão `http://127.0.0.1:8080/api/v1/`). O banco legado `woodlogix_workshop.db` não é usado pelo Desktop.
- **Distribuição Windows:** no commit `3de562ba`, o perfil Maven `windows-distribution` passou a gerar um app-image Windows pelo `jpackage`. O comando é `mvn -o -Pwindows-distribution -pl woodlogix-desktop -am package`. O artefato é `woodlogix-desktop/target/distribution/WoodLogix`, com o executável `WoodLogix.exe`, runtime Java 17 incorporado, dependências JavaFX Windows 64 bits e todas as classes/dependências Desktop/Server necessárias. FXML, CSS, internacionalização e migrações Flyway são incluídos. O Server continua embutido na mesma JVM por `LocalServerLifecycle`; nenhum MSI ou processo Server separado foi criado.
- **Contratos de transporte:** os DTOs estão duplicados nos módulos Server e Desktop, sem módulo compartilhado. JSON de referência e testes de serialização/desserialização nos dois módulos verificam equivalência estrutural, enums por nome, campos opcionais nulos, listas vazias e `BigDecimal`. O teste do Desktop também verifica tolerância a campos adicionais. Os mapeadores MapStruct são gerados no build e não acessam serviços, fachadas ou repositórios. `ApiHttpClientTest` verifica requests/responses JSON, erros HTTP, timeout, indisponibilidade e interrupção; `ApiClientsTest` verifica os endpoints tipados, métodos HTTP, codificação de caminhos e query parameters, enquanto `ApiClientConfigurationTest` verifica a URI configurável, validação e criação dos clients sem beans duplicados. Os clients preservam as exceções da infraestrutura e não possuem retry, fallback ou sincronização com SQLite.
- **Serviços** coordenam operações como CRUD, validações, relações e transações. No Server, repositórios Spring Data JPA fornecem a persistência; no Desktop não existem repositórios ou entidades JPA.
- **Integração JavaFX/Spring:** `WoodLogixDesktopLauncher` inicia `AppLauncher`; o contexto Spring é aberto no ciclo de vida JavaFX e encerrado em `stop()`. O `FXMLLoader` obtém controladores pelo contexto.
- **Trabalho assíncrono:** operações de interface que consultam ou alteram dados usam `UiTaskRunner`, com `Task` em executor próprio e atualização da interface nos callbacks JavaFX.
- **Persistência atual:** o Desktop não possui `DataSource`, `EntityManager`, JPA, Hibernate, SQLite ou Flyway. O Server mantém sua própria configuração de banco, executa Flyway e valida o schema com Hibernate `ddl-auto=validate`.
- **Schema SQLite:** a `V1` e as migrações posteriores permanecem no Server. Chaves estrangeiras físicas são testadas pelo Server com bancos temporários. A migração de bancos existentes não vazios sem histórico Flyway permanece pendente.
- **Interface e idioma:** as rotas atuais são Dashboard, Clientes, Ambientes, Catálogo de insumos, Orçamento e Funil de vendas. Os bundles `messages.properties`, `messages_en_US.properties` e `messages_es_ES.properties` fornecem os textos; o idioma é selecionado por `woodlogix.ui.locale`.

### Direção arquitetural aprovada — parcialmente implementada

A aplicação terá uma única base de código, com casos de uso e regras compartilhados:

- **`woodlogix-core`:** domínio e regras puras, sem dependências de infraestrutura.
- **`woodlogix-application`:** casos de uso, coordenação e portas; depende de Core e não de Spring ou JPA. Casos de uso compostos expressarão atomicidade por uma porta de transação implementada pela infraestrutura.
- **`woodlogix-server`:** depende de Application e Core, não de Desktop. A infraestrutura de persistência SQLite/JPA e a composição dos casos de uso foram reproduzidas para testes isolados; as APIs HTTP de Materials, EdgeBanding, Hardware, Customer, Environment, SalesPipeline, ProjectWorkpiece e EstimateDraft estão implementadas e testadas. O `EstimateDraft` HTTP usa o identificador atual `active`, por isso ainda não possui isolamento multiusuário por projeto nem modelo definitivo de versões/histórico; essa limitação não significa ausência da API ou do `RemoteEstimateDraftService`. Os fluxos migrados já possuem DTOs, clientes e serviços remotos no Desktop. A integração HTTP → Server → SQLite foi comprovada tecnicamente pela revisão final dos fluxos ativos.
- **`woodlogix-desktop`:** JavaFX, apresentação e infraestrutura do cliente HTTP. O Desktop usa `CustomerService`, `RemoteEnvironmentService`, `RemoteSalesPipelineService`, `RemoteProjectWorkpieceService`, `RemoteEstimateDraftService` e os demais serviços remotos para os fluxos implementados. `EnvironmentController`, `KanbanController` e `DashboardController` usam serviços HTTP. A remoção da persistência legada JPA/SQLite/Flyway do Desktop foi concluída; o lifecycle `LocalServerLifecycle` integra o Server embutido ao ciclo de vida do Desktop.

No **modo individual**, o fluxo aprovado é JavaFX → HTTP → Spring Boot local → SQLite, sem internet ou sincronização entre instalações. A direção é executar o servidor na mesma JVM, restrito a loopback. A distribuição Windows foi implementada e validada tecnicamente e funcionalmente no seu escopo aprovado.

Esses fluxos são **decisões de arquitetura, não funcionalidades disponíveis em sua totalidade**: Application contém os casos de uso; o Server possui DTOs, mapeadores, persistência e as APIs HTTP dos recursos concluídos, testadas com banco temporário. CustomerController, a contagem de clientes do Dashboard, EnvironmentController, KanbanController e o pipeline de vendas do Dashboard usam serviços HTTP. `LocalServerLifecycle` inicia o Server embutido e o Desktop aguarda sua disponibilidade antes de liberar a interface.

## 4. Funcionalidades

Legenda:

- **Implementado e testado:** há comportamento e testes automatizados correspondentes; isso não implica cobertura completa da interface.
- **Implementado, cobertura insuficiente:** há fluxo funcional, mas não testes automatizados suficientes para afirmar o comportamento ponta a ponta.
- **Parcialmente implementado:** há apenas parte do fluxo ou persistência sem uma funcionalidade de usuário completa.
- **Planejado, não implementado:** direção ou trabalho registrado que ainda não oferece o comportamento completo. As recomendações históricas da seção 8 não são automaticamente compromissos aprovados nem substituem a prioridade atual.

| Área | Estado real e evidências |
|---|---|
| **Dashboard** | **Parcialmente migrado para HTTP.** `DashboardController` obtém a contagem de clientes e o pipeline via `CustomerService` e `RemoteSalesPipelineService` HTTP de forma assíncrona; o rascunho ativo é consultado por `RemoteEstimateDraftService`. `DashboardControllerHttpTest` cobre consultas remotas, contagem de oportunidades por etapa, pipeline vazio, preservação dos dados visíveis em falhas e uso remoto do rascunho; a cobertura não valida a renderização visual completa nem a execução real em thread secundária. |
| **Clientes** | **CustomerController migrado para HTTP.** `CustomerService` usa `CustomerApiClient` e `CustomerMapper` para cadastro, edição, exclusão e busca remotos. Não há serviço ou repositório local de clientes no Desktop. `CustomerServiceHttpTest` cobre delegação, mapeamento, preservação de IDs e propagação de falhas; `CustomerControllerHttpTest` e `DashboardControllerHttpTest` verificam callbacks e atualização dos controles com runner síncrono, sem cobrir integralmente a execução real em thread secundária. |
| **Materiais / chapas** | **Serviço, persistência, API HTTP e integração Desktop implementados; validação funcional completa da interface não comprovada nesta consolidação.** `MaterialCatalog`, `MaterialCatalogPort`, `MaterialInput`, `MaterialRow`, `MaterialNotFoundException` e `MaterialInUseException` residem em Application; `MaterialCatalogAdapter` e o controller HTTP permanecem no Server. No Desktop, `MaterialController` utiliza `RemoteMaterialService` e `MaterialApiClient` para o catálogo. `GET /api/v1/materials` retorna materiais ordenados; `POST` cria e retorna status 201; `PUT` atualiza pelo caso de uso existente e retorna status 200; `DELETE /api/v1/materials/{id}` retorna 204, 404 para ID inexistente ou 409 quando o material possui referências. Testes MockMvc usam SQLite temporário e cobrem atualização, preservação de ID, persistência via GET, exclusão, validação, corpo JSON `null`, ID inexistente, referências em projeto e rascunho e integridade do banco. A exclusão mantém as verificações de referências e a transação do caso de uso. |
| **Ferragens** | **Implementado e testado no serviço/persistência e na API HTTP; validação funcional completa da interface não comprovada nesta consolidação.** `HardwareCatalog`, `HardwareCatalogPort`, `HardwareInput`, `HardwareRow`, `HardwareNotFoundException`, `HardwareInUseException` e `DeleteHardware` residem em Application; `HardwareCatalogAdapter`, `HardwareDeletionAdapter`, `HardwareController` e `HardwareMapper` permanecem no Server; o Desktop usa `RemoteHardwareService`. `GET /api/v1/hardwares`, `POST /api/v1/hardwares`, `PUT /api/v1/hardwares/{id}` e `DELETE /api/v1/hardwares/{id}` retornam, respectivamente, 200, 201, 200 e 204; IDs inexistentes retornam 404, dados inválidos 400 e referências em rascunhos 409. Testes MockMvc usam SQLite temporário e cobrem ordenação, persistência, atualização com preservação do ID, exclusão, validação, JSON `null`, IDs inexistentes, referência em rascunho e integridade do banco. Não há referência de ferragens em peças de projeto no modelo atual. |
| **Ambientes** | **Controlador migrado para HTTP.** `EnvironmentController` usa `RemoteEnvironmentService` para clientes e ambientes, sempre com IDs do Server. Kanban e Dashboard usam os serviços remotos correspondentes. `RemoteEnvironmentService` e `EnvironmentControllerHttpTest` cobrem a fachada, carregamento remoto, criação, substituição e falhas. |
| **Orçamentos e cálculos** | **Cálculo implementado e testado em escopo limitado; melhorias pontuais de UX/UI implementadas.** `PricingController` monta peças, seleciona projeto e insumos, mantém parâmetros e ferragens, atualiza o resumo e salva/restaura um rascunho ativo. Há proteções contra perda de peças parcialmente preenchidas e alterações pendentes de ferragens, distinção visual entre pendência, salvamento, sucesso e falha, proteção contra callbacks obsoletos e tratamento da confirmação de fechamento com falha e nova tentativa de salvamento. Os casos de uso `ProjectWorkpiece` e `EstimateDraft` residem em Application e são expostos ao Desktop por serviços HTTP remotos. A persistência desses dados é responsabilidade do Server; o Desktop não possui adapters JPA correspondentes. O rascunho persiste IDs de catálogo, não snapshots; ao restaurar, a interface usa os valores atuais dos catálogos. Testes JavaFX cobrem cenários específicos, não o fluxo completo. A API HTTP de `EstimateDraft` existe, mas o identificador global `active` não fornece isolamento por projeto ou usuário. Não existe histórico completo de orçamentos emitidos. |
| **Orçamento avulso — reformulação aprovada** | **Implementação disponível e testada em escopos específicos; validação funcional completa não comprovada nesta consolidação.** `StandaloneEstimate` possui agregado, persistência, APIs e tela próprios, sem `SalesProjectId`, `CustomerId` ou vínculo com `ProjectWorkpiece`. O fluxo prevê nome textual opcional, peças e ferragens próprias, salvamento explícito, recuperação de orçamentos válidos e PDF independente. A validade inicial é de 15 dias, pode ser escolhida por calendário e é inclusiva; a renovação depende do salvamento de alteração real. Os detalhes e limites constam da seção 7. |
| **Fitas de borda** | **Implementado e testado em cálculo, persistência e API HTTP, com cobertura limitada de UI.** `EdgeBandingCatalog`, `EdgeBandingCatalogPort`, `EdgeBandingInput`, `EdgeBandingRow`, `EdgeBandingNotFoundException` e `EdgeBandingInUseException` residem em Application; `EdgeBandingCatalogAdapter`, `EdgeBandingController` e `EdgeBandingMapper` permanecem no Server; `RemoteEdgeBandingService`, `PricingController` e `PricingWorkpiece` permanecem no Desktop. `GET`, `POST`, `PUT` e `DELETE /api/v1/edge-bandings` retornam, respectivamente, 200, 201, 200 e 204; IDs inexistentes retornam 404, dados inválidos 400 e referências em projeto/rascunho 409. Testes MockMvc usam SQLite temporário e cobrem ordenação, persistência, atualização com preservação do ID, exclusão, validação, JSON `null`, IDs inexistentes, referências em projeto e rascunho e integridade do banco. A quantidade linear decorre das arestas selecionadas, dimensões e quantidade da peça; o custo usa metros lineares e preço cadastrado. Isso não representa um plano de corte ou uma estimativa de sobras de fita. |
| **Pipeline de vendas** | **Implementado e testado no caso de uso/persistência e na API HTTP; Kanban e Dashboard usam HTTP.** `KanbanController` usa `CustomerService`, `RemoteEnvironmentService` e `RemoteSalesPipelineService` com IDs do Server; `DashboardController` usa `RemoteSalesPipelineService` para o pipeline. Não há fachada local de persistência de vendas no Desktop. A exportação do PDF recebe o projeto remoto já carregado e mantém a geração/arquivamento local. |
| **Proposal** | **Persistência inicial e API HTTP implementadas no Server; integração HTTP no Desktop implementada sem interface JavaFX.** O agregado com draft inicial pode ser criado, consultado por ID e listado por projeto via `/api/v1/proposals` e `/api/v1/sales-projects/{projectId}/proposals`. O Desktop possui DTOs, `ProposalApiClient`, `ProposalMapper` e `RemoteProposalService` para esses contratos. `ProposalVersion` existe no Core, mas persistência completa de versões, emissão e snapshots no fluxo de ponta a ponta, edição persistente do draft e exclusão permanecem fora do escopo. |
| **Peças de projeto** | **Implementado e testado no caso de uso/persistência e na API HTTP; exclusão HTTP não exposta intencionalmente.** `ProjectWorkpiece`, `ProjectWorkpiecePort`, `ProjectWorkpieceInput`, `ProjectWorkpieceRow` e `ProjectWorkpieceNotFoundException` residem em Application; `ProjectWorkpieceAdapter`, `ProjectWorkpieceController` e `ProjectWorkpieceMapper` permanecem no Server. A API expõe `GET /api/v1/project-workpieces`, `GET /api/v1/sales-projects/{projectId}/workpieces`, `POST /api/v1/project-workpieces` e `PUT /api/v1/project-workpieces/{id}`, com 200, 201 e 404 conforme aplicável. GET por projeto inexistente retorna lista vazia conforme o Application; erros de projeto, material, fita e peça inexistentes usam contratos 404 estruturados, e dados inválidos usam 400 com `validation.workpiece-invalid`. DELETE permanece fora da API porque o ciclo de vida do ID armazenado nos snapshots de estimativa ainda não foi definido e a V1 não possui FK para essa referência. Testes MockMvc com SQLite temporário cobrem listagem, criação com/sem fita, atualização com preservação de ID e relacionamentos, referências inexistentes, validações, JSON nulo/malformado, persistência, isolamento de outros registros e `PRAGMA foreign_key_check`. |
| **Propostas em PDF** | **Implementado e testado com cobertura limitada.** `ProposalPdfService` gera PDF de uma página com dados de cliente/projeto, etapa e valor informado no projeto; a geração recebe o projeto carregado por `RemoteSalesPipelineService`. Há testes de exportação e conteúdo em inglês e espanhol, além de teste integrado de exportação. O PDF usa o valor comercial do projeto; não calcula nem incorpora o resultado de `PricingEngine` ou o detalhamento do rascunho. |
| **Persistência** | **Migrada do Desktop para o Server.** A remoção da infraestrutura JPA/SQLite/Flyway do Desktop foi concluída. O Server possui o grafo JPA, Flyway, adapters e composição, validada com bancos temporários. Relacionamentos, foreign keys, rollback e bloqueios de exclusão são cobertos pelos testes do Server. Não há CRUD HTTP novo para móveis ou partes. A transferência de bancos reais e o tratamento de bancos sem histórico Flyway continuam pendentes. |

### Cálculo de consumo atualmente implementado

`PricingEngine` soma a área das peças por material, aplica o percentual de desperdício e arredonda o resultado para cima em chapas inteiras por material. O custo de chapas usa esse número multiplicado pelo preço cadastrado. O custo base soma chapas, fitas, ferragens e horas estimadas multiplicadas pela soma das taxas horária e de máquinas. O preço sugerido divide o custo base por `1 - margem/100`; a margem precisa ser não negativa e menor que 100%.

O consumo de chapas é **estimativa por área**, não otimização de corte: o código não posiciona peças em chapas nem verifica encaixe geométrico. Os testes cobrem exemplos desta regra de área, não resultados de nesting/corte.

## 5. Testes

As listas e contagens abaixo são registros históricos das validações executadas em datas anteriores. Não representam necessariamente a contagem atual da suíte, pois novas alterações e testes foram adicionados depois desses registros. O novo estado completo da suíte deve ser confirmado por uma execução atual antes de atualizar este documento novamente.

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
Suíte completa offline após a remoção da infraestrutura JPA/SQLite/Flyway do Desktop.

mvn -o -pl woodlogix-desktop -am '-Dtest=LocalServerLifecycleTest,AppLauncherTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
BUILD SUCCESS
Testes direcionados do lifecycle e encerramento, sem falhas ou erros.

mvn -o -Pwindows-distribution -pl woodlogix-desktop -am package
BUILD SUCCESS
Empacotamento offline aprovado no perfil `windows-distribution`; o app-image foi gerado em `woodlogix-desktop/target/distribution/WoodLogix`.

git diff --check
BUILD SUCCESS
Sem erros de whitespace após a implementação da distribuição Windows.

Validação técnica da distribuição Windows:
- o executável foi iniciado fora do IntelliJ e sem Maven;
- o Server iniciou em loopback;
- um Customer foi criado e consultado por HTTP;
- o registro foi confirmado no SQLite temporário;
- o mesmo banco temporário manteve o registro após reinicialização;
- o encerramento do processo liberou a porta temporária;
- um PDF válido foi gerado diretamente pelo PDFBox incluído no pacote.

A validação funcional manual confirmou o carregamento dos dados existentes, o CRUD de clientes, a persistência após fechar e reabrir o pacote, e a exportação de PDF pela interface. A validação técnica adicional confirmou o app-image fora do IntelliJ/Maven, o lifecycle embutido, o caminho HTTP → Server → SQLite e a liberação da porta após encerramento do processo.

Revisão final da migração:
- **White Box:** o Desktop está isolado de JPA/SQLite/Flyway/repositórios; Application permanece independente de Spring/JPA/JavaFX; o Server é o único proprietário da persistência.
- **Black Box:** os contratos HTTP dos recursos migrados, DTOs/JSON, validações, erros e códigos de status foram examinados e aprovados no escopo migrado.
- **Gray Box:** a integração Desktop → HTTP → Server → SQLite, o SQLite temporário, o isolamento do banco e o ciclo de vida embutido foram comprovados.
- **Funcional:** inicialização do pacote Windows, carregamento de dados existentes, CRUD de clientes, persistência após reinicialização e exportação de PDF pela interface foram validados.
```

Grupos existentes:

- `woodlogix-core/.../PricingEngineTest.java` — 7 testes de área, comprimento/custo de fita, agrupamento e arredondamento de chapas, desperdício, custo base, preço/margem e entradas inválidas.
- `woodlogix-application/.../DeleteHardwareTest.java` — verifica a ordem da exclusão, referências, ID inexistente e propagação de falhas sem Spring ou JPA.
- `woodlogix-application/.../HardwareCatalogTest.java` — verifica criação, validações, atualização, listagem e falhas do catálogo sem Spring ou JPA.
- `woodlogix-application/.../MaterialCatalogTest.java` — verifica validações, catálogo, exclusão, referências e falhas sem Spring ou JPA.
- `woodlogix-application/.../EdgeBandingCatalogTest.java` — verifica validações, CRUD, transações, ordem da exclusão, referências e propagação de falhas sem Spring ou JPA.
- `woodlogix-application/.../CustomerCatalogTest.java` — 6 testes: validação restrita ao nome, CRUD, busca, ordem da exclusão e notificação, propagação de falhas sem Spring ou JPA.
- `woodlogix-desktop/.../LocalServerLifecycleTest.java` — testa inicialização HTTP com SQLite temporário do Server, bind em loopback, operação real após o start, porta ocupada, encerramento, separação do banco legado e restauração da configuração HTTP.
- `woodlogix-desktop/.../AppLauncherTest.java` — verifica que o fechamento do lifecycle do Server ocorre mesmo quando o contexto Desktop falha ao fechar.
- `woodlogix-desktop/.../PricingControllerMaterialTest.java` — verifica cenários JavaFX de materiais e peças e restauração de valores atuais de materiais, fitas e ferragens, com serviços simulados; exige ambiente gráfico JavaFX.
- `woodlogix-desktop/.../Balcao01CompositionControllerTest.java` — cobre cenários pontuais do painel preliminar; os resultados históricos e seus limites estão registrados na seção 8.
- `woodlogix-desktop/.../ProposalPdfServiceTest.java` — 4 testes de conteúdo/exportação PDF e mensagens/currency em inglês e espanhol.
- `woodlogix-desktop/.../ConfigLoaderTest.java` — testa carregamento de overrides externos e defaults HTTP.
- `woodlogix-server/.../MaterialControllerIntegrationTest.java` — testa com MockMvc, Flyway e SQLite temporário a listagem, criação, atualização e exclusão: status/content-type, campos, ordenação, precisão decimal, persistência, preservação de ID, exclusão 204, relacionamentos de projeto e rascunho bloqueados com 409, preço zero, campos inválidos, corpo JSON `null` e ID inexistente com `ApiErrorResponse`; confirma o caminho do banco de teste e a integridade referencial após bloqueios.
- `woodlogix-server/.../WoodLogixServerApplicationTest.java` — inicia o contexto com `RANDOM_PORT`, valida migração SQLite, rejeita caminho ausente e rejeita banco não vazio sem histórico Flyway.
- `woodlogix-server/.../TransportDtoJsonTest.java` e `woodlogix-desktop/.../TransportDtoJsonTest.java` — validam serialização/desserialização dos contratos DTO contra fixtures JSON equivalentes, incluindo valores decimais, enums, nulos e coleções; o Desktop verifica também campos extras.
- `woodlogix-server/.../ApiMapperTest.java` e `woodlogix-desktop/.../ApiMapperTest.java` — exercitam as implementações geradas pelo MapStruct sem inicializar Spring nem usar `Mappers.getMapper`; verificam conversões de tipos, `BigDecimal`, nulos, coleções, pipeline completo/ordenado e rascunho ausente.

**Lacunas de teste:** a cobertura JavaFX inclui cenários pontuais de materiais, peças, fechamento e painel do Balcão 01, mas não cobre integralmente a navegação, arrastar e soltar, atualização visual do resumo ou todas as situações de fechamento com alterações pendentes. Esses testes não substituem a validação funcional e visual pelo usuário; a do painel do Balcão 01 permanece pendente. Os testes do motor não validam aproveitamento real de chapas, ampla precisão monetária, regras de marcenaria de um móvel completo ou arredondamentos em vários cenários de produção. A exportação PDF não tem cobertura de paginação ou de integração com os valores calculados do orçamento.

## 6. Limitações e riscos técnicos

### Encerramento da etapa de APIs HTTP dos recursos Application

A etapa de APIs HTTP dos recursos Application existentes está encerrada. Foram concluídas e testadas as APIs de **Materials**, **EdgeBanding**, **Hardware**, **Customer**, **Environment**, **SalesPipeline** e **ProjectWorkpiece**. Não existem outros recursos com casos de uso em Application prontos aguardando apenas a criação de um controller HTTP.

`EstimateDraft` utiliza o identificador global `"active"` e ainda não possui isolamento entre usuários ou projetos, nem controle seguro de concorrência. Isso não oferece suporte seguro aos cenários futuros de usuários independentes na mesma instalação ou de colaboração simultânea no mesmo orçamento. A solução deverá ser projetada futuramente em conjunto com a evolução de `Proposal` e `ProposalVersion`, ou por meio de um modelo explícito de rascunhos independentes. `FurnitureItem` e `FurniturePart` permanecem como infraestrutura de persistência e não constituem recursos Application prontos para exposição REST.

O agregado `Proposal`, `ProposalVersion` e o rascunho inicial estão definidos no Core; o cálculo comercial existe no Core e é utilizado pela Application. A persistência inicial usa a V2 do SQLite e a API HTTP expõe criação, consulta por ID e listagem por projeto, não o cálculo. O Desktop possui a integração HTTP de transporte para esses contratos, sem tela JavaFX associada. Persistência completa de versões, emissão e snapshots no fluxo de ponta a ponta permanecem fora do escopo implementado.

- **Precisão financeira:** entidades e DTOs de persistência usam `BigDecimal`, mas modelos usados por `PricingEngine` usam `double`. `PricingController` converte dimensões e preços persistidos de `BigDecimal` para `double` antes do cálculo. Para valores monetários, essa representação binária pode introduzir diferenças de precisão; os sete testes atuais usam tolerância numérica em exemplos simples e não estabelecem uma política abrangente de precisão/arredondamento.
- **Consumo de chapas:** o cálculo por área não considera geometria, rotação, orientação/veio, espessura do corte, margens ou reaproveitamento de retalhos. O valor não deve ser interpretado como plano de corte ou garantia de quantidade de compra.
- **Escopo do orçamento:** o sistema persiste um rascunho ativo e peças vinculadas a projetos, mas não um histórico de orçamentos emitidos. A proposta PDF exporta o valor comercial salvo no projeto, não o preço sugerido atualizado pelo cálculo do rascunho.
- **Materiais e fitas de borda em peças:** o schema armazena apenas o ID do material e da fita (`edge_banding_id`), não um snapshot histórico de seus valores. As peças exibidas mantêm os valores carregados em memória; após restaurar ou recarregar, são usados os valores atuais do catálogo.
- **Validações:** há validações nos modelos, records, serviços, entidades e na interface, mas elas não são uniformes em todos os caminhos. Os testes cobrem casos concretos; não demonstram uma auditoria completa de todas as combinações/limites.
- **Integridade e evolução do banco:** a V1 do Flyway cria FKs físicas no banco do Server. O Server verifica referências de peças, móveis e projetos; exclusões de clientes e ambientes são tratadas pelos casos de uso e por testes de integração. Bancos anteriores sem histórico Flyway não são migrados automaticamente e exigem um plano específico de backup, diagnóstico e migração. Hibernate `validate` não substitui a verificação de FKs físicas.
- **Tratamento de erros:** `UiTaskRunner` registra falhas de operações assíncronas e apresenta mensagem localizada com detalhes técnicos expansíveis. Há testes de erros em cenários específicos, incluindo o painel do Balcão 01 (seção 8), mas a experiência de erro não tem cobertura integral, e operações/exportação não foram verificadas em todas as falhas de sistema de arquivos ou banco.
- **Experiência do usuário:** as telas atuais carregam e a navegação foi verificada, inclusive em janela reduzida, mas a automação não valida acessibilidade, escala de tela, todos os tamanhos, estados de falha nem fluxos completos. `KanbanControllerHttpTest` cobre carregamento remoto, criação, movimentação, exportação do PDF e falha de carregamento usando runner síncrono; não cobre a execução real em thread secundária nem o gesto completo de drag-and-drop.
- **Dados legados de móveis:** o Server mantém a persistência JPA necessária às referências de ambientes e integridade; não há fluxo HTTP ou tela Desktop correspondente para CRUD de móveis/partes.

## 7. Decisões de produto

As decisões de produto e a direção arquitetural aprovada são:

- Manter a experiência **desktop** e a operação individual offline com o Server embutido.
- Priorizar necessidades de **pequenas marcenarias**.
- Favorecer simplicidade e facilidade de uso, evitando complexidade arquitetural ou funcionalidades sem necessidade confirmada.
- Priorizar melhorias que reduzam custo, desperdício e tempo administrativo, preservando transparência sobre estimativas e limites dos cálculos.
- Preservar as melhorias pontuais de UX/UI implementadas e as validações já registradas em seus respectivos escopos. A confirmação visual e funcional pendente não é substituída pelos testes técnicos.
- Manter o modo **individual/offline** com SQLite local como foco atual. Não está prevista nesta etapa a migração para PostgreSQL nem a implementação do modo compartilhado.
- Evoluir para o modo compartilhado somente após estabilizar e validar o modo individual.
- Não tratar a migração individual → compartilhada como substituição direta do modo atual: ela será planejada como iniciativa futura e separada.

### Reformulação aprovada do Orçamento avulso

A reformulação do Orçamento avulso foi **aprovada e implementada no escopo definido**, com testes técnicos em escopos específicos. Esta consolidação não comprova validação funcional completa pelo usuário. O ciclo avulso é isolado em um agregado independente `StandaloneEstimate`, no Core, coordenado por um caso de uso próprio na Application e persistido por entidades, repositories e adapters próprios no Server. O Desktop oferece uma tela própria consumindo as APIs remotas, enquanto `EstimateDraft` e `/active-draft` permanecem destinados exclusivamente ao orçamento vinculado a projeto.

Um `StandaloneEstimate` deverá possuir:

- identidade própria;
- nome textual opcional do cliente;
- parâmetros de cálculo;
- peças próprias;
- ferragens próprias;
- data de validade;
- dados necessários à recuperação, alteração e exclusão.

Não possuirá `SalesProjectId`, `CustomerId` nem referência a `ProjectWorkpiece`. O nome do cliente será apenas texto identificativo e não criará nem modificará uma entidade `Customer`. `Proposal` não será usado como substituto do rascunho avulso.

O usuário poderá:

- criar um orçamento avulso sem cadastrar cliente ou criar `SalesProject`;
- informar opcionalmente o nome do cliente;
- adicionar, editar e remover peças e ferragens do orçamento avulso;
- salvar explicitamente o estado completo do orçamento;
- consultar e recuperar somente orçamentos avulsos ainda válidos;
- escolher a data de validade por calendário;
- gerar PDF independentemente da permanência do orçamento no banco.

A validade inicial é de 15 dias e baseada em uma data (`LocalDate`). O usuário pode escolher outra data. A data de validade é inclusiva: o orçamento permanece recuperável durante todo o dia indicado e passa a ser considerado expirado somente depois dele. O Desktop não agenda exclusões; a recuperação normal e as operações de atualização continuam rejeitando registros expirados no Server.

Ao recuperar um orçamento para modificação, a interface deverá sugerir hoje +15 dias. O usuário poderá escolher outra data. A validade sugerida ou escolhida só será persistida após uma alteração real ser salva. Abrir ou recuperar o orçamento, desfazer uma alteração ou executar um autosave sem alteração não renova a validade.

A persistência e a API possuem responsabilidades próprias: o Server mantém entidades JPA, repositórios, adapters e endpoints para criação, listagem, recuperação, atualização e exclusão. O Desktop envia o estado completo somente por operações explícitas de salvamento por HTTP. O fluxo `/active-draft` permanece integralmente preservado para o orçamento vinculado a projeto.

A migration V3 não migrará o orçamento avulso legado. Ela identificará `project_estimates.id = "active"` e `project_id IS NULL`, descartará o cabeçalho e todas as peças e ferragens associados a esse registro e não criará `StandaloneEstimate` para esses dados. O projeto ainda está em desenvolvimento local, não está em produção e não possui dados de usuários externos que precisem ser preservados. A recriação controlada e autorizada do banco local continua possível.

O `EstimateDraft` com `project_id IS NOT NULL` será preservado integralmente. A migration não alterará seus dados, peças, ferragens, referências de catálogo ou comportamento. Esta reformulação não reabre nem modifica as proteções já validadas de troca de projeto, restauração após falha e autosave.

O PDF avulso será gerado por um `StandaloneEstimatePdfService` próprio no Desktop. A implementação deverá reutilizar PDFBox, `Locale`, `ResourceBundle`, helpers de escrita e a infraestrutura assíncrona existente quando adequada. O PDF será gerado a partir de um retrato dos dados atuais e não armazenará o caminho do arquivo no banco. A exclusão, expiração ou alteração posterior do orçamento não poderá apagar um PDF já salvo pelo usuário.

A solução técnica deverá ser simples e proporcional ao funcionamento local atual. Não serão incluídos nesta reformulação grants persistentes, tokens de edição, takeover de sessão, fingerprints, recibos idempotentes ou mecanismos de concorrência distribuída. Duas instâncias do Desktop continuarão protegidas apenas pelos mecanismos mínimos necessários ao estado atual e não devem ser tratadas como colaboração ou sincronização.

O planejamento técnico definiu o formato dos contratos, persistência, validade, interação do calendário e testes. Permanecem fora desta etapa:

- agendamento de exclusão automática de orçamentos expirados;
- alterações futuras em autenticação, sincronização, modo compartilhado ou ERP.

### Situação atual — UX/UI

As melhorias pontuais implementadas tecnicamente incluem:

- tema visual global claro;
- padronização de estados vazios, feedbacks, diálogos e validações;
- melhorias nas telas de Clientes e Ambientes;
- correções de navegação, atualização de dados e carregamentos duplicados;
- proteção contra perda de alterações não salvas no formulário de Orçamento;
- indicador visual de pendência, salvamento em andamento, sucesso e falha no rascunho;
- proteção contra callbacks desatualizados e manutenção de mensagens funcionais separadas do estado do rascunho;
- proteção do fechamento da janela durante falhas e nova tentativa de salvamento.

Partes dessas melhorias já foram examinadas por testes automatizados e por validação técnica, mas a validação visual e funcional pelo usuário ainda precisa ser registrada explicitamente.

O indicador de salvamento do rascunho e seus estados associados não são considerados validados visualmente até que o usuário confirme essa validação.

As demais melhorias pontuais também precisam de validação funcional no escopo pertinente antes de serem consideradas plenamente validadas na experiência real.

Essas melhorias encerraram sua etapa pontual de implementação e revisão técnica. A avaliação futura da experiência deve acompanhar a jornada priorizada do Balcão 01; uma auditoria geral não é pré-requisito para o diagnóstico direcionado.

## 8. Próximas etapas propostas

A prioridade atual é o diagnóstico direcionado do Balcão 01 descrito na seção 1: identificar como transformar sua definição técnica em móvel cadastrável e reutilizável e integrá-lo ao orçamento, considerando o caminho sem cadastro prévio e o cálculo compartilhado, preservando as decisões aprovadas e sem antecipar regras. A direção arquitetural da seção 3 foi aprovada. Os planos e sugestões históricos abaixo preservam contexto e possibilidades, mas não impõem uma auditoria geral anterior nem aprovam novas funcionalidades.

### Planejamento das próximas fases

As fases a seguir registram um planejamento anterior. A ordem atual é determinada pela prioridade do Balcão 01; avaliações de UX/UI devem ser proporcionais à jornada trabalhada e às evidências disponíveis.

#### Planejamento anterior — UX/UI

1. Executar uma auditoria geral somente leitura de todas as telas e seus fluxos de utilização.
2. Avaliar organização do menu, arquitetura da informação, navegação, clareza de ações, campos, botões e mensagens.
3. Avaliar hierarquia visual, consistência dos componentes, redução de etapas e complexidade.
4. Avaliar feedback, validações, prevenção de erros e preservação de contexto entre telas.
5. Verificar ações que exigem abandonar o Orçamento e identificar como selecionar ou cadastrar rapidamente clientes, ambientes, materiais e ferragens sem sair do fluxo.
6. Avaliar a jornada completa e habitual de uma pequena marcenaria.
7. Identificar problemas funcionais que prejudiquem a experiência.
8. Produzir um backlog priorizado por impacto e esforço.
9. Implementar melhorias individualmente, com revisão técnica e validação visual e funcional no IntelliJ.

Essa fase poderá corrigir problemas funcionais bloqueantes que sejam confirmados durante a auditoria e que comprometam a experiência atual.

#### Registro técnico e planejamento anterior — evolução funcional

- Implementada no `woodlogix-core` a primeira estrutura de domínio puro para móveis: `FurnitureTemplate`, `FurnitureTemplateVersion`, `FurnitureConfiguration`, `ResolvedFurnitureConfiguration`, `FurnitureRuleSet` e o resolvedor preliminar `Balcao01FurnitureRuleSet`. A resolução reutiliza `Workpiece` e `HardwareUsage`, registra a versão das regras e dados técnicos pendentes e mantém o resultado não liberado para fabricação. Essa etapa inicial não criou persistência, API ou interface; as etapas posteriores de API e painel de consulta são registradas abaixo. O resolvedor preliminar do Balcão 01 gera laterais esquerda/direita de 800 × 550 mm, deriva tampo/base de 1164 × 550 mm pela largura externa menos duas espessuras de MDF18 branco, gera uma prateleira fixa centralizada provisoriamente em profundidade externa de 550 mm e representa o fundo MDF6 nominalmente em 1164 × 764 mm. A posição vertical da prateleira é estruturada por `FixedShelfPosition` com face inferior 373 mm, face superior 391 mm e centro 382 mm. Ranhuras 6,5 × 8 mm com recuo 15 mm são registradas preliminarmente para lateral esquerda, lateral direita, tampo e base; cantos, folgas e profundidade útil da prateleira permanecem pendentes. MDF6 não é criado artificialmente: sem material informado, não existe peça de fundo para custo e a pendência técnica é explicitada.
- Preços por chapa iguais a zero foram definidos como preço não informado: novos cadastros e atualizações exigem preço positivo, materiais antigos com zero continuam carregáveis sem migração e `PricingEngine` bloqueia custos totais aparentando estar concluídos. Os resumos Desktop e o PDF avulso devem indicar custo pendente em vez de apresentar zero como custo conhecido.
- A geometria preliminar dos quatro pés do Balcão 01 e seus blocos internos de reforço foi adicionada ao domínio: pés 50 × 50 × 100 mm com recuo de 50 mm e blocos 82 × 50 × 36 mm apoiados na face superior da base e encostados nas laterais. Foi formalizada a convenção longitudinal Y em que Y=0 representa a face frontal externa, Y=550 mm representa a face traseira externa e Y cresce da frente para trás; o recuo da ranhura de 15 mm é medido a partir da face traseira até sua borda mais próxima, com ranhura nominal de 6,5 mm. Essa convenção produz nominalmente 28,5 mm entre a borda frontal da ranhura traseira e os blocos traseiros, mas a folga não está fisicamente validada. Fixadores, pré-furos, adesivo, espécie/umidade da madeira, interferência de ferragens inferiores e teste físico permanecem pendentes; a resolução não libera fabricação nem declara capacidade de carga.
- A geometria preliminar das duas portas frontais sobrepostas (overlay) do Balcão 01 foi adicionada ao Core: portas esquerda/direita identificadas, MDF18 branco reutilizado, dimensão nominal de 597 × 796 mm e espessura nominal de 18 mm, com folgas de 2 mm nas extremidades externas, superior e inferior e 2 mm entre portas. O Core registra os dados técnicos confirmados da combinação: Blum 71B3550 com BLUMOTION integrado, 110°, braço reto e fixação por parafusos, caneco 35 × 13 mm, e placa Blum 173L6100 cruzada CLIP com espaçamento 0 mm, altura física 8,5 mm, H nominal 0 mm e limites de ajuste vertical -3 mm a +3 mm. O modelo também registra ajuste lateral ±2 mm e ajuste de profundidade +3/-2 mm. FD 11 mm, B 5 mm e OL = 11 + 5 - 0 = 16 mm. Na tabela Blum da página 10, para MDF 18 mm com B 5 mm, H 0 mm e OL 16 mm, a folga mínima de referência é 0,8 mm; para ajuste lateral adicional de +2 mm, a tabela acrescenta 0,4 mm, resultando em 1,2 mm. Altura física da placa e altura nominal H são mantidas separadas, assim como os limites de ajuste. A representação no Core não significa aprovação integral de toda compatibilidade documental ou de montagem; a revisão do TB e do raio da frente aplicáveis, bem como dos furos e da interferência inferior, continua pendente. Três unidades por porta continuam como hipótese; peso real, quantidade definitiva, distribuição vertical e liberação de furos permanecem pendentes. Nenhuma posição de furação é criada e o modelo não libera fabricação. O gate global combina aprovação da versão, ausência de pendências, resultado favorável e requisitos internos das portas/dobradiças; pendências ou estados internos pendentes prevalecem sobre qualquer boolean favorável.
- A composição comercial preliminar do móvel é calculada no Core a partir de `ResolvedFurnitureConfiguration`, incluindo peças calculadas, portas estimadas, dados técnicos pendentes, chapas e volumes nominais de componentes sólidos com preço pendente. `FurnitureCommercialCompositionService` na Application a disponibiliza como resultado transitório, retornando diretamente a composição Core; não converte linhas em itens de proposta, não persiste o resultado e não altera o gate de fabricação. `Balcao01FurnitureCompositionUseCase` busca MDF18 obrigatório e MDF6 opcional via `MaterialCatalogPort`, resolve com a identidade canônica e devolve juntos `ResolvedFurnitureConfiguration` e `FurnitureCommercialComposition`; o adapter Server implementa a consulta individual usando o repositório existente. O endpoint `POST /api/v1/furniture/balcao-01/commercial-composition` recebe somente IDs de MDF18 obrigatório e MDF6 opcional e retorna DTOs próprios com contexto resolvido, geometrias e composição transitória; propriedades desconhecidas são rejeitadas. Os subtotais de chapas e a estimativa conjunta não são preço final; custos pendentes não são precificados. Testes HTTP verificam o contrato, erros e preservação dos dados. O fluxo de propostas e a aprovação de fabricação não foram alterados.
- O Desktop possui `Balcao01CommercialCompositionApiClient`, registrado em `ApiClientConfiguration`, e DTOs próprios de request, resposta e geometria que preservam o contrato HTTP, inclusive volumes inteiros em strings. Os testes cobrem serialização, resposta completa, erros HTTP, transporte e JSON inválido, além de integração com o Server embutido e SQLite temporário.
- O painel independente de composição preliminar do Balcão 01 na tela de orçamento seleciona MDF18 obrigatório e MDF6 opcional e consulta o Server por HTTP fora da thread JavaFX. Apresenta geometria, linhas, ferragens, sólidos, volumes, subtotais parciais, pendências e premissas, sem alterar ou persistir o orçamento manual. Estados de carregamento e erros são localizados; gerações invalidam respostas e falhas obsoletas após mudança de material, atualização dos cadastros ou saída da tela. Os testes direcionados verificam seleção, apresentação, erros, concorrência, navegação e isolamento; a suíte offline executou 151 testes Core, 90 Application, 131 Server e 210 Desktop, sem falhas ou testes ignorados. A composição permanece preliminar, sem aprovação de fabricação ou preço final; a validação visual e funcional pelo usuário continua pendente.
- A apresentação geométrica do painel inclui seções recolhíveis para posição da prateleira, fundo e canal, pés e blocos com seus conjuntos, portas e preparação das dobradiças, preservando precisão e estados retornados. O resumo distingue aprovação da versão, liberação para fabricação e incompletude, sem inventar estado comercial global. Os testes direcionados do painel executaram 9 casos; a suíte offline executou 151 testes Core, 90 Application, 131 Server e 211 Desktop, sem falhas ou testes ignorados. A validação visual e funcional manual permanece pendente.
- A identidade e configuração de referência do Balcão 01 são definições imutáveis reutilizáveis no Core: template `template-balcao-01` (`BALCAO-01`, “Balcão 01”), versão preliminar `template-balcao-01-v1` (`1-preliminary`), associada a `BALCAO-01-PREVIEW-1` e sem aprovação de fabricação, e configuração externa 1200 × 550 × 900 mm, com corpo de 800 mm, pés de 100 mm, duas portas, uma prateleira fixa e fundo de 6 mm. O caso de uso Application utiliza essa configuração diretamente, sem recebê-la do cliente. Não foi criado catálogo persistido; a definição não altera a resolução nem libera fabricação.
- Planejar e implementar um Catálogo de Produtos com modelos reutilizáveis de mesas, cadeiras, armários, estantes e demais produtos definidos futuramente.
- Planejar dimensões padrão e dimensões configuráveis.
- Representar componentes e peças que compõem cada produto.
- Associar materiais, espessuras, fitas de borda, ferragens e operações de fabricação.
- Planejar recalculo de peças, materiais e custos conforme as dimensões configuradas.
- Permitir criar orçamentos a partir de modelos do catálogo.
- Preservar o modelo original quando um produto for personalizado dentro de um orçamento.
- Garantir que alterações posteriores no catálogo não modifiquem orçamentos já criados.
- Antes da implementação, analisar o domínio, a arquitetura atual e a reutilização dos cálculos existentes.
- Evoluir cálculos e funcionalidades comerciais identificadas pela auditoria.
- Avaliar relatórios e outras necessidades funcionais priorizadas.

A evolução de modelos reutilizáveis começa pelo diagnóstico do Balcão 01, sem antecipar um catálogo genérico ou outros móveis. A direção de produto é distinta dos cadastros existentes de materiais, fitas de borda e ferragens; o formato técnico, os dados armazenados e a sequência de implementação dependem do diagnóstico e das decisões pertinentes.

#### Fase 3 — Integração

- Solicitação do cliente.
- Seleção ou configuração do produto.
- Orçamento e cálculo de custos.
- Formação do preço e proposta.
- Venda.
- Produção.
- Garantir continuidade de contexto entre clientes, ambientes, materiais, catálogo, orçamentos, pipeline e propostas.

#### Fase 4 — Evolução futura

- Avaliar suporte a múltiplos usuários em cenários distintos.
- Avaliar compartilhamento e colaboração em orçamentos.
- Avaliar segurança e controle de acesso.
- Avaliar persistência e concorrência para o modo compartilhado.
- Avaliar aplicação Android e distribuição.
- Avaliar desempenho, confiabilidade e manutenção.

##### Cenário A — Usuários independentes na mesma instalação

- Várias pessoas utilizam a mesma instalação compartilhada.
- Cada pessoa trabalha em seus próprios orçamentos.
- Será necessário identificar usuários e controlar acesso e propriedade dos dados.
- Um usuário não poderá sobrescrever ou acessar indevidamente rascunhos de outro usuário.

##### Cenário B — Colaboração no mesmo orçamento

- Duas ou mais pessoas podem trabalhar no mesmo orçamento.
- Será necessário definir permissões, edição simultânea e tratamento de conflitos.
- Sobrescritas silenciosas e perda de alterações deverão ser impedidas.
- Deverão ser avaliados histórico e versionamento.
- O cenário exigirá decisões adicionais de domínio, persistência e interface.

O planejamento futuro deverá considerar identidade e autenticação, permissões e responsabilidades, propriedade e compartilhamento, isolamento de rascunhos por usuário e orçamento, concorrência, prevenção de sobrescritas, histórico e versionamento e experiência visual de colaboração.

O `EstimateDraft` atual utiliza o identificador global fixo `ACTIVE_DRAFT_ID = "active"`. O modelo atual não possui isolamento por usuário ou projeto, nem controle de concorrência, portanto não oferece suporte seguro aos cenários acima.

Não está prevista a implementação de autenticação, compartilhamento ou colaboração nesta etapa. A solução deverá ser projetada futuramente em conjunto com a evolução do domínio de `Proposal` e `ProposalVersion`, ou por meio de um modelo explícito de rascunhos independentes. A decisão atual continua sendo validar e estabilizar primeiro o modo individual.

##### Migração futura entre os modos

A migração de uma instalação individual/offline para o modo compartilhado será uma iniciativa futura e separada. Quando aprovada, deverá contemplar:

1. Exportação dos dados da instalação individual de origem.
2. Preparação e importação dos dados no destino compartilhado.
3. Validação da integridade e consistência dos dados importados.
4. Verificação do funcionamento no ambiente compartilhado.
5. Desativação operacional da origem somente após a migração ser validada.

Essa migração não está implementada nesta etapa e não antecede a estabilização do modo individual. PostgreSQL não é adotado nem migrado nesta fase.

### Backlog único

Manter um backlog organizado em categorias únicas e priorizáveis:

- Melhorias UX/UI.
- Correções funcionais.
- Novas funcionalidades.
- Evoluções técnicas.

### Pendências separadas do encerramento arquitetural

1. Definir e validar o tratamento/migração segura de bancos SQLite legados que não possuam histórico Flyway.
2. Ampliar a cobertura de testes JavaFX e dos fluxos assíncronos de orçamento, rascunho, salvamento, restauração e falhas.
3. Concluir no futuro os fluxos comerciais completos de Proposal, incluindo emissão e histórico de versões.
4. Definir e testar uma política mais ampla de precisão e arredondamento financeiro.
5. Preservar explicitamente como limitações conhecidas a estimativa por área e o uso do valor comercial persistido no PDF até que o escopo comercial seja ampliado.
6. Avaliar oportunamente o agendamento de exclusão de orçamentos avulsos expirados, fora da etapa implementada. A reforma com `StandaloneEstimate`, persistência própria, APIs, tela JavaFX, validade em calendário e PDF independente já está implementada; a migration V3 prevê descartar o legado avulso `active` com `project_id IS NULL` e preservar o rascunho vinculado quando aplicada. Nenhuma aplicação em banco existente é comprovada por este registro.

| Prioridade | Objetivo | Motivo | Critério de aceitação |
|---|---|---|---|
| **P1 — implementação concluída no escopo** | Manter a reformulação do Orçamento avulso com `StandaloneEstimate`. | O ciclo avulso está separado do rascunho global vinculado e precisa preservar compatibilidade com os fluxos existentes. | A criação, edição, recuperação, exclusão, validade inclusiva, renovação somente por conteúdo real, IDs de linha, PDF independente e testes Desktop estão implementados. O agendamento de limpeza de expirados permanece fora desta etapa. |
| **P1** | Definir e testar precisão e arredondamento dos valores calculados. | O motor calcula com `double` enquanto valores persistidos são `BigDecimal`; os testes atuais não cobrem escalas e limites financeiros de forma ampla. | Registrar a política de precisão com exemplos aprovados pelo produto; adicionar testes para conversão, acumulação, margem e apresentação sem alterar silenciosamente valores já persistidos. |
| **P1 — implementação pontual concluída** | Consolidar e ampliar a cobertura dos principais fluxos de orçamento e rascunho na UI. | Os testes pontuais já verificam proteção de edição, ferragens, estados de salvamento, callbacks obsoletos e fechamento com falha. Essa cobertura não representa validação integral de todos os fluxos JavaFX, nem confirmação visual pelo usuário. | Definir e executar verificações técnicas e validação visual/funcional no escopo pertinente antes de considerar o fluxo integralmente concluído. |
| **P1** | Tornar explícita a relação entre orçamento calculado e proposta comercial. | Hoje o rascunho e o valor comercial do projeto são dados distintos; o PDF não exporta o resultado calculado. | Definir com o produto o fluxo esperado; testes confirmam que o documento usa os valores e o estado persistidos esperados, ou documentar explicitamente que são independentes. |
| **P2** | Especificar requisitos para uma eventual otimização de corte antes de implementá-la. | A contagem atual é por área e não modela encaixe; não há regra de produção suficiente no código para inferir um algoritmo correto. | Aprovar premissas operacionais da oficina e casos de referência mensuráveis antes de implementar; sem premissas confirmadas, manter a funcionalidade identificada como estimativa por área. |
| **P2** | Decidir o destino do domínio legado de móveis e partes. | Persistência existe e é testada, mas não há serviço/tela de cadastro correspondente encontrado. | Registrar decisão de produto: manter explicitamente como legado/futuro ou definir escopo e critérios de aceitação para um fluxo completo, sem tratar a entidade como funcionalidade disponível. |

## 9. Histórico

- **PR #1 — “feat: enhance UI components and improve layout for better user experience”** foi integrada à `main` no commit `d639fcd`. A referência atual deste documento está na branch indicada no início.
- A integração alterou a navegação, o Dashboard, Clientes, Ambientes, Catálogo, Kanban e Orçamentação, incluindo FXML, CSS, controladores e mensagens localizadas.
- A existência da PR integrada e os testes de build não significam que todos os fluxos de UI foram validados. A suíte automatizada tem cobertura concentrada em domínio, serviços/persistência e PDF; continuam pendentes os testes de interação descritos acima.
