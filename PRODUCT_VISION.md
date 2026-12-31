# Visão de produto — WoodLogix

## Propósito

O WoodLogix é uma ferramenta para pequenas e micro marcenarias, focada em orçamento, pedidos e apoio à fabricação. Deve priorizar facilidade de uso, clareza e operação local em computadores modestos, refletindo a maneira como o marceneiro trabalha e comercializa móveis.

O produto não é um ERP: estoque, compras e faturamento não são objetivos do WoodLogix. A evolução deve ser proporcional às necessidades reais da marcenaria, sem acrescentar complexidade apenas porque é tecnicamente possível.

## Visão central

O marceneiro deve conseguir iniciar um orçamento de duas formas: reutilizando um móvel cadastrado e personalizando-o para o cliente, ou definindo diretamente um móvel personalizado ainda não cadastrado. Em ambos os casos, deve obter um orçamento recalculado com representação visual; o móvel personalizado pode posteriormente tornar-se um modelo reutilizável.

O WoodLogix busca atender ao orçamento de diferentes tipos de móveis, sem se limitar ao Balcão 01, primeiro protótipo para validar a solução. As capacidades comuns devem evoluir incrementalmente, respeitando as regras construtivas específicas de cada modelo ou família, sem antecipar um catálogo universal ou complexidade técnica desnecessária. A capacidade de generalização ainda precisa ser validada tecnicamente.

O trabalho começa pelo móvel e pelas escolhas que o marceneiro conhece e vende. O sistema deve derivar a construção técnica a partir da definição e configuração aplicáveis, sem obrigar o usuário a montar manualmente cada peça, bloco, canal ou ferragem. Regras não definidas, incompatibilidades e pendências devem permanecer explícitas, sem criar valores ou aprovações fictícias.

O objetivo final é uma ferramenta comercial utilizável, não apenas um conjunto de APIs, cálculos, modelos ou painéis técnicos isolados. O esboço é ilustrativo: não constitui projeto executivo nem validação ou liberação de fabricação.

## Relação com os demais documentos

- `PRODUCT_WORKFLOWS.md` descreve os fluxos desejados e distingue modelo, configuração e resultado.
- `DEVELOPMENT_GUARDRAILS.md` estabelece as barreiras para orientar o desenvolvimento.
- `PROJECT_STATUS.md` registra o estado efetivamente implementado e suas limitações; esta visão não declara funcionalidades concluídas.
- `.github/knowledge/propostas-comerciais.md` contém as decisões e pendências específicas do fluxo comercial. As decisões técnicas e comerciais já aprovadas permanecem válidas.
