-- Необов'язкове завдання 14: версіонування засобами БД (функція + тригер), незалежно від застосунку.
-- Перед кожним UPDATE/DELETE у spare_parts тригер копіює СТАРИЙ стан рядка в spare_parts_versions
-- з номером версії та інтервалом дії [valid_from, valid_to). Актуальна версія лишається в самій spare_parts.

CREATE TABLE spare_parts_versions (
    version_id BIGSERIAL PRIMARY KEY,
    part_id BIGINT NOT NULL,
    version_no INT NOT NULL,
    sku VARCHAR(30) NOT NULL,
    name VARCHAR(100) NOT NULL,
    price NUMERIC(10,2) NOT NULL,
    quantity INT NOT NULL,
    valid_from TIMESTAMP NOT NULL,
    valid_to TIMESTAMP NOT NULL,
    operation CHAR(1) NOT NULL,
    modified_by VARCHAR(100),
    CONSTRAINT uq_spare_parts_versions UNIQUE (part_id, version_no)
);

CREATE INDEX idx_spare_parts_versions_part ON spare_parts_versions (part_id);

CREATE OR REPLACE FUNCTION spare_parts_save_version() RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO spare_parts_versions (part_id, version_no, sku, name, price, quantity,
                                      valid_from, valid_to, operation, modified_by)
    VALUES (OLD.id,
            (SELECT COALESCE(MAX(version_no), 0) + 1 FROM spare_parts_versions WHERE part_id = OLD.id),
            OLD.sku, OLD.name, OLD.price, OLD.quantity,
            COALESCE(OLD.updated_at, OLD.created_at),
            clock_timestamp(),
            SUBSTRING(TG_OP FROM 1 FOR 1),
            COALESCE(OLD.updated_by, OLD.created_by));
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_spare_parts_versioning
    BEFORE UPDATE OR DELETE ON spare_parts
    FOR EACH ROW EXECUTE FUNCTION spare_parts_save_version();
