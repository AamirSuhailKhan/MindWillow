-- Forward-only schema update aligning D1 spends/refunds duration bounds (1..720 min)
-- with FocusUp client timer capabilities while preserving all existing rows and triggers.

CREATE TABLE spends_new(
    id TEXT NOT NULL,
    install_id TEXT NOT NULL REFERENCES installs(id) ON DELETE CASCADE,
    minutes INTEGER NOT NULL CHECK(minutes BETWEEN 1 AND 720),
    created INTEGER NOT NULL,
    PRIMARY KEY(install_id, id)
);

INSERT INTO spends_new(id, install_id, minutes, created)
SELECT id, install_id, minutes, created FROM spends;

DROP TABLE spends;
ALTER TABLE spends_new RENAME TO spends;

CREATE TRIGGER IF NOT EXISTS spend_debit AFTER INSERT ON spends
BEGIN
    UPDATE installs SET credits = credits - NEW.minutes WHERE id = NEW.install_id;
END;

CREATE TABLE refunds_new(
    install_id TEXT NOT NULL REFERENCES installs(id) ON DELETE CASCADE,
    spend_id TEXT NOT NULL,
    minutes INTEGER NOT NULL CHECK(minutes BETWEEN 1 AND 720),
    created INTEGER NOT NULL,
    PRIMARY KEY(install_id, spend_id)
);

INSERT INTO refunds_new(install_id, spend_id, minutes, created)
SELECT install_id, spend_id, minutes, created FROM refunds;

DROP TABLE refunds;
ALTER TABLE refunds_new RENAME TO refunds;

CREATE TRIGGER IF NOT EXISTS refund_credit AFTER INSERT ON refunds
BEGIN
    UPDATE installs SET credits = credits + NEW.minutes WHERE id = NEW.install_id;
END;
