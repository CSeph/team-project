begin;

create table if not exists public.community_warning_reviews (
    warning_id uuid not null references public.community_trigger_warnings(id),
    reviewer_id uuid not null default auth.uid() references auth.users(id),
    start_review text check (start_review in ('GOOD', 'TOO_EARLY', 'TOO_LATE')),
    end_review text check (end_review in ('GOOD', 'TOO_EARLY', 'TOO_LATE')),
    description_review text check (description_review in ('ACCURATE', 'INACCURATE')),
    severity_review text check (severity_review in ('ACCURATE', 'INACCURATE')),
    created_at timestamptz not null default now(),
    primary key (warning_id, reviewer_id),
    check (num_nonnulls(start_review, end_review, description_review, severity_review) > 0)
);

alter table public.community_warning_reviews enable row level security;

revoke all on public.community_warning_reviews from public, anon, authenticated;
grant insert (warning_id, start_review, end_review, description_review, severity_review)
    on public.community_warning_reviews to authenticated;

drop policy if exists community_warning_reviews_insert_own on public.community_warning_reviews;
create policy community_warning_reviews_insert_own on public.community_warning_reviews
    for insert to authenticated with check (reviewer_id = (select auth.uid()));

notify pgrst, 'reload schema';

commit;
