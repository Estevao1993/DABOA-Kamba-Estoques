# Banco de dados — modelo conceptual (esquema físico NÃO APROVADO)

**Nome de ficheiro candidato:** `daboa_kamba_estoques.db` (identificador documental; não afirma o nome efetivo da base operacional).  
**Tecnologia-base:** SQLite local com Room — **aprovada pelo proprietário em 2026-10-25**.  
**Estado deste documento:** entidades e invariantes conceptuais; o esquema físico não está fechado/aprovado por este documento. Tipos, constraints, índices, migrações e transações exigem modelagem e revisão próprias. A existência de implementação Room em branches específicas deve ser verificada pela evidência de código dessa branch; este documento não declara implementação nem homologação.

## Entidades candidatas
- `usuarios`, `papeis` / permissões e sessões (definir política).
- `categorias`, `setores`, `produtos`.
- `lotes` e informações de fabricação/validade por produto.
- `estoques_iniciais` com produto, setor, quantidade, data e responsável.
- `movimentacoes` com tipo, produto, setor, quantidade, instante, motivo, responsável e referência.
- `transferencias` com origem, destino, produto, quantidade e ligação às movimentações.
- `inventarios`, `inventario_itens`.
- `conferencias`, `conferencia_itens`.
- `ajustes` autorizados e rastreáveis.
- `auditoria` com ator, ação, entidade/referência e instante.
- Metadados de versão, configurações e backup conforme desenho final.

## Invariantes
1. Quantidade nunca deve ser interpretada sem produto, unidade e setor; lote quando aplicável.
2. Transferência é uma única operação transacional: subtrai na origem e soma no destino; o total global mantém-se.
3. Movimentações não devem ser apagadas silenciosamente; reversões/correções exigem trilho de auditoria.
4. Conferência/inventário comparam quantidades, não executam ajuste automático.
5. Evitar dupla contagem entre saídas, perdas, extravios e desperdícios.
6. Integridade referencial, validação de quantidades e versionamento de esquema.
7. Operações de backup e restauração devem considerar transações pendentes e integridade.

## Questões a decidir antes de criar tabelas
- Detalhes de integração da UI/camadas com Room e contratos de acesso a dados, sem reabrir a decisão já tomada sobre a tecnologia-base.
- Tipos e precisão de quantidades e unidades de medida.
- **Preços:** decidir primeiro se pertencem ao âmbito funcional da V1.0; só depois definir tipos e precisão, caso sejam aprovados.
- Saldos por setor e por lote; critérios de FEFO e expiração.
- Política de saldo negativo, cancelamentos, exclusões e ajustes.
- Papéis, autorização e política de recuperação de credenciais.
- Aplicação no modelo do corte temporal, movimentos posteriores, versões submetidas e fecho/reabertura da conferência, conforme a política funcional que vier a ser aprovada.
- Estrutura de índices, migrações e estratégia de backup.

**Não guardar a base de dados operacional no repositório.** O documento não autoriza a criação física do esquema.

## Nota de modelagem pendente — unidades e precisão
A modelagem futura deverá representar quantidade e unidade de forma inequívoca e suportar cálculo decimal exato. A política funcional proposta aceita inteiros para itens contáveis e até três casas decimais para unidades mensuráveis; precisão superior deve ser rejeitada sem arredondamento silencioso. Conversões exigem configuração explícita por produto. **Esta nota não seleciona tipo SQL, tipo de coluna, estratégia de armazenamento, Room, SQLite ou migração.** Essas decisões permanecem para a etapa de arquitetura/modelagem aprovada. Ver [política de unidades e precisão](politica-unidades-e-precisao.md).


## Reconciliação documental — modelo conceptual A–D (2026-10-26)

O modelo de dados conceptual e as invariantes foram consolidados em [Fecho documental das decisões operacionais A–D](decisoes-operacionais-fecho-a-d.md). O contrato de abertura inicial usa sessão e linhas de carga, confirmadas atomicamente e ligadas a eventos de abertura; entradas posteriores são movimentos normais. O saldo não é editável no cadastro do produto: a fonte contabilística é o conjunto de eventos confirmados e válidos.

Esta consolidação **não fecha o esquema físico**. Nomes finais das tabelas, tipos de coluna, constraints, índices, migrações Room e eventual projeção/cache de saldo precisam de modelagem e validação próprias antes de implementação. O registo histórico desta página continua a descrever a implementação observada na branch indicada na respetiva secção; não deve ser interpretado como inventário do código atual de outra branch.

## Reconciliação entre modelo conceptual e Room implementado — 2026-10-31

A arquitetura-base SQLite local + Room foi aprovada pelo proprietário em 2026-10-25. O esquema físico global da V1.0, contudo, continua **NÃO APROVADO** e sujeito a modelagem e revisão próprias.

Na branch feat/fase-02-categorias, a implementação parcial identificada é: AppDatabase com Room sobre SQLite, versão 4; base configurada como daboa_kamba_estoques.db; entidades de autenticação, categorias, setores e produtos; migrações 1→2, 2→3 e 3→4. Movimentos, saldos, transferências, perdas, lotes/validade, inventário, conferência diária, ajustes, relatórios e backup/restauro completos não são demonstrados por este inventário.

**Evidência de CI:** a execução #108 validou o commit 3172afa01dbd5a7d885862c7eea454b3a57897ed. O HEAD atual da branch (6b3e09e93baae00dad7c509f338121ff754ac1dc) está três commits documentais à frente e zero commits atrás; a comparação identificou apenas alteração documental, sem alteração de código Android. A execução não deve ser descrita como execução direta do SHA atual.

As entidades da secção conceptual continuam candidatas para o modelo global. A implementação parcial não aprova nomes finais, tipos, precisão, constraints, índices, relações, projeções de saldo, transações ou migrações futuras. A base de dados operacional não deve ser guardada no repositório.

Esta secção substitui qualquer leitura desatualizada que trate Room/SQLite como tecnologia ainda não aprovada ou que confunda a implementação parcial com o esquema global V1.0. Não autoriza alterações físicas nem implementação adicional.
