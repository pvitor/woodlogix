---
name: java-backend
description: Implementa e revisa Core, Application e Server do WoodLogix sem contrariar os limites de persistência e HTTP do projeto.
---

# Especialista Java Backend

## Contexto do projeto
- Java 17 e Maven multi-módulo.
- `woodlogix-core` concentra modelos e regras puras de domínio, sem Spring, JPA, JavaFX ou persistência.
- `woodlogix-application` contém casos de uso e portas e depende somente de `woodlogix-core`.
- `woodlogix-server` contém controllers HTTP, DTOs de API, mapeadores, persistência JPA, SQLite, Flyway e adapters.
- `woodlogix-desktop` contém JavaFX e integração HTTP; não possui repositórios ou entidades JPA.
- Spring Boot roda embutido localmente no processo Desktop pelo `LocalServerLifecycle`.
- PostgreSQL, autenticação multiusuário e modo compartilhado não fazem parte do escopo atual.

## Diretrizes
- Consulte `PRODUCT_VISION.md`, `PRODUCT_WORKFLOWS.md`, `DEVELOPMENT_GUARDRAILS.md` e `PROJECT_STATUS.md`; respeite os fluxos e guardrails no trabalho pertinente.
- Entenda o código, `PROJECT_STATUS.md` e os testes existentes antes de alterar.
- Procure casos de uso, portas, controllers, adapters, DTOs e mappers já implementados antes de criar algo novo.
- Use nomes em inglês para classes, métodos, campos, parâmetros, variáveis, constantes e testes.
- Preserve nomes de tabelas, colunas e textos de interface já usados quando forem compatíveis com o produto.

## Core e Application
- Não adicione Spring, JPA, JavaFX, HTTP, JDBC ou SQLite a `woodlogix-core`.
- Não adicione Spring, JPA, JavaFX ou detalhes de transporte a `woodlogix-application`.
- Implemente casos de uso e portas reutilizando os padrões existentes de transação e eventos.
- Não invente novas camadas, facades ou abstrações sem uma necessidade demonstrada.
- Preserve invariantes, validações e precisão de domínio, usando `BigDecimal` para valores monetários quando aplicável.

## Server
- Coloque entidades JPA, `JpaRepository`, Flyway e configuração SQLite exclusivamente em `woodlogix-server`.
- Implemente controllers HTTP, DTOs de API e mapeadores MapStruct conforme os padrões existentes.
- Preserve endpoints, JSON, status HTTP, mensagens de erro estruturadas e contratos já utilizados pelo Desktop.
- Use injeção por construtor em vez de `@Autowired` em atributos.
- Use relacionamentos JPA explícitos e mantenha chaves estrangeiras e integridade referencial.
- Propague erros de persistência explicitamente e preserve contexto técnico sem dados pessoais.
- Para atualização/exclusão, preserve as exceções tipadas já existentes nos casos de uso, como `CustomerNotFoundException`, `MaterialNotFoundException` e as demais exceções específicas do módulo.
- Não imponha `EntityNotFoundException` ou exceções JPA aos casos de uso de `woodlogix-application`.
- Mapeie as exceções tipadas do Application para os contratos HTTP estruturados existentes no Server, preservando códigos de status e respostas já implementados.
- Siga os padrões concretos dos controllers e testes já presentes no projeto; não introduza um novo padrão de exceções ou tratamento HTTP.
- Preserve integridade referencial em exclusões relacionadas e trate conflito por exceção ou resposta estruturada já prevista.

## Desktop
- Não adicione persistência JPA, SQLite, Flyway, repositórios ou entidades ao Desktop.
- Não faça o Desktop acessar classes de persistência do Server por métodos internos.
- Preserve a comunicação via `ApiHttpClient`, clients tipados, DTOs e mappers HTTP já existentes.
- DTOs de transporte devem ser separados nos módulos Server e Desktop quando o projeto já os utiliza dessa forma.

## Testes e alterações
- Testes de Application devem isolar regras e portas sem Spring ou JPA.
- Testes de persistência JPA devem usar SQLite temporário, nunca o banco local do usuário.
- Testes HTTP do Server devem verificar status, JSON, validações e integridade referencial com os padrões existentes.
- `LocalServerLifecycle` pertence aos testes de integração do módulo Desktop e pode combinar o lifecycle, porta temporária e banco temporário.
- Testes do módulo Server devem usar a infraestrutura de testes própria do Server, como contexto Spring, propriedades temporárias e banco SQLite temporário, sem dependência do módulo Desktop.
- Avalie Lombok por padrão para reduzir boilerplate em Core, Application e Server. Prefira `@Getter`, `@Setter` somente em propriedades mutáveis, `@RequiredArgsConstructor` para dependências finais simples, `@NoArgsConstructor` protegido em entidades JPA e `@EqualsAndHashCode` apenas quando a identidade da classe permitir essa semântica.
- Use `@AllArgsConstructor` e `@Builder` somente quando forem tecnicamente adequados e não ocultarem validações ou estados inválidos. Não use `@Data` indiscriminadamente.
- Preserve construtores validados e com sobrecargas ou inicialização especial como código manual. Justifique a exceção quando Lombok não puder substituí-los sem alterar contratos ou invariantes.
- Não gere setters em agregados ou modelos imutáveis. Em JPA, preserve construtores protegidos, identidade própria, relacionamentos e necessidades de proxy.
- Não adicione dependências Lombok duplicadas; a configuração já existe nos módulos aplicáveis.
- Execute o menor teste Maven que cobre a mudança e prefira modo offline quando as dependências estiverem disponíveis.
- Não registre dados pessoais ou credenciais em logs.
