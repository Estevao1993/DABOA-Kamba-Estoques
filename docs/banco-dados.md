# Banco de dados — modelo conceptual (esquema físico NÃO APROVADO)

**Nome de ficheiro candidato:** `daboa_kamba_estoques.db` (identificador documental; não afirma o nome efetivo da base operacional).  
**Tecnologia-base:** SQLite local com Room — **aprovada pelo proprietário em 2026-10-25**.  
**Estado deste documento:** modelo conceptual e lógico em consolidação. O esquema físico global não está fechado/aprovado. Tipos, constraints, índices, migrações, transações e entidades Room finais exigem modelagem e revisão próprias. A existência de implementação Room em branches específicas deve ser verificada pela evidência de código dessa branch; este documento não declara implementação nem homologação.

## Entidades conceptuais

- `usuarios`, `papeis` / permissões e sessões (política detalhada pendente).
- `categorias`, `setores`, `produtos`.
- Unidades de medida e dimensões.
- Apresentações específicas por produto e versões imutáveis de factores de conversão.
- `lotes` e informações de fabricação/validade por produto, quando aplicável.
- `estoques_iniciais` com produto, setor, quantidade-base, data e responsável.
- `movimentacoes` e linhas com tipo, produto, localização, quantidade original, unidade/apresentação, snapshot do factor e quantidade normalizada, instante, motivo, responsável e referência.
- `transferencias` com origem, destino, produto, quantidade-base e ligação às movimentações.
- Saldos/projecções por produto e localização, derivados dos eventos válidos; lote quando aplicável.
- `inventarios`, `inventario_itens`, `conferencias`, `conferencia_itens`.
- `ajustes` autorizados e rastreáveis.
- `auditoria` com ator, ação, entidade/referência e instante.
- Metadados de versão, configurações e backup conforme desenho final.

Os nomes acima são conceitos, não nomes finais de tabelas.

## Invariantes

1. Quantidade nunca deve ser interpretada sem produto, unidade-base e localização; lote quando aplicável.
2. Cada produto tem uma única unidade-base e precisão funcional definida.
3. Apresentações são específicas por produto e convertem directamente para a unidade-base por factor explícito e versionado.
4. Movimentos confirmados preservam quantidade original, unidade, versão/factor e quantidade normalizada.
5. Transferência é uma única operação transacional: subtrai na origem e soma no destino; o total global mantém-se, considerando trânsito sem dupla contagem.
6. Movimentações não devem ser apagadas silenciosamente; reversões/correções exigem trilho de auditoria.
7. Conferência/inventário comparam quantidades normalizadas, não executam ajuste automático.
8. Evitar dupla contagem entre saídas, perdas, extravios e desperdícios.
9. Integridade referencial, validação de quantidades e versionamento de esquema.
10. Operações de backup e restauração devem considerar transações pendentes e integridade.

## Decisões consolidadas para unidades e conversões

A direção funcional e o modelo lógico estão consolidados em:
- [Política de unidades de medida e precisão](politica-unidades-e-precisao.md).
- [Modelo lógico — unidades, apresentações e conversões](modelo-logico-unidades-apresentacoes-conversoes.md).

O modelo lógico estabelece: uma unidade-base por produto; inteiros para contáveis; até três casas decimais para mensuráveis; apresentações específicas por produto; factores directos e exactos para a unidade-base; versionamento imutável; normalização comum para movimentos e contagens; embalagens abertas movimentadas pelo conteúdo restante; FGCB opcional como observação e não stock paralelo.

## Questões ainda pendentes antes do esquema físico global

- Tipos SQL e codificação física da precisão/quantidades, constraints, índices e conversores Room.
- Integração final entre camadas, repositórios e transações.
- Preços/custos: decidir âmbito funcional e política de valorização antes de modelar dados financeiros.
- Saldos por setor e por lote; critérios de FEFO e expiração, e quais produtos exigem lote.
- Política detalhada de saldo negativo, cancelamentos, reversões e movimentos dependentes.
- Papéis, autorização, dupla aprovação e política de recuperação de credenciais.
- Aplicação do corte temporal, movimentos posteriores, versões submetidas e fecho/reabertura da conferência.
- Estratégia de índices, migrações e backup/restauro.

