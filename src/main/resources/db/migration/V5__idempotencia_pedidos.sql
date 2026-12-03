-- =====================================================
-- MAREA API - V5: idempotência na criação de pedidos (B.2.5)
-- =====================================================

ALTER TABLE pedidos ADD COLUMN idempotency_key VARCHAR(80);

-- A chave é única por usuário. NULL permite vários pedidos sem chave.
CREATE UNIQUE INDEX uk_pedidos_usuario_idempotency
    ON pedidos (usuario_id, idempotency_key);
