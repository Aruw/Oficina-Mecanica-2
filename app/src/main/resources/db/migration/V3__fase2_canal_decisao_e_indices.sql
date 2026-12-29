-- Fase 2: rastreia por qual canal o orçamento foi decidido (oficina, cliente ou notificação externa)
ALTER TABLE ordens_servico ADD COLUMN orcamento_canal_decisao VARCHAR(20);

-- Fila de atendimento: filtra por status em andamento e ordena das mais antigas para as mais novas
CREATE INDEX idx_os_status_criada_em ON ordens_servico (status, criada_em);

-- Itens e histórico são carregados por OS (batch fetch)
CREATE INDEX idx_os_itens_servico_os ON os_itens_servico (ordem_servico_id);
CREATE INDEX idx_os_itens_peca_os ON os_itens_peca (ordem_servico_id);
