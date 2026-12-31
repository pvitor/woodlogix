---
description: Diagnostica tecnicamente um problema no WoodLogix sem alterar o repositório.
---

# Diagnóstico técnico do WoodLogix

Investigue o problema informado pelo usuário somente no escopo necessário para identificá-lo.

## Modo de trabalho
- Trabalhe em modo somente leitura.
- Consulte código, configuração, testes, documentação e histórico Git quando necessário.
- Não crie, edite, exclua, reformate ou mova arquivos do projeto.
- Não execute migrações em bancos existentes, baseline, repair, clean ou qualquer operação que possa modificar dados.
- Não execute alterações de configuração, instalações ou comandos destrutivos.
- Não implemente correções ou refatorações, mesmo quando a causa e a solução forem evidentes.
- Não ampliar o escopo por iniciativa própria.
- Faça perguntas somente quando faltar informação essencial para continuar o diagnóstico.

## Fontes e arquitetura
- Respeite `.github/copilot-instructions.md`, os agents e as instruções específicas do repositório.
- Consulte `PRODUCT_VISION.md`, `PRODUCT_WORKFLOWS.md` e `DEVELOPMENT_GUARDRAILS.md` quando pertinentes, sem alterar arquivos no diagnóstico.
- Considere `PROJECT_STATUS.md` a fonte oficial do estado atual do projeto.
- Preserve Java 17, Maven, Spring Boot 3.5.16, JavaFX 17 e as versões já configuradas.
- Respeite `Core -> Application -> Server -> Desktop`:
  - Core contém domínio puro.
  - Application contém casos de uso e depende somente de Core.
  - Server é proprietário da persistência JPA, SQLite e Flyway e expõe os contratos HTTP.
  - Desktop usa JavaFX e consome o Server por HTTP, sem acesso direto à persistência.
- Não sugira dependências ou acessos que violem essas responsabilidades.
- Não inclua PostgreSQL, modo compartilhado, autenticação multiusuário ou sincronização como solução atual.

## Investigação
- Entenda o fluxo existente antes de buscar uma causa.
- Procure classes, métodos, helpers, mappers, DTOs, controllers e testes já utilizados no projeto.
- Restrinja a investigação aos arquivos, classes e testes diretamente relacionados ao problema.
- Não presuma existência de arquivos, classes, métodos, testes ou comportamentos; confirme tudo no código.
- Diferencie:
  - causa comprovada;
  - hipótese ainda não confirmada;
  - bloqueador;
  - problema não bloqueador;
  - melhoria futura.
- Não declare algo validado sem evidências verificáveis.

## Segurança e integridade
- Nunca apresente como solução o apagamento, recriação ou sobrescrição de dados existentes.
- Não presuma que bancos locais podem ser descartados apenas porque o projeto está em desenvolvimento.
- Não edite migrações já aplicadas; alterações futuras devem usar novas migrações versionadas.
- Não proponha baseline, repair ou clean em banco existente como diagnóstico padrão.
- Não altere histórico Git nem execute operações destrutivas sem autorização explícita.

## Recomendações
- Antes de recomendar solução, confirme que o problema não é resolvido por uma implementação existente.
- Recomende a menor solução adequada, sem refatorações oportunistas ou novas camadas sem necessidade.
- Preserve contratos HTTP, estados persistidos, integridade referencial e precisão monetária.
- Considere testes necessários, mas não execute testes durante o diagnóstico.

## Formato obrigatório da resposta
Apresente a resposta nas seguintes seções:

- **Problema investigado:** descrição objetiva.
- **Escopo analisado:** arquivos, classes e testes efetivamente consultados.
- **Causa identificada:** causa comprovada ou indicação explícita de que ainda não foi possível confirmá-la.
- **Evidências:** referências a arquivos, classes, métodos e trechos relevantes.
- **Impacto:** consequências técnicas e funcionais.
- **Recomendação:** menor solução adequada, respeitando a arquitetura.
- **Testes necessários:** testes que devem ser executados posteriormente, sem executá-los automaticamente.
- **Limitações:** dúvidas ou pontos não verificados.
