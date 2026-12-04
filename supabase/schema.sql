create table if not exists public.clean_walk_posts (
    id uuid primary key,
    title text not null,
    description text not null,
    location_name text not null,
    latitude double precision,
    longitude double precision,
    event_date text not null,
    organizer_id uuid not null references auth.users(id) on delete cascade,
    organizer_name text not null,
    image_path text,
    created_at bigint not null
);

create table if not exists public.clean_walk_participants (
    post_id uuid not null references public.clean_walk_posts(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    primary key (post_id, user_id)
);

alter table public.clean_walk_posts enable row level security;
alter table public.clean_walk_participants enable row level security;

create policy "Authenticated users can read clean walks"
    on public.clean_walk_posts for select
    to authenticated
    using (true);

create policy "Organizers can create their clean walks"
    on public.clean_walk_posts for insert
    to authenticated
    with check (auth.uid() = organizer_id);

create policy "Organizers can update their clean walks"
    on public.clean_walk_posts for update
    to authenticated
    using (auth.uid() = organizer_id)
    with check (auth.uid() = organizer_id);

create policy "Organizers can delete their clean walks"
    on public.clean_walk_posts for delete
    to authenticated
    using (auth.uid() = organizer_id);

create policy "Authenticated users can read participants"
    on public.clean_walk_participants for select
    to authenticated
    using (true);

create policy "Users can join clean walks"
    on public.clean_walk_participants for insert
    to authenticated
    with check (auth.uid() = user_id);

create policy "Users can leave clean walks"
    on public.clean_walk_participants for delete
    to authenticated
    using (auth.uid() = user_id);

insert into storage.buckets (id, name, public)
values ('clean-walk-evidence', 'clean-walk-evidence', true)
on conflict (id) do nothing;

create policy "Public can view clean walk evidence"
    on storage.objects for select
    to public
    using (bucket_id = 'clean-walk-evidence');

create policy "Users can upload their own clean walk evidence"
    on storage.objects for insert
    to authenticated
    with check (
        bucket_id = 'clean-walk-evidence'
        and (storage.foldername(name))[1] = auth.uid()::text
    );

create policy "Users can update their own clean walk evidence"
    on storage.objects for update
    to authenticated
    using (
        bucket_id = 'clean-walk-evidence'
        and (storage.foldername(name))[1] = auth.uid()::text
    )
    with check (
        bucket_id = 'clean-walk-evidence'
        and (storage.foldername(name))[1] = auth.uid()::text
    );

create policy "Users can delete their own clean walk evidence"
    on storage.objects for delete
    to authenticated
    using (
        bucket_id = 'clean-walk-evidence'
        and (storage.foldername(name))[1] = auth.uid()::text
    );
