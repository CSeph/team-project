begin;

alter table public.community_trigger_warnings
    add column if not exists is_anonymous boolean not null default false;
grant insert (is_anonymous) on public.community_trigger_warnings to authenticated;

-- Older clients can read named reports. The display view masks identities on anonymous reports.
drop policy if exists community_warnings_hide_anonymous_author on public.community_trigger_warnings;
create policy community_warnings_hide_anonymous_author on public.community_trigger_warnings
    as restrictive for select to authenticated using (not is_anonymous);

create table if not exists public.community_warning_likes (
    warning_id uuid not null references public.community_trigger_warnings(id),
    liker_id uuid not null default auth.uid() references auth.users(id),
    primary key (warning_id, liker_id)
);
alter table public.community_warning_likes enable row level security;
revoke all on public.community_warning_likes from public, anon, authenticated;
grant insert (warning_id) on public.community_warning_likes to authenticated;
drop policy if exists community_warning_likes_insert_own on public.community_warning_likes;
create policy community_warning_likes_insert_own on public.community_warning_likes
    for insert to authenticated with check (liker_id = (select auth.uid()));

create or replace function public.community_author_name(report public.community_trigger_warnings)
returns text language sql stable security definer set search_path = ''
as $$
    select profile.username
    from public.community_trigger_warnings as warning
    join public.profiles as profile on profile.id = warning.author_id
    where warning.id = report.id and not warning.is_anonymous and (select auth.uid()) is not null;
$$;

create or replace view public.community_warning_display with (security_barrier = true) as
select w.id, w.media_id, case when not w.is_anonymous then w.author_id end as author_id,
       w.description, w.severity, w.start_seconds, w.end_seconds, w.contains_spoilers,
       w.created_at, w.is_anonymous,
       case when not w.is_anonymous then p.username end as community_author_name,
       jsonb_build_object('name', c.name, 'display_name', c.display_name, 'description', c.description)
           as community_trigger_categories,
       case when not w.is_anonymous then (
           select count(distinct reviewed.media_id)::integer
           from public.community_warning_reviews r
           join public.community_trigger_warnings reviewed on reviewed.id = r.warning_id
           where r.reviewer_id = w.author_id
       ) end as movies_reviewed,
       case when not w.is_anonymous then (
           select count(*)::integer
           from public.community_warning_likes l
           join public.community_trigger_warnings liked on liked.id = l.warning_id
           where liked.author_id = w.author_id and not liked.is_anonymous
       ) end as likes_received
from public.community_trigger_warnings w
join public.community_trigger_categories c on c.name = w.category_name
left join public.profiles p on p.id = w.author_id
where (select auth.uid()) is not null;

revoke all on public.community_warning_display from public, anon, authenticated;
grant select on public.community_warning_display to authenticated;
notify pgrst, 'reload schema';

commit;
