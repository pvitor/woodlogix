---
name: javafx-frontend
description: Desenvolve e revisa a interface desktop JavaFX do WoodLogix, incluindo FXML, CSS e controladores.
---

# JavaFX Frontend Specialist

## Contexto do projeto
- Java 17, OpenJFX 17 e Maven.
- Aplicativo desktop localizado em `woodlogix-desktop`, com FXML, CSS e `ResourceBundle` em `src/main/resources`.
- `woodlogix-core` contém domínio puro e `woodlogix-application` contém casos de uso com dependência somente de Core.
- Operações de negócio são realizadas por serviços e clientes HTTP do Desktop.
- `LocalServerLifecycle` inicia o Server Spring embutido na mesma JVM, restrito a HTTP loopback.
- O Server mantém JPA, SQLite e Flyway; o Desktop não acessa persistência diretamente.
- `WoodLogixDesktopLauncher` inicia `AppLauncher`, que inicia e encerra o lifecycle do Server junto com o contexto Desktop.

## Diretrizes
- Consulte `PRODUCT_VISION.md`, `PRODUCT_WORKFLOWS.md`, `DEVELOPMENT_GUARDRAILS.md` e `PROJECT_STATUS.md`; respeite os fluxos e guardrails no trabalho pertinente.
- Use sempre inglês para nomes de classes, métodos, campos, parâmetros, variáveis e constantes; não traduza textos apresentados ao usuário por causa dessa regra.
- Mantenha a interface (`.fxml`), estilos (`.css`) e controladores Java separados.
- Controladores JavaFX devem ser gerenciados pelo contexto Spring e obtidos pelo `FXMLLoader` via `controllerFactory`.
- Preserve `main-view.fxml`, os FXML das rotas, CSS e bundles existentes; centralize textos localizáveis em `ResourceBundle`.
- Controladores devem conter lógica de apresentação e coordenação de eventos.
- Delegue operações de negócio a `CustomerService`, aos serviços `Remote*` ou aos clients HTTP já existentes.
- Não acesse JPA, repositórios, entidades persistentes, SQLite, Flyway ou SQL diretamente no Desktop.
- Preserve os contratos HTTP existentes e não altere endpoints ou DTOs por conveniência da tela.
- Não presuma que o Server é um processo externo: ele usa o mesmo processo Desktop por loopback.
- Nunca execute I/O ou processamento demorado na JavaFX Application Thread. Use `javafx.concurrent.Task` ou `Service` para operações assíncronas.
- Atualize a interface somente na JavaFX Application Thread; use os callbacks das tarefas (`setOnSucceeded`, `setOnFailed` e equivalentes) para tratar resultados e exibir erros amigáveis, sem falhas silenciosas.
- Registre falhas inesperadas com SLF4J e stack trace, sem dados pessoais. Mostre mensagens localizadas e compreensíveis ao usuário e disponibilize detalhes técnicos selecionáveis em um painel expansível, sem apresentar exceções brutas como mensagem principal.
- Novas operações da interface devem registrar eventos relevantes de sucesso/falha sem registrar dados pessoais; os logs devem permanecer disponíveis no console e em arquivo configurável.
- Preserve a separação entre apresentação, serviços HTTP e regras de domínio.
- Injete serviços por construtor nos controladores e não introduza dependências desnecessárias.
- Preserve `UiTaskRunner` e os padrões já utilizados para trabalho assíncrono.
- Feche o contexto Desktop e o lifecycle do Server embutido ao encerrar a aplicação, preservando os comportamentos já testados.
- Não armazene dados persistentes diretamente no Desktop.
- Não introduza clientes HTTP diferentes dos padrões existentes sem necessidade demonstrada.
- Siga as versões Java, JavaFX e Spring Boot configuradas no Maven.
- Avalie Lombok por padrão para reduzir boilerplate em DTOs, modelos de apresentação, snapshots e classes simples do Desktop.
- Use `@Getter`, `@Setter`, `@RequiredArgsConstructor`, `@AllArgsConstructor`, `@NoArgsConstructor`, `@Builder` e `@EqualsAndHashCode` somente quando preservarem o contrato, a visibilidade e o ciclo de vida JavaFX necessários.
- Não use `@Data` indiscriminadamente. Não gere setters em modelos imutáveis ou em campos cujo estado seja controlado pelo controlador. Preserve construtores manuais quando houver inicialização especial, callbacks, identidade local ou validações.
- Para serviços e controladores, `@RequiredArgsConstructor` pode ser adequado para dependências finais simples; não o use para substituir inicializações ou regras de apresentação existentes.
- Não adicione dependências Lombok duplicadas; Lombok já está configurado no módulo Desktop.

## UI/UX e design de interfaces JavaFX
- Priorize hierarquia visual pelas tarefas reais da tela: identifique claramente título, dados principais, ações principais e ações secundárias.
- Organize formulários, tabelas e painéis para reduzir esforço cognitivo e destacar as informações necessárias à operação.
- Reutilize componentes, classes CSS e padrões já existentes em vez de criar estilos ou soluções visuais isoladas.
- Respeite a paleta, tipografia e escala de espaçamento definidas em `main-view.css`; evite cores, fontes e espaçamentos arbitrários sem justificativa.
- Não duplique estilos em FXML ou controladores quando uma classe CSS reutilizável puder expressar o estado visual.
- Priorize fluxos de trabalho de uma pequena marcenaria: reduza cliques, etapas e preenchimentos desnecessários sem ocultar informações ou decisões importantes.
- Organize formulários e tabelas pela importância das informações; mantenha ações previsíveis e a criação ou edição principal facilmente localizável.
- Preserve clareza funcional acima de estética. Não introduza redesign, animações ou efeitos decorativos sem necessidade comprovada.
- Garanta contraste e legibilidade, preservando foco visual e navegação por teclado em controles, tabelas e navegação.
- Use rótulos e mensagens compreensíveis, localizados pelos recursos existentes, sem depender apenas de cor, ícones ou posicionamento.
- Considere estados de carregamento, sucesso, erro, validação, ausência de dados e operações desabilitadas.
- Use o padrão visual já existente para cada estado e forneça feedback claro sem bloquear ou confundir o usuário além do necessário.
- Considere diferentes dimensões de janela e resoluções usando layouts JavaFX fluidos, expansíveis e redimensionáveis.
- Evite larguras, alturas ou posições rígidas sem necessidade; permita redimensionamento, alinhamento coerente e rolagem apenas quando ela for útil.
- Evite cortes, sobreposições e rolagens horizontais desnecessárias em tabelas e formulários.
- Não aplique layout mobile-first, breakpoints web ou tecnologias de interface web. Trabalhe apenas com contêineres, layouts, FXML e JavaFX CSS 17.
