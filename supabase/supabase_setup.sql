-- PV String T&C — Supabase one-time setup
-- Paste this whole file into: Supabase dashboard -> SQL Editor -> New query -> Run
-- Safe to run more than once.

-- 1) Tables -----------------------------------------------------------
create table if not exists public.pv_projects (
  user_id  uuid    not null default auth.uid() references auth.users(id) on delete cascade,
  id       text    not null,
  data     jsonb,
  updated  bigint  not null default 0,
  deleted  boolean not null default false,
  primary key (user_id, id)
);

create table if not exists public.pv_settings (
  user_id  uuid   primary key default auth.uid() references auth.users(id) on delete cascade,
  data     jsonb,
  updated  bigint not null default 0
);

-- 2) Row Level Security: each user can only see/change their own rows ----
alter table public.pv_projects enable row level security;
alter table public.pv_settings enable row level security;

drop policy if exists "own projects" on public.pv_projects;
create policy "own projects" on public.pv_projects
  for all to authenticated
  using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "own settings" on public.pv_settings;
create policy "own settings" on public.pv_settings
  for all to authenticated
  using (auth.uid() = user_id) with check (auth.uid() = user_id);


-- 2b) Table privileges (newer Supabase projects do not grant these automatically)
grant usage on schema public to anon, authenticated;
grant all on public.pv_projects to authenticated;
grant all on public.pv_settings to authenticated;
alter default privileges in schema public grant all on tables to authenticated;

-- 3) Private storage bucket for photos / drawings ------------------------
insert into storage.buckets (id, name, public)
values ('pv-files', 'pv-files', false)
on conflict (id) do nothing;

drop policy if exists "pv files select" on storage.objects;
create policy "pv files select" on storage.objects
  for select to authenticated
  using (bucket_id = 'pv-files' and (storage.foldername(name))[1] = auth.uid()::text);

drop policy if exists "pv files insert" on storage.objects;
create policy "pv files insert" on storage.objects
  for insert to authenticated
  with check (bucket_id = 'pv-files' and (storage.foldername(name))[1] = auth.uid()::text);

drop policy if exists "pv files update" on storage.objects;
create policy "pv files update" on storage.objects
  for update to authenticated
  using (bucket_id = 'pv-files' and (storage.foldername(name))[1] = auth.uid()::text);

drop policy if exists "pv files delete" on storage.objects;
create policy "pv files delete" on storage.objects
  for delete to authenticated
  using (bucket_id = 'pv-files' and (storage.foldername(name))[1] = auth.uid()::text);

-- 4) Refresh the API schema cache
notify pgrst, 'reload schema';
