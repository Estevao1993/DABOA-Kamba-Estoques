# Política proposta — ajustes, cancelamentos e reversões

**Estado documental atualizado (2026-10-31):** a arquitetura-base Android/Kotlin/Jetpack Compose com Room/SQLite foi aprovada em 25 de outubro de 2026. Esta política reúne direções funcionais documentadas, mas os detalhes operacionais ainda pendentes não ficam automaticamente aprovados. Não implementada, testada ou homologada; não autoriza, por si só, código nem esquema físico.

## 1. Objetivo

Unificar três situações diferentes sem apagar o histórico nem criar burocracia desnecessária: cancelar uma operação ainda não confirmada, regularizar uma divergência de inventário e corrigir uma movimentação já confirmada.

## 2. Princípios recomendados

1. **Antes da confirmação:** o utilizador pode cancelar o rascunho. Nenhum movimento contabilístico é criado.
2. **Depois da confirmação:** não se apaga nem se altera silenciosamente a quantidade de uma movimentação. A correção deve deixar referência ao evento original, autor, instante e motivo.
3. **Contagem não é ajuste:** inventário/confirmação regista o físico e a diferença; não altera o saldo automaticamente.
4. **Ajuste é um evento separado:** após revisão, um utilizador com permissão confirma o ajuste necessário, ligado à conferência e com motivo. A interface deve reduzir passos, sem contornar autorização.
5. **Transferência é atómica:** débito e crédito são confirmados juntos. A transferência normal exige saldo suficiente na origem no momento da confirmação.
6. **Saída efetivamente ocorrida:** segundo a política diferenciada de saldo negativo, uma saída, perda, extravio ou desperdício realmente ocorrido pode ser registado mesmo que produza saldo negativo, com alerta e rastreabilidade. Isto não autoriza uma transferência normal sem saldo.
7. **Não corrigir o passado por inferência:** entrada posterior não apaga uma divergência, não encerra automaticamente uma investigação e não reescreve o motivo de um movimento anterior.

## 3. Ajustes de inventário — fluxo simples

Exemplo: saldo esperado 11, quantidade física 13, diferença +2.

1. Mostrar no mesmo ecrã: **Esperado 11 | Físico 13 | Diferença +2**.
2. Ação curta **Rever diferença**, com motivo selecionável e observação breve quando necessária.
3. Ação separada **Regularizar stock**, disponível apenas a utilizador autorizado.
4. Confirmar ajuste +2 ligado à conferência; preservar valor anterior, diferença, motivo, responsável e instante.
5. Revalidar o saldo corrente antes de confirmar. Se houver movimentos concorrentes ou a contagem ficar desatualizada, recalcular e pedir nova confirmação.
6. Depois de ajuste válido, o saldo reconhecido é 13; a transferência de 13 pode prosseguir se o saldo continuar suficiente e os restantes controlos forem satisfeitos.

Se o utilizador não tiver permissão, pode submeter a divergência para revisão sem repetir a contagem. A interface explica o próximo passo. Não deve existir botão que transforme a contagem em ajuste automático.

## 4. Reversão de movimento confirmado

**Recomendação:** preferir reversão compensatória explícita, ligada ao movimento original, em vez de eliminação física ou anulação silenciosa. A reversão deve ter motivo, autor, data/hora e referência ao original. O mecanismo concreto e a forma de recalcular saldos serão definidos na modelagem posterior.

Regras mínimas propostas:
- Impedir dupla reversão acidental do mesmo movimento.
- Reversão de transferência trata origem e destino como uma operação indivisível; nunca reverter apenas uma perna.
- Reversão parcial não deve ser permitida por omissão na V1.0; se o negócio exigir, definir limites e testes próprios antes da aprovação.
- Se movimentos posteriores dependerem do saldo afetado, bloquear a reversão automática simples e encaminhar para revisão controlada, em vez de produzir saldo incoerente.
- Correção de dados descritivos sem efeito no estoque deve ser distinguida da correção de quantidade.
- Erro num ajuste já confirmado exige novo evento compensatório auditável; nunca editar o saldo diretamente.

## 5. Relação com saldo negativo

A política diferenciada de saldo negativo aplica-se ao registo de factos operacionais reais, não a um atalho para regularizar contagem ou transferir sem saldo. O ajuste validado pode aumentar ou diminuir o saldo para reconciliar a quantidade física aprovada; a autorização, o motivo e o histórico são obrigatórios. Uma divergência pode continuar sob investigação mesmo após a regularização, conforme a regra de fecho que ainda será definida.

## 6. Critérios propostos

