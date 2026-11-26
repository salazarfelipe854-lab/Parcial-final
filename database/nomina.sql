-- =====================================================================
--  NominaLibre - Script de la base de datos (SQLite)
--  Parcial tercer corte - Programacion 1 - Variante 3 (Nomina)
--  Dos tablas: trabajador y pago (maximo permitido: 3).
--  La aplicacion ejecuta este script al iniciar; como usa
--  CREATE ... IF NOT EXISTS, no borra los datos ya guardados.
-- =====================================================================

PRAGMA foreign_keys = ON;

-- Un registro por trabajador. Las columnas que solo aplican a un tipo
-- quedan en NULL para los demas tipos (lo garantiza ck_trabajador_datos_tipo).
CREATE TABLE IF NOT EXISTS trabajador (
    documento       TEXT    NOT NULL,
    tipo            TEXT    NOT NULL,
    nombre          TEXT    NOT NULL,
    fecha_ingreso   TEXT    NOT NULL,          -- AAAA-MM-DD
    salario_base    REAL,                      -- solo PLANTA
    valor_contrato  REAL,                      -- solo CONTRATISTA
    valor_hora      REAL,                      -- solo POR_HORAS
    horas_mes       INTEGER,                   -- solo POR_HORAS: horas trabajadas en el mes
    CONSTRAINT pk_trabajador PRIMARY KEY (documento),
    CONSTRAINT ck_trabajador_documento
        CHECK (length(documento) BETWEEN 6 AND 10 AND documento NOT GLOB '*[^0-9]*'),
    CONSTRAINT ck_trabajador_tipo
        CHECK (tipo IN ('PLANTA', 'CONTRATISTA', 'POR_HORAS')),
    CONSTRAINT ck_trabajador_datos_tipo CHECK (
        (tipo = 'PLANTA'      AND salario_base   IS NOT NULL AND valor_contrato IS NULL
                              AND valor_hora     IS NULL     AND horas_mes      IS NULL)
     OR (tipo = 'CONTRATISTA' AND valor_contrato IS NOT NULL AND salario_base   IS NULL
                              AND valor_hora     IS NULL     AND horas_mes      IS NULL)
     OR (tipo = 'POR_HORAS'   AND valor_hora     IS NOT NULL AND horas_mes      IS NOT NULL
                              AND salario_base   IS NULL     AND valor_contrato IS NULL)
    )
);

-- Un registro por cada pago liquidado. Un trabajador tiene maximo un pago por mes.
CREATE TABLE IF NOT EXISTS pago (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    documento          TEXT    NOT NULL,
    periodo            TEXT    NOT NULL,       -- mes liquidado: AAAA-MM
    fecha_liquidacion  TEXT    NOT NULL,       -- AAAA-MM-DD
    horas              INTEGER,                -- horas liquidadas (solo POR_HORAS)
    valor_pago         REAL    NOT NULL,
    bono               REAL    NOT NULL,
    total              REAL    NOT NULL,
    CONSTRAINT fk_pago_trabajador FOREIGN KEY (documento)
        REFERENCES trabajador (documento) ON DELETE CASCADE,
    CONSTRAINT uq_pago_trabajador_mes UNIQUE (documento, periodo),
    CONSTRAINT ck_pago_valores CHECK (valor_pago >= 0 AND bono >= 0 AND total >= 0)
);

CREATE INDEX IF NOT EXISTS idx_pago_periodo ON pago (periodo);
