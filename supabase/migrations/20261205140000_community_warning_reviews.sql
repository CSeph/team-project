-- Reviews belong to individual community reports; consolidated warnings are never review targets.
-- Earlier migrations created this table with review-column names and no id. Replace it so the
-- application can store one review per user and warning with the current schema.
drop table if exists public.community_warning_reviews cascade;

create table public.community_warning_reviews (
    id uuid primary key default gen_random_uuid(),
    warning_id uuid not null
        references public.community_trigger_warnings(id) on delete cascade,
    reviewer_id uuid not null references auth.users(id) on delete cascade,
    start_timing text check (start_timing in ('GOOD', 'TOO_EARLY', 'TOO_LATE')),
    end_timing text check (end_timing in ('GOOD', 'TOO_EARLY', 'TOO_LATE')),
    description_accuracy text check (description_accuracy in ('ACCURATE', 'INACCURATE')),
    severity_accuracy text check (severity_accuracy in ('ACCURATE', 'INACCURATE')),
    created_at timestamptz not null default now(),
    unique (warning_id, reviewer_id),
    check (
        start_timing is not null or end_timing is not null
        or description_accuracy is not null or severity_accuracy is not null
    )
);

alter table public.community_warning_reviews enable row level security;
revoke all on public.community_warning_reviews from public, anon, authenticated;
grant select, insert, update on public.community_warning_reviews to authenticated;

create policy community_warning_reviews_read
    on public.community_warning_reviews for select to authenticated
    using (true);

create policy community_warning_reviews_insert
    on public.community_warning_reviews for insert to authenticated
    with check ((select auth.uid()) = reviewer_id);

create policy community_warning_reviews_update
    on public.community_warning_reviews for update to authenticated
    using ((select auth.uid()) = reviewer_id)
    with check ((select auth.uid()) = reviewer_id);

create function public.mark_warning_timeline_stale_after_review()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public
as $$
begin
    update public.media_timelines as timeline
    set out_of_date = true
    from public.community_trigger_warnings as warning
    where warning.id = new.warning_id
      and timeline.media_id = warning.media_id;
    return new;
end;
$$;

revoke all on function public.mark_warning_timeline_stale_after_review()
    from public, anon, authenticated;

create trigger community_warning_review_invalidates_timeline
    after insert or update on public.community_warning_reviews
    for each row execute function public.mark_warning_timeline_stale_after_review();

notify pgrst, 'reload schema';
