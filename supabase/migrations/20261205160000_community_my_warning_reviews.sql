begin;

create or replace function public.community_my_warning_reviews()
returns table (
    warning_id uuid, media_id text, reviewed_at timestamptz,
    start_review text, end_review text, description_review text, severity_review text
)
language sql stable security definer set search_path = ''
as $$
    select r.warning_id, w.media_id, r.created_at,
           r.start_review, r.end_review, r.description_review, r.severity_review
    from public.community_warning_reviews r
    join public.community_trigger_warnings w on w.id = r.warning_id
    where r.reviewer_id = (select auth.uid());
$$;

revoke all on function public.community_my_warning_reviews() from public, anon;
grant execute on function public.community_my_warning_reviews() to authenticated;
notify pgrst, 'reload schema';

commit;
