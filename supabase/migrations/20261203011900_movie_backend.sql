-- Movie feature only. No account, preference, or teammate-owned tables are changed.
create table public.movie_saved_items (
    user_id uuid not null references auth.users(id) on delete cascade,
    movie_id bigint not null check (movie_id > 0),
    metadata jsonb not null check (
        jsonb_typeof(metadata) = 'object'
        and metadata ? 'id' and metadata ? 'name'
        and metadata ->> 'id' is not null
        and metadata ->> 'id' = movie_id::text
        and jsonb_typeof(metadata -> 'name') = 'string'
        and length(trim(metadata ->> 'name')) > 0
        and octet_length(metadata::text) <= 262144
    ),
    vote_average double precision check (vote_average between 0 and 10),
    saved_at timestamptz not null default now(),
    primary key (user_id, movie_id)
);
create index movie_saved_items_owner_order
    on public.movie_saved_items(user_id, saved_at, movie_id);

alter table public.movie_saved_items enable row level security;
revoke all on public.movie_saved_items from public, anon, authenticated;
grant select, insert, update, delete on public.movie_saved_items to authenticated;
create policy movie_saved_items_owner on public.movie_saved_items
    for all to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

-- Only the Edge Function's privileged client can use this counter and RPC.
create schema if not exists movie_backend_private;
revoke all on schema movie_backend_private from public, anon, authenticated;
create table movie_backend_private.proxy_quota (
    period text not null check (period in ('minute', 'month')),
    bucket timestamptz not null,
    requests bigint not null check (requests >= 0),
    primary key (period, bucket)
);
revoke all on movie_backend_private.proxy_quota from public, anon, authenticated;

-- Conservative defaults match the provider's Free tier. Only server configuration sets limits.
create function public.movie_proxy_take_quota(
    p_minute_limit integer default 30,
    p_month_limit integer default 5000
) returns jsonb
language plpgsql security definer
set search_path = pg_catalog, movie_backend_private
set timezone = 'UTC'
as $$
declare
    request_time timestamptz;
    minute_bucket timestamptz;
    month_bucket timestamptz;
    minute_count bigint;
    month_count bigint;
    wait_seconds bigint;
begin
    if p_minute_limit is null or p_month_limit is null
        or p_minute_limit < 1 or p_month_limit < 1 then
        raise exception 'Movie proxy quota limits must be positive.';
    end if;
    -- One transaction owns both counters; concurrent isolates cannot overspend a budget.
    perform pg_advisory_xact_lock(2071202190000);
    request_time := clock_timestamp();
    minute_bucket := date_trunc('minute', request_time);
    month_bucket := date_trunc('month', request_time);
    select coalesce((select requests from movie_backend_private.proxy_quota
        where period = 'minute' and bucket = minute_bucket), 0) into minute_count;
    select coalesce((select requests from movie_backend_private.proxy_quota
        where period = 'month' and bucket = month_bucket), 0) into month_count;
    if month_count >= p_month_limit then
        wait_seconds := greatest(1, ceil(extract(epoch from
            ((month_bucket + interval '1 month') - request_time)))::bigint);
        return jsonb_build_object('allowed', false, 'scope', 'month', 'retry_after', wait_seconds);
    end if;
    if minute_count >= p_minute_limit then
        wait_seconds := greatest(1, ceil(extract(epoch from
            ((minute_bucket + interval '1 minute') - request_time)))::bigint);
        return jsonb_build_object('allowed', false, 'scope', 'minute', 'retry_after', wait_seconds);
    end if;
    insert into movie_backend_private.proxy_quota(period, bucket, requests)
        values ('minute', minute_bucket, 1), ('month', month_bucket, 1)
        on conflict (period, bucket) do update
        set requests = movie_backend_private.proxy_quota.requests + 1;
    delete from movie_backend_private.proxy_quota
        where (period = 'minute' and bucket < minute_bucket - interval '2 minutes')
            or (period = 'month' and bucket < month_bucket);
    return jsonb_build_object('allowed', true);
end;
$$;
revoke all on function public.movie_proxy_take_quota(integer, integer)
    from public, anon, authenticated;
grant execute on function public.movie_proxy_take_quota(integer, integer) to service_role;
