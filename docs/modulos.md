# Módulos e capacidades — DABOA Kamba Estoques v1.0

**Estado:** catálogo funcional consolidado. A lista descreve o âmbito aprovado, não o estado de implementação.

## Fundação já presente no código auditado

1. Autenticação local, sessão e segurança.
2. Categorias.
3. Setores.
4. Produtos.
5. Persistência Room/SQLite e migrações até à versão 4.
6. Componentes de backup/restauro V1 em desenvolvimento, ainda sujeitos a validação integral.

## Capacidades aprovadas para o produto

1. Gestão de utilizadores e permissões — Administrador, Gerente, Operador e Auditor.
2. Dashboard operacional.
3. Cadastro mestre: categorias, setores, localizações e produtos.
4. Stock inicial por movimento SALDO_INICIAL.
5. Entradas.
6. Saídas.
7. Transferências em duas fases, com stock em trânsito e receções parciais.
8. Ocorrências, perdas, extravios e desperdícios, sem dupla contagem.
9. Lotes, fabricação, validade e FEFO configurável por produto.
10. Consulta de stock disponível, em trânsito, em quarentena e por lote/localização.
11. Inventário físico, revisão, aprovação e ajustes autorizados.
12. Conferência diária integrada no Inventário.
13. Consultas e pesquisa geral, por produto, categoria, código, localização e lote.
14. Leitura de código de barras para consulta e operações suportadas.
15. Relatórios de gestão exportáveis em PDF, preferencialmente offline.
16. Auditoria.
17. Backup e restauro local, íntegros e versionados.
18. Configurações.

## Conferência diária dentro do Inventário

Não existe um módulo autónomo de conferência diária. O fluxo de inventário incorpora as capacidades de conferência: corte temporal, saldo esperado, contagem física, diferença, responsável, observações, revisão, encaminhamento de divergências e histórico.

A conferência não cria ajuste automaticamente. O ajuste é um movimento separado, autorizado e auditável. Divergências não reconciliadas continuam identificadas; não são convertidas automaticamente em perdas.

## Fluxo de alto nível

Autenticação → Dashboard → cadastro mestre → saldo inicial → movimentos → consultas e inventário → relatórios e auditoria → backup/restauro.

## Limites

Não fazem parte desta fase: sincronização cloud, ERP externo, BI avançado, CSV como módulo independente, preços/moeda como módulo independente e automações não essenciais.

**Regra de estado:** apenas código existente e testes executados com evidência permitem marcar uma capacidade como implementada/testada.