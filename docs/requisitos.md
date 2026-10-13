# Requisitos — versão documental inicial

**Estado:** consolidação preliminar sujeita à aprovação do proprietário.

## Funcionais
- Autenticação local, utilizadores com papéis/permissões, mudança de palavra-passe e saída segura.
- Dashboard com produtos, estoque, estoque baixo, vencidos e movimentações do dia.
- Cadastro e pesquisa de categorias, setores e produtos (código interno, código de barras, nome, categoria, unidade, preços, estoque mínimo, observações).
- Estoque inicial com quantidade, data e responsável.
- Entradas e saídas com produto, setor, quantidade, motivo, data e responsável.
- Transferências entre setores; perdas, extravios e desperdícios com classificação, motivo e registo.
- Lotes, fabricação, validade e alertas normal/próximo do vencimento/vencido.
- Inventário e conferência diária com esperado, físico, diferença, observação, estado e histórico.
- Consultas geral, por setor, categoria, código e código de barras; scanner para consulta, entrada, saída e inventário.
- Relatórios de estoque e operações, incluindo conferência e validade, exportáveis em PDF.
- Gráficos de entradas, saídas, transferências, perdas, desperdícios, movimentação e estoque por categoria.
- Auditoria com utilizador, ação, módulo, data e hora.
- Backup e restauração local com verificação de integridade; configurações.

## Regras de estoque
Por produto e setor, no período e com corte temporal definido:

**Esperado = Inicial + Entradas + Transferências recebidas − Transferências enviadas − Saídas − Perdas − Extravios − Desperdícios ± Ajustes autorizados.**

**Diferença = Físico − Esperado.** Zero = conforme; negativo = falta; positivo = sobra.

- Categorias de saída devem impedir dupla contagem entre saída, perda, extravio e desperdício.
- Transferência deve ser atômica e não permitir saldo negativo na origem, conforme política a aprovar.
- Conferência e inventário registam diferenças sem ajuste silencioso. Ajuste exige permissão, justificação e auditoria.
- Definir política de quantidades decimais, unidade, arredondamento, lotes, alterações/exclusões e estoque inicial antes do esquema final.

## Não funcionais
- APK Android real, operação 100% offline, dados privados persistentes no dispositivo.
- Interface responsiva para smartphone, acessível e de baixo atrito.
- Separação entre UI, domínio e dados; validação, erros tratados e testes.
- Operações críticas transacionais; migrações SQLite versionadas.
- Credenciais armazenadas com derivação de chave e sal, nunca em texto simples.
- Backup/restauração seguros, com proteção contra substituição de dados válidos por cópia inválida.
- Sem dados reais, palavras-passe ou ficheiro de base operacional no GitHub.

## Decisões pendentes
Stack de UI definitiva (proposta: HTML/CSS/JavaScript local em WebView, camada Android Kotlin e SQLite nativo); papéis e permissões; granularidade de lotes e setores; política de ajustes; limiar de alerta de validade; fluxos de scanner; requisitos mínimos Android. Nenhuma destas propostas deve ser tomada como aprovação tácita.
