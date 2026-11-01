# Política proposta — resolução simples de divergências de inventário

**Estado:** recomendação selecionada documentalmente sob delegação técnica do proprietário; aguarda revisão no gate da arquitetura. **Não implementada, testada ou homologada.**  
**Objetivo:** permitir resolver diferenças comuns de contagem no local de trabalho com poucos passos, sem sacrificar rastreabilidade nem alterar o saldo silenciosamente.

## 1. Regra prática

Quando a quantidade física não coincide com a quantidade do sistema, o DABOA deve mostrar a diferença e oferecer um percurso curto: **Conferir → Rever diferença → Regularizar (se autorizada) → Continuar a operação**.

A conferência, por si só, nunca muda o saldo. A regularização é uma operação separada e registada.

## 2. Exemplo de trabalho: sistema 11, físico 13, transferência pretendida de 13

1. O utilizador conta 13 e introduz a quantidade física. O sistema mostra: **Sistema: 11 | Contado: 13 | Diferença: +2**.
2. O utilizador escolhe uma ação simples: **“Rever diferença”**. Para reduzir burocracia, o motivo pode ser escolhido de uma lista curta (por exemplo, entrada não registada, erro de contagem, erro de movimento, motivo desconhecido) e uma nota é opcional, salvo quando a política de risco exigir explicação.
3. Se a diferença for confirmada e o utilizador tiver autorização, seleciona **“Regularizar stock”** e confirma o ajuste de +2. O sistema guarda referência à conferência, diferença anterior, quantidade ajustada, motivo, responsável e instante. A ação deve exigir confirmação clara, mas não um formulário longo.
4. O saldo reconhecido passa a 13. A transferência de 13 pode então ser registada normalmente, desde que o saldo continue suficiente e não haja outros bloqueios.
5. A transferência é atómica: débito na origem e crédito no destino são confirmados juntos; uma falha não pode deixar apenas uma das partes.

Se o utilizador não tiver autorização, pode guardar/submeter a divergência para revisão, mas não regularizar. A interface deve dizer claramente o que falta e quem pode resolver, sem obrigar a repetir a contagem.

## 3. Atalho prático sem ajuste automático

Para casos simples, a interface pode oferecer **“Confirmar contagem”** e, depois da validação, **“Regularizar diferença”** como ação separada no mesmo ecrã. Isto reduz navegação, mas mantém uma separação explícita entre contar e ajustar. Não criar um ajuste automaticamente ao submeter a contagem.

Quando a operação for urgente e o ajuste ainda não estiver autorizado, a transferência normal de 13 não deve consumir um saldo de 11. A solução segura é regularizar a divergência por um utilizador autorizado ou encaminhá-la para revisão rápida. Não se deve contornar o controlo criando uma transferência parcial fictícia.

## 4. Regras de segurança simples

- O ajuste deve ser do tamanho necessário para reconciliar o saldo aprovado com a contagem validada, salvo quando a investigação concluir que a diferença tem outra causa.
- Guardar motivo selecionável, responsável, data/hora, quantidade anterior, diferença e referência da conferência. Pedir texto livre apenas quando necessário; evitar burocracia desnecessária.
- Um ajuste confirmado não deve ser apagado ou editado silenciosamente. Erro num ajuste já confirmado é tratado por correção/reversão auditada, segundo política própria.
- Uma entrada posterior não fecha automaticamente uma divergência já aberta.
- Contagem, ajuste e transferência são três eventos diferentes; não fundir os seus históricos.
- Se a contagem mudar durante a revisão ou existirem movimentos concorrentes, recalcular/validar o saldo antes de confirmar o ajuste e novamente antes da transferência.
- Antes de confirmar a regularização, revalidar o saldo corrente, o corte da conferência e os movimentos posteriores relevantes; aplicar o delta validado ao saldo corrente, nunca substituir o saldo atual por uma contagem antiga.
- Se o ajuste puder produzir saldo negativo inesperado, ou se movimentos posteriores tornarem o resultado incerto, bloquear a confirmação automática e encaminhar para revisão autorizada. Isto não impede o registo do acontecimento real que causou a divergência segundo a política aplicável.
- Não resolver automaticamente uma divergência por entrada posterior, saldo entretanto positivo ou motivo inventado; manter referências e investigação rastreáveis.
- A autorização deve ser baseada em permissões ainda por definir. Até lá, não se presume que todo utilizador pode ajustar.
- O fluxo deve funcionar offline; a auditoria fica persistida localmente, sujeita ao contrato de persistência ainda por aprovar.

