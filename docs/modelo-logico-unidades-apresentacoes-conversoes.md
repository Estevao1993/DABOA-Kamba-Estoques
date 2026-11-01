# Modelo lógico — unidades, apresentações e conversões

**Projeto:** DABOA Kamba Estoques v1.0  
**Etapa:** consolidação lógica do mecanismo universal de quantidades  
**Estado:** MODELO LÓGICO CONSOLIDADO PARA REVISÃO ARQUITETURAL  
**Base de referência:** commit `8a1c233c520d9cc9f4dda8885051d591c82f629e` (`main`, 2026-10-30)  
**Âmbito desta entrega:** documentação e modelo lógico. Não cria tabelas, SQL, entidades Room, migrações, código, APK ou testes executados.

## 1. Decisão arquitetural central

Adotar um único mecanismo universal:

**UM PRODUTO → UMA UNIDADE-BASE → VÁRIAS APRESENTAÇÕES CONFIGURÁVEIS → UM ÚNICO LIVRO DE MOVIMENTOS DE STOCK.**

Cada produto possui uma unidade-base explícita. Compras, recepções, transferências, saídas, consumos, perdas e contagens podem ser introduzidos noutras apresentações, mas são normalizados para a unidade-base antes de afectar o stock.

A embalagem, a dose ou a forma de contagem não constituem stocks nem produtos paralelos.

## 2. Âmbito e limites

Este modelo fecha a estrutura lógica necessária para:
- definir unidade-base e precisão por produto;
- configurar embalagens e apresentações de utilização;
- converter quantidades com factores explícitos;
- preservar o histórico dos factores usados;
- movimentar quantidades parciais e transferir embalagens abertas;
- contar em apresentações diferentes;
- manter saldos por produto e localização;
- preparar integração futura com lotes, validade e medição FGCB.

Ficam fora deste modelo e não são aprovados por ele: custos, preços, margens, fornecedores, facturação, POS, contabilidade, regras fiscais, gestão completa de lotes/validade, multiempresa e implementação de FGCB. Esses domínios poderão consumir a mesma quantidade normalizada, mas exigem contratos próprios.

## 3. Unidade-base e precisão

### 3.1 Unidade-base por produto

Cada produto mantém uma única unidade-base, adequada à forma prática de controlar o seu conteúdo:
- artigos contáveis: `un`;
- líquidos: por exemplo `mL` ou `L`;
- massas: por exemplo `g` ou `kg`;
- comprimentos: por exemplo `m`.

Não é obrigatório escolher sempre a menor unidade. A unidade deve ser consistente e prática para operações, contagem e precisão.

### 3.2 Precisão funcional

- Produto contável: quantidade inteira; precisão 0.
- Produto mensurável: precisão configurável entre 0 e 3 casas decimais na unidade-base.
- Precisão superior a 3 casas decimais fica rejeitada na V1.0 até existir caso real, análise e decisão específica.
- Valores fora da precisão definida são rejeitados; nunca arredondados silenciosamente.
- Quantidades operacionais introduzidas devem ser positivas; o sentido é determinado pelo tipo de movimento. Diferenças de inventário podem ser negativas ou positivas.

A precisão é uma propriedade funcional estável do produto. Depois de existirem movimentos, alterá-la exige migração controlada e preservação do histórico.

### 3.3 Aritmética

O domínio deve usar aritmética decimal exacta, nunca `Float` ou `Double` para quantidades de stock. A estratégia física de armazenamento (tipos SQL, codificação escalada, constraints e conversores Room) será decidida na modelagem física, sem enfraquecer esta exigência.

## 4. Catálogo de unidades e dimensões

As unidades devem pertencer a uma dimensão de medida, pelo menos:
- contagem;
- massa;
- volume;
- comprimento.

Cada unidade tem código estável e símbolo de apresentação. O produto escolhe uma unidade-base pertencente à dimensão aplicável.

Conversões automáticas só são permitidas dentro da mesma dimensão. Por exemplo:
- `L ↔ mL`: permitido por factor fixo;
- `kg ↔ g`: permitido por factor fixo;
- `un ↔ caixa`: apenas por factor configurado para aquele produto;
- `kg ↔ L`: bloqueado por omissão. Uma relação baseada em densidade só poderá existir como regra específica do produto, validada e aprovada separadamente; não integra o mecanismo genérico V1.0.

Não inferir factores pelo nome, categoria, código de barras ou descrição do produto.

## 5. Apresentações e versões de conversão

### 5.1 Apresentação de produto

