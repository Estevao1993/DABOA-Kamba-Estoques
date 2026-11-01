# 10. Pendências e decisões dependentes de aprovação

## 10.1 Decisões técnicas fechadas nesta etapa por delegação do Product Owner

As ambiguidades e regras técnicas de escopo abaixo foram resolvidas pelo arquitecto, ao abrigo da delegação explícita do Product Owner para escolher a alternativa que melhor favorece a V1.0. Estas decisões fecham apenas a ambiguidade técnica/documental; não aprovam o esquema físico global nem autorizam implementação.

### DEC-FIS-TRANSFER-01 — Cardinalidade de transferência

- Decisão: um agregado transferencias_estoque representa um único produto.
- Permissão: várias linhas, vários lotes e várias localizações internas, desde que todas pertençam ao mesmo produto e aos mesmos armazéns de origem/destino.
- Fundamento: a tabela existente contém um único produto_id e uma única quantidade_escala; impor coerência a esta estrutura é mais simples, auditável e menos arriscado do que introduzir agora uma tabela de linhas de transferência e redesenhar os fluxos.
- Limite: transferência multi-produto fica fora da V1.0 e exigirá entidade de linhas de transferência e revisão específica.

### DEC-FIS-TRANSFER-02 — Transferência entre estabelecimentos

- Decisão: bloquear transferência entre estabelecimentos na V1.0.
- Permissão: transferência apenas entre dois armazéns distintos do mesmo estabelecimento, com produto pertencente a esse estabelecimento.
- Fundamento: não existe ainda modelo explícito de propriedade, catálogo, autorização, equivalência de produtos, auditoria e consolidação entre estabelecimentos. Permitir cruzamento agora criaria ambiguidades de stock e de responsabilidade.
- Limite: transferências entre estabelecimentos exigem desenho próprio e aprovação posterior.

### DEC-FIS-SCOPE-03 — Integridade de propriedade

- Categorias e produtos pertencem ao mesmo estabelecimento; lotes pertencem ao produto; sectores e localizações pertencem ao armazém; armazéns pertencem ao estabelecimento.
- Estoque inicial e inventário ficam limitados ao armazém da respectiva sessão.
- Cada movimento confirmado fica dentro de um único estabelecimento; produto e localização têm de pertencer ao mesmo estabelecimento.
- A integridade deve ser garantida por FKs compostas onde possível e triggers SQLite para regras entre tabelas.



### DEC-FIS-UNIQUE-04 — Unicidade NULL-safe em atribuições de permissão

- Decisão: perfil_id NULL representa permissão directa atribuída ao utilizador.
- A identidade continua a ser (usuario_id, perfil_id, permissao_id), mas perfil_id é comparado NULL-safe por triggers SQLite.
- A mesma permissão directa não pode ser duplicada; a mesma permissão em perfis diferentes continua permitida.
- A regra evita que a semântica de NULL do SQLite enfraqueça a unicidade pretendida.

## 10.2 Pendências que continuam abertas

1. Matriz detalhada de permissões e autorizações por operação.
2. Revisão funcional de lotes: confirmar a política FEFO, a validade inclusiva e os poderes de excepção/override propostos para V1.0.
3. Relógio offline e ordenação temporal confiável entre instalações; a outbox garante apenas ordem local por dispositivo.
4. Correção de produtos e desativação sem perder histórico.
5. Backup/restauro detalhado e verificação de integridade.
6. Regras finais de segunda aprovação e autoaprovação.
7. Excepções reais à precisão máxima de 3 casas decimais.
8. Definição final do modelo Room/SQLite e nomes de Entity/DAO.
9. Critérios finais e plano de testes de homologação.
10. Reconciliação de histórico legado quando a ordem cronológica não puder ser comprovada.


## 10.3 Recomendações técnicas ainda não aprovadas

### Permissões

- separar permissões de leitura, escrita, ajuste, reversão e restauração
- exigir autorização explícita para ações críticas
- admin não deve conceder permissões críticas por omissão

### Lotes e validade

- tornar o lote obrigatório por produto quando o negócio exigir
- bloquear saída normal de lote vencido por defeito
- manter registo de excepção autorizada e auditada

### Reversões

- aplicar DEC-FIS-REVERSAL-01 e manter correspondência por linha em `reversao_linhas`
- bloquear reversão parcial, segunda reversão do mesmo original e reversão de movimento com dependências `saldo` activas
- reverter transferências apenas como agregado atómico de duas pernas
- encaminhar dependências para revisão/compensação em ordem inversa; não automatizar cascata

### Offline

- guardar created_at local e source_clock quando aplicável
- manter ordem interna e sinalizar eventos com relógio suspeito

### Backup/restauro

- usar sha256 e verificação
- permitir restauração apenas após confirmação reforçada
- manter cópia de segurança da base atual antes da restauração

### DEC-FIS-REVERSAL-01 — Correspondência explícita e reversão integral

- V1.0 permite apenas reversão integral, nunca parcial.
- Cada cabeçalho original só pode ter uma reversão; cada cabeçalho de reversão só pode corresponder a um original.
- Cada linha original tem exactamente uma linha compensatória e vice-versa, persistidas em `reversao_linhas` com FKs compostas.
- A compensação preserva produto, lote, quantidade, apresentação/conversão e snapshots, invertendo origem/destino.
- O original permanece `confirmado` no livro; a relação aprovada assinala que foi integralmente compensado.
- Movimentos posteriores no mesmo balde produto/lote/localização geram dependências `saldo`; devem ser revertidos primeiro. Não existe cascata automática.
- Transferências são revertidas pelas duas pernas na mesma transacção e só passam a `revertida` quando ambos os mapas e cabeçalhos estão completos.
- A quantidade total da reversão é derivada das linhas; não se guarda uma quantidade agregada redundante em `revertes_movimento`.

