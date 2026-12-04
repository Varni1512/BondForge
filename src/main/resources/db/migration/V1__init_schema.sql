CREATE TABLE IF NOT EXISTS bonds (
    id                      BIGSERIAL PRIMARY KEY,
    isin                    VARCHAR(12) NOT NULL UNIQUE,
    face_value              NUMERIC NOT NULL CHECK (face_value > 0),
    coupon_rate             NUMERIC NOT NULL,
    issue_date              DATE NOT NULL,
    maturity_date           DATE NOT NULL CHECK (issue_date < maturity_date),
    first_coupon_date       DATE CHECK (
        first_coupon_date IS NULL
        OR (first_coupon_date > issue_date AND first_coupon_date <= maturity_date)
    ),
    penultimate_coupon_date DATE CHECK (
        penultimate_coupon_date IS NULL
        OR (penultimate_coupon_date > issue_date AND penultimate_coupon_date < maturity_date)
    ),
    coupon_frequency        VARCHAR(32) NOT NULL,
    day_count_convention    VARCHAR(32) NOT NULL,
    business_day_convention VARCHAR(32) NOT NULL,
    end_of_month            BOOLEAN NOT NULL DEFAULT FALSE,
    currency                VARCHAR(3) NOT NULL,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_stub_order CHECK (
        first_coupon_date IS NULL
        OR penultimate_coupon_date IS NULL
        OR penultimate_coupon_date >= first_coupon_date
    )
);

CREATE TABLE IF NOT EXISTS pricing_records (
    id                              BIGSERIAL PRIMARY KEY,
    bond_id                         BIGINT REFERENCES bonds(id) ON DELETE SET NULL,
    isin                            VARCHAR(12) NOT NULL,
    currency                        VARCHAR(3) NOT NULL,
    settlement_date                 DATE NOT NULL,
    market_yield                    NUMERIC NOT NULL,
    compounding_convention          VARCHAR(32) NOT NULL,
    effective_compounding_frequency INTEGER,
    schedule_direction              VARCHAR(16) NOT NULL,
    dirty_price                     NUMERIC NOT NULL,
    accrued_interest                NUMERIC NOT NULL,
    clean_price                     NUMERIC NOT NULL,
    dirty_price_per_100             NUMERIC NOT NULL,
    accrued_interest_per_100        NUMERIC NOT NULL,
    clean_price_per_100             NUMERIC NOT NULL,
    cash_flow_count                 INTEGER NOT NULL,
    created_at                      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_pricing_isin_created
    ON pricing_records (isin, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_pricing_bond_id
    ON pricing_records (bond_id);

CREATE TABLE IF NOT EXISTS yield_records (
    id                     BIGSERIAL PRIMARY KEY,
    bond_id                BIGINT REFERENCES bonds(id) ON DELETE SET NULL,
    isin                   VARCHAR(12) NOT NULL,
    settlement_date        DATE NOT NULL,
    target_price           NUMERIC NOT NULL CHECK (target_price > 0),
    price_type             VARCHAR(16) NOT NULL,
    compounding_convention VARCHAR(32) NOT NULL,
    compounding_frequency  INTEGER,
    yield_to_maturity      NUMERIC NOT NULL,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_yield_isin_created
    ON yield_records (isin, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_yield_bond_id
    ON yield_records (bond_id);

CREATE TABLE IF NOT EXISTS risk_records (
    id                              BIGSERIAL PRIMARY KEY,
    bond_id                         BIGINT REFERENCES bonds(id) ON DELETE SET NULL,
    isin                            VARCHAR(12) NOT NULL,
    currency                        VARCHAR(3) NOT NULL,
    settlement_date                 DATE NOT NULL,
    market_yield                    NUMERIC NOT NULL,
    compounding_convention          VARCHAR(32) NOT NULL,
    effective_compounding_frequency INTEGER,
    dirty_price                     NUMERIC NOT NULL,
    clean_price                     NUMERIC NOT NULL,
    accrued_interest                NUMERIC NOT NULL,
    macaulay_duration               NUMERIC NOT NULL,
    modified_duration               NUMERIC NOT NULL,
    convexity                       NUMERIC NOT NULL,
    dv01                            NUMERIC NOT NULL,
    dv01_per_100                    NUMERIC NOT NULL,
    created_at                      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_risk_isin_created
    ON risk_records (isin, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_risk_bond_id
    ON risk_records (bond_id);
