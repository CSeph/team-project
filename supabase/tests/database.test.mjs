import { after, before, beforeEach, test } from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { PGlite } from "@electric-sql/pglite";

const alice = "10000000-0000-4000-8000-000000000001";
const bob = "10000000-0000-4000-8000-000000000002";
let database;

/** Creates real PostgreSQL tables/roles; only Supabase's external Auth service is a minimal fixture. */
before(async () => {
  database = new PGlite();
  await database.exec(`
    create role anon;
    create role authenticated;
    create role service_role bypassrls;
    create schema auth;
    create table auth.users(id uuid primary key);
    create function auth.uid() returns uuid language sql stable as $$
      select (nullif(current_setting('request.jwt.claims', true), '')::jsonb ->> 'sub')::uuid
    $$;
    grant usage on schema auth to anon, authenticated, service_role;
    create table public.teammate_fixture(marker text);
    insert into public.teammate_fixture values ('untouched');
    alter default privileges in schema public grant all on tables to authenticated;
  `);
  await database.exec(await readFile(
    new URL("../migrations/20261203001301_movie_backend.sql", import.meta.url), "utf8"));
});

/** Resets only this disposable database; no local CSV files or hosted Supabase data are accessed. */
beforeEach(async () => {
  await database.exec(`
    truncate public.movie_saved_items, movie_backend_private.proxy_quota, auth.users cascade;
    insert into auth.users values ('${alice}'), ('${bob}');
  `);
});

after(async () => { if (database) await database.close(); });

/** Executes a transaction under a real PostgreSQL role and JWT-subject setting. */
async function asRole(role, subject, action, claims = {}) {
  assert.ok(["anon", "authenticated", "service_role"].includes(role));
  return database.transaction(async (transaction) => {
    await transaction.exec(`set local role ${role}`);
    await transaction.query("select set_config('request.jwt.claims', $1, true)",
      [JSON.stringify({ ...claims, role, ...(subject ? { sub: subject } : {}) })]);
    return action(transaction);
  });
}

/** Supplies compact native movie metadata through parameterized queries. */
async function save(connection, owner, id = 42, name = "Minions", score = 7.5) {
  return connection.query(`insert into public.movie_saved_items
    (user_id, movie_id, metadata, vote_average) values ($1, $2, $3::jsonb, $4)
    returning movie_id`, [owner, id, JSON.stringify({ id: String(id), name, itemTypeId: 15 }), score]);
}

/** Calls the actual SECURITY DEFINER quota function using its only granted application role. */
async function quota(minute, month) {
  return asRole("service_role", null, async (connection) => {
    const result = minute === undefined
      ? await connection.query("select public.movie_proxy_take_quota() as result")
      : await connection.query("select public.movie_proxy_take_quota($1, $2) as result", [minute, month]);
    return result.rows[0].result;
  });
}

/** Input: the migration. Action: inspect real PostgreSQL. Output: RLS enabled and unrelated data intact. */
test("migration creates an owner-protected movie table without altering unrelated tables", async () => {
  const security = await database.query(`select relrowsecurity from pg_class
    where oid = 'public.movie_saved_items'::regclass`);
  assert.equal(security.rows[0].relrowsecurity, true);
  assert.deepEqual((await database.query("select * from public.teammate_fixture")).rows,
    [{ marker: "untouched" }]);
});

/** Input: Alice and Bob rows. Action: Alice CRUD. Output: only Alice's collection is affected. */
test("authenticated owners can create read update and remove their own saved movies", async () => {
  await save(database, bob, 42, "Bob's movie");
  await asRole("authenticated", alice, async (connection) => {
    await save(connection, alice, 43, "Alice's movie");
    const found = await connection.query("select movie_id, metadata ->> 'name' as name from public.movie_saved_items");
    assert.deepEqual(found.rows, [{ movie_id: 43, name: "Alice's movie" }]);
    const changed = await connection.query(`update public.movie_saved_items set vote_average = 8
      where movie_id = 43 returning vote_average`);
    assert.equal(changed.rows[0].vote_average, 8);
    assert.equal((await connection.query("delete from public.movie_saved_items returning movie_id")).rows.length, 1);
  });
  assert.deepEqual((await database.query("select user_id, movie_id from public.movie_saved_items")).rows,
    [{ user_id: bob, movie_id: 42 }]);
});

