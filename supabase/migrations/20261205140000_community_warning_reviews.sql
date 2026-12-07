-- Reviews belong to individual community reports; consolidated warnings are never review targets.
-- Keeps the existing review table and its column names (start_review, end_review,
-- description_review, severity_review) and only adds what the timeline needs: signed-in users
-- can read reviews (to show them and to know whether they already reviewed a report), may change
-- their own review, and a new or changed review marks that movie's cached timelines out of date.
-- Safe to run more than once. It never drops the table, so existing reviews are kept.
begin;

grant select on public.community_warning_reviews to authenticated;
grant update (warning_id, start_review, end_review, description_review, severity_review)
    on public.community_warning_reviews to authenticated;

drop policy if exists community_warning_reviews_read on public.community_warning_reviews;
create policy community_warning_reviews_read
    on public.community_warning_reviews for select to authenticated
    using (true);

drop policy if exists community_warning_reviews_update_own on public.community_warning_reviews;
create policy community_warning_reviews_update_own
    on public.community_warning_reviews for update to authenticated
    using ((select auth.uid()) = reviewer_id)
    with check ((select auth.uid()) = reviewer_id);

create or replace function public.mark_warning_timeline_stale_after_review()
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

drop trigger if exists community_warning_review_invalidates_timeline
    on public.community_warning_reviews;
create trigger community_warning_review_invalidates_timeline
    after insert or update on public.community_warning_reviews
    for each row execute function public.mark_warning_timeline_stale_after_review();

notify pgrst, 'reload schema';

commit;
