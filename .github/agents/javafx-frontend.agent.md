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
