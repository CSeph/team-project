begin;

-- PostgREST computed field. Expose only the username of an existing warning's author.
create or replace function public.community_author_name(report public.community_trigger_warnings)
returns text
language sql
stable
security definer
set search_path = ''
as $$
    select profile.username
    from public.community_trigger_warnings as warning
    join public.profiles as profile on profile.id = warning.author_id
    where warning.id = report.id
      and (select auth.uid()) is not null;
$$;

revoke all on function public.community_author_name(public.community_trigger_warnings)
    from public, anon;
grant execute on function public.community_author_name(public.community_trigger_warnings)
    to authenticated;

notify pgrst, 'reload schema';

commit;
