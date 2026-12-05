-- Each account owns its calculated cache. The three location choices are saved together so a
-- user's profile can select a bound without replacing another user's displayed times.
create table public.media_timelines (
    media_id text not null check (length(trim(media_id)) > 0),
    owner_id uuid not null references auth.users(id) on delete cascade,
    out_of_date boolean not null default true,
    primary key (media_id, owner_id)
);

create table public.consolidated_warnings (
    id text not null check (length(trim(id)) > 0),
    media_id text not null,
    owner_id uuid not null references auth.users(id) on delete cascade,
    category_name text not null check (length(trim(category_name)) > 0),
    category_display_name text not null check (length(trim(category_display_name)) > 0),
    severity text not null check (severity in ('LOW', 'MEDIUM', 'HIGH')),
    description text not null default '',
    confidence_score integer not null check (confidence_score between 0 and 100),
    contributing_warning_ids jsonb not null default '[]'::jsonb
        check (jsonb_typeof(contributing_warning_ids) = 'array'),
    location_variants jsonb not null check (
        jsonb_typeof(location_variants) = 'object'
        and location_variants ? 'tightest'
        and location_variants ? 'widest'
        and location_variants ? 'average'
        and jsonb_typeof(location_variants -> 'tightest') = 'object'
        and jsonb_typeof(location_variants -> 'widest') = 'object'
        and jsonb_typeof(location_variants -> 'average') = 'object'
    ),
    primary key (owner_id, id),
    foreign key (media_id, owner_id)
        references public.media_timelines(media_id, owner_id) on delete cascade
);

create index consolidated_warnings_owner_media_order
    on public.consolidated_warnings(owner_id, media_id, id);

alter table public.media_timelines enable row level security;
alter table public.consolidated_warnings enable row level security;

grant select, insert, update, delete on public.media_timelines to authenticated;
grant select, insert, update, delete on public.consolidated_warnings to authenticated;

create policy media_timelines_owner
    on public.media_timelines for all to authenticated
    using ((select auth.uid()) = owner_id)
    with check ((select auth.uid()) = owner_id);

create policy consolidated_warnings_owner
    on public.consolidated_warnings for all to authenticated
    using ((select auth.uid()) = owner_id)
    with check ((select auth.uid()) = owner_id);