/** Input: broad pre-existing default grants. Action: owner attempts TRUNCATE. Output: no RLS bypass. */
test("authenticated clients receive only CRUD privileges and cannot truncate other users' data", async () => {
  await save(database, alice);
  await save(database, bob);
  await assert.rejects(asRole("authenticated", alice,
    (connection) => connection.query("truncate public.movie_saved_items")), { code: "42501" });
  const grants = await database.query(`select
    has_table_privilege('authenticated', 'public.movie_saved_items', 'TRUNCATE') as truncate_allowed,
    has_table_privilege('authenticated', 'public.movie_saved_items', 'TRIGGER') as trigger_allowed`);
  assert.deepEqual(grants.rows, [{ truncate_allowed: false, trigger_allowed: false }]);
  assert.equal((await database.query("select * from public.movie_saved_items")).rows.length, 2);
});

/** Input: Bob's collection. Action: Alice supplies Bob's UUID. Output: read/update/delete touch no rows. */
test("knowing another user UUID grants no access to their saved movies", async () => {
  await save(database, bob);
  await asRole("authenticated", alice, async (connection) => {
    for (const sql of [
      "select movie_id from public.movie_saved_items where user_id = $1",
      "update public.movie_saved_items set vote_average = 0 where user_id = $1 returning movie_id",
      "delete from public.movie_saved_items where user_id = $1 returning movie_id",
    ]) assert.equal((await connection.query(sql, [bob])).rows.length, 0);
  });
  assert.equal((await database.query("select vote_average from public.movie_saved_items")).rows[0].vote_average, 7.5);
});

/** Input: Alice's verified subject and Bob's requested owner. Action: insert. Output: RLS rejects it. */
test("an authenticated user cannot insert a movie owned by another account", async () => {
  await assert.rejects(asRole("authenticated", alice, (connection) => save(connection, bob)),
    { code: "42501" });
  assert.equal((await database.query("select * from public.movie_saved_items")).rows.length, 0);
});

/** Input: Alice owns a movie. Action: change its owner to Bob. Output: WITH CHECK rejects reassignment. */
test("an owner cannot move a saved movie into another user's collection", async () => {
  await save(database, alice);
  await assert.rejects(asRole("authenticated", alice, (connection) => connection.query(
    "update public.movie_saved_items set user_id = $1 where movie_id = 42", [bob])), { code: "42501" });
  assert.equal((await database.query("select user_id from public.movie_saved_items")).rows[0].user_id, alice);
});

/** Input: Bob's subject with an Alice username claim. Action: read. Output: authorization still uses UUID. */
test("a client-supplied username cannot impersonate another saved-movie owner", async () => {
  await save(database, alice, 42);
  await save(database, bob, 43);
  const result = await asRole("authenticated", bob,
    (connection) => connection.query("select movie_id from public.movie_saved_items"), { username: "Alice" });
  assert.deepEqual(result.rows, [{ movie_id: 43 }]);
});

/** Input: guest role, even with a forged subject. Action: access movies. Output: table grants deny it. */
for (const subject of [null, alice]) {
  test(`anonymous clients cannot read or write private movies: subject ${subject ?? "absent"}`, async () => {
    await save(database, alice);
    await assert.rejects(asRole("anon", subject,
      (connection) => connection.query("select * from public.movie_saved_items")), { code: "42501" });
    await assert.rejects(asRole("anon", subject, (connection) => save(connection, alice, 43)),
      { code: "42501" });
  });
}

/** Input: authenticated role without a subject. Action: private reads/writes. Output: no authorized owner. */
test("a session without an authenticated subject cannot acquire an owner's rows", async () => {
  await save(database, alice);
  const found = await asRole("authenticated", null,
    (connection) => connection.query("select * from public.movie_saved_items"));
  assert.equal(found.rows.length, 0);
  await assert.rejects(asRole("authenticated", null, (connection) => save(connection, alice, 43)),
    { code: "42501" });
});

/** Input: duplicate provider IDs under different owners. Action: Alice upserts. Output: one Alice row, Bob intact. */
test("repeated saves are idempotent within an account without overwriting another account", async () => {
  await save(database, alice, 42, "Old name");
  await save(database, bob, 42, "Bob's movie");
  await asRole("authenticated", alice, (connection) => connection.query(`
    insert into public.movie_saved_items(user_id, movie_id, metadata, vote_average)
    values ($1, 42, $2::jsonb, null) on conflict (user_id, movie_id)
    do update set metadata = excluded.metadata, vote_average = excluded.vote_average`,
  [alice, JSON.stringify({ id: "42", name: "Updated name" })]));
  const rows = (await database.query(`select user_id, metadata ->> 'name' as name, vote_average
    from public.movie_saved_items order by user_id`)).rows;
  assert.deepEqual(rows, [
    { user_id: alice, name: "Updated name", vote_average: null },
    { user_id: bob, name: "Bob's movie", vote_average: 7.5 },
  ]);
});

