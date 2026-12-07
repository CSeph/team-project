-- Lets the signed-in author read back every warning they added for My Profile, anonymous ones
-- included. The warnings table hides anonymous rows from everyone (restrictive select policy
-- community_warnings_hide_anonymous_author), even from their author, so this security definer
-- function returns only rows whose author is the caller, in the same shape as
-- community_warning_display.
begin;

drop function if exists public.community_my_warnings();

create function public.community_my_warnings()
returns table (
    id text, media_id text, author_id text, description text, severity text,
    start_seconds integer, end_seconds integer, contains_spoilers boolean,
    created_at timestamptz, is_anonymous boolean, community_trigger_categories jsonb
)
language sql stable security definer set search_path = ''
as $$
    select w.id::text, w.media_id::text, w.author_id::text, w.description::text, w.severity::text,
           w.start_seconds::integer, w.end_seconds::integer, w.contains_spoilers,
           w.created_at::timestamptz, w.is_anonymous,
           jsonb_build_object('name', c.name, 'display_name', c.display_name,
                              'description', c.description)
    from public.community_trigger_warnings w
    join public.community_trigger_categories c on c.name = w.category_name
    where w.author_id = (select auth.uid());
$$;

revoke all on function public.community_my_warnings() from public, anon;
grant execute on function public.community_my_warnings() to authenticated;
notify pgrst, 'reload schema';

commit;
