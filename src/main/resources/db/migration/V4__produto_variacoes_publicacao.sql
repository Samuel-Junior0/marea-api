-- =====================================================
-- MAREA API - V4: variações de produto (RF-04) e
-- publicação com cadastro completo (RF-05)
-- =====================================================

-- ----- Produtos: guia de medidas e estado de publicação -----
ALTER TABLE produtos ADD COLUMN guia_medidas TEXT;
ALTER TABLE produtos ADD COLUMN publicado BOOLEAN NOT NULL DEFAULT FALSE;

-- Produtos existentes passam a ser publicados para não sair da vitrine.
UPDATE produtos SET publicado = TRUE;

-- ----- Variações -----
CREATE TABLE produto_variacoes (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    produto_id    BIGINT       NOT NULL,
    cor           VARCHAR(50)  NOT NULL,
    tamanho       VARCHAR(20)  NOT NULL,
    sku           VARCHAR(80)  NOT NULL,
    estoque       INTEGER      NOT NULL DEFAULT 0,
    ativo         BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_produto_variacoes_sku UNIQUE (sku),
    CONSTRAINT fk_produto_variacoes_produto
        FOREIGN KEY (produto_id) REFERENCES produtos (id) ON DELETE CASCADE,
    CONSTRAINT ck_produto_variacoes_estoque CHECK (estoque >= 0)
);

CREATE INDEX idx_produto_variacoes_produto ON produto_variacoes (produto_id);

-- Cada produto existente ganha uma variação padrão com o estoque atual.
INSERT INTO produto_variacoes (produto_id, cor, tamanho, sku, estoque, ativo)
SELECT id, 'Padrão', 'Único', 'LEGADO-' || id, estoque, ativo
FROM produtos;

-- ----- Itens do pedido passam a apontar para a variação -----
ALTER TABLE itens_pedido ADD COLUMN variacao_id BIGINT;

UPDATE itens_pedido i
SET variacao_id = v.id
FROM produto_variacoes v
WHERE v.produto_id = i.produto_id;

ALTER TABLE itens_pedido ALTER COLUMN variacao_id SET NOT NULL;
ALTER TABLE itens_pedido
    ADD CONSTRAINT fk_itens_pedido_variacao
    FOREIGN KEY (variacao_id) REFERENCES produto_variacoes (id);

CREATE INDEX idx_itens_pedido_variacao ON itens_pedido (variacao_id);

ALTER TABLE itens_pedido DROP CONSTRAINT fk_itens_pedido_produto;
DROP INDEX idx_itens_pedido_produto;
ALTER TABLE itens_pedido DROP COLUMN produto_id;

-- O estoque deixa de ficar no produto e passa a ser por variação.
ALTER TABLE produtos DROP CONSTRAINT ck_produtos_estoque;
ALTER TABLE produtos DROP COLUMN estoque;
