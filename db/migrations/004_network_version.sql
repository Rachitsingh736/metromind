-- Optional network change counter. Additive. Does not rewrite stations or tickets.

CREATE TABLE IF NOT EXISTS network_meta (
    meta_key VARCHAR(32) NOT NULL,
    meta_value BIGINT NOT NULL,
    PRIMARY KEY (meta_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO network_meta (meta_key, meta_value)
VALUES ('network_version', 1)
ON DUPLICATE KEY UPDATE meta_key = meta_key;
