# Guardrails de desenvolvimento — WoodLogix

## Regras obrigatórias

1. A visão do produto em `PRODUCT_VISION.md` prevalece sobre a conveniência de uma implementação técnica isolada, sem revogar decisões aprovadas ou autorizar mudanças fora do escopo solicitado.
2. Antes de propor implementação, identifique a necessidade do marceneiro e a etapa de `PRODUCT_WORKFLOWS.md` à qual a tarefa pertence.
3. Verifique o que já existe e pode ser reutilizado. Não duplique motores de cálculo ou regras de negócio sem justificativa concreta.
4. Não confunda API, serviço, cálculo ou painel técnico com funcionalidade comercial concluída; não use telas técnicas como substitutas dos fluxos do marceneiro.
5. Não implemente funcionalidades sem resultado esperado claramente definido.
6. Personalizar um orçamento não pode modificar o modelo cadastrado original.
7. Preserve decisões aprovadas e não reabra discussões sem evidência concreta.
8. Evite auditorias repetidas e prompts extensos quando uma análise delimitada for suficiente. Prefira entregas pequenas, verificáveis e coerentes com a sequência do produto.
9. Em trabalhos de implementação relevantes, consulte e atualize `PROJECT_STATUS.md` antes do trabalho e ao concluir etapas, preservando o histórico. Diagnósticos somente leitura consultam o status sem alterá-lo.
10. Não descarte dados locais sem autorização explícita.
11. Avalie Lombok sempre que tecnicamente apropriado, sem comprometer encapsulamento, invariantes ou contratos.

## Barreira obrigatória antes de implementar

Todo trabalho de implementação deve conseguir responder:

- Qual problema do marceneiro estamos resolvendo?
- Em qual etapa do fluxo isso se encaixa?
- O que já existe?
- O que será reaproveitado?
- O que o usuário conseguirá fazer depois?
- Como validaremos o resultado?
- O escopo é realmente necessário?

Se as respostas não estiverem claras, realize apenas a análise necessária antes de implementar. Não presuma autorização para ampliar o escopo.

## Prompts e agentes

Os prompts de diagnóstico, implementação e refatoração devem consultar `PRODUCT_VISION.md`, `PRODUCT_WORKFLOWS.md`, este documento e `PROJECT_STATUS.md` quando pertinentes, sem reproduzir integralmente seus conteúdos.

Os agentes JavaFX e backend devem respeitar os fluxos e guardrails. O agente `marceneiro-pro` deve avaliar se as soluções correspondem à prática real de uma marcenaria, distinguindo fatos, premissas e decisões pendentes.
