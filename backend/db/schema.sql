-- Ejecutar en Supabase: SQL Editor > New query > pegar y Run.

create extension if not exists pgcrypto;

create table if not exists usuarios (
  id uuid primary key default gen_random_uuid(),
  nombre text not null,
  email text not null unique,
  password_hash text not null,
  created_at timestamptz not null default now()
);

create table if not exists devices (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references usuarios(id) on delete cascade,
  nombre text not null,
  ubicacion text,
  umbral_humedad int not null default 30 check (umbral_humedad between 0 and 100),
  riego_auto boolean not null default true,
  online boolean not null default false,
  bomba_encendida boolean not null default false,
  last_seen timestamptz,
  created_at timestamptz not null default now()
);

create table if not exists mediciones (
  id bigint generated always as identity primary key,
  device_id uuid not null references devices(id) on delete cascade,
  humedad numeric(5,2) not null,
  created_at timestamptz not null default now()
);
create index if not exists idx_mediciones_device_fecha on mediciones(device_id, created_at desc);

create table if not exists alertas (
  id bigint generated always as identity primary key,
  user_id uuid not null references usuarios(id) on delete cascade,
  device_id uuid not null references devices(id) on delete cascade,
  tipo text not null,
  mensaje text not null,
  valor numeric(5,2),
  leida boolean not null default false,
  created_at timestamptz not null default now()
);
create index if not exists idx_alertas_user_fecha on alertas(user_id, created_at desc);

-- RLS activado sin politicas: la anon key no puede leer nada.
-- El backend usa la service_role key, que ignora RLS.
alter table usuarios enable row level security;
alter table devices enable row level security;
alter table mediciones enable row level security;
alter table alertas enable row level security;	
