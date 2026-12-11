-- ============================================================================
-- V1__create_initial_tables.sql
-- Modelagem inicial - Controle de Finanças Pessoais (PostgreSQL 13+)
-- ============================================================================

-- 1. USUARIOS
CREATE TABLE usuarios (
                          id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
                          nome             VARCHAR(120) NOT NULL,
                          email            VARCHAR(255) NOT NULL,
                          senha_hash       VARCHAR(255) NOT NULL,
                          dia_inicio_ciclo SMALLINT     NOT NULL DEFAULT 1,
                          criado_em        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                          atualizado_em    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

                          CONSTRAINT uq_usuarios_email      UNIQUE (email),
                          CONSTRAINT chk_usuarios_dia_ciclo CHECK (dia_inicio_ciclo BETWEEN 1 AND 31)
);

-- 2. CONTAS (Dinheiro real: conta corrente, carteira, reserva, benefícios)
CREATE TABLE contas (
                        id            UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
                        usuario_id    UUID           NOT NULL,
                        nome          VARCHAR(100)   NOT NULL,
                        tipo          VARCHAR(20)    NOT NULL,
                        saldo_inicial NUMERIC(15, 2) NOT NULL DEFAULT 0.00,
                        ativa         BOOLEAN        NOT NULL DEFAULT TRUE,
                        criado_em     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
                        atualizado_em TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

                        CONSTRAINT fk_contas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
                        CONSTRAINT uq_contas_usuario_nome UNIQUE (usuario_id, nome),
                        CONSTRAINT chk_contas_tipo CHECK (tipo IN ('CONTA_CORRENTE', 'DINHEIRO', 'INVESTIMENTO', 'BENEFICIO'))
);

-- 3. CARTOES DE CREDITO
CREATE TABLE cartoes_credito (
                                 id             UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
                                 usuario_id     UUID           NOT NULL,
                                 nome           VARCHAR(100)   NOT NULL,
                                 limite         NUMERIC(15, 2) NOT NULL,
                                 dia_fechamento SMALLINT       NOT NULL,
                                 dia_vencimento SMALLINT       NOT NULL,
                                 ativo          BOOLEAN        NOT NULL DEFAULT TRUE,
                                 criado_em      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
                                 atualizado_em  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

                                 CONSTRAINT fk_cartoes_usuario        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
                                 CONSTRAINT uq_cartoes_usuario_nome   UNIQUE (usuario_id, nome),
                                 CONSTRAINT chk_cartoes_limite        CHECK (limite > 0),
                                 CONSTRAINT chk_cartoes_fechamento    CHECK (dia_fechamento BETWEEN 1 AND 31),
                                 CONSTRAINT chk_cartoes_vencimento    CHECK (dia_vencimento BETWEEN 1 AND 31)
);

-- 4. FATURAS (Criadas sob demanda por cartão + mês/ano de referência)
CREATE TABLE faturas (
                         id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
                         cartao_id       UUID        NOT NULL,
                         mes_referencia  SMALLINT    NOT NULL,
                         ano_referencia  SMALLINT    NOT NULL,
                         data_fechamento DATE        NOT NULL,
                         data_vencimento DATE        NOT NULL,
                         status          VARCHAR(15) NOT NULL DEFAULT 'ABERTA',
                         criado_em       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                         atualizado_em   TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                         CONSTRAINT fk_faturas_cartao      FOREIGN KEY (cartao_id) REFERENCES cartoes_credito (id) ON DELETE CASCADE,
                         CONSTRAINT uq_faturas_competencia UNIQUE (cartao_id, ano_referencia, mes_referencia),
                         CONSTRAINT chk_faturas_mes        CHECK (mes_referencia BETWEEN 1 AND 12),
                         CONSTRAINT chk_faturas_ano        CHECK (ano_referencia >= 2000),
                         CONSTRAINT chk_faturas_status     CHECK (status IN ('ABERTA', 'FECHADA', 'PAGA'))
);

-- 5. CATEGORIAS
CREATE TABLE categorias (
                            id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
                            usuario_id    UUID        NOT NULL,
                            nome          VARCHAR(80) NOT NULL,
                            tipo          VARCHAR(15) NOT NULL,
                            icone         VARCHAR(50),
                            cor           VARCHAR(7),
                            ativa         BOOLEAN     NOT NULL DEFAULT TRUE,
                            criado_em     TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                            CONSTRAINT fk_categorias_usuario      FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
                            CONSTRAINT uq_categorias_usuario_nome UNIQUE (usuario_id, tipo, nome),
                            CONSTRAINT chk_categorias_tipo        CHECK (tipo IN ('RECEITA', 'DESPESA')),
                            CONSTRAINT chk_categorias_cor         CHECK (cor IS NULL OR cor ~ '^#[0-9A-Fa-f]{6}$')
    );