Cada apresentação pertence a um produto específico. Exemplos:
- Whisky: garrafa 750 mL;
- Whisky: garrafa 1.000 mL;
- Whisky: dose 40 mL;
- Água: caixa de 12 unidades;
- Arroz: saco de 25 kg;
- Óleo: garrafão de 5 L.

A apresentação contém uma designação clara, o produto a que pertence e os contextos de operação em que pode ser usada (por exemplo, compra, recepção, saída, consumo, transferência ou contagem). A utilização numa operação não fica automaticamente autorizada noutras.

Duas embalagens de capacidades diferentes são apresentações diferentes, mesmo que ambas sejam chamadas informalmente “garrafa”.

### 5.2 Factor directo para a unidade-base

Cada versão de apresentação guarda um factor directo e positivo para a unidade-base do produto:

**Quantidade na unidade-base = quantidade introduzida × factor da apresentação.**

Exemplos:
- 1 caixa de água = 12 `un`;
- 1 garrafa de whisky 750 mL = 750 `mL`;
- 1 dose de whisky = 40 `mL`;
- 1 saco de arroz 25 kg = 25 kg, ou 25.000 g se a unidade-base for `g`.

A interface pode mostrar uma hierarquia (caixa → garrafa → unidade), mas o motor operacional não deve depender de conversões encadeadas. Cada apresentação utilizada em operações tem factor directo para a unidade-base.

O factor deve ser representável exactamente. Se a conversão produzir uma quantidade que exceda a precisão do produto, a operação é bloqueada com explicação; não se arredonda.

### 5.3 Versionamento imutável

Uma apresentação pode ter várias versões de conversão ao longo do tempo. Exemplo: a dose passa de 40 mL para 50 mL.

- Uma versão já utilizada por movimento confirmado não pode ser editada nem apagada.
- A alteração cria nova versão, com instante de vigência e autor.
- Novas operações usam a versão vigente.
- Movimentos antigos conservam a versão e o factor originais.
- A desactivação impede uso futuro, mas não remove a apresentação do histórico.

A alteração da unidade-base ou da precisão depois de movimentos não é uma simples alteração de apresentação: exige processo próprio de migração, reconciliação física, autorização e auditoria.

## 6. Entidades lógicas e relações

Os nomes abaixo são nomes lógicos de trabalho, não nomes finais de tabelas SQL.

| Entidade lógica | Responsabilidade | Relações principais |
|---|---|---|
| **Produto** | Identidade, unidade-base, dimensão, tipo contável/mensurável, precisão e estado | Um produto tem uma unidade-base e várias apresentações |
| **Unidade de medida** | Código, símbolo e dimensão física | Referenciada pelo produto e pelas apresentações |
| **Apresentação do produto** | Designação comercial/operacional e contextos autorizados | Pertence a um produto; possui versões |
| **Versão de conversão** | Factor directo, vigência, autor e versão | Pertence a uma apresentação; é referenciada pelos movimentos e contagens |
| **Movimento de stock** | Evento confirmado de entrada, saída, perda, ajuste ou transferência | Refere produto, localização, quantidade normalizada e snapshot de conversão |
| **Linha de movimento** | Quantidade introduzida, unidade/apresentação e resultado normalizado | Refere a versão exacta da conversão usada |
| **Localização de stock** | Sector/armazém/local lógico dentro do estabelecimento | Tem saldos por produto; transferências ligam origem e destino |
| **Saldo/projecção de stock** | Leitura rápida do saldo calculado | É derivado dos movimentos válidos; não é fonte independente de verdade |
| **Linha de inventário/conferência** | Quantidade física contada, unidade usada e resultado normalizado | Refere produto, localização, corte e versão de conversão |
| **Observação de medição** | Método, valor observado e metadados de medição, por exemplo FGCB | Liga-se à linha de contagem; não cria movimento por si só |

### 6.1 Relações essenciais

- Um produto tem exactamente uma unidade-base vigente.
- Um produto pode ter zero ou várias apresentações.
- Uma apresentação pode ter várias versões históricas, mas apenas uma versão vigente por contexto e instante.
- Cada movimento confirmado guarda a unidade introduzida, a apresentação/versão utilizada e a quantidade normalizada na unidade-base.
- Cada saldo pertence à combinação produto + localização (+ lote, quando o controlo por lote for aplicável).
- Uma transferência possui origem e destino e é confirmada atomicamente; a quantidade normalizada debitada na origem é a mesma creditada no destino.
- Uma contagem conserva o valor observado e a conversão aplicada; não altera o saldo até existir ajuste separado e autorizado.