## 5. Casos de diferença

- **Sobra (+):** físico maior que o esperado. Investigar de forma leve e, se validado, ajuste positivo autorizado.
- **Falta (−):** físico menor que o esperado. Investigar de forma leve e, se validado, ajuste negativo autorizado.
- **Erro de contagem confirmado:** corrigir a contagem antes de criar ajuste, mantendo a correção rastreável quando a conferência já tiver sido submetida/encerrada.
- **Motivo desconhecido:** permitir encaminhar para revisão sem inventar explicação; se a regularização for autorizada, registar explicitamente “motivo não identificado” e deixar a investigação aberta conforme regra a definir.
- **Produto/unidade/lote incorretos:** não usar ajuste de quantidade para esconder erro de cadastro ou atribuição de lote; encaminhar para correção apropriada.

## 6. Critérios candidatos

- **DIF-01:** esperado 11, físico 13 → exibir diferença +2; não alterar saldo ao contar.
- **DIF-02:** utilizador autorizado confirma ajuste +2 → saldo reconhecido 13 e trilho de auditoria completo.
- **DIF-03:** utilizador sem permissão tenta ajustar → nenhum saldo alterado; divergência pode ser encaminhada para revisão.
- **DIF-04:** após ajuste válido, transferência de 13 → origem 0 e destino +13, com ambas as pernas na mesma transação.
- **DIF-05:** transferência de 13 tentada quando o saldo continua em 11 e não existe ajuste válido → rejeitar a transferência normal sem movimento parcial.
- **DIF-06:** falha durante transferência → nenhum estado parcial entre origem e destino.
- **DIF-07:** correção de contagem submetida ou ajuste confirmado → preservar trilho e referência; não apagar histórico.
- **DIF-08:** entrada posterior não fecha automaticamente a divergência anterior.
- **DIF-09:** movimento posterior à contagem → revalidar a conferência e o saldo corrente; não substituir o saldo atual pelo físico contado no corte.
- **DIF-10:** ajuste incerto ou que possa produzir saldo negativo inesperado → não confirmar automaticamente; encaminhar para revisão autorizada e preservar a possibilidade de registar o acontecimento real que ocorreu.

**Evidência exigida quando os testes forem autorizados:** estado antes/depois, movimentos e auditoria persistidos, resultado da transferência e registo de APROVADO/REPROVADO/BLOQUEADO. Estes critérios ainda não foram executados.

## 7. Decisões ainda por fechar

- Perfis que podem submeter, rever e autorizar ajuste.
- Quando uma divergência simples pode ser autorizada no próprio turno e quando exige segunda aprovação.
- Lista final de motivos, exigência de observação e limites de valor/quantidade.
- Reabertura de conferência e reversão de ajuste.
- Aprovação arquitetural do corte temporal e tratamento de movimentos durante a contagem; a proposta atual está descrita na [política de ciclo de vida da conferência diária](politica-ciclo-vida-conferencia-diaria.md) e prevê preservar o corte e aplicar eventual ajuste ao saldo corrente após revalidar movimentos posteriores.
- Regras por lote/unidade e concorrência.

## 8. Limites

Esta política escolhe uma experiência operacional de baixo atrito como recomendação documental, mas não aprova esquema de dados, tabelas, telas finais ou código. Não implementa ajuste, não cria base física, não autoriza transferência fora das regras e não substitui a aprovação do conjunto da arquitetura.

**Princípio de produto:** simples para quem trabalha; rastreável para quem precisa de controlar.


## Reconciliação normativa — 2026-11-01

A direcção operacional de baixa burocracia foi seleccionada documentalmente sob delegação explícita do proprietário e é a referência para a V1.0: contagem não altera o saldo; diferença abre uma divergência visível; investigação/validação e ajuste são eventos distintos; ajuste exige autorização, motivo e auditoria; só depois de regularização válida a operação dependente é revalidada. A transferência normal continua a exigir saldo suficiente e é atómica. Não se pode usar transferência fictícia nem ajuste artificial para contornar a divergência.

O exemplo sistema 11/físico 13 é ilustrativo, não autorização para ajustar automaticamente. O ajuste aplica o delta validado ao saldo corrente após revalidar movimentos posteriores ao corte.

**Pendente:** permissões concretas, motivos finais, segunda aprovação e limites (sem inventar números), autoridade para encerrar investigação, divergências não resolvidas, granularidade por lote/setor e testes DIF-* aprovados/executados. Esta direcção não aprova esquema físico nem implementação.
