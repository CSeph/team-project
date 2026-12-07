-- Preferences have always offered "heights", but the community category table only had the
-- broader "falling" (Falling / Heights). Add "heights" so preferences and community warnings
-- share every category name. Safe to run more than once.
begin;

insert into public.community_trigger_categories (name, display_name)
values ('heights', 'Heights')
on conflict do nothing;

notify pgrst, 'reload schema';

commit;
