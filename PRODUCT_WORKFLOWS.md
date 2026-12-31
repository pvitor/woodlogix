# Fluxos desejados do WoodLogix

Este documento descreve a direção de produto, não uma afirmação de que os fluxos já estão implementados. Consulte `PROJECT_STATUS.md` para o estado atual e `.github/knowledge/propostas-comerciais.md` para as decisões e pendências comerciais.

## A. Cadastro de móveis

1. Criar um móvel com nome, identificação e características.
2. Informar dimensões padrão, opções e características construtivas aplicáveis.
3. Selecionar materiais existentes no cadastro do sistema e validar sua compatibilidade com as regras do modelo.
4. Derivar peças, componentes, ferragens e parâmetros técnicos a partir das regras disponíveis, indicando incompatibilidades e dados pendentes.
5. Apresentar um esboço visual do modelo e disponibilizá-lo para uso em orçamentos.

As opções e regras de cada móvel devem ser definidas e validadas antes de serem oferecidas. A existência de uma configuração técnica de referência não equivale a um cadastro reutilizável completo.

## B. Orçamento personalizado

1. Selecionar um móvel cadastrado e carregar sua configuração padrão.
2. Alterar na própria tela de orçamento, para o cliente, as dimensões e opções efetivamente suportadas pelo modelo.
3. Recalcular a construção técnica e os custos com as regras e dados disponíveis; explicitar premissas, estimativas e pendências.
4. Atualizar o esboço e registrar a configuração usada naquele orçamento.
5. Preservar a definição original do móvel cadastrado para uso em outros orçamentos.

Não apresentar um subtotal parcial como custo total ou preço final. A personalização deve respeitar as regras construtivas e as validações aprovadas, sem presumir que dimensões arbitrárias são suportadas.

## C. Proposta comercial

A proposta desejada apresenta o móvel, suas características, o esboço ilustrativo e o preço de venda conforme as regras comerciais. O marceneiro deve poder consultar os custos e a formação do preço, mantendo custos internos separados das informações comerciais apresentadas ao cliente.

Os dados da configuração orçada devem ser preservados conforme o ciclo de vida comercial aprovado. Regras de moeda, descontos, tributos, condições, emissão e snapshots são detalhadas em `.github/knowledge/propostas-comerciais.md`; decisões ali registradas como pendentes não devem ser presumidas.

## D. Representação visual

O desenho deve ser simplificado, com aparência de esboço técnico de marcenaria e proporções coerentes com as dimensões informadas. Deve ser atualizado quando dimensões ou opções suportadas forem alteradas e acompanhar a apresentação comercial.

O esboço não é projeto executivo, plano de corte, validação técnica nem liberação para fabricação. Não deve sugerir características ou aprovações ausentes dos dados.

## Separação conceitual

1. **Modelo cadastrado:** definição reutilizável, com valores padrão e regras do móvel.
2. **Configuração do orçamento:** escolhas específicas para um cliente ou orçamento, sem modificar a definição original.
3. **Resultado calculado:** construção técnica, custos, esboço e pendências derivados de uma configuração e das regras disponíveis.

Essa separação orienta o comportamento esperado; não determina classes, persistência ou arquitetura adicionais antecipadamente.
