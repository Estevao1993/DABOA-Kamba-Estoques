# Política proposta — unidades de medida e precisão de quantidades

**Estado:** recomendação técnica selecionada sob delegação do proprietário; proposta documental sujeita à aprovação da arquitetura. Não implementada, testada ou homologada. Não define esquema físico.
**Referência de governança:** aplica-se a [Convenção de estados documentais](decisoes-pendentes.md#convenção-de-estados-documentais); a direção aceite deste tema não equivale a arquitetura aprovada.

**Limite de maturidade:** a aceitação desta direção funcional não aprova SQLite/Room, tipos de coluna, codificação decimal, esquema físico ou migrações. Esses elementos dependem da aprovação arquitetural e da modelagem autorizada. Os critérios UM-* permanecem propostos até existir aprovação e evidência de execução.

## 1. Decisão recomendada para a V1.0

Adotar uma unidade-base explícita por produto e distinguir produtos contáveis de produtos medidos. Para a precisão funcional inicial, aceitar **quantidades inteiras em unidades contáveis** e até **três casas decimais nas unidades mensuráveis**, rejeitando valores com precisão superior em vez de os arredondar silenciosamente.

Exemplos:
- 13 unidades de um artigo contado individualmente: inteiro, 13.
- 1,250 kg de um produto pesado: permitido se a unidade-base do produto for kg.
- 0,750 L de líquido: permitido se a unidade-base for L.
- Se o produto for registado em g ou mL como unidade-base, a quantidade normalmente será inteira nessas unidades.

A regra das três casas decimais é um limite funcional recomendado, não uma decisão sobre tipo de coluna, codificação ou esquema de armazenamento. A implementação deverá usar representação decimal/fixa exata adequada, nunca depender de aritmética binária de ponto flutuante para cálculos contabilísticos.

## 2. Unidade-base e conversões

- Cada produto tem uma unidade-base clara, apresentada junto da quantidade em todos os fluxos de entrada, saída, transferência, perda e inventário.
- A unidade não pode ser alterada como uma edição comum depois de existirem movimentos; exige um fluxo controlado de migração/correção com impacto e histórico analisados.
- Não inferir conversões a partir do nome do produto nem converter automaticamente embalagens sem regra explícita.
- Conversões como caixa de 12 unidades só podem ser usadas quando configuradas explicitamente para aquele produto e validadas. A quantidade convertida deve ser exata dentro da precisão permitida; se não for, bloquear e explicar, não arredondar silenciosamente.
- Não misturar unidades incompatíveis. Por exemplo, kg e L não são convertíveis sem uma regra de produto específica e fundamentada.
- Lotes e validades não alteram a regra de unidade; quando aplicável, a quantidade continua associada ao produto, unidade-base, setor e lote.

## 3. Validação prática

- Quantidades negativas não são entradas válidas num campo de quantidade de operação; o sentido é definido pelo tipo de movimento. Uma diferença de inventário pode ser positiva ou negativa, calculada como físico menos esperado.
- Rejeitar zero quando a operação exigir uma quantidade positiva.
- Rejeitar precisão excessiva com mensagem simples: “Esta unidade permite até 3 casas decimais. Corrige a quantidade para continuar.” Para unidades contáveis, exigir inteiro.
- Não arredondar silenciosamente. Se for necessária conversão, mostrar quantidade original, fator de conversão e resultado antes da confirmação.
- Apresentar a unidade sempre ao lado do valor e preservar a mesma regra em relatórios e exportações.
- Preço/custo, moeda e arredondamento monetário são temas separados e continuam pendentes; esta política não os decide.

## 4. Efeito no exemplo de divergência

Se o produto for contado em unidades inteiras, esperado 11 e físico 13 resulta em diferença +2 unidades. A contagem mantém o saldo contabilístico em 11. Depois da validação e autorização do ajuste +2, o saldo passa a 13; só então uma transferência normal de 13 pode prosseguir se o saldo continuar suficiente. A precisão de quantidade não substitui a autorização do ajuste.

## 5. Critérios candidatos

- **UM-01:** produto contável aceita 13 e rejeita 13,5.
- **UM-02:** produto mensurável aceita 1,250 na unidade-base e rejeita mais de três casas decimais.
- **UM-03:** valores fora da precisão permitida são rejeitados com mensagem clara, sem arredondamento silencioso.
- **UM-04:** conversão de embalagem só ocorre com fator explícito e confirmado para o produto.
- **UM-05:** unidade-base não pode ser alterada por edição simples depois de existirem movimentos.
- **UM-06:** quantidades em movimentos, conferências e relatórios exibem unidade coerente.
- **UM-07:** conversão incompatível ou inexata bloqueia a operação e não grava movimento.
- **UM-08:** preço/custo não herda automaticamente a precisão de quantidades.

Todos os critérios são propostas, não executados, testados ou homologados.

## 6. Limites e decisões em aberto

Esta proposta não aprova SQLite, Room, tipos de coluna, tabelas, migrações ou código. Antes de fechar a arquitetura, confirmar se existem produtos reais que exigem precisão superior a três casas decimais, unidades específicas por setor, embalagens fracionáveis e requisitos regulatórios específicos. Preços, moedas e respetiva precisão permanecem decisão separada.

**Princípio:** unidade explícita, quantidade previsível, conversão declarada e nenhum arredondamento escondido.


## 10. Aditamento — aceitação da direção geral (13 de outubro de 2026)

O proprietário aceitou a recomendação geral: unidade-base explícita; inteiros para itens contáveis; até três casas decimais para unidades mensuráveis; rejeição de precisão excedente sem arredondamento silencioso; conversões apenas quando configuradas e validadas por produto.

**Estado atualizado:** direção funcional aceite documentalmente, sujeita à aprovação do pacote arquitetural. Não é aprovação de tipo de armazenamento nem autorização de implementação.

**Risco/pendência preservada:** antes de fechar o modelo de dados, confirmar se existe produto real, requisito regulatório ou processo de medição que exija precisão superior a três casas decimais. Se existir, o caso deve ser analisado explicitamente; não se arredonda nem se altera a regra em silêncio. A representação futura deverá preservar aritmética decimal exata.
