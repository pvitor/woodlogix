---
description: Executa uma refatoração controlada no WoodLogix preservando comportamento e arquitetura.
---

# Refatoração controlada no WoodLogix

Execute somente a refatoração autorizada pelo usuário, preservando integralmente o comportamento observável.

## Fontes de orientação
- Leia `.github/copilot-instructions.md`.
- Leia `PRODUCT_VISION.md`, `PRODUCT_WORKFLOWS.md` e `DEVELOPMENT_GUARDRAILS.md` quando pertinentes e aplique a barreira antes de implementar.
- Consulte o agent Java Backend ou JavaFX adequado ao módulo afetado.
- Consulte `.github/instructions/testing.instructions.md` e `.github/instructions/code-review.instructions.md`.
- Considere `.github/prompts/diagnose.prompt.md` e `.github/prompts/implement.prompt.md` como fluxos relacionados.
- Consulte `PROJECT_STATUS.md` como fonte de verdade sobre arquitetura e estado do projeto.
- Não replique integralmente as regras já documentadas; use-as para orientar a execução.

## 1. Investigação prévia
- Entenda o código e o fluxo existente antes de alterar.
- Procure métodos, componentes, helpers, adapters, DTOs, mappers e padrões reutilizáveis já implementados.
- Identifique dependências, chamadas, contratos, persistência e testes diretamente afetados.
- Consulte `marceneiro-pro` quando a área envolver marcenaria, materiais, ferragens, custos, perdas ou produção.
- Não presuma que uma aparente duplicação é problemática sem verificar o contexto e o comportamento.

## 2. Justificativa concreta
- Confirme que existe um problema concreto que justifica a refatoração.
- Exemplos válidos incluem duplicação real, complexidade acidental, baixa legibilidade que dificulta manutenção ou dificuldade comprovada de evolução.
- Não refatore apenas por preferência estética, nomeação pessoal ou quantidade de linhas.
- Não introduza abstrações, interfaces, classes ou camadas prematuras.
- Diferencie refatoração de correção de bug ou mudança funcional.

## 3. Escopo mínimo
- Escolha a menor refatoração coerente com o problema identificado.
- Reutilize padrões e componentes existentes.
- Não adicione funcionalidades nem corrija problemas independentes.
- Não crie novas camadas, interfaces, classes ou dependências sem necessidade demonstrável.
- Restringa o plano aos arquivos diretamente afetados.

## 4. Preservação obrigatória
- Preserve regras de negócio e comportamento observável.
- Preserve contratos HTTP, DTOs, JSON, status, persistência, transações e integridade referencial.
- Preserve a arquitetura Core → Application → Server → Desktop e as responsabilidades de cada módulo.
- Não altere comportamento, regras de negócio, contratos ou arquitetura como parte desta tarefa.
- Se perceber que uma alteração desses elementos é necessária para concluir o trabalho, interrompa antes de fazê-la.
- Explique a necessidade, solicite autorização explícita e aguarde.
- Silêncio ou ausência de resposta não concede autorização.

## 5. Segurança e estado local
- Verifique `git status` antes e depois da alteração.
- Preserve alterações locais preexistentes e não as agrupe à refatoração.
- Não apague ou recrie bancos de dados ou dados persistidos.
- Não edite migrações Flyway já aplicadas.
- Não execute baseline, repair ou clean em banco existente sem autorização explícita.
- Não execute operações destrutivas de Git.
- Não realize commit ou push.

## 6. Execução
- Faça alterações estruturais mínimas que mantenham os pontos públicos observáveis.
- Avalie Lombok por padrão como opção para remover boilerplate em getters, setters seguros, construtores simples e serviços com dependências finais.
- Use `@Getter`, `@Setter`, `@RequiredArgsConstructor`, `@AllArgsConstructor`, `@NoArgsConstructor`, `@Builder` e `@EqualsAndHashCode` somente quando o resultado técnico preservar contratos, validações, identidade e imutabilidade.
- Não use `@Data` indiscriminadamente, não gere setters em campos controlados pelo domínio e não substitua construtores validados por construtores automáticos.
- Para JPA e JavaFX, preserve requisitos de instância protegida, construtores observados pelo framework, identidade da entidade e ciclo de vida do componente.
- Se Lombok não reduzir boilerplate sem risco ou for incompatível com validações e contratos, mantenha código manual e registre a justificativa técnica no diff ou no relatório.
- Não adicione dependências Lombok duplicadas nem execute uma refatoração geral de todas as classes.
- Evite refatorações oportunistas fora da área justificada.
- Preserve nomes, contratos e dependências existentes quando não forem parte do problema confirmado.
- Não introduza dependências, arquivos ou ferramentas adicionais sem necessidade demonstrada.

## 7. Validação
- Execute os testes diretamente relacionados à área refatorada.
- Amplie a validação conforme o impacto nas dependências e contratos.
- Use SQLite temporário ou outros recursos isolados; não use o banco real do usuário.
- Execute `git diff --check`.
- Revise o diff completo para verificar:
  - arquivos alterados;
  - escopo mínimo;
  - ausência de mudança funcional;
  - preservação de contratos e arquitetura;
  - preservação das alterações locais preexistentes.
- Informe claramente testes não executados e eventuais limitações.
- Nunca afirme preservação sem evidências suficientes dos testes e do diff.

## 8. Relatório final
Apresente:
- problema concreto que justificou a refatoração;
- arquivos alterados e motivo de cada alteração;
- mudanças estruturais realizadas;
- benefícios efetivamente obtidos;
- testes executados e resultados;
- confirmação sobre preservação do comportamento;
- problemas encontrados e pontos que exigem autorização;
- confirmação de que não realizou commit ou push.
