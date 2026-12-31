# Fluxos desejados do WoodLogix

Este documento descreve a direção de produto, não uma afirmação de que os fluxos já estão implementados. Consulte `PROJECT_STATUS.md` para o estado atual e `.github/knowledge/propostas-comerciais.md` para as decisões e pendências comerciais.

## Jornada orientada ao marceneiro

- O orçamento cotidiano começa pela seleção ou definição do móvel, priorizando dimensões, materiais e opções que o marceneiro conhece e comercializa. Detalhes técnicos aparecem quando necessários à definição, revisão ou validação do modelo, sem transformar o orçamento em ferramenta de engenharia.
- A partir da definição técnica, dos materiais e das opções suportadas, o sistema deriva e atualiza componentes e parâmetros conforme regras definidas e validadas, sem exigir a montagem ou reconstrução manual de peças, canais, blocos, parafusos e ferragens que puderem ser derivados. Quando faltarem regras suficientes, identifica a pendência sem inventar componentes, quantidades ou valores. A definição técnica permanece distinta da configuração comercial de cada orçamento.
- Deve ser possível atender móveis ainda não cadastrados sem antes transformá-los em modelos reutilizáveis e, posteriormente, transformá-los em modelos para reutilização. Esse caminho deve partir de informações que o marceneiro consegue fornecer e derivar detalhes apenas quando houver regras suficientes; seu comportamento detalhado permanece por definir, sem pressupor implementação ou catálogo genérico.
- A conclusão do fluxo exige verificar a jornada real, da seleção ou definição do móvel ao orçamento compreensível e à apresentação comercial, considerando clareza, facilidade, compreensão das pendências e ausência de trabalho técnico manual desnecessário. APIs, serviços, cálculos, telas isoladas ou testes automatizados não bastam; testes técnicos e validação funcional/visual são evidências distintas.

## A. Cadastro de móveis

1. Criar um móvel com nome, identificação e características.
2. Informar dimensões padrão, opções e características construtivas aplicáveis.
3. Selecionar materiais existentes no cadastro do sistema e validar sua compatibilidade com as regras do modelo.
4. Derivar peças, componentes, ferragens e parâmetros técnicos a partir das regras disponíveis, indicando incompatibilidades e dados pendentes.
5. Apresentar um esboço visual do modelo e disponibilizá-lo para uso em orçamentos.

As opções e regras de cada móvel devem ser definidas e validadas antes de serem oferecidas. A existência de uma configuração técnica de referência não equivale a um cadastro reutilizável completo.

## B. Orçamento de móveis

Os dois caminhos abaixo são decisões de produto para a jornada desejada, não uma afirmação de implementação. O Balcão 01 é o primeiro modelo para validar o caminho de móveis cadastrados; ele não limita o produto a esse caminho.

### Caminho A — móvel previamente cadastrado

1. Selecionar um móvel cadastrado e carregar suas dimensões padrão, materiais, características e opções disponíveis.
2. Alterar na própria tela de orçamento, para o cliente, as dimensões e opções efetivamente suportadas pelo modelo.
3. Recalcular a construção técnica e os custos com as regras e dados disponíveis; explicitar premissas, estimativas e pendências.
4. Atualizar o esboço e registrar a configuração usada naquele orçamento.
5. Preservar a definição original do móvel cadastrado para uso em outros orçamentos.

### Caminho B — móvel ainda não cadastrado

1. Iniciar o orçamento diretamente, sem cadastrar previamente o móvel, e informar seus dados básicos, dimensões, materiais e características pertinentes.
2. Selecionar a família construtiva adequada quando necessária à definição, com informações que o marceneiro conhece e consegue fornecer comercialmente.
3. Derivar a construção técnica e os resultados conforme as regras disponíveis, sem exigir a criação ou o desenho manual de cada componente que possa ser derivado.
4. Quando desejado, transformar posteriormente o móvel personalizado em um modelo reutilizável para outros orçamentos.

As famílias, opções e detalhes operacionais desse caminho ainda precisam ser definidos e validados; não se presume um catálogo genérico nem regras construtivas já aprovadas.

### Configuração e cálculo comuns

A **configuração simples** prioriza dados comerciais compreensíveis, como dimensões, materiais e opções pertinentes ao móvel. A **configuração avançada** abrange definições técnicas e construtivas necessárias à definição, revisão ou validação de regras; não é obrigatória em cada orçamento cotidiano. Esses exemplos são ilustrativos, não uma lista definitiva de campos ou opções.

Os dois caminhos devem utilizar o mesmo motor de cálculo e as mesmas regras construtivas aplicáveis, sem motores independentes: diferem na origem e na forma de configuração dos dados, não nos cálculos. Ambos devem produzir resultados coerentes de construção técnica, peças, componentes, materiais, ferragens, consumo, custos, pendências e representação visual. Quando faltarem regras ou informações, indicar a pendência sem inventar componentes, quantidades ou valores.

