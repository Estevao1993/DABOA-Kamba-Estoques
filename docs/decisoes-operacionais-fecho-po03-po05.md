# Fecho técnico das decisões PO-03 a PO-05 — DABOA Kamba Estoques v1.0

**Data:** 2026-11-01  
**Autoridade:** Coordenador Técnico Principal, ao abrigo da delegação expressa do Product Owner para decisões técnicas e operacionais da V1.0.  
**Estado:** baseline operacional decidida; sujeita à revisão integrada do modelo físico. Não constitui aprovação formal do esquema físico nem autorização de merge/release.

## PO-03 — Localização obrigatória na abertura de stock

1. Toda a linha de abertura com quantidade positiva tem de identificar uma localizacao_id activa, pertencente ao armazém da sessão e ao mesmo estabelecimento do produto.
2. Se a sessão estiver limitada a um sector, a localização tem de pertencer a esse sector. Se a sessão não estiver limitada a sector, pode usar qualquer localização activa do armazém.
3. Sector é agrupamento organizacional; não substitui a localização física onde o stock fica guardado.
4. Quantidade zero não representa stock e não gera movimento. Na V1.0, linhas de abertura com zero são rejeitadas na validação, devendo ser omitidas; uma sessão só pode ser confirmada se tiver pelo menos uma linha positiva válida.
5. Quantidades negativas são proibidas na abertura. Correcções após confirmação são entradas, ajustes ou reversões autorizadas, nunca uma segunda abertura.
6. A sessão, os itens positivos, os movimentos saldo_inicial, as linhas e os vínculos de correspondência são confirmados numa única transacção. Cada item positivo liga-se a exactamente uma linha de movimento; cada sessão tem no máximo um cabeçalho de abertura confirmado.
7. A validação repete-se no momento de confirmação: produto activo e pertencente ao estabelecimento, lote conforme exige_lote, localização activa e compatível com armazém/sector, quantidade exacta e ausência de duplicação.
8. Esta regra aplica-se à abertura inicial, não altera a política de contagens de inventário regular, que já exige localização e conserva o seu próprio corte temporal.

## PO-04 — Semântica e âmbito das permissões

1. A autorização é fail-closed: ausência de concessão válida, actor inactivo, perfil/permissão inactivos, escopo incompatível ou conflito não resolvido resulta em negação.
2. As permissões são capacidades explícitas e podem ser atribuídas directamente ao utilizador ou por perfil. O nome do perfil, incluindo Administrador, nunca concede capacidade implicitamente.
3. A atribuição tem escopo explícito de estabelecimento e, quando a operação é localizada, pode ser restringida a armazém e/ou sector. A operação só é permitida se o escopo concedido contiver integralmente o recurso-alvo e o actor tiver a capacidade necessária.
4. Uma concessão directa e uma concessão por perfil podem somar capacidades, mas nenhuma concessão positiva pode ultrapassar uma negação explícita aplicável ao actor, capacidade ou escopo. Negação explícita prevalece sempre sobre qualquer concessão.
5. A ausência de uma atribuição mais específica não alarga uma atribuição mais restrita. Não existe wildcard global implícito; qualquer acesso a todos os estabelecimentos exige concessão explícita de escopo global, reservada a uma decisão/configuração administrativa própria.
6. A autorização é reavaliada dentro da transacção imediatamente antes da confirmação. Esconder botões na interface não substitui a validação no repositório/serviço.
7. Alterações de permissões, concessões e negações são auditadas com actor, alvo, escopo, capacidade, valor anterior/novo, motivo e instante. O actor não pode conceder a si próprio poderes que não possui nem remover a última salvaguarda administrativa.
8. A estrutura física deve representar escopo sem ambiguidade e impedir atribuições duplicadas NULL-safe. Se a implementação actual não conseguir provar o escopo ou resolver conflito, deve negar a operação.

## PO-05 — Segunda aprovação e separação de funções

1. Autoaprovação fica desactivada na V1.0. O solicitante nunca aprova o próprio pedido protegido.
2. A segunda aprovação é exigida, no mínimo, nos casos de: divergência suspeita/recorrente; ajuste que ultrapasse um limite operacional explicitamente configurado; ajuste que afecte conferência encerrada; reversão com movimentos posteriores dependentes; reversão com risco de saldo negativo; operação marcada para revisão reforçada; alteração de permissões privilegiadas; e restauro de backup.
3. Confirmação de abertura inicial e ajuste normal seguem a matriz de permissões já definida; uma segunda aprovação só é exigida quando a política de risco acima a activar. A aprovação simples continua a exigir actor autorizado distinto quando o fluxo já o determina.
4. Não se fixa limite numérico universal nesta fase. Enquanto o limite ou critério objectivo de suspeita/recorrência não estiver configurado e validado, a automação dependente desse parâmetro permanece desactivada e o caso que dela dependa é encaminhado para revisão; não se presume um valor.
5. O pedido protegido congela o payload relevante (entidade, linhas, quantidades, lote, localização, motivo e referências) por hash/versionamento. Qualquer alteração material invalida a aprovação e exige nova análise/aprovação.
6. Solicitante e aprovador têm de ser utilizadores distintos, activos, autorizados no mesmo escopo e com sessão válida. A aprovação, rejeição e execução ficam auditadas; pedido pendente não altera stock nem permissões. O restauro de backup segue staging, journal e rollback controlado, com auditoria por fase, sem presumir uma única transacção SQLite através da troca do ficheiro.
7. Não existe bypass de emergência ou autoaprovação administrativa na V1.0. Se não houver segundo actor autorizado disponível, a operação protegida aguarda.

## Prevalência e compatibilidade

- PO-03 complementa e restringe o contrato A de abertura inicial: localização é obrigatória para cada quantidade positiva; sector não é substituto da localização; zero é rejeitado como linha contabilística.
- PO-04 completa a matriz B com escopo explícito e precedência de negação.
- PO-05 detalha a matriz B.3 sem inventar limites numéricos e mantém a segunda aprovação proporcional ao risco.
- As regras não autorizam saldo negativo, alteração do histórico confirmado, sincronização multi-dispositivo ou acesso administrativo implícito.
- O esquema físico continua NÃO APROVADO até revisão integrada e aprovação formal própria.

### Salvaguarda do último gestor de utilizadores

Uma conta só pode perder, suspender ou ter removida a permissão explícita de gestão de utilizadores se existir outra conta activa, autenticável e autorizada com a mesma capacidade e escopo. A validação ocorre dentro da transacção; não existe bypass de emergência na V1.0. A operação é auditada e, por ser alteração privilegiada, exige segunda aprovação.
