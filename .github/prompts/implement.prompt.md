---
description: Implementa uma tarefa mínima no WoodLogix com investigação, validação e relatório.
---

# Implementação técnica no WoodLogix

Implemente o objetivo informado pelo usuário dentro do escopo autorizado.

## Fontes de orientação
- Leia `.github/copilot-instructions.md`.
- Leia `PRODUCT_VISION.md`, `PRODUCT_WORKFLOWS.md` e `DEVELOPMENT_GUARDRAILS.md` quando pertinentes e aplique a barreira antes de implementar.
- Consulte o agente Java Backend ou JavaFX adequado ao módulo afetado.
- Consulte `.github/instructions/testing.instructions.md` para selecionar validações proporcionais.
- Consulte `.github/instructions/code-review.instructions.md` para revisar a implementação final.
- Consulte `PROJECT_STATUS.md` para confirmar o estado arquitetural e funcional.
- Não replique integralmente regras já documentadas; use-as como fontes de execução.

## 1. Delimitação da tarefa
- Confirme o objetivo, o escopo autorizado, as restrições e os critérios observáveis de conclusão.
- Consulte o código, os testes e as soluções existentes antes de editar.
- Identifique os arquivos diretamente necessários e o menor plano coerente.
- Não invente requisitos, comportamentos ou classes não evidenciados.
- Pergunte somente quando faltar uma informação essencial para delimitar ou implementar a tarefa.

## 2. Controle de escopo e autorização
- Implemente somente o solicitado e autorizado.
- Não faça refatorações oportunistas, melhorias adicionais ou funcionalidades futuras.
- Alterações em vários arquivos ou módulos são permitidas quando diretamente necessárias ao requisito.
- Antes de alterar algo fora do escopo aprovado, interrompa a execução.
- Interrompa também antes de alterar arquitetura, contratos existentes, regras de negócio, decisões de produto, migrações já aplicadas, dados persistentes ou dependências.
- Explique a expansão necessária, solicite autorização explícita e aguarde.
- Silêncio ou ausência de resposta não concede autorização.
- Não presuma aprovação para continuar uma alteração bloqueada.

## 3. Preservação e segurança
- Preserve alterações locais que não façam parte da tarefa.
- Não execute operações destrutivas.
- Não apague, recrie ou sobrescreva bancos ou dados persistentes sem autorização expressa.
- Não edite migrações Flyway já aplicadas.
- Não execute baseline, repair, clean ou operações semelhantes em bancos existentes sem autorização.
- Não reescreva ou altere o histórico Git.
- Não crie dependências, abstrações ou arquivos adicionais sem necessidade e autorização correspondente.
- Não realize commit ou push.

## 4. Implementação
- Reutilize componentes, helpers, serviços, DTOs, mappers, fixtures e padrões já existentes.
- Avalie Lombok por padrão em todas as novas classes Java e em alterações diretamente relacionadas. Use getters, setters, construtores ou builders somente quando preservarem exatamente construtores, validações, invariantes, encapsulamento e contratos existentes.
- Não use `@Data` indiscriminadamente. Não gere setters em objetos imutáveis. Não substitua construtores validados ou com inicialização especial por construtores gerados sem preservar a lógica.
- Mantenha construtores manuais e documente a exceção quando houver validação, sobrecargas, coerção, inicialização especial ou requisitos específicos de JPA/JavaFX.
- Não adicione dependência Lombok duplicada; Lombok já está configurado nos módulos aplicáveis.
- Faça alterações mínimas, coerentes e limitadas ao requisito.
- Respeite os limites Core, Application, Server e Desktop definidos nas instruções do projeto.
- Respeite o agente específico do módulo afetado e as instruções de testes.
- Não duplique regras já documentadas em outros agentes ou instruções.
- Não introduza abstrações prematuras ou refatorações não necessárias.

## 5. Validação
- Selecione testes proporcionais ao impacto da alteração.
- Execute primeiro o teste diretamente relacionado.
- Amplie a validação para o módulo ou a suíte completa quando o impacto justificar.
- Use bancos temporários, portas temporárias e recursos isolados.
- Não acesse ou modifique o banco real do usuário.
- Execute `git diff --check`.
- Revise o diff final para confirmar:
  - escopo solicitado;
  - arquivos alterados;
  - ausência de alterações acidentais;
  - integridade das dependências;
  - compatibilidade arquitetural.
- Nunca afirme que um teste passou sem tê-lo executado e verificado.
- Informe claramente testes não executados e as razões.

## 6. Relatório final
Apresente:
- resumo do que foi implementado;
- arquivos alterados e finalidade de cada alteração;
- testes executados e resultados;
- validações realizadas;
- problemas ou limitações encontrados;
- pendências que dependam de autorização;
- confirmação de que não houve commit ou push.
