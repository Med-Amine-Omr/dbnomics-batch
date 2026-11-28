CREATE TABLE observation
(
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    provider_code VARCHAR(50)    NOT NULL,
    dataset_code  VARCHAR(100)   NOT NULL,
    series_code   VARCHAR(255)   NOT NULL,
    period_code   VARCHAR(20)    NOT NULL,

    series_name   TEXT           NOT NULL,
    frequency     VARCHAR(20)    NOT NULL,
    period_start  DATE           NOT NULL,
    period_end    DATE           NOT NULL,

    amount        NUMERIC(19, 4) NOT NULL,
    unit_code     VARCHAR(50)    NOT NULL,
    unit_label    VARCHAR(255)   NOT NULL,
    status        VARCHAR(30)    NOT NULL,

    area_code     VARCHAR(50)    NOT NULL,
    area_label    VARCHAR(255)   NOT NULL,
    area_type     VARCHAR(20)    NOT NULL,
    area_iso_code CHAR(2),

    dimensions    JSONB          NOT NULL DEFAULT '{}'::JSONB,

    created_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),

    CONSTRAINT uk_observation_series_period
        UNIQUE (provider_code, dataset_code, series_code, period_code),
    CONSTRAINT ck_observation_period_dates
        CHECK (period_end >= period_start),
    CONSTRAINT ck_observation_area_iso_code
        CHECK ((area_type = 'COUNTRY') = (area_iso_code IS NOT NULL))
);

CREATE INDEX idx_observation_area_period ON observation (area_code, period_start);
