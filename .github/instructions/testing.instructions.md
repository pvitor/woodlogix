---
applyTo: "**/src/test/**/*.java"
---

# Instruções de testes — WoodLogix

## Princípios gerais
- Teste comportamentos e resultados observáveis, com JUnit 5 e as utilidades já existentes no projeto.
- Prefira testes simples, determinísticos e independentes da ordem de execução.
- Cubra resultados válidos, entradas inválidas, limites concretos e falhas relevantes ao comportamento alterado.
- Não teste detalhes internos, implementação ou chamadas de infraestrutura sem necessidade para o resultado público.
- Evite testes frágeis, redundantes ou que apenas reflitam o corpo da implementação.
- Não altere produção apenas para facilitar testes sem justificativa vinculada ao requisito.
- Não estabeleça metas arbitrárias de cobertura, quantidade de testes ou tamanho de métodos.

## Por módulo
- **woodlogix-core:** use testes unitários puros. Não inicialize Spring, JPA, banco ou qualquer infraestrutura.
- **woodlogix-application:** teste casos de uso, validações, regras e interação com ports. Use doubles simples ou fixtures já presentes quando apropriado. Não inicie Spring nem acesse banco real.
- **woodlogix-server:** use testes de integração HTTP com Spring Boot e MockMvc quando apropriado. Verifique status, contratos JSON, validações, erros estruturados, persistência, transações e integridade referencial.
- **woodlogix-desktop:** teste `ApiHttpClient`, clients tipados, serviços remotos, controllers JavaFX e o lifecycle local conforme o escopo. Preserve `UiTaskRunner` e `JavaFxTestSupport` quando já forem adequados.

## Persistência e isolamento
- Use SQLite temporário em testes que dependam de persistência JPA. Prefira `@TempDir` ou os mecanismos já usados pelo módulo.
- Nunca acesse ou modifique o banco real do usuário.
- Valide Flyway, migrações e integridade referencial somente quando forem relevantes ao comportamento testado.
- Isole arquivos, portas, bancos, propriedades globais e recursos externos.
- Testes do módulo Desktop podem usar `LocalServerLifecycle` com porta temporária e banco temporário. Testes do módulo Server devem usar sua infraestrutura própria de Spring e propriedades temporárias, sem depender de `LocalServerLifecycle`.
- Preserve os valores iniciais de propriedades globais e restaure-os no encerramento.
- Feche contexts, lifecycle, sockets, conexões e outros recursos no `finally` ou em callbacks `AfterEach`, inclusive após falhas.

## Qualidade e manutenção
- Não depender da ordem de execução dos testes.
- Evite `sleep` e esperas arbitrárias. Use sincronização explícita, readiness, listeners ou condições já adotadas pelo projeto.
- Não adicione mocks excessivos ou infraestrutura de teste desnecessária.
- Reutilize fixtures e utilitários existentes quando reduzam duplicação sem ocultar o comportamento observado.
- Não crie abstrações de teste para uso único sem benefício concreto.
- Testes de HTTP devem verificar o contrato pelo resultado ou pelo estado persistido, não somente pelas chamadas internas.
- Testes JavaFX devem considerar a thread gráfica, callbacks assíncronos e atualização de controles sem usar uma infraestrutura adicional.

## Execução e validação
- Execute primeiro os testes diretamente relacionados à alteração.
- Depois, execute o teste do módulo afetado e, conforme o impacto, a suíte Maven completa.
- Respeite o Maven offline com `mvn -o test` quando as dependências já estiverem disponíveis.
- Não considere testes ignorados ou não executados como aprovados.
- Informe o que foi executado, o resultado obtido e eventualmente a limitação encontrada.
