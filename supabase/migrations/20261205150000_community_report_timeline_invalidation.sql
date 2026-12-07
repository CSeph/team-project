-- A report changes the shared movie timeline for every account, so stale every owner's cache.
create function public.mark_media_timeline_stale_after_report()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public
as $$
begin
    update public.media_timelines as timeline
    set out_of_date = true
    where timeline.media_id = new.media_id;
    return new;
end;
$$;

revoke all on function public.mark_media_timeline_stale_after_report()
    from public, anon, authenticated;

create trigger community_warning_invalidates_timelines
    after insert or update on public.community_trigger_warnings
    for each row execute function public.mark_media_timeline_stale_after_report();
