begin;

create or replace function public.community_owns_warning(report_id uuid)
returns boolean language sql stable security definer set search_path = ''
as $$
    select exists (
        select 1 from public.community_trigger_warnings w
        where w.id = report_id and w.author_id = (select auth.uid())
    );
$$;

create or replace function public.community_delete_own_warning(report_id uuid)
returns boolean language plpgsql security definer set search_path = ''
as $$
begin
    -- Lock the parent before removing children so concurrent feedback cannot be orphaned.
    perform 1 from public.community_trigger_warnings w
    where w.id = report_id and w.author_id = (select auth.uid())
    for update;
    if not found then
        return false;
    end if;

    delete from public.community_warning_comments where warning_id = report_id;
    delete from public.community_warning_reviews where warning_id = report_id;
    delete from public.community_warning_likes where warning_id = report_id;
    delete from public.community_trigger_warnings where id = report_id;
    return true;
end;
$$;

revoke all on function public.community_owns_warning(uuid) from public, anon;
revoke all on function public.community_delete_own_warning(uuid) from public, anon;
grant execute on function public.community_owns_warning(uuid) to authenticated;
grant execute on function public.community_delete_own_warning(uuid) to authenticated;
notify pgrst, 'reload schema';

commit;
