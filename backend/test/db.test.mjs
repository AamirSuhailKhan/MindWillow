import test from 'node:test';
import assert from 'node:assert/strict';
import { DatabaseSync } from 'node:sqlite';
import { readFileSync } from 'node:fs';

function createMigratedDb() {
  const db = new DatabaseSync(':memory:');
  db.exec(readFileSync(new URL('../migrations/0001_init.sql', import.meta.url), 'utf8'));
  db.exec(readFileSync(new URL('../migrations/0002_hardening.sql', import.meta.url), 'utf8'));
  return db;
}

test('reward idempotency, unique claim, balance spend, refund and delete', () => {
  const db = createMigratedDb();
  db.exec(
    "INSERT INTO installs(id,created) VALUES('user',1); INSERT INTO claims VALUES('claim','user',1); INSERT INTO claims VALUES('claim2','user',1);"
  );
  const add = db.prepare('INSERT OR IGNORE INTO rewards VALUES(?,?,?)');
  add.run('tx', 'claim', 2);
  add.run('tx', 'claim', 2);
  add.run('tx2', 'claim', 2);
  add.run('tx', 'claim2', 2);

  const credits = () => db.prepare("SELECT credits FROM installs WHERE id='user'").get().credits;
  assert.equal(credits(), 60);

  const spend = db.prepare("UPDATE installs SET credits=credits-? WHERE id='user' AND credits>=?");
  assert.equal(Number(spend.run(40, 40).changes), 1);
  assert.equal(Number(spend.run(40, 40).changes), 0);
  assert.equal(credits(), 20);

  const refund = db.prepare('INSERT OR IGNORE INTO refunds(install_id,spend_id,minutes,created) VALUES(?,?,?,?)');
  refund.run('user', 'req-1', 40, 3);
  refund.run('user', 'req-1', 40, 3);
  assert.equal(credits(), 60);

  db.exec("DELETE FROM installs WHERE id='user'");
  assert.equal(db.prepare('SELECT COUNT(*) n FROM rewards').get().n, 0);
  assert.equal(db.prepare('SELECT COUNT(*) n FROM refunds').get().n, 0);
  db.close();
});
