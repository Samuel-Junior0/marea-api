-- =====================================================
-- MAREA API - V8: cupons de desconto e custo para relatórios
-- =====================================================

-- ----- Custo do produto (usado apenas em relatórios internos) -----
ALTER TABLE produtos
    ADD COLUMN preco_custo NUMERIC(12, 2) NOT NULL DEFAULT 0;

ALTER TABLE produtos
    ADD CONSTRAINT ck_produtos_preco_custo CHECK (preco_custo >= 0);

-- ----- Cupons -----
CREATE TABLE cupons (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo            VARCHAR(40)    NOT NULL,
    descricao         VARCHAR(255),
    tipo_desconto     VARCHAR(20)    NOT NULL,
    valor             NUMERIC(12, 2) NOT NULL,
    inicio_em         TIMESTAMPTZ,
    fim_em            TIMESTAMPTZ    NOT NULL,
    quantidade_maxima INTEGER,
    quantidade_usada  INTEGER        NOT NULL DEFAULT 0,
    ativo             BOOLEAN        NOT NULL DEFAULT TRUE,
    criado_em         TIMESTAMPTZ    NOT NULL DEFAULT now(),
    atualizado_em     TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uk_cupons_codigo UNIQUE (codigo),
    CONSTRAINT ck_cupons_tipo CHECK (tipo_desconto IN ('PERCENTUAL', 'VALOR_FIXO')),
    CONSTRAINT ck_cupons_valor CHECK (valor > 0),
    CONSTRAINT ck_cupons_percentual CHECK (
        tipo_desconto <> 'PERCENTUAL' OR valor <= 100),
    CONSTRAINT ck_cupons_datas CHECK (
        inicio_em IS NULL OR fim_em > inicio_em),
    CONSTRAINT ck_cupons_quantidade CHECK (
        quantidade_usada >= 0
        AND (quantidade_maxima IS NULL
             OR (quantidade_maxima > 0 AND quantidade_usada <= quantidade_maxima)))
);

CREATE INDEX idx_cupons_ativo_fim ON cupons (ativo, fim_em);

-- ----- Desconto e snapshot do cupom no pedido -----
ALTER TABLE pedidos
    ADD COLUMN cupom_id BIGINT,
    ADD COLUMN cupom_codigo VARCHAR(40),
    ADD COLUMN desconto NUMERIC(12, 2) NOT NULL DEFAULT 0;

ALTER TABLE pedidos
    ADD CONSTRAINT fk_pedidos_cupom FOREIGN KEY (cupom_id) REFERENCES cupons (id);

ALTER TABLE pedidos
    ADD CONSTRAINT ck_pedidos_desconto CHECK (desconto >= 0 AND total >= 0);

CREATE INDEX idx_pedidos_cupom ON pedidos (cupom_id);

-- ----- Custo congelado no item para calcular o lucro histórico -----
ALTER TABLE itens_pedido
    ADD COLUMN custo_unitario NUMERIC(12, 2) NOT NULL DEFAULT 0;

ALTER TABLE itens_pedido
    ADD CONSTRAINT ck_itens_pedido_custo CHECK (custo_unitario >= 0);