**Não guardar a base de dados operacional no repositório.** Este documento e o modelo lógico referenciado não criam nem autorizam a criação física do esquema.

## Reconciliação documental — modelo conceptual A–D (2026-10-26)

O modelo de dados conceptual e as invariantes foram consolidados em [Fecho documental das decisões operacionais A–D](decisoes-operacionais-fecho-a-d.md). O contrato de abertura inicial usa sessão e linhas de carga, confirmadas atomicamente e ligadas a eventos de abertura; entradas posteriores são movimentos normais. O saldo não é editável no cadastro do produto: a fonte contabilística é o conjunto de eventos confirmados e válidos.

Esta consolidação **não fecha o esquema físico**. Nomes finais das tabelas, tipos de coluna, constraints, índices, migrações Room e eventual projecção/cache de saldo precisam de modelagem e validação próprias antes de implementação. O registo histórico desta página continua a descrever a implementação observada na branch indicada na respectiva secção; não deve ser interpretado como inventário do código actual de outra branch.

## Estado da implementação observada

O código de produto identificado na branch `feat/fase-02-produtos-arquitetura` inclui uma entidade `ProductEntity` com `base_unit` e `quantity_type`, e uma `AppDatabase` Room versão 4 com migração 3→4. Essa observação é específica daquela branch; não demonstra integração em `main`, nem implementação de apresentações configuráveis, versões de conversão, snapshots em movimentos ou inventário normalizado.

O código observado é ponto de partida para revisão; não aprova a estrutura lógica nem substitui o modelo global aqui descrito. Antes de qualquer integração, comparar a branch com a base de integração escolhida e confirmar migrations, testes e evidência de CI para os SHAs exactos.


## Reconciliação das pendências do modelo — 2026-11-01

As políticas funcionais gerais para unidades/conversões, estoque inicial, permissões mínimas, ciclo de vida de movimentos, saldo negativo e corte/delta de conferência estão consolidadas documentalmente nos respectivos documentos. Por isso, não devem continuar a ser apresentadas genericamente como decisões inteiramente por tomar.

Antes de fechar o esquema físico, ainda é necessário traduzir essas invariantes para estruturas e constraints e resolver os detalhes que afectam a granularidade dos dados: lotes obrigatórios e excepções; identidade das pernas de transferência e reversões dependentes; estados/versões de conferência e movimentos posteriores; permissões/autorizações; ordenação temporal offline; correcção/desactivação de produtos; contrato de backup/restauro.

O esquema físico global permanece **NÃO APROVADO**: faltam nomes/estruturas finais, tipos e codificação decimal exacta, chaves e relações, constraints, índices, transacções, migrações Room e estratégia de projecção/cache reconciliável. Esta etapa documental não altera entidades Room nem prova integração de branches.


## Baseline operacional E–M para a modelagem física — 2026-11-01

Os contratos de lotes/validade, conferência, reversões dependentes, tempo offline, correcção de produtos, backup/restauro, relatórios e precisão foram consolidados em [Fecho técnico das decisões operacionais E–M](decisoes-operacionais-fecho-e-m.md). A modelagem física deve respeitar essa baseline: saldo por produto/localização e lote quando aplicável; sessão de conferência com corte imutável; eventos confirmados ordenados por sequência local persistida; snapshots de unidade/conversão imutáveis; reversões integrais e idempotentes; produto com histórico desactivável mas não apagável; autorização fail-closed e auditoria.

O contrato de backup/restauro tem requisitos de integridade definidos, mas a cifragem e recuperação da chave continuam bloqueadas; não desenhar dependência de formato proprietário nem implementar backup antes desse fecho. Capacidades bloqueadas (excepções a lote vencido, reversão parcial, sincronização multi-dispositivo, precisão >3 casas, custos/CSV e encerramento com divergência pendente) não devem receber permissões ou caminhos activos no esquema V1.0.

O esquema físico global continua **NÃO APROVADO**. A próxima entrega é um modelo candidato com entidades, chaves, relações, tipos/codificação decimal, constraints, índices, transacções, migrações e matriz requisito→teste; só depois de revisão integrada e aprovação própria poderá haver alteração de Room/SQLite executável.