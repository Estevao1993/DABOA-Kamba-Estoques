# Política — unidades de medida e precisão de quantidades

**Estado:** direção funcional aceite documentalmente e consolidada pelo coordenador sob delegação expressa do proprietário em 2026-11-01. O modelo lógico detalhado está em [Modelo lógico — unidades, apresentações e conversões](modelo-logico-unidades-apresentacoes-conversoes.md). Não representa esquema físico, implementação, teste ou homologação.

## 1. Unidade-base e precisão

Cada produto possui uma unidade-base explícita, adequada à forma prática de controlar o seu conteúdo. A unidade deve aparecer junto da quantidade em todos os fluxos de entrada, saída, transferência, perda e inventário.

- Produtos contáveis usam quantidades inteiras.
- Produtos mensuráveis aceitam precisão configurável até três casas decimais na unidade-base.
- Precisão superior a três casas decimais não integra a regra inicial da V1.0; qualquer caso real que a exija deve ser analisado e aprovado antes de ampliar a regra.
- Quantidades com precisão superior à permitida são rejeitadas, nunca arredondadas silenciosamente.
- Quantidades operacionais devem ser positivas; o sentido decorre do tipo de movimento. Diferenças de inventário podem ser positivas ou negativas.
- A aritmética de domínio deve ser decimal exacta; não usar `Float` ou `Double` para quantidades de stock.

Exemplos:
- 13 unidades de um artigo contado individualmente: permitido.
- 1,250 kg quando a unidade-base é kg e a precisão é 3: permitido.
- 0,750 L quando a unidade-base é L e a precisão é 3: permitido.
- 13,5 unidades de um artigo contável: rejeitado.

A codificação física da precisão (tipo SQL, armazenamento escalado, constraints e conversores Room) pertence à modelagem física e não é decidida por esta política.

## 2. Unidade-base e conversões

- Cada produto tem uma única unidade-base.
- Apresentações e embalagens são específicas por produto e não criam stocks ou produtos paralelos.
- Cada apresentação utilizada em operações tem um factor directo e explícito para a unidade-base. A interface pode mostrar uma hierarquia, mas o cálculo operacional não depende de conversões encadeadas.
- Factores devem ser exactos e versionados. Uma alteração cria nova versão; movimentos históricos preservam o factor utilizado.
- Não inferir conversões pelo nome, categoria, código de barras ou descrição.
- Conversões entre unidades da mesma dimensão podem usar factores fixos (por exemplo, kg/g e L/mL).
- Conversões de embalagem (por exemplo, caixa de 12 unidades) só podem ser usadas quando configuradas e validadas para aquele produto.
- Dimensões diferentes (por exemplo, kg e L) não são convertíveis automaticamente. Uma relação específica baseada, por exemplo, em densidade exige validação própria e não integra o motor genérico inicial.
- Se o resultado da conversão não puder ser representado exactamente na precisão do produto, a operação é bloqueada e explicada; não há arredondamento silencioso.
- A unidade-base e a precisão não podem ser alteradas por edição comum depois de existirem movimentos. Exigem migração/reconciliação controlada, autorização, preservação histórica e auditoria.

## 3. Embalagens e quantidades parciais

- Receber uma embalagem acrescenta o conteúdo equivalente à unidade-base.
- Abrir uma embalagem não altera o stock.
- Consumo parcial reduz a quantidade efectiva na unidade-base.
- Uma embalagem aberta representa o conteúdo restante, não a capacidade nominal.
- Transferir embalagem aberta movimenta a quantidade restante confirmada/medida.
- A identificação individual de cada recipiente e a calibração individual FGCB são extensões opcionais; quando activadas, a quantidade contida no recipiente é parte do saldo já contabilizado, nunca stock adicional.

## 4. Movimentos, contagens e histórico

- Compras/recepções, saídas, consumos, perdas, transferências e contagens usam o mesmo mecanismo de normalização.
- Cada movimento confirmado preserva quantidade original, unidade/apresentação, versão e factor usados, quantidade normalizada, instante, responsável e referência aplicável.
- Mudanças futuras nas apresentações não reescrevem movimentos antigos.
- A conferência converte a quantidade física para a unidade-base e compara-a com o esperado no corte.
- **Diferença = físico normalizado − esperado no corte.**
- A contagem não altera o saldo. O ajuste é evento separado, autorizado e auditável, aplicado ao saldo corrente depois de revalidar movimentos posteriores.
- A FGCB é método opcional de observação/estimativa física, não prova de venda nem movimento automático.

## 5. Validação prática

- Rejeitar zero quando a operação exigir quantidade positiva.
- Rejeitar quantidades negativas nos campos de operação; o tipo de movimento define entrada/saída.
- Exibir unidade e quantidade convertida antes da confirmação quando a apresentação for diferente da unidade-base.
- Exibir mensagem clara para precisão excedida ou conversão incompatível.
- Não gravar movimento parcial se a conversão falhar.
- Preço, custo, moeda e arredondamento monetário são domínios separados e não herdam automaticamente a precisão de quantidades.

## 6. Critérios de aceitação documental

- **UM-01:** produto contável aceita inteiro e rejeita fraccionário.
- **UM-02:** produto mensurável aceita até a precisão configurada (máximo inicial 3).
- **UM-03:** precisão excedente é rejeitada sem arredondamento silencioso.
- **UM-04:** conversão de apresentação só ocorre com factor explícito por produto.
- **UM-05:** factores são directos para a unidade-base e versionados.
- **UM-06:** movimento histórico conserva snapshot do factor.
- **UM-07:** conversão incompatível ou inexata bloqueia a operação sem movimento.
- **UM-08:** unidade-base/precisão não podem ser alteradas por edição simples após movimentos.
- **UM-09:** quantidade em movimentos, conferências e relatórios apresenta unidade coerente.
- **UM-10:** preço/custo não herda automaticamente a precisão de quantidade.

Estes critérios são documentais; não foram executados, testados ou homologados.

## 7. Limites e pendências

Esta política não aprova nomes finais de tabelas, tipos SQL, constraints, índices, Room entities, migrações ou código. Esses elementos pertencem ao modelo físico global e exigem revisão própria.

Preços, custos, moedas, valorização de stock, lotes/validade, POS e multiestabelecimento permanecem fora do âmbito desta política. Casos regulatórios ou de medição que exijam precisão superior a três casas decimais devem ser apresentados como excepção fundamentada antes da implementação.

**Princípio:** unidade explícita, apresentação configurada, conversão directa e versionada, quantidade exacta e nenhum arredondamento escondido.
