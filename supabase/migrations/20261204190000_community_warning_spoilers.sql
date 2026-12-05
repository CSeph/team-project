-- Existing reports default to showing their descriptions.
alter table public.community_trigger_warnings
    add column if not exists contains_spoilers boolean not null default false;

-- The Community table grants insert access by column.
grant insert (contains_spoilers)
    on public.community_trigger_warnings to authenticated;