-- 6. TRANSACOES (Livro-razão central)
CREATE TABLE transacoes (
                            id               UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
                            usuario_id       UUID           NOT NULL,
                            conta_id         UUID,
                            conta_destino_id UUID,
                            fatura_id        UUID,
                            fatura_paga_id   UUID,
                            categoria_id     UUID,
                            tipo             VARCHAR(20)    NOT NULL,
                            descricao        VARCHAR(255)   NOT NULL,
                            valor            NUMERIC(15, 2) NOT NULL,
                            data_transacao   DATE           NOT NULL,
                            data_efetivacao  DATE           NOT NULL,
                            efetivada        BOOLEAN        NOT NULL DEFAULT FALSE,
                            parcelamento_id  UUID,
                            numero_parcela   SMALLINT,
                            total_parcelas   SMALLINT,
                            criado_em        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
                            atualizado_em    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

                            CONSTRAINT fk_transacoes_usuario       FOREIGN KEY (usuario_id)       REFERENCES usuarios (id)   ON DELETE CASCADE,
                            CONSTRAINT fk_transacoes_conta         FOREIGN KEY (conta_id)         REFERENCES contas (id)     ON DELETE RESTRICT,
                            CONSTRAINT fk_transacoes_conta_destino FOREIGN KEY (conta_destino_id) REFERENCES contas (id)     ON DELETE RESTRICT,
                            CONSTRAINT fk_transacoes_fatura        FOREIGN KEY (fatura_id)        REFERENCES faturas (id)    ON DELETE RESTRICT,
                            CONSTRAINT fk_transacoes_fatura_paga   FOREIGN KEY (fatura_paga_id)   REFERENCES faturas (id)    ON DELETE RESTRICT,
                            CONSTRAINT fk_transacoes_categoria     FOREIGN KEY (categoria_id)     REFERENCES categorias (id) ON DELETE SET NULL,

    -- Valor sempre positivo (o sinal é determinado pelo campo tipo)
                            CONSTRAINT chk_transacoes_valor CHECK (valor > 0),

    -- Tipos permitidos
                            CONSTRAINT chk_transacoes_tipo CHECK (
                                tipo IN ('RECEITA', 'DESPESA', 'TRANSFERENCIA', 'PAGAMENTO_FATURA')
                                ),

    -- Origem exclusiva: aponta para conta OU para fatura, nunca ambos nem nenhum
                            CONSTRAINT chk_transacoes_origem_exclusiva CHECK (
                                (conta_id IS NOT NULL AND fatura_id IS NULL)
                                    OR (conta_id IS NULL AND fatura_id IS NOT NULL)
                                ),

    -- Transferência exige conta de origem e destino diferentes; outros tipos não têm conta_destino_id
                            CONSTRAINT chk_transacoes_transferencia CHECK (
                                (tipo = 'TRANSFERENCIA' AND conta_id IS NOT NULL AND conta_destino_id IS NOT NULL AND conta_id <> conta_destino_id)
                                    OR (tipo <> 'TRANSFERENCIA' AND conta_destino_id IS NULL)
                                ),

    -- Pagamento de fatura debita de uma conta e referencia a fatura quitada
                            CONSTRAINT chk_transacoes_pagamento_fatura CHECK (
                                (tipo = 'PAGAMENTO_FATURA' AND conta_id IS NOT NULL AND fatura_paga_id IS NOT NULL)
                                    OR (tipo <> 'PAGAMENTO_FATURA' AND fatura_paga_id IS NULL)
                                ),

    -- Parcelamento: ou todos os campos nulos (à vista), ou todos válidos (parcelado)
                            CONSTRAINT chk_transacoes_parcelamento CHECK (
                                (parcelamento_id IS NULL AND numero_parcela IS NULL AND total_parcelas IS NULL)
                                    OR (
                                    parcelamento_id IS NOT NULL
                                        AND numero_parcela >= 1
                                        AND total_parcelas >= 2
                                        AND numero_parcela <= total_parcelas
                                    )
                                )
);

-- ============================================================================
-- ÍNDICES (PostgreSQL não cria índices automaticamente para Foreign Keys)
-- ============================================================================

CREATE INDEX idx_contas_usuario          ON contas (usuario_id);
CREATE INDEX idx_cartoes_usuario         ON cartoes_credito (usuario_id);
CREATE INDEX idx_categorias_usuario_tipo ON categorias (usuario_id, tipo);
CREATE INDEX idx_faturas_vencimento      ON faturas (data_vencimento, status);

-- Extrato mensal e dashboard por janela de ciclo do usuário
CREATE INDEX idx_transacoes_usuario_efetivacao
    ON transacoes (usuario_id, data_efetivacao DESC);

-- Cálculo rápido de saldo por conta (origem e destino de transferências)
CREATE INDEX idx_transacoes_conta_efetivada
    ON transacoes (conta_id, efetivada)
    WHERE conta_id IS NOT NULL;

CREATE INDEX idx_transacoes_conta_destino_efetivada
    ON transacoes (conta_destino_id, efetivada)
    WHERE conta_destino_id IS NOT NULL;

-- Soma de lançamentos por fatura
CREATE INDEX idx_transacoes_fatura
    ON transacoes (fatura_id)
    WHERE fatura_id IS NOT NULL;

-- Agrupamento de gastos por categoria no dashboard
CREATE INDEX idx_transacoes_usuario_categoria_data
    ON transacoes (usuario_id, categoria_id, data_efetivacao)
    WHERE categoria_id IS NOT NULL;

-- Edição ou exclusão em lote de parcelas (índice parcial economiza espaço)
CREATE INDEX idx_transacoes_parcelamento
    ON transacoes (parcelamento_id, numero_parcela)
    WHERE parcelamento_id IS NOT NULL;

-- Evita duplicidade de pagamento ativo para a mesma fatura
CREATE UNIQUE INDEX uq_transacoes_fatura_paga
    ON transacoes (fatura_paga_id)
    WHERE fatura_paga_id IS NOT NULL;