## 7. Contrato lógico de um movimento

Uma linha de movimento deve conservar, no mínimo:
1. produto;
2. localização de origem e/ou destino conforme o tipo;
3. quantidade original introduzida;
4. unidade e apresentação utilizadas;
5. identificador e versão do factor de conversão;
6. factor exacto usado (snapshot imutável);
7. quantidade normalizada na unidade-base;
8. tipo, instante, responsável, motivo e referência à operação de origem, quando aplicável.

A quantidade normalizada é o valor que afecta o stock. O valor original e o snapshot de conversão explicam como se chegou a esse resultado.

Movimentos confirmados não são reescritos quando uma apresentação muda. Correcções e reversões são eventos ligados ao original e preservam o snapshot original.

## 8. Embalagens fechadas, abertas e parciais

A embalagem é uma forma física de acondicionamento, não um segundo stock.

- Receber 1 garrafa de 750 mL acrescenta 750 mL.
- Abrir a garrafa não altera a quantidade.
- Consumir 40 mL retira 40 mL.
- Uma garrafa aberta com 400 mL representa 400 mL.
- Transferir essa garrafa aberta transfere 400 mL, não 750 mL.
- A embalagem vazia deixa de conter stock do produto; só será controlada como artigo separado se o próprio recipiente for um produto de inventário.

Na V1.0, o controlo agregado por produto e localização é suficiente para a quantidade. A identificação individual de cada garrafa/recipiente (serialização de contentores, estado aberto/fechado por recipiente e calibração individual FGCB) fica como extensão opcional, a aprovar quando existir requisito operacional. Se for activada, a quantidade contida no recipiente será uma repartição do saldo já contabilizado, nunca um stock adicional.

## 9. Transferências e localizações

O saldo é controlado por produto e localização. O saldo global do estabelecimento é a soma das localizações e das quantidades em trânsito, sem dupla contagem.

Uma transferência:
- usa sempre a unidade-base para o efeito contabilístico;
- pode ser introduzida numa apresentação configurada;
- conserva quantidade original e snapshot da conversão;
- identifica origem, destino, responsáveis, expedição e recepção;
- mantém o mesmo total global, salvo divergência física registada como evento próprio;
- não representa venda, consumo ou perda.

Em transferências de embalagens abertas, a quantidade transferida é o conteúdo físico restante confirmado/medido. A unidade “garrafa” não pode implicar automaticamente a capacidade nominal quando o recipiente está parcialmente utilizado.

## 10. Inventário, contagem e FGCB

A contagem pode ser introduzida em qualquer apresentação válida para contagem e é normalizada para a unidade-base.

**Diferença = quantidade física normalizada − quantidade esperada no corte.**

A contagem não altera o saldo. O ajuste, quando autorizado, é um evento separado e aplica o delta validado ao saldo corrente, considerando movimentos posteriores ao corte.

A FGCB é opcional e produz uma observação/estimativa física de conteúdo restante:
- associada ao produto e à embalagem/calibração compatíveis;
- com método e perfil de calibração identificados;
- convertida para a unidade-base;
- sem afirmar que a quantidade estimada corresponde a vendas;
- sem criar stock paralelo nem movimento automático.

Quando não houver calibração compatível, a aplicação deve permitir outro método de contagem aprovado (por exemplo, medição directa ou contagem em apresentação configurada).

## 11. Exemplos de validação do modelo

### Exemplo A — dose e garrafa
Produto: whisky; unidade-base: mL; precisão: 0.
- Garrafa 750 mL: factor 750.
- Dose 40 mL: factor 40.
- Meia dose 20 mL: factor 20.
- 1 garrafa + 3 doses − 1 dose = 830 mL de variação líquida positiva/negativa conforme os tipos de movimento.

### Exemplo B — alteração de dose
- Versão 1: dose = 40 mL.
- Versão 2: dose = 50 mL.
- Uma operação histórica de 2 doses da versão 1 continua a representar 80 mL.
- Uma operação futura de 2 doses da versão 2 representa 100 mL.
- O saldo já existente não é recalculado pela nova versão.

### Exemplo C — embalagem parcialmente usada
- Garrafa nominal de 750 mL, conteúdo medido de 400 mL.
- Transferência ao bar: 400 mL.
- O destino recebe 400 mL; não se cria nem se assume uma garrafa cheia.

