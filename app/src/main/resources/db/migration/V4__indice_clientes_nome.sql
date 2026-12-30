-- Listagem de clientes paginada em ordem alfabética
CREATE INDEX idx_clientes_nome ON clientes (nome, id);