/** Input: two account collections. Action: delete Alice through Auth. Output: only Alice movies cascade. */
test("deleting an Auth account removes its saved movies and preserves other accounts", async () => {
  await save(database, alice);
  await save(database, bob);
  await database.query("delete from auth.users where id = $1", [alice]);
  assert.deepEqual((await database.query("select user_id from public.movie_saved_items")).rows,
    [{ user_id: bob }]);
});

/** Input: a deleted owner and a new UUID with the same username claim. Action: read/save as the replacement. Output: old movies cannot be inherited and Bob is unchanged. */
test("reusing a username with a new Auth identity starts a separate saved collection", async () => {
  await asRole("authenticated", alice, (connection) => save(connection, alice), { username: "Alice" });
  await save(database, bob);
  await database.query("delete from auth.users where id = $1", [alice]);
  const replacement = "10000000-0000-4000-8000-000000000003";
  await database.query("insert into auth.users values ($1)", [replacement]);

  await asRole("authenticated", replacement, async (connection) => {
    assert.deepEqual((await connection.query("select movie_id from public.movie_saved_items")).rows, []);
    await save(connection, replacement, 43, "New owner's movie");
  }, { username: "Alice" });
  await assert.rejects(asRole("authenticated", alice,
    (connection) => save(connection, alice), { username: "Alice" }), { code: "23503" });
  assert.deepEqual((await database.query("select user_id, movie_id from public.movie_saved_items order by user_id")).rows,
    [{ user_id: bob, movie_id: 42 }, { user_id: replacement, movie_id: 43 }]);
});

/** Input: movies owned by two Auth users. Action: delete all Auth users in this disposable database. Output: no saved rows survive and unrelated tables remain intact. */
test("resetting Auth accounts cascades to every saved collection", async () => {
  await save(database, alice);
  await save(database, bob);
  await database.query("delete from auth.users");
  assert.deepEqual((await database.query("select * from public.movie_saved_items")).rows, []);
  assert.deepEqual((await database.query("select * from public.teammate_fixture")).rows,
    [{ marker: "untouched" }]);
});

/** Input: invalid compact movie payloads. Action: SQL insert. Output: database constraints reject them. */
for (const [name, id, metadata, score] of [
  ["missing identity", 42, { name: "Movie" }, 5],
  ["null identity", 42, { id: null, name: "Movie" }, 5],
  ["mismatched identity", 42, { id: "43", name: "Movie" }, 5],
  ["missing name", 42, { id: "42" }, 5],
  ["null name", 42, { id: "42", name: null }, 5],
  ["blank name", 42, { id: "42", name: "  " }, 5],
  ["array metadata", 42, [], 5],
  ["nonpositive identity", 0, { id: "0", name: "Movie" }, 5],
  ["negative score", 42, { id: "42", name: "Movie" }, -0.1],
  ["excessive score", 42, { id: "42", name: "Movie" }, 10.1],
  ["NaN score", 42, { id: "42", name: "Movie" }, "NaN"],
  ["infinite score", 42, { id: "42", name: "Movie" }, "Infinity"],
  ["oversized metadata", 42, { id: "42", name: "Movie", overview: "x".repeat(262144) }, 5],
]) {
  test(`saved-movie constraints reject ${name}`, async () => {
    await assert.rejects(database.query(`insert into public.movie_saved_items
      (user_id, movie_id, metadata, vote_average) values ($1, $2, $3::jsonb, $4)`,
    [alice, id, JSON.stringify(metadata), score]), { code: "23514" });
  });
}

/** Input: string and numeric API IDs. Action: SQL insert. Output: both representations match native IDs. */
test("valid native identity representations and unknown scores are accepted", async () => {
  await database.query(`insert into public.movie_saved_items(user_id, movie_id, metadata)
    values ($1, 42, $2::jsonb), ($1, 43, $3::jsonb)`,
  [alice, JSON.stringify({ id: "42", name: "Movie" }), JSON.stringify({ id: 43, name: "Other" })]);
  assert.equal((await database.query("select * from public.movie_saved_items")).rows.length, 2);
});

