-- Lets a signed-in user read back their own accuracy reviews for the My Profile page.
-- Based on Wenxiao's community_my_warning_reviews (247d793); also returns the reviewed
-- warning's category and start time so the profile can say what was reviewed.
-- The review table only allows inserts, so this security definer function returns the
-- caller's own rows and nothing else.
begin;

drop function if exists public.community_my_warning_reviews();

create function public.community_my_warning_reviews()
returns table (
    warning_id uuid, media_id text, reviewed_at timestamptz,
    category_display_name text, start_seconds integer,
    start_review text, end_review text, description_review text, severity_review text
)
language sql stable security definer set search_path = ''
as $$
    select r.warning_id, w.media_id::text, r.created_at,
           c.display_name::text, w.start_seconds::integer,
           r.start_review, r.end_review, r.description_review, r.severity_review
    from public.community_warning_reviews r
    join public.community_trigger_warnings w on w.id = r.warning_id
    join public.community_trigger_categories c on c.name = w.category_name
    where r.reviewer_id = (select auth.uid());
$$;

revoke all on function public.community_my_warning_reviews() from public, anon;
grant execute on function public.community_my_warning_reviews() to authenticated;
notify pgrst, 'reload schema';

commit;
