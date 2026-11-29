import test from 'node:test';
import assert from 'node:assert/strict';
import { DatabaseSync } from 'node:sqlite';
import { readFileSync } from 'node:fs';

function createMigratedDb() {
  const db = new DatabaseSync(':memory:');
  db.exec(readFileSync(new URL('../migrations/0001_init.sql', import.meta.url), 'utf8'));
  db.exec(readFileSync(new URL('../migrations/0002_hardening.sql', import.meta.url), 'utf8'));
  db.exec(readFileSync(new URL('../migrations/0003_duration_contract.sql', import.meta.url), 'utf8'));
  return db;
}

test('0003 migration preserves balances without double-triggering and enforces 1..720 bounds', () => {
  const db = new DatabaseSync(':memory:');
  db.exec(readFileSync(new URL('../migrations/0001_init.sql', import.meta.url), 'utf8'));
  db.exec(readFileSync(new URL('../migrations/0002_hardening.sql', import.meta.url), 'utf8'));

  db.exec(
    "INSERT INTO installs(id,created) VALUES('user',1); " +
      "INSERT INTO claims VALUES('c1','user',1),('c2','user',1);"
  );
  db.prepare('INSERT INTO rewards VALUES(?,?,?)').run('tx1', 'c1', 2);
  db.prepare('INSERT INTO rewards VALUES(?,?,?)').run('tx2', 'c2', 3); // 120 credits
  db.prepare('INSERT INTO spends(id,install_id,minutes,created) VALUES(?,?,?,?)').run('s-pre', 'user', 45, 4);
  db.prepare('INSERT INTO refunds(install_id,spend_id,minutes,created) VALUES(?,?,?,?)').run('user', 's-pre', 45, 5);
  // Under 0002, existing spend of 45 + refund of 45 leaves balance at 120.
  assert.equal(db.prepare("SELECT credits FROM installs WHERE id='user'").get().credits, 120);

  // Now apply 0003 migration on top of populated tables
  db.exec(readFileSync(new URL('../migrations/0003_duration_contract.sql', import.meta.url), 'utf8'));
  // Trigger recreation must NOT re-fire on pre-existing rows
  assert.equal(db.prepare("SELECT credits FROM installs WHERE id='user'").get().credits, 120);
  assert.equal(db.prepare('SELECT minutes FROM spends WHERE id=?').get('s-pre').minutes, 45);
  assert.equal(db.prepare('SELECT minutes FROM refunds WHERE spend_id=?').get('s-pre').minutes, 45);

  // Top up balance via rewards to cover 720m spend
  for (let i = 0; i < 12; i++) {
    db.prepare('INSERT INTO claims VALUES(?,?,?)').run(`cx${i}`, 'user', 10 + i);
    db.prepare('INSERT INTO rewards VALUES(?,?,?)').run(`txx${i}`, `cx${i}`, 20 + i);
  }
  const before = db.prepare("SELECT credits FROM installs WHERE id='user'").get().credits;
  assert.equal(before, 840);

  // Valid boundary inserts: 1, 180, 360, 720
  const insertSpend = db.prepare('INSERT INTO spends(id,install_id,minutes,created) VALUES(?,?,?,?)');
  insertSpend.run('s-1', 'user', 1, 100);
  insertSpend.run('s-180', 'user', 180, 101);
  insertSpend.run('s-360', 'user', 360, 102);
  assert.equal(db.prepare("SELECT credits FROM installs WHERE id='user'").get().credits, 840 - 1 - 180 - 360);

  // Top up for 720m spend & refund
  for (let i = 12; i < 20; i++) {
    db.prepare('INSERT INTO claims VALUES(?,?,?)').run(`cx${i}`, 'user', 10 + i);
    db.prepare('INSERT INTO rewards VALUES(?,?,?)').run(`txx${i}`, `cx${i}`, 20 + i);
  }
  insertSpend.run('s-720', 'user', 720, 103);
  db.prepare('INSERT INTO refunds(install_id,spend_id,minutes,created) VALUES(?,?,?,?)').run('user', 's-720', 720, 104);
  assert.equal(
    db.prepare("SELECT credits FROM installs WHERE id='user'").get().credits,
    840 + 8 * 60 - 1 - 180 - 360 - 720 + 720
  );

  // CHECK constraint must reject <=0 and >720 on both tables
  assert.throws(() => insertSpend.run('bad-0', 'user', 0, 105));
  assert.throws(() => insertSpend.run('bad-neg', 'user', -1, 105));
  assert.throws(() => insertSpend.run('bad-721', 'user', 721, 105));
  const insertRefund = db.prepare('INSERT INTO refunds(install_id,spend_id,minutes,created) VALUES(?,?,?,?)');
  assert.throws(() => insertRefund.run('user', 'bad-r-0', 0, 106));
  assert.throws(() => insertRefund.run('user', 'bad-r-721', 721, 106));

  db.exec("DELETE FROM installs WHERE id='user'");
  assert.equal(db.prepare('SELECT COUNT(*) n FROM spends').get().n, 0);
  assert.equal(db.prepare('SELECT COUNT(*) n FROM refunds').get().n, 0);
  db.close();
});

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
