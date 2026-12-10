# Política aprovada — unidades de medida e precisão de quantidades

**Estado:** princípios de domínio aprovados em 10-12-2026. O esquema físico e a representação Room continuam por definir na Especificação Room v5.0.

> **Precedência:** a antiga recomendação de limitar unidades mensuráveis a três casas decimais não foi adotada como limite normativo. A regra aprovada exige representação decimal exata, sem Float/Double para quantidades críticas, com regra de arredondamento explícita e fator de conversão registado em cada movimento. Não inventar um limite universal de casas decimais.

## 1. Unidade-base

- Cada produto tem uma unidade-base explícita.
- A quantidade de stock é sempre interpretada na unidade-base do produto.
- A identidade do stock inclui Produto + Localização + Lote, quando aplicável.
- A unidade não pode ser alterada como edição comum depois de existirem movimentos; exige fluxo controlado que preserve o histórico.

## 2. Precisão e conversões

- Quantidades críticas usam representação decimal exata; não usar Float nem Double para cálculos contabilísticos.
- Conversões são determinísticas e configuradas por produto; não inferir fatores pelo nome ou pela embalagem.
- A conversão deve preservar numerador/denominador ou fator decimal exato, regra de arredondamento e snapshot do fator efetivamente usado.
- Cada movimento conserva o fator de conversão utilizado, mesmo que a configuração do produto mude posteriormente.
- Unidades incompatíveis não são convertidas sem regra de produto específica e fundamentada.
- Se a conversão não puder ser representada exatamente segundo a regra aprovada, bloquear ou aplicar a regra explícita definida no modelo; nunca arredondar silenciosamente.

## 3. Exemplos ilustrativos

- Artigo contado individualmente: 13 unidades.
- Produto pesado: 1,250 kg, se kg for a unidade-base.
- Líquido: 0,750 L, se L for a unidade-base.
- Embalagem de 12 unidades: fator 12 configurado para o produto e registado no movimento.

Os exemplos não definem um limite máximo universal de casas decimais.

## 4. Próximo passo de modelagem

A Especificação Física Room v5.0 deverá escolher tipos/estruturas que preservem precisão decimal exata, fatores históricos, validação, índices e integridade. A escolha física não pode contradizer esta política.

**Limite:** esta política não define nomes de colunas, tipos SQL finais, tabelas ou migração. Não está implementada nem homologada por existir neste documento.