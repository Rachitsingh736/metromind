-- Additive MetroMind network extension. Does not DROP/TRUNCATE/ALTER existing rows.
-- Does not change users, passengers, tickets, metro_cards, or transactions.
-- routes.route_type remains SHORTEST/MIN_INTERCHANGE/FASTEST (planner preference, not line colour).

CREATE TABLE IF NOT EXISTS metro_lines (
    line_id INT NOT NULL AUTO_INCREMENT,
    line_code VARCHAR(16) NOT NULL,
    line_name VARCHAR(100) NOT NULL,
    display_color VARCHAR(7) NOT NULL,
    description VARCHAR(255) DEFAULT NULL,
    line_status ENUM('DRAFT', 'ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'DRAFT',
    coverage ENUM('PARTIAL', 'FULL') NOT NULL DEFAULT 'PARTIAL',
    academic_note VARCHAR(255) NOT NULL
        DEFAULT 'Academic sample corridor. Not a complete DMRC line.',
    created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (line_id),
    UNIQUE KEY uq_metro_line_code (line_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS metro_line_stations (
    line_station_id INT NOT NULL AUTO_INCREMENT,
    line_id INT NOT NULL,
    station_id INT NOT NULL,
    stop_order INT NOT NULL,
    travel_seconds_from_previous INT NOT NULL DEFAULT 150,
    dwell_seconds INT NOT NULL DEFAULT 30,
    stop_status ENUM('OPERATIONAL', 'CLOSED') NOT NULL DEFAULT 'OPERATIONAL',
    PRIMARY KEY (line_station_id),
    UNIQUE KEY uq_line_stop_order (line_id, stop_order),
    UNIQUE KEY uq_line_station (line_id, station_id),
    KEY idx_mls_station (station_id),
    CONSTRAINT fk_mls_line FOREIGN KEY (line_id) REFERENCES metro_lines (line_id),
    CONSTRAINT fk_mls_station FOREIGN KEY (station_id) REFERENCES stations (station_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS service_patterns (
    pattern_id INT NOT NULL AUTO_INCREMENT,
    line_id INT NOT NULL,
    pattern_code VARCHAR(32) NOT NULL,
    direction ENUM('FORWARD', 'REVERSE') NOT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    first_departure TIME DEFAULT NULL,
    headway_minutes INT NOT NULL DEFAULT 10,
    PRIMARY KEY (pattern_id),
    UNIQUE KEY uq_pattern_code (pattern_code),
    CONSTRAINT fk_sp_line FOREIGN KEY (line_id) REFERENCES metro_lines (line_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS train_runs (
    run_id INT NOT NULL AUTO_INCREMENT,
    train_id INT NOT NULL,
    pattern_id INT NOT NULL,
    run_status VARCHAR(32) NOT NULL DEFAULT 'SCHEDULED',
    last_stop_order INT DEFAULT NULL,
    next_stop_order INT DEFAULT NULL,
    last_station_id INT DEFAULT NULL,
    next_station_id INT DEFAULT NULL,
    started_at DATETIME DEFAULT NULL,
    last_updated_at DATETIME DEFAULT NULL,
    finished_at DATETIME DEFAULT NULL,
    PRIMARY KEY (run_id),
    KEY idx_train_runs_train (train_id),
    CONSTRAINT fk_tr_train FOREIGN KEY (train_id) REFERENCES trains (train_id),
    CONSTRAINT fk_tr_pattern FOREIGN KEY (pattern_id) REFERENCES service_patterns (pattern_id),
    CONSTRAINT fk_tr_last_station FOREIGN KEY (last_station_id) REFERENCES stations (station_id),
    CONSTRAINT fk_tr_next_station FOREIGN KEY (next_station_id) REFERENCES stations (station_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS train_stop_events (
    event_id INT NOT NULL AUTO_INCREMENT,
    run_id INT NOT NULL,
    train_id INT NOT NULL,
    station_id INT NOT NULL,
    event_type VARCHAR(32) NOT NULL,
    event_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    simulated_time TIME DEFAULT NULL,
    PRIMARY KEY (event_id),
    KEY idx_tse_run (run_id),
    CONSTRAINT fk_tse_run FOREIGN KEY (run_id) REFERENCES train_runs (run_id),
    CONSTRAINT fk_tse_train FOREIGN KEY (train_id) REFERENCES trains (train_id),
    CONSTRAINT fk_tse_station FOREIGN KEY (station_id) REFERENCES stations (station_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