### Exemplo D — caixa de unidades
- Produto: água; unidade-base: `un`.
- Caixa configurada: 12 `un`.
- Receber 2 caixas e 5 unidades acrescenta 29 `un`.

### Exemplo E — conversão incompatível
- Produto com unidade-base kg.
- Tentativa de converter automaticamente 1 L para kg sem densidade validada.
- Resultado: operação bloqueada; nenhum movimento é gravado.

### Exemplo F — precisão
- Produto contável: 3,5 `un` → rejeitado.
- Produto mensurável com precisão 3: 1,250 kg → aceite.
- Quantidade com quatro casas decimais → rejeitada, sem arredondamento.

## 12. Critérios de aceitação lógica

- **UL-01:** cada produto tem uma unidade-base explícita.
- **UL-02:** apresentações são específicas por produto e têm factor directo para a unidade-base.
- **UL-03:** não existem conversões inferidas pelo nome ou por categoria.
- **UL-04:** dimensões incompatíveis são bloqueadas sem regra específica validada.
- **UL-05:** precisão de quantidade é aplicada antes de confirmar qualquer movimento.
- **UL-06:** nenhum cálculo de stock depende de aritmética binária de ponto flutuante.
- **UL-07:** conversão inexata para a precisão do produto bloqueia a operação sem movimento parcial.
- **UL-08:** movimentos confirmados preservam snapshot da versão e do factor.
- **UL-09:** mudança de apresentação/factor cria nova versão e não reescreve o histórico.
- **UL-10:** embalagem aberta transfere a quantidade restante, não a capacidade nominal.
- **UL-11:** compra, saída, transferência e contagem usam o mesmo motor de normalização.
- **UL-12:** inventário não ajusta automaticamente o saldo.
- **UL-13:** a soma por localização e trânsito reconcilia com o saldo global.
- **UL-14:** FGCB é observação de medição opcional, não stock ou prova de venda.
- **UL-15:** alteração de unidade-base/precisão após movimentos exige processo controlado.

Estes critérios são critérios documentais de aceitação futura. Não foram executados nem testados nesta entrega.

## 13. Compatibilidade com o código já observado

A branch `feat/fase-02-produtos-arquitetura` contém uma `ProductEntity` com os campos `base_unit` e `quantity_type`, e uma `AppDatabase` Room versão 4 com a entidade de produto e migração 3→4. Essa evidência pertence àquela branch específica; não significa que o código esteja integrado em `main` nem que o modelo lógico aqui descrito já esteja implementado.

A entidade de produto existente é um ponto de partida aproveitável, mas ainda não representa apresentações configuráveis, versões de conversão, snapshots em movimentos, quantidades por localização ou contagens normalizadas. Não se deve criar uma segunda entidade de produto para embalagens ou doses.

## 14. Decisões consolidadas e gates restantes

### Consolidado nesta etapa
- Uma unidade-base por produto.
- Precisão inteira para contáveis e até três casas decimais para mensuráveis.
- Apresentações específicas por produto.
- Factores directos e exactos para a unidade-base.
- Versionamento imutável dos factores usados.
- Um único saldo por produto/localização, alimentado por movimentos normalizados.
- Embalagens abertas e transferências parciais pela quantidade restante.
- Contagem convertida para a unidade-base, sem ajuste automático.
- FGCB opcional como método de observação.
- Sem conversão automática entre dimensões diferentes.

### Fora do gate desta etapa
- Custos, preços e margem;
- contrato completo de compras e fornecedores;
- regras detalhadas de lote/validade;
- matriz completa de permissões e dupla aprovação;
- contrato completo de conferência, relógio offline e reabertura;
- backup/restauro;
- modelo físico Room/SQLite, constraints, índices e migrações;
- implementação, testes e homologação.

Estes itens não impedem fechar o desenho lógico de unidades e conversões, mas continuam a bloquear as capacidades que deles dependem.

## 15. Conclusão da etapa

O desenho lógico do mecanismo universal de unidades, apresentações e conversões fica **CONSOLIDADO** para servir de entrada à revisão do modelo de dados global.

A etapa não declara o modelo físico global V1.0 aprovado, não cria esquema Room/SQLite e não autoriza por si só a implementação de funcionalidades. O próximo gate é a revisão cruzada deste modelo com o modelo conceptual global e as políticas de movimentos, transferências, inventário e lotes antes de fechar o esquema físico.

**Princípio de referência:** uma unidade-base por produto; conversões explícitas e versionadas; quantidade normalizada em cada movimento; nenhum stock paralelo; nenhum arredondamento escondido.
