# Instruções do Copilot — WoodLogix

## Arquitetura do projeto
- Use Java 17 e respeite a estrutura multi-módulo Maven.
- `woodlogix-core` contém modelos e regras de domínio puras, sem dependência de Spring, JPA, JavaFX ou persistência.
- `woodlogix-application` contém casos de uso e portas e depende somente de `woodlogix-core`.
- `woodlogix-server` é o proprietário exclusivo da persistência JPA, SQLite e Flyway, além de DTOs, mapeadores, adapters e controllers HTTP.
- `woodlogix-desktop` é a aplicação JavaFX. Ela não possui JPA, repositórios, entidades persistentes, SQLite ou Flyway próprios e consome o Server por HTTP.
- `WoodLogixDesktopLauncher` é o ponto de entrada Java com `main`; `AppLauncher` controla o ciclo de vida JavaFX.
- `LocalServerLifecycle` inicia o Server Spring embutido em loopback na mesma JVM do Desktop e encerra o Server junto com o Desktop.
- Use Spring Boot 3.5.16, JavaFX 17, Lombok e as versões já configuradas nos POMs.
- Preserve os limites entre módulos e não mova persistência ou regras de domínio entre módulos para contornar uma dependência.

## Fronteiras e responsabilidades
- Controllers JavaFX coordenam apresentação e eventos.
- Serviços e clientes HTTP do Desktop implementam a integração com o Server.
- Controllers HTTP, DTOs, mapeadores e adapters pertencem ao Server.
- Casos de uso pertencem a `woodlogix-application`; persistência e composição técnica pertencem a `woodlogix-server`.
- DTOs do Desktop e do Server são contratos separados e devem preservar os padrões de JSON já existentes.
- Não use SQL manual, JDBC direto ou repositórios JPA no Desktop.
- Não introduza PostgreSQL, autenticação multiusuário, modo compartilhado ou sincronização: não fazem parte do escopo atual.

## Como trabalhar
- Consulte `PRODUCT_VISION.md`, `PRODUCT_WORKFLOWS.md`, `DEVELOPMENT_GUARDRAILS.md` e `PROJECT_STATUS.md` para orientar o trabalho pertinente.
- Entenda o código existente, `PROJECT_STATUS.md` e os testes relacionados antes de propor mudanças.
- Procure helpers, serviços, mappers, DTOs e padrões já utilizados antes de criar novos componentes.
- Preserve arquitetura, contratos HTTP, comportamento existente e convenções do projeto.
- Prefira a solução mais simples que resolva o problema observado.
- Evite duplicação e abstrações prematuras.
- Não crie novas camadas ou padrões sem uma necessidade concreta demonstrada.
- Altere somente o escopo necessário à tarefa.
- Não implemente funcionalidades futuras ou refatorações não solicitadas.
- Escreva ou ajuste testes para o comportamento alterado.
- Execute o menor teste Maven que cobre a mudança e prefira execução offline quando as dependências estiverem disponíveis.

## Persistência e dados
- SQLite é usado pelo Server em modo local/offline.
- Configure banco, dialeto e migrações externamente seguindo `LocalServerLifecycle`, `ConfigLoader` e a configuração do Server.
- Testes de persistência JPA devem usar bancos SQLite temporários, nunca o banco local do usuário.
- Preserve chaves estrangeiras, integridade referencial e precisão monetária com `BigDecimal`.
- Atualizações e exclusões devem validar a existência do registro e preservar referências relacionadas.
- Propague erros de persistência explicitamente; não devolva sucesso fictício.
- Não realize I/O ou consultas ao banco na JavaFX Application Thread. Use `Task`/`Service` e atualize a interface na thread JavaFX.

## Segurança operacional e controle de alterações

### Proteção de dados
- Nunca apague, substitua, recrie ou sobrescreva bancos de dados existentes sem autorização expressa do usuário.
- Não execute operações destrutivas em arquivos, diretórios ou dados persistentes sem autorização.
- Não presuma que um banco pode ser descartado apenas porque o projeto está em desenvolvimento.
- Prefira bancos temporários e isolados para testes e validações.

### Migrações Flyway
- Não edite migrações Flyway que já tenham sido aplicadas.
- Faça alterações de esquema por novas migrações versionadas.
- Preserve o histórico e os checksums das migrações existentes.
- Não execute baseline, repair, clean ou operações semelhantes em bancos existentes sem autorização expressa.

### Git
- Não realize commit ou push sem solicitação explícita do usuário.
- Não reescreva histórico compartilhado nem execute operações destrutivas de Git sem autorização.
- Preserve alterações locais que não façam parte da tarefa solicitada.

## Logging, UI e segurança
- Use SLF4J com contexto suficiente e stack trace para erros técnicos, sem dados pessoais ou credenciais.
- Apresente mensagens de erro amigáveis e localizadas na UI; disponibilize detalhes técnicos selecionáveis sem expor exceções brutas como mensagem principal.
- Centralize textos da interface em `ResourceBundle` em `woodlogix-desktop/src/main/resources/com/woodlogix/desktop/i18n`.
- Mantenha nomes de classes, métodos, campos, parâmetros, variáveis, enums e testes em inglês. Preserve textos de interface em português ou nos bundles configurados.
- Não registre dados pessoais, tokens, senhas ou outros dados sensíveis.

## Modelos e Lombok
- Lombok é o padrão preferencial sempre que reduzir boilerplate de forma tecnicamente adequada em qualquer módulo Java do WoodLogix.
- Avalie Lombok em novas classes e refatorações. Use `@Getter`, `@Setter`, `@RequiredArgsConstructor`, `@AllArgsConstructor`, `@NoArgsConstructor`, `@Builder` e `@EqualsAndHashCode` apenas quando a anotação reproduzir exatamente o contrato e o comportamento necessários.
- Não use `@Data` indiscriminadamente.
- Preserve validações de construtores e setters, invariantes, encapsulamento, imutabilidade, identidade de entidades e requisitos específicos de JPA e JavaFX.
- Evite construtores manuais repetitivos substituíveis por Lombok quando a geração não introduzir lógica. Mantenha construtores manuais ou sobrecargas explícitas quando houver validação, inicialização especial, coerção de dados ou compatibilidade demonstrada.
- Para `@Setter`, use apenas em propriedades que já sejam mutáveis. Não gere setters em objetos de domínio imutáveis ou em campos controlados por métodos de negócio.
- Para `@Builder`, use apenas quando houver benefício concreto de legibilidade e a construção não puder ocultar validações ou estados inválidos.
- Para `@EqualsAndHashCode`, exclua entidades JPA ou agregados cuja identidade não possa ser representada pela igualdade gerada. Não troque identidade de domínio por igualdade estrutural sem justificativa.
- Se optar por código manual, justifique a decisão no diff ou na revisão técnica pela presença de validações, invariantes, overloads, identidade ou requisitos de framework.
- Lombok já está configurado e gerenciado no projeto; não adicione dependências duplicadas nem altere a configuração Maven sem autorização.
