-- =====================================================
-- MAREA API - V6: snapshot do endereço de entrega (B.2.6)
-- =====================================================

ALTER TABLE pedidos
    ADD COLUMN entrega_destinatario VARCHAR(120),
    ADD COLUMN entrega_cep VARCHAR(8),
    ADD COLUMN entrega_logradouro VARCHAR(160),
    ADD COLUMN entrega_numero VARCHAR(20),
    ADD COLUMN entrega_complemento VARCHAR(100),
    ADD COLUMN entrega_bairro VARCHAR(100),
    ADD COLUMN entrega_cidade VARCHAR(100),
    ADD COLUMN entrega_uf VARCHAR(2);

-- Preenche o snapshot dos pedidos existentes com o endereço vinculado.
UPDATE pedidos p
SET entrega_destinatario = e.destinatario,
    entrega_cep = e.cep,
    entrega_logradouro = e.logradouro,
    entrega_numero = e.numero,
    entrega_complemento = e.complemento,
    entrega_bairro = e.bairro,
    entrega_cidade = e.cidade,
    entrega_uf = e.uf
FROM enderecos e
WHERE e.id = p.endereco_id;

-- O snapshot é obrigatório para pedidos novos, exceto o complemento.
ALTER TABLE pedidos
    ALTER COLUMN entrega_destinatario SET NOT NULL,
    ALTER COLUMN entrega_cep SET NOT NULL,
    ALTER COLUMN entrega_logradouro SET NOT NULL,
    ALTER COLUMN entrega_numero SET NOT NULL,
    ALTER COLUMN entrega_bairro SET NOT NULL,
    ALTER COLUMN entrega_cidade SET NOT NULL,
    ALTER COLUMN entrega_uf SET NOT NULL;