### DEC-FIS-INVENTORY-02 — Corte temporal e aplicação de delta

- Cada movimento confirmado recebe `sequencia_livro` monotónica e imutável na base SQLite local.
- Sessão guarda watermark inicial/final; cada contagem guarda sequência própria, instante de registo e saldo esperado derivado até essa sequência.
- `diferenca_escala = quantidade_contada_escala - quantidade_esperada_escala`.
- Diferença positiva gera `ajuste_pos`; negativa gera `ajuste_neg`; quantidade do movimento é sempre absoluta.
- Ajuste aprovado aplica apenas delta ao saldo corrente. Movimentos posteriores à contagem não são apagados nem substituídos pelo snapshot antigo.
- Divergência e ajuste têm cardinalidade 1:0..1; o mesmo ajuste/movimento não pode ser aplicado duas vezes.
- Fecho exige contagens e divergências em estados finais. Sessão fechada não é reaberta para alterar histórico; nova contagem exige nova sessão.
- Sequência só ordena a base local; não representa ordem global entre dispositivos offline.

### DEC-FIS-LOT-03 — Lote obrigatório, validade e FEFO (proposta técnica)

- `exige_lote=1` torna o lote obrigatório nas novas operações de stock, abertura e inventário; reversão histórica preserva o lote original.
- Activar a obrigatoriedade é bloqueado enquanto existir saldo positivo sem lote.
- Validade é inclusiva até ao fim de `data_validade`; bloqueio ocorre quando a data local de confirmação for posterior.
- FEFO ordena por validade ascendente, lotes sem validade no fim, desempate FIFO pela primeira sequência positiva e ID.
- Saída/transferência normal de lote vencido, bloqueado ou fechado é bloqueada; excepção só para vencido e sempre autorizada/auditada. Perda, desperdício, ajustes positivos/negativos e reversão continuam possíveis.
- A data local é uma limitação offline, não uma fonte de tempo inviolável; sincronização futura deverá tratar anomalias de relógio.
- Esta proposta técnica é conservadora e fica sinalizada para revisão funcional do Product Owner; não aprova o modelo global.

## 10.4 Conclusão da fase documental

As decisões DEC-FIS-TRANSFER-01, DEC-FIS-TRANSFER-02, DEC-FIS-SCOPE-03, DEC-FIS-UNIQUE-04, DEC-FIS-REVERSAL-01, DEC-FIS-INVENTORY-02, DEC-FIS-LOT-03 e DEC-FIS-OFFLINE-04 estão registadas por delegação explícita do Product Owner. A proposta física continua sujeita a revisão independente, validação de coerência integral e aprovação formal do Product Owner. Foi validado um protótipo SQL isolado para a regra de reversão (21/21 verificações), outro para inventário temporal/aplicação de delta (17/17) e um terceiro para correspondência da linha de ajuste (9/9) e um quarto para lote obrigatório/validade/FEFO (9/9). São protótipos mínimos; não constituem implementação, migração real, teste instrumentado Room/Android ou homologação.

## 10.4 Conclusão da fase documental

As decisões DEC-FIS-TRANSFER-01, DEC-FIS-TRANSFER-02, DEC-FIS-SCOPE-03, DEC-FIS-UNIQUE-04, DEC-FIS-REVERSAL-01, DEC-FIS-INVENTORY-02 e DEC-FIS-LOT-03 estão registadas por delegação explícita do Product Owner. A proposta física continua sujeita a revisão independente, validação de coerência integral e aprovação formal do Product Owner. Foi validado um protótipo SQL isolado para a regra de reversão (21/21 verificações), outro para inventário temporal/aplicação de delta (17/17) e um terceiro para correspondência da linha de ajuste (9/9) e um quarto para lote obrigatório/validade/FEFO (9/9). São protótipos mínimos; não constituem implementação, migração real, teste instrumentado Room/Android ou homologação.



### DEC-FIS-LOT-03 — Lote obrigatório, validade e FEFO (proposta técnica)

- `exige_lote=1` torna o lote obrigatório nas novas operações de stock, abertura e inventário; reversão histórica preserva o lote original.
- Activar a obrigatoriedade é bloqueado enquanto existir saldo positivo sem lote.
- Validade é inclusiva até ao fim de `data_validade`; bloqueio ocorre quando a data local de confirmação for posterior.
- FEFO ordena por validade ascendente, lotes sem validade no fim, desempate FIFO pela primeira sequência positiva e ID.
- Saída/transferência normal de lote vencido, bloqueado ou fechado é bloqueada; excepção só para vencido e sempre autorizada/auditada. Perda, desperdício, ajustes positivos/negativos e reversão continuam possíveis.
- A data local é uma limitação offline, não uma fonte de tempo inviolável; sincronização futura deverá tratar anomalias de relógio.
- Esta proposta técnica é conservadora e fica sinalizada para revisão funcional do Product Owner; não aprova o modelo global.


### DEC-FIS-OFFLINE-04 — Envelope idempotente e fila ordenada por instalação

- `envelope_sha256` cobre a identidade semântica completa do evento e o payload canónico.
- Repetição idêntica devolve ack; reutilização de chave/sequência com envelope diferente gera `offline_eventos_conflitos` append-only.
- Conflito não sobrescreve evento/ack já processado; evento ainda não processado fica `suspeito`.
- Worker usa lease/token e não ultrapassa sequência anterior não processada; falha definitiva/suspeita bloqueia a fila da instalação.
- `sequencia_local` é por instalação e não define ordem global entre dispositivos; `sequencia_livro` é outra sequência, apenas local à base.
- A sincronização remota e a deduplicação no servidor continuam fora do que está implementado; este contrato é especificação documental.