O Balcão 01 é o primeiro protótipo real para validar a solução, não um padrão construtivo obrigatório para os demais móveis. As capacidades comuns devem permitir evolução para diferentes famílias, mantendo separadas as regras construtivas específicas; o motor compartilhado deve processar as regras aplicáveis sem exigir a mesma composição em todos os móveis. Não se deve antecipar um motor universal ou abstrações sem necessidade comprovada.

Antes de considerar a fundação generalizável, deve-se verificar conceitualmente sua capacidade de representar outro móvel de construção diferente, sem implementar esse segundo móvel nesta etapa.

Não apresentar um subtotal parcial como custo total ou preço final. A personalização deve respeitar as regras construtivas e as validações aprovadas, sem presumir que dimensões arbitrárias são suportadas.

## C. Proposta comercial

A proposta desejada apresenta o móvel, suas características, o esboço ilustrativo e o preço de venda conforme as regras comerciais. O marceneiro deve poder consultar os custos e a formação do preço, mantendo custos internos separados das informações comerciais apresentadas ao cliente.

Os dados da configuração orçada devem ser preservados conforme o ciclo de vida comercial aprovado. Regras de moeda, descontos, tributos, condições, emissão e snapshots são detalhadas em `.github/knowledge/propostas-comerciais.md`; decisões ali registradas como pendentes não devem ser presumidas.

## D. Representação visual

O desenho deve ser simplificado, com aparência de esboço técnico de marcenaria e proporções coerentes com as dimensões informadas. Deve ser atualizado quando dimensões ou opções suportadas forem alteradas e acompanhar a apresentação comercial.

O esboço não é projeto executivo, plano de corte, validação técnica nem liberação para fabricação. Não deve sugerir características ou aprovações ausentes dos dados.

## Critérios de aceitação do primeiro modelo — Balcão 01

Os critérios abaixo descrevem o comportamento esperado, não funcionalidades já concluídas. Somente dimensões, opções e regras construtivas definidas e validadas podem ser oferecidas.

### 1. Cadastro do modelo

- O marceneiro consegue cadastrar e identificar o Balcão 01 como modelo reutilizável, informando dimensões padrão, características e opções necessárias.
- Os materiais necessários são selecionados entre os cadastros existentes; informações obrigatórias ausentes e incompatibilidades são identificadas claramente.
- O modelo oferece somente opções e variações com regras definidas e validadas.

### 2. Uso no orçamento

- O marceneiro consegue selecionar o modelo cadastrado e carregar sua configuração padrão no orçamento.
- Na própria tela do orçamento, consegue personalizar dimensões e opções suportadas; a configuração pertence àquele orçamento e não modifica o modelo original.
- Um novo orçamento iniciado pelo mesmo modelo recebe a configuração padrão, independentemente de personalizações anteriores.

### 3. Recálculo e representação visual

- Alterações suportadas atualizam os componentes técnicos derivados, materiais, ferragens e resultados de custo correspondentes; premissas, estimativas, incompatibilidades e dados ausentes são identificados.
- Subtotais parciais não são apresentados como custo total ou preço final.
- O esboço acompanha a configuração efetivamente orçada e mantém proporções coerentes com as dimensões; não representa projeto executivo, plano de corte ou liberação para fabricação.

### 4. Proposta comercial

- A configuração específica acompanha a proposta correspondente, cuja apresentação reflete o móvel e as opções efetivamente configuradas.
- A emissão preserva os dados conforme as regras de snapshot e ciclo de vida de `.github/knowledge/propostas-comerciais.md`; alterações posteriores no modelo ou nos cadastros não modificam retroativamente uma versão emitida.
- Custos internos permanecem separados das informações apresentadas ao cliente.

### 5. Pendências e limites de fabricação

- **Completude comercial:** quando faltam informações necessárias ao cálculo, não se declara custo total ou preço final.
- **Prontidão para fabricação:** a fabricação não é liberada enquanto houver pendências técnicas ou aprovações obrigatórias ausentes.

Esses estados não são equivalentes: um não substitui o outro, e um orçamento preliminar não autoriza fabricação. O Balcão 01 permanece uma fundação técnica preliminar até que suas regras e validações de fabricação sejam concluídas.

## Separação conceitual

1. **Modelo cadastrado:** definição reutilizável, com valores padrão e regras do móvel.
2. **Configuração do orçamento:** escolhas específicas para um cliente ou orçamento, sem modificar a definição original.
3. **Resultado calculado:** construção técnica, custos, esboço e pendências derivados de uma configuração e das regras disponíveis.

Essa separação orienta o comportamento esperado; não determina classes, persistência ou arquitetura adicionais antecipadamente.
