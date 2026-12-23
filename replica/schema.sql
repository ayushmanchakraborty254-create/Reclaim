-- ReClaim Canonical Schema (Postgres / Supabase)
-- Mirror 1:1 into Android Room @Entity tables for offline-first local storage.

create extension if not exists "pgcrypto";

-- 1. User profiles
create table user_profiles (
  id uuid primary key default gen_random_uuid(),
  auth_user_id uuid unique,
  display_name text not null default 'Friend',
  daily_focus_goal_minutes integer not null default 180
    check (daily_focus_goal_minutes between 15 and 960),
  streak_count integer not null default 0 check (streak_count >= 0),
  streak_state text not null default 'active'
    check (streak_state in ('active', 'frozen', 'saved', 'inactive')),
  is_pro boolean not null default false,
  onboarding_completed boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 2. Focus sessions
create table focus_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references user_profiles(id) on delete cascade,
  started_at timestamptz not null default now(),
  ended_at timestamptz,
  target_minutes integer not null check (target_minutes between 5 and 720),
  actual_minutes integer not null default 0 check (actual_minutes >= 0),
  youtube_mode text not null default 'block'
    check (youtube_mode in ('block', 'allow', 'study')),
  browser_mode text not null default 'allow'
    check (browser_mode in ('block', 'allow', 'study')),
  status text not null default 'running'
    check (status in ('running', 'completed', 'cancelled')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- Only one running session per user at a time
create unique index idx_one_running_session_per_user
  on focus_sessions (user_id)
  where status = 'running';

create index idx_focus_sessions_user_started
  on focus_sessions (user_id, started_at desc);

-- 3. Blocked apps attached to a session
create table focus_session_apps (
  id uuid primary key default gen_random_uuid(),
  session_id uuid not null references focus_sessions(id) on delete cascade,
  package_name text not null,
  app_label text not null,
  created_at timestamptz not null default now(),
  unique (session_id, package_name)
);

create index idx_focus_session_apps_session on focus_session_apps (session_id);

-- 4. Recurring focus schedules (stored as local wall-clock time + bitmask days Mon=1..Sun=64)
create table focus_schedules (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references user_profiles(id) on delete cascade,
  name text not null,
  icon_key text not null default 'sun_cloud',
  start_time_local time not null,
  end_time_local time not null,
  days_mask integer not null default 127 check (days_mask between 1 and 127),
  is_enabled boolean not null default true,
  blocked_packages jsonb not null default '[]'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index idx_focus_schedules_user on focus_schedules (user_id, is_enabled);

-- 5. Daily per-app usage limits
create table app_limit_rules (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references user_profiles(id) on delete cascade,
  package_name text not null,
  app_label text not null,
  daily_limit_minutes integer not null check (daily_limit_minutes between 5 and 720),
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (user_id, package_name)
);

create index idx_app_limit_rules_user on app_limit_rules (user_id, is_active);

-- 6. Shorts / Reels / Website block rules
create table block_rules (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references user_profiles(id) on delete cascade,
  rule_type text not null check (rule_type in ('shorts', 'reels', 'website')),
  target_pattern text not null,
  is_enabled boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (user_id, rule_type, target_pattern)
);

create index idx_block_rules_user on block_rules (user_id, rule_type);

-- 7. Strict mode anti-bypass config (one row per user)
create table strict_mode_config (
  user_id uuid primary key references user_profiles(id) on delete cascade,
  block_uninstall boolean not null default false,
  block_split_screen boolean not null default false,
  block_floating_window boolean not null default false,
  updated_at timestamptz not null default now()
);

-- 8. Focus groups (Phase 3 cloud sync)
create table focus_groups (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references user_profiles(id) on delete cascade,
  name text not null check (char_length(name) between 2 and 60),
  icon_key text not null default 'users',
  invite_code text not null unique,
  is_public boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index idx_focus_groups_public on focus_groups (is_public, created_at desc);

-- 9. Focus group memberships
create table focus_group_members (
  group_id uuid not null references focus_groups(id) on delete cascade,
  user_id uuid not null references user_profiles(id) on delete cascade,
  role text not null default 'member' check (role in ('owner', 'member')),
  joined_at timestamptz not null default now(),
  primary key (group_id, user_id)
);

create index idx_focus_group_members_user on focus_group_members (user_id);

-- Row Level Security (Supabase)
alter table user_profiles enable row level security;
alter table focus_sessions enable row level security;
alter table focus_session_apps enable row level security;
alter table focus_schedules enable row level security;
alter table app_limit_rules enable row level security;
alter table block_rules enable row level security;
alter table strict_mode_config enable row level security;
alter table focus_groups enable row level security;
alter table focus_group_members enable row level security;

create policy "own profile" on user_profiles
  for all using (auth_user_id = auth.uid())
  with check (auth_user_id = auth.uid());

create policy "own sessions" on focus_sessions
  for all using (user_id in (select id from user_profiles where auth_user_id = auth.uid()));

create policy "own session apps" on focus_session_apps
  for all using (session_id in (
    select id from focus_sessions where user_id in (select id from user_profiles where auth_user_id = auth.uid())
  ));

create policy "own schedules" on focus_schedules
  for all using (user_id in (select id from user_profiles where auth_user_id = auth.uid()));

create policy "own app limits" on app_limit_rules
  for all using (user_id in (select id from user_profiles where auth_user_id = auth.uid()));

create policy "own block rules" on block_rules
  for all using (user_id in (select id from user_profiles where auth_user_id = auth.uid()));

create policy "own strict mode" on strict_mode_config
  for all using (user_id in (select id from user_profiles where auth_user_id = auth.uid()));

create policy "read public or joined groups" on focus_groups
  for select using (
    is_public = true
    or owner_id in (select id from user_profiles where auth_user_id = auth.uid())
    or id in (select group_id from focus_group_members where user_id in (select id from user_profiles where auth_user_id = auth.uid()))
  );

create policy "members manage own membership" on focus_group_members
  for all using (user_id in (select id from user_profiles where auth_user_id = auth.uid()));
