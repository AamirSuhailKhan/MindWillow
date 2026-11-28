ALTER TABLE purchases ADD COLUMN checked_at INTEGER NOT NULL DEFAULT 0;
ALTER TABLE purchases ADD COLUMN status TEXT NOT NULL DEFAULT 'UNKNOWN';
ALTER TABLE purchases ADD COLUMN rebind_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE purchases ADD COLUMN last_rebind_at INTEGER NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS refunds(
    install_id TEXT NOT NULL REFERENCES installs(id) ON DELETE CASCADE,
    spend_id TEXT NOT NULL,
    minutes INTEGER NOT NULL CHECK(minutes BETWEEN 1 AND 180),
    created INTEGER NOT NULL,
    PRIMARY KEY(install_id, spend_id)
);

CREATE TRIGGER IF NOT EXISTS refund_credit AFTER INSERT ON refunds
BEGIN
    UPDATE installs SET credits = credits + NEW.minutes WHERE id = NEW.install_id;
END;

CREATE TABLE IF NOT EXISTS rate_limits(
    k TEXT PRIMARY KEY,
    count INTEGER NOT NULL,
    window_start INTEGER NOT NULL
);
