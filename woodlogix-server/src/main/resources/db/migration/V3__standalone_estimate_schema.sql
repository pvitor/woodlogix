DELETE FROM project_estimate_hardwares
WHERE estimate_id IN (
    SELECT id
    FROM project_estimates
    WHERE id = 'active'
      AND project_id IS NULL
);

DELETE FROM project_estimate_workpieces
WHERE estimate_id IN (
    SELECT id
    FROM project_estimates
    WHERE id = 'active'
      AND project_id IS NULL
);

DELETE FROM project_estimates
WHERE id = 'active'
  AND project_id IS NULL;

CREATE TABLE standalone_estimates (
    id VARCHAR(100) NOT NULL PRIMARY KEY,
    customer_name VARCHAR(255),
    waste_factor TEXT NOT NULL,
    estimated_hours TEXT NOT NULL,
    hourly_rate TEXT NOT NULL,
    machine_rate TEXT NOT NULL,
    profit_margin TEXT NOT NULL,
    expires_on DATE NOT NULL
);

CREATE INDEX idx_standalone_estimates_expiry
    ON standalone_estimates(expires_on);

CREATE TABLE standalone_estimate_lines (
    id VARCHAR(100) NOT NULL PRIMARY KEY,
    estimate_id VARCHAR(100) NOT NULL,
    position INTEGER NOT NULL,
    name VARCHAR(255) NOT NULL,
    length_mm TEXT NOT NULL,
    width_mm TEXT NOT NULL,
    quantity INTEGER NOT NULL,
    material_id VARCHAR(36) NOT NULL,
    edge_banding_id VARCHAR(36),
    edge_top BOOLEAN NOT NULL,
    edge_bottom BOOLEAN NOT NULL,
    edge_left BOOLEAN NOT NULL,
    edge_right BOOLEAN NOT NULL,
    CONSTRAINT fk_standalone_line_estimate
        FOREIGN KEY (estimate_id) REFERENCES standalone_estimates(id) ON DELETE CASCADE,
    CONSTRAINT fk_standalone_line_material
        FOREIGN KEY (material_id) REFERENCES materials(id),
    CONSTRAINT fk_standalone_line_edge_banding
        FOREIGN KEY (edge_banding_id) REFERENCES edge_bandings(id),
    CONSTRAINT uk_standalone_line_position UNIQUE (estimate_id, position),
    CONSTRAINT ck_standalone_line_position CHECK (position >= 0),
    CONSTRAINT ck_standalone_line_quantity CHECK (quantity >= 1)
);

CREATE INDEX idx_standalone_lines_estimate_position
    ON standalone_estimate_lines(estimate_id, position);

CREATE TABLE standalone_estimate_hardwares (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    estimate_id VARCHAR(100) NOT NULL,
    hardware_id VARCHAR(36) NOT NULL,
    quantity INTEGER NOT NULL,
    CONSTRAINT fk_standalone_hardware_estimate
        FOREIGN KEY (estimate_id) REFERENCES standalone_estimates(id) ON DELETE CASCADE,
    CONSTRAINT fk_standalone_hardware_catalog
        FOREIGN KEY (hardware_id) REFERENCES hardwares(id),
    CONSTRAINT ck_standalone_hardware_quantity CHECK (quantity >= 1)
);

CREATE INDEX idx_standalone_hardwares_estimate
    ON standalone_estimate_hardwares(estimate_id);
