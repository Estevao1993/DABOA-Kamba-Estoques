# Módulos funcionais — V1.0

**Estado:** inventário funcional, não indicação de implementação. Agrupamentos de menu e módulos podem diferir.

1. Login e sessão local.
2. Utilizadores e permissões.
3. Dashboard.
4. Categorias.
5. Produtos (cadastro, edição controlada, validação de identificadores e tratamento de registos inseridos com erro, conforme política a aprovar).
6. Setores/localizações.
7. Estoque inicial.
8. Entradas.
9. Saídas.
10. Transferências.
11. Perdas e extravios (classificações distintas, sem dupla contagem).
12. Desperdícios.
13. Lotes, validades e alertas.
14. Estoque esperado e consulta de saldos.
15. Inventário físico e ajustes autorizados.
16. Conferência diária.
17. Consulta geral, por categoria e código.
18. Consulta por setor.
19. Leitor de código de barras.
20. Relatórios PDF.
21. Gráficos.
22. Auditoria.
23. Backup e restauração.
24. Configurações.

**Nota de contagem:** a apresentação anterior usou “22 módulos” com Login/Utilizadores, Perdas/Extravios e algumas consultas agrupados. Esta lista desdobra responsabilidades para inspeção; não acrescenta funcionalidades novas nem altera o âmbito. A taxonomia final de menu será aprovada nos mockups.

## Fluxo principal
Login → Dashboard → cadastro mestre → estoque inicial → movimentações → consulta/inventário/conferência → relatórios/auditoria.

## Conferência diária
Data, setor, produto, corte temporal, saldo esperado, entradas, transferências recebidas/enviadas, saídas, perdas, extravios, desperdícios, físico, diferença, responsável e observação. Para evitar duas listas concorrentes, o ciclo de vida candidato é o da [política específica de conferência diária](politica-ciclo-vida-conferencia-diaria.md): Rascunho, Em contagem, Submetida, Em revisão, Encerrada, Reaberta e Cancelada. “Conforme”, “Falta” e “Sobra” são resultados/classificações da comparação, não estados do ciclo de vida. O ciclo de vida e a possibilidade de **Encerrada com pendências** têm direções aceites documentalmente na política específica, mas não são implementação nem aprovação da arquitetura global. Permanecem pendentes a matriz final de permissões, escopo, condições de segunda aprovação, detalhe de reabertura e regras temporais offline.

## Dependências
Cadastro mestre precede movimentações; estoque e movimentações precedem inventário/conferência; auditoria técnica acompanha as operações desde a fundação, embora a interface de consulta seja posterior.


## Resolução prática de divergências — proposta documental

No módulo de Inventário/Conferência, apresentar esperado, físico e diferença de forma imediata e permitir encaminhar a divergência para revisão. Se um utilizador autorizado validar a causa/quantidade, disponibilizar a ação separada **Regularizar stock**, com motivo curto e registo de auditoria. O fluxo deve minimizar passos e texto obrigatório, sem ajuste automático. Exemplo: 11 esperadas, 13 contadas → diferença +2; após ajuste autorizado +2, a transferência de 13 pode prosseguir se o saldo permanecer suficiente. Sem ajuste válido, não permitir que a transferência normal ultrapasse o saldo reconhecido. Ver o documento docs/politica-resolucao-divergencias-inventario.md; proposta não implementada nem homologada.

## Ciclo de vida da conferência diária — proposta para validação
A conferência diária deve explicitar o corte temporal, distinguir rascunho/em contagem/submetida/em revisão/encerrada/reaberta e preservar o histórico de correções e reaberturas. Movimentos posteriores ao corte não alteram o saldo esperado histórico; um ajuste validado deve aplicar o delta ao saldo corrente após revalidar movimentos posteriores, nunca substituir o saldo corrente pela quantidade física antiga. A possibilidade de **Encerrada com pendências** foi aceite documentalmente; permanecem pendentes as permissões por ação, o escopo, as condições de segunda aprovação, a reabertura detalhada e o tratamento temporal offline. Ver [política de ciclo de vida da conferência diária](politica-ciclo-vida-conferencia-diaria.md).