/** Input: normal clients and private quota state. Action: inspect/call it. Output: grants deny both. */
for (const role of ["anon", "authenticated"]) {
  test(`${role} cannot inspect quota state or invoke the privileged limiter`, async () => {
    await assert.rejects(asRole(role, alice,
      (connection) => connection.query("select * from movie_backend_private.proxy_quota")), { code: "42501" });
    await assert.rejects(asRole(role, alice,
      (connection) => connection.query("select public.movie_proxy_take_quota()")), { code: "42501" });
  });
}

/** Input: a privileged movie request. Action: reserve default quota. Output: one increment in each period. */
test("the privileged quota function atomically reserves minute and month counters", async () => {
  assert.deepEqual(await quota(), { allowed: true });
  const rows = (await database.query(`select period, requests::integer from
    movie_backend_private.proxy_quota order by period`)).rows;
  assert.deepEqual(rows, [{ period: "minute", requests: 1 }, { period: "month", requests: 1 }]);
  await assert.rejects(asRole("service_role", null,
    (connection) => connection.query("select * from movie_backend_private.proxy_quota")), { code: "42501" });
});

/** Input: exhausted current/adjacent minute buckets. Action: reserve defaults. Output: 30/minute denial. */
test("the default per-minute quota rejects requests after thirty reservations", async () => {
  await database.exec(`insert into movie_backend_private.proxy_quota(period, bucket, requests)
    select 'minute', date_trunc('minute', clock_timestamp()) + bucket_offset * interval '1 minute', 30
    from generate_series(-1, 1) as bucket_offset`);
  const result = await quota();
  assert.equal(result.allowed, false);
  assert.equal(result.scope, "minute");
  assert.ok(result.retry_after >= 1 && result.retry_after <= 60);
  assert.equal((await database.query(`select * from movie_backend_private.proxy_quota
    where period = 'month'`)).rows.length, 0);
});

/** Input: exhausted current/adjacent monthly budgets. Action: reserve defaults. Output: 5000/month denial. */
test("the default monthly quota refuses traffic before spending a minute reservation", async () => {
  await database.exec(`insert into movie_backend_private.proxy_quota(period, bucket, requests)
    select 'month', date_trunc('month', clock_timestamp()) + bucket_offset * interval '1 month', 5000
    from generate_series(-1, 1) as bucket_offset`);
  const result = await quota();
  assert.equal(result.allowed, false);
  assert.equal(result.scope, "month");
  assert.ok(result.retry_after >= 1 && result.retry_after <= 31 * 24 * 60 * 60);
  assert.equal((await database.query(`select * from movie_backend_private.proxy_quota
    where period = 'minute'`)).rows.length, 0);
});

/** Input: invalid server limits. Action: reserve quota. Output: controlled SQL failure and no counters. */
for (const [minute, month] of [[0, 5000], [-1, 5000], [30, 0], [null, 5000], [30, null]]) {
  test(`quota limits reject invalid values: minute=${minute}, month=${month}`, async () => {
    await assert.rejects(quota(minute, month), { code: "P0001" });
    assert.equal((await database.query("select * from movie_backend_private.proxy_quota")).rows.length, 0);
  });
}

/** Input: stale quota buckets and a fresh request. Action: reserve. Output: historical state is cleaned. */
test("successful quota reservation removes obsolete buckets without losing current counters", async () => {
  await database.exec(`insert into movie_backend_private.proxy_quota values
    ('minute', date_trunc('minute', now()) - interval '10 minutes', 9),
    ('month', date_trunc('month', now()) - interval '1 month', 9)`);
  assert.deepEqual(await quota(), { allowed: true });
  const rows = (await database.query("select requests::integer from movie_backend_private.proxy_quota")).rows;
  assert.equal(rows.length, 2);
  assert.ok(rows.every((row) => row.requests === 1));
});

/** Input: a caller changing its timezone. Action: reserve. Output: month bucket remains UTC and setting restores. */
test("caller timezone cannot shift the shared monthly quota window", async () => {
  await asRole("service_role", null, async (connection) => {
    await connection.exec("set local timezone = 'Pacific/Auckland'");
    await connection.query("select public.movie_proxy_take_quota()");
    assert.equal((await connection.query("select current_setting('TimeZone') as zone")).rows[0].zone,
      "Pacific/Auckland");
  });
  const result = await database.query(`select bucket = date_trunc('month', now() at time zone 'UTC')
    at time zone 'UTC' as correct from movie_backend_private.proxy_quota where period = 'month'`);
  assert.equal(result.rows[0].correct, true);
});
