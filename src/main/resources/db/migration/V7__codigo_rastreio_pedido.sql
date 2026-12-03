-- Código de rastreio informado pelo ADMIN após o envio do pedido.
ALTER TABLE pedidos ADD COLUMN codigo_rastreio VARCHAR(100);