- **AJR-01:** contar não altera saldo.
- **AJR-02:** utilizador sem permissão não consegue confirmar ajuste; nenhum saldo muda.
- **AJR-03:** ajuste autorizado mantém referência da conferência, saldo anterior, diferença, quantidade ajustada, motivo, responsável e instante.
- **AJR-04:** saldo é revalidado na confirmação do ajuste e da transferência; movimentos concorrentes não podem causar atualização parcial.
- **CAN-01:** cancelar rascunho não cria movimento contabilístico.
- **REV-01:** movimento confirmado nunca desaparece silenciosamente.
- **REV-02:** reversão autorizada referencia o original e regista motivo, autor e instante.
- **REV-03:** repetição do pedido não causa dupla reversão.
- **REV-04:** reversão de transferência é atómica.
- **REV-05:** movimento dependente posterior desencadeia revisão controlada, não correção automática insegura.
- **NEG-01:** saída real pode produzir saldo negativo com alerta; transferência normal com saldo insuficiente é rejeitada sem efeitos parciais.

Os critérios são propostas e não foram executados.

## 7. Parâmetros operacionais ainda necessários

As regras-base de cancelamento e correção já estão decididas documentalmente na decisão C: rascunho pode ser cancelado antes da confirmação; movimento confirmado não é apagado nem alterado silenciosamente e o erro é corrigido por evento compensatório auditável ligado ao original; transferências e respetivas reversões são atómicas; movimentos dependentes seguem para revisão controlada. Não se deve voltar a classificar estas regras-base como totalmente pendentes.

Continuam por especificar:
- Configuração por conta/âmbito das permissões para solicitar, rever e confirmar ajustes/reversões, respeitando a matriz-base A–D.
- Limites e critérios objetivos para segunda aprovação; quando exigida, deve ser feita por pessoa diferente do solicitante.
- Critérios para manter ou concluir a investigação de uma divergência após ajuste, sem inferir resolução automática.
- Procedimento de revisão e autoridade para resolver reversões com movimentos posteriores, inventários encerrados ou lotes afetados.
- Eventuais exceções de reversão parcial; permanece desativada por omissão.
- Parâmetros de corte temporal, reabertura e movimentos durante a conferência, conforme a política própria.

A política não autoriza implementação, nem define ainda todos os parâmetros de execução ou teste.
- Regras específicas de lotes/validade e unidades de medida.

## 8. Referências e limites

Esta proposta deve ser lida em conjunto com:
- [Política de estoque negativo e reversões](politicas-estoque-negativo-e-reversoes.md).
- [Política de resolução de divergências de inventário](politica-resolucao-divergencias-inventario.md).
- [Política de unidades e precisão](politica-unidades-e-precisao.md).

Não aprova tecnologia de persistência, tabelas, esquema físico, telas finais, implementação ou homologação. O próximo passo é a auditoria cruzada desta política com requisitos, decisões pendentes, fluxos, banco de dados e arquitetura.


## 8. Aditamento — direção aceite e limites pendentes (13 de outubro de 2026)

O proprietário aceitou a direção geral recomendada:
- cancelar apenas enquanto a operação ainda não foi confirmada;
- após persistência, corrigir por evento compensatório auditável, sem apagar o original;
- manter transferências e reversões de transferência atómicas;
- encaminhar movimentos dependentes e pedidos excecionais para revisão controlada;
- **não permitir reversão parcial por omissão na V1.0**. Se houver necessidade real de reversão parcial, definir política e critérios próprios antes de a disponibilizar.

Continuam por definir, antes da capacidade correspondente, as permissões para iniciar/aprovar/fechar a revisão, o tratamento de cada tipo de movimento dependente e a interação com lotes e conferências. A aceitação da direção geral não resolve automaticamente esses casos.

**Estado atualizado:** direção geral aceite documentalmente; política operacional completa e arquitetura ainda dependem de consolidação e aprovação. Sem implementação, testes ou homologação.


## Reconciliação de estado — regras-base de ajustes e reversões (2026-10-31)

O ciclo de vida mínimo da V1.0 foi consolidado no [fecho documental das decisões operacionais A–D](decisoes-operacionais-fecho-a-d.md): rascunhos podem ser cancelados sem evento contabilístico; movimentos confirmados são imutáveis no fluxo normal; correções após confirmação usam eventos compensatórios ligados ao original; transferências e reversões de transferência são atómicas; reversão parcial não é permitida por omissão; movimentos posteriores dependentes, conferências encerradas ou possível saldo negativo exigem revisão controlada e autorização explícita.

Esta decisão documental não equivale a implementação, teste ou homologação. Os limites concretos de segunda aprovação e os detalhes de lotes/conferências continuam sujeitos aos gates específicos.
