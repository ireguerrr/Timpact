-- =====================================================================
--  Timpact · Script de creación de la base de datos (SQLite)
--  Autora: Irene Guerrero Recio
--  Crea las tablas, sus restricciones de integridad, los índices
--  y las categorías iniciales. Se puede ejecutar varias veces.
--  La aplicación usa ESTE MISMO archivo: Maven lo copia dentro del .jar
--  y InicializadorBD lo ejecuta cuando la base de datos es nueva.
--  La app quita los comentarios y parte el script por el punto y coma,
--  así que no escribas «;» ni «--» dentro de un texto entre comillas.
--  Los límites de los CHECK son los mismos que los de la clase Validador
--  (RN-05): si se cambia uno, hay que cambiar el otro.
-- =====================================================================

PRAGMA foreign_keys = ON;   -- SQLite trae las claves ajenas desactivadas

-- ---------------------------------------------------------------------
-- Perfil laboral del usuario: base para calcular el valor de su hora
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS perfil_laboral (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre          TEXT    CHECK (length(nombre) <= 30),                    -- opcional
    ingreso_mensual REAL    NOT NULL CHECK (ingreso_mensual BETWEEN 1 AND 1000000),   -- euros netos
    horas_semanales REAL    NOT NULL CHECK (horas_semanales BETWEEN 1 AND 168),       -- 168 = 24 x 7
    horas_diarias   REAL    NOT NULL CHECK (horas_diarias   BETWEEN 1 AND 24),
    -- RN-05: la jornada diaria encaja con la semanal (como mucho 7 días de trabajo)
    CHECK (horas_diarias <= horas_semanales AND horas_diarias * 7 >= horas_semanales)
);

-- ---------------------------------------------------------------------
-- Categorías de los productos
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS categoria (
    id     INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT    NOT NULL UNIQUE CHECK (length(nombre) <= 30)
);

-- ---------------------------------------------------------------------
-- Motivos de compra («¿Por qué lo quieres?»): como mucho 10, editables como las categorías
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS motivo (
    id     INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT    NOT NULL UNIQUE COLLATE NOCASE CHECK (length(nombre) <= 24)
);

-- ---------------------------------------------------------------------
-- Compras, deseos y descartes: comparten tabla y se distinguen por estado
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS compra (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre              TEXT    NOT NULL CHECK (length(nombre) <= 60),
    precio              REAL    NOT NULL CHECK (precio BETWEEN 0.01 AND 100000000), -- euros (RN-05: Validador.PRECIO_MAXIMO)
    fecha               TEXT    NOT NULL,                                    -- aaaa-mm-dd
    creado_en           TEXT    NOT NULL,                                    -- aaaa-mm-ddThh:mm:ss (pausa de reflexión)
    estado              TEXT    NOT NULL
                                CHECK (estado IN ('COMPRADA', 'DESEADA', 'DESCARTADA')),
    valor_hora_aplicado REAL    NOT NULL CHECK (valor_hora_aplicado > 0),    -- valor de la hora en ese momento (RN-03)
    minutos_trabajo     INTEGER NOT NULL CHECK (minutos_trabajo >= 0),
    notas               TEXT    CHECK (length(notas) <= 200),                -- opcional
    -- toda compra tiene categoría; una categoría con compras no se puede borrar sin pasarlas antes a
    -- otra (CategoriaDAO.eliminarYReasignar)
    id_categoria        INTEGER NOT NULL REFERENCES categoria(id) ON DELETE RESTRICT,
    id_perfil           INTEGER NOT NULL REFERENCES perfil_laboral(id),
    -- «¿Por qué lo quieres?» (opcional: NULL es «Sin indicar»). Las bases con un esquema más antiguo
    -- reciben esta columna al arrancar (InicializadorBD.actualizar)
    motivo_id           INTEGER REFERENCES motivo(id),
    -- «¿Volverías a comprarlo?» (opcional): SI, NO o sin valorar (NULL)
    volveria            TEXT    CHECK (volveria IN ('SI', 'NO'))
);

-- Índices para que las búsquedas y estadísticas sean rápidas (RNF-06)
CREATE INDEX IF NOT EXISTS idx_compra_estado    ON compra(estado);
CREATE INDEX IF NOT EXISTS idx_compra_categoria ON compra(id_categoria);
CREATE INDEX IF NOT EXISTS idx_compra_fecha     ON compra(fecha);

-- ---------------------------------------------------------------------
-- Categorías iniciales, con id fijos.
-- INSERT OR IGNORE evita duplicados si el script se ejecuta otra vez.
-- (La app solo ejecuta este script con la BD nueva, así no resucita las que borra el usuario.)
-- ---------------------------------------------------------------------
INSERT OR IGNORE INTO categoria (id, nombre) VALUES
    (1, 'Ocio'),
    (2, 'Tecnología'),
    (3, 'Ropa'),
    (4, 'Alimentación'),
    (5, 'Hogar'),
    (6, 'Otros');    -- una categoría normal (se puede renombrar o borrar); en las listas va la última

-- Motivos de partida (InicializadorBD.MOTIVOS_DE_PARTIDA usa los mismos para las bases con un esquema más antiguo)
INSERT OR IGNORE INTO motivo (id, nombre) VALUES
    (1, 'Lo necesito'),
    (2, 'Me apetece'),
    (3, 'Es un regalo'),
    (4, 'Por aburrimiento'),
    (5, 'Para animarme');

-- Número del esquema (InicializadorBD.VERSION): una base de datos nueva ya nace al día y no necesita
-- ninguna actualización. 1 = precio hasta 100.000.000 € (RN-05). 2 = toda compra tiene categoría
-- (sin «Sin categoría») y una categoría con compras no se puede borrar
PRAGMA user_version = 2;
