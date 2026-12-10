---
applyTo: "**/src/**/*.java"
---

# Code review — WoodLogix

## Objetivo e abordagem
- Revise prioritariamente as alterações solicitadas e o contexto diretamente relacionado.
- Examine o código existente antes de concluir que algo está incorreto.
- Baseie apontamentos em evidências concretas do código, testes ou contratos já implementados.
- Priorize correção funcional, integridade dos dados, segurança e preservação da arquitetura.
- Não transforme a revisão em refatoração geral, auditoria ampla ou avaliação de preferências pessoais.
- Não reporte problemas especulativos ou não reproduzíveis.

## Arquitetura
- Verifique os limites entre `woodlogix-core`, `woodlogix-application`, `woodlogix-server` e `woodlogix-desktop`.
- `woodlogix-core` não deve depender de Spring, JPA, JavaFX ou infraestrutura.
- `woodlogix-application` depende somente de `woodlogix-core` e não deve conter detalhes de persistência ou transporte.
- `woodlogix-server` é proprietário da persistência JPA, SQLite e Flyway, além dos controllers HTTP, DTOs de API, mapeadores e adapters.
- `woodlogix-desktop` deve consumir o Server por HTTP e não deve acessar repositórios, entidades JPA, SQLite ou Flyway diretamente.
- Identifique dependências indevidas, duplicação concreta de responsabilidades e desvios arquiteturais com impacto real.
- Não reabra decisões arquiteturais já aprovadas sem evidência de problema concreto.

## Correção e integridade
- Verifique condições de erro, validações, valores nulos, limites, estados inválidos e efeitos colaterais.
- Avalie possíveis regressões no comportamento diretamente afetado pela alteração.
- Avalie tratamento e propagação de exceções, sem mascarar falhas nem exigir estruturas não usadas pelo projeto.
- Verifique integridade referencial, transações e consistência da persistência quando aplicável.
- Verifique precisão monetária: uso adequado de `BigDecimal`, arredondamento, escalas e conversões entre tipos.
- Avalie concorrência, sincronização e ciclo de vida de recursos e contextos quando forem relevantes ao problema.
- Preserve mensagens técnicas úteis e logs sem dados pessoais ou credenciais.

## Contratos e integração
- Verifique compatibilidade dos endpoints, DTOs, JSON, status HTTP e respostas estruturadas já utilizados.
- Avalie se uma alteração no Server continua compatível com os clients e mappers do Desktop.
- Verifique mapeamento de exceções, status de resposta e preservação dos contratos existentes.
- Não considere uma alteração isolada correta quando ela quebra a integração Desktop–Server ou altera silenciosamente o contrato.
- Não imponha novas convenções de API sem evidência ou necessidade definida.

## JavaFX
- Verifique operações bloqueantes ou I/O na JavaFX Application Thread.
- Avalie atualização de controles na JavaFX Application Thread.
- Verifique callbacks assíncronos, estados de carregamento, estados vazios, erros e operações desabilitadas.
- Respeite os padrões existentes de `Task`, `Service`, `UiTaskRunner`, `FXMLLoader` e `ResourceBundle`.
- Não reportar preferências visuais como defeito técnico quando não houver impacto funcional, acessibilidade ou clareza.

## Testes
- Verifique se os testes existentes cobrem o comportamento alterado e seus erros relevantes.
- Identifique lacunas concretas em cenários válidos, inválidos, limites e regressões.
- Verifique isolamento de banco, arquivos, portas, propriedades globais e recursos externos.
- Siga as orientações de `.github/instructions/testing.instructions.md`.
- Não exija testes redundantes quando a cobertura existente já verificar o comportamento observado.
- Não afirme que testes foram executados se não houver evidência de execução.

## Critérios para apontamentos
- Reporte somente problemas concretos, reproduzíveis ou sustentados por evidências no código.
- Informe arquivo e linha, problema identificado, impacto e correção recomendada.
- Classifique apontamentos por gravidade:
  - **Bloqueador:** risco concreto de perda ou corrupção de dados, falha crítica de segurança ou impossibilidade de executar o fluxo principal.
  - **Alto:** erro funcional relevante, quebra de contrato ou violação arquitetural com impacto significativo.
  - **Médio:** defeito concreto de menor alcance ou lacuna importante de tratamento ou cobertura.
- Não reporte preferências de formatação, nomes ou estilo sem impacto técnico.
- Não apresente hipóteses especulativas como defeitos.
- Não repita o mesmo problema em vários apontamentos.

## Formato do resultado
1. Bloqueadores.
2. Problemas de alta gravidade.
3. Problemas de média gravidade.
4. Lacunas de cobertura relevantes.
5. Aspectos verificados sem problemas, somente quando agregarem informação útil.
6. Veredito: aprovado, aprovado com ressalvas ou não aprovado.

Se não houver problemas concretos, declare isso claramente. Não invente apontamentos para preencher seções.
