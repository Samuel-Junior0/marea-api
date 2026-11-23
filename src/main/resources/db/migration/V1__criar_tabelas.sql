-- =====================================================
-- MAREA API - V1: tabelas iniciais
-- Compatível com PostgreSQL 15+ (Supabase) e 18 (local)
-- Caminho: src/main/resources/db/migration/V1__criar_tabelas.sql
-- =====================================================

-- ----- Usuários -----
CREATE TABLE usuarios (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome          VARCHAR(120) NOT NULL,
    email         VARCHAR(160) NOT NULL,
    senha_hash    VARCHAR(100) NOT NULL,
    cpf           VARCHAR(11),
    telefone      VARCHAR(20),
    perfil        VARCHAR(20)  NOT NULL DEFAULT 'CLIENTE',
    ativo         BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT uk_usuarios_cpf   UNIQUE (cpf),
    CONSTRAINT ck_usuarios_perfil CHECK (perfil IN ('CLIENTE', 'ADMIN'))
);

-- ----- Endereços -----
-- Um usuário pode ter vários endereços.
-- Endereços usados em pedidos não devem ser apagados nem alterados:
-- para "excluir", marque ativo = FALSE; para "editar", crie um novo.
CREATE TABLE enderecos (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id    BIGINT       NOT NULL,
    apelido       VARCHAR(50),
    destinatario  VARCHAR(120) NOT NULL,
    cep           VARCHAR(8)   NOT NULL,
    logradouro    VARCHAR(160) NOT NULL,
    numero        VARCHAR(20)  NOT NULL,
    complemento   VARCHAR(100),
    bairro        VARCHAR(100) NOT NULL,
    cidade        VARCHAR(100) NOT NULL,
    uf            CHAR(2)      NOT NULL,
    principal     BOOLEAN      NOT NULL DEFAULT FALSE,
    ativo         BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_enderecos_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);

CREATE INDEX idx_enderecos_usuario ON enderecos (usuario_id);

-- Garante no máximo um endereço principal ativo por usuário
CREATE UNIQUE INDEX uk_enderecos_principal
    ON enderecos (usuario_id)
    WHERE principal AND ativo;

-- ----- Categorias -----
CREATE TABLE categorias (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome          VARCHAR(100) NOT NULL,
    slug          VARCHAR(120) NOT NULL,
    descricao     VARCHAR(500),
    ativo         BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_categorias_nome UNIQUE (nome),
    CONSTRAINT uk_categorias_slug UNIQUE (slug)
);

-- ----- Produtos -----
CREATE TABLE produtos (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    categoria_id  BIGINT         NOT NULL,
    nome          VARCHAR(160)   NOT NULL,
    slug          VARCHAR(180)   NOT NULL,
    descricao     TEXT,
    preco         NUMERIC(12, 2) NOT NULL,
    estoque       INTEGER        NOT NULL DEFAULT 0,
    imagem_url    VARCHAR(500),
    ativo         BOOLEAN        NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMPTZ    NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uk_produtos_slug UNIQUE (slug),
    CONSTRAINT fk_produtos_categoria FOREIGN KEY (categoria_id) REFERENCES categorias (id),
    CONSTRAINT ck_produtos_preco   CHECK (preco >= 0),
    CONSTRAINT ck_produtos_estoque CHECK (estoque >= 0)
);

CREATE INDEX idx_produtos_categoria ON produtos (categoria_id);
CREATE INDEX idx_produtos_ativo     ON produtos (ativo);

-- ----- Pedidos -----
CREATE TABLE pedidos (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id    BIGINT         NOT NULL,
    endereco_id   BIGINT         NOT NULL,
    status        VARCHAR(20)    NOT NULL DEFAULT 'AGUARDANDO_PAGAMENTO',
    subtotal      NUMERIC(12, 2) NOT NULL,
    frete         NUMERIC(12, 2) NOT NULL DEFAULT 0,
    total         NUMERIC(12, 2) NOT NULL,
    criado_em     TIMESTAMPTZ    NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT fk_pedidos_usuario  FOREIGN KEY (usuario_id)  REFERENCES usuarios (id),
    CONSTRAINT fk_pedidos_endereco FOREIGN KEY (endereco_id) REFERENCES enderecos (id),
    CONSTRAINT ck_pedidos_status CHECK (status IN (
        'AGUARDANDO_PAGAMENTO', 'PAGO', 'EM_SEPARACAO',
        'ENVIADO', 'ENTREGUE', 'CANCELADO'
    )),
    CONSTRAINT ck_pedidos_valores CHECK (subtotal >= 0 AND frete >= 0 AND total >= 0)
);

CREATE INDEX idx_pedidos_usuario  ON pedidos (usuario_id);
CREATE INDEX idx_pedidos_endereco ON pedidos (endereco_id);
CREATE INDEX idx_pedidos_status   ON pedidos (status);

-- ----- Itens do pedido -----
-- O preço unitário é copiado do produto no momento da compra.
CREATE TABLE itens_pedido (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pedido_id      BIGINT         NOT NULL,
    produto_id     BIGINT         NOT NULL,
    quantidade     INTEGER        NOT NULL,
    preco_unitario NUMERIC(12, 2) NOT NULL,
    CONSTRAINT fk_itens_pedido_pedido  FOREIGN KEY (pedido_id)  REFERENCES pedidos (id) ON DELETE CASCADE,
    CONSTRAINT fk_itens_pedido_produto FOREIGN KEY (produto_id) REFERENCES produtos (id),
    CONSTRAINT ck_itens_pedido_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_itens_pedido_preco      CHECK (preco_unitario >= 0)
);

CREATE INDEX idx_itens_pedido_pedido  ON itens_pedido (pedido_id);
CREATE INDEX idx_itens_pedido_produto ON itens_pedido (produto_id);
