-- =====================================================================
-- Capricho · Migración 0003: grupos compartidos (gastos y metas en grupo)
-- Pegar completo en Supabase → SQL Editor → Run
-- Guardar en: supabase/migrations/0003_shared_groups.sql
--
-- Modelo:
--   shared_groups              un grupo (pareja, viaje, depto) con su código de invitación
--   group_members              quién está en cada grupo (al salir no se borra: queda left_at,
--                              así los gastos viejos siguen mostrando su nombre)
--   shared_expenses            gastos del grupo; split_among = entre quiénes se reparte.
--                              Un "saldo" (A le paga a B) es una fila con is_settlement = true
--                              y split_among = [B]: así las cuentas salen de la misma suma.
--   shared_goals               metas de ahorro del grupo
--   shared_goal_contributions  aportes de cada miembro a una meta
--
-- Las altas de grupo, unirse y salir pasan por funciones (RPC): ningún cliente puede
-- insertarse a mano en un grupo ajeno.
-- =====================================================================

-- ---------- TABLAS ----------

create table if not exists public.shared_groups (
  id          uuid primary key default gen_random_uuid(),
  name        text not null check (char_length(name) between 1 and 40),
  created_by  uuid references auth.users(id) on delete set null,
  invite_code text not null unique,
  created_at  timestamptz not null default now()
);

create table if not exists public.group_members (
  group_id     uuid not null references public.shared_groups(id) on delete cascade,
  user_id      uuid not null references auth.users(id) on delete cascade,
  display_name text not null,
  joined_at    timestamptz not null default now(),
  left_at      timestamptz,
  primary key (group_id, user_id)
);

create table if not exists public.shared_expenses (
  id            uuid primary key default gen_random_uuid(),
  group_id      uuid not null references public.shared_groups(id) on delete cascade,
  paid_by       uuid not null default auth.uid() references auth.users(id) on delete cascade,
  title         text check (title is null or char_length(title) between 1 and 40),
  amount        numeric(14,2) not null check (amount > 0 and amount <= 1000000000),
  split_among   uuid[] not null,
  is_settlement boolean not null default false,
  spent_at      date not null default current_date,
  created_at    timestamptz not null default now(),
  check (cardinality(split_among) >= 1)
);

create table if not exists public.shared_goals (
  id            uuid primary key default gen_random_uuid(),
  group_id      uuid not null references public.shared_groups(id) on delete cascade,
  title         text not null check (char_length(title) between 1 and 30),
  target_amount numeric(14,2) not null check (target_amount > 0 and target_amount <= 1000000000),
  created_by    uuid default auth.uid() references auth.users(id) on delete set null,
  created_at    timestamptz not null default now()
);

create table if not exists public.shared_goal_contributions (
  id         uuid primary key default gen_random_uuid(),
  goal_id    uuid not null references public.shared_goals(id) on delete cascade,
  user_id    uuid not null default auth.uid() references auth.users(id) on delete cascade,
  amount     numeric(14,2) not null check (amount > 0 and amount <= 1000000000),
  created_at timestamptz not null default now()
);

-- ---------- ÍNDICES ----------

create index if not exists group_members_user_idx         on public.group_members (user_id);
create index if not exists shared_expenses_group_idx      on public.shared_expenses (group_id, spent_at desc);
create index if not exists shared_goals_group_idx         on public.shared_goals (group_id);
create index if not exists shared_contributions_goal_idx  on public.shared_goal_contributions (goal_id);

-- ---------- FUNCIONES AUXILIARES ----------

-- ¿El usuario actual es miembro activo del grupo? security definer: lee group_members sin pasar
-- por su propia política (si no, la política se llamaría a sí misma).
create or replace function public.is_group_member(gid uuid)
returns boolean
language sql stable security definer set search_path = ''
as $$
  select exists (
    select 1 from public.group_members m
    where m.group_id = gid and m.user_id = auth.uid() and m.left_at is null
  );
$$;

-- Código de invitación de 6 caracteres, sin letras que se confunden (sin I, O, 0, 1)
create or replace function public.generate_invite_code()
returns text
language plpgsql volatile set search_path = ''
as $$
declare
  alphabet constant text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  code text;
begin
  loop
    code := '';
    for i in 1..6 loop
      code := code || substr(alphabet, 1 + floor(random() * length(alphabet))::int, 1);
    end loop;
    exit when not exists (select 1 from public.shared_groups g where g.invite_code = code);
  end loop;
  return code;
end;
$$;

-- Nombre con el que el usuario actual aparece en los grupos (apodo si tiene)
create or replace function public.current_member_name()
returns text
language sql stable security definer set search_path = ''
as $$
  select coalesce(nullif(trim(p.nickname), ''), p.display_name, 'Sin nombre')
  from public.profiles p where p.id = auth.uid();
$$;

-- ---------- RPC: CREAR, VER INVITACIÓN, UNIRSE, SALIR ----------

create or replace function public.create_shared_group(p_name text)
returns uuid
language plpgsql security definer set search_path = ''
as $$
declare
  uid uuid := auth.uid();
  gid uuid;
begin
  if uid is null then raise exception 'not_authenticated'; end if;
  if char_length(trim(coalesce(p_name, ''))) not between 1 and 40 then
    raise exception 'invalid_name';
  end if;

  insert into public.shared_groups (name, created_by, invite_code)
  values (trim(p_name), uid, public.generate_invite_code())
  returning id into gid;

  insert into public.group_members (group_id, user_id, display_name)
  values (gid, uid, coalesce(public.current_member_name(), 'Sin nombre'));

  return gid;
end;
$$;

-- Antes de unirse se muestra a qué grupo te invitaron. Devuelve 0 filas si el código no existe.
create or replace function public.preview_invite(p_code text)
returns table (group_id uuid, name text, member_count int, already_member boolean)
language sql stable security definer set search_path = ''
as $$
  select g.id,
         g.name,
         (select count(*)::int from public.group_members m
           where m.group_id = g.id and m.left_at is null),
         exists (select 1 from public.group_members m
                  where m.group_id = g.id and m.user_id = auth.uid() and m.left_at is null)
  from public.shared_groups g
  where auth.uid() is not null
    and g.invite_code = upper(trim(p_code));
$$;

create or replace function public.join_shared_group(p_code text)
returns uuid
language plpgsql security definer set search_path = ''
as $$
declare
  uid uuid := auth.uid();
  gid uuid;
  active_count int;
begin
  if uid is null then raise exception 'not_authenticated'; end if;

  select g.id into gid from public.shared_groups g where g.invite_code = upper(trim(p_code));
  if gid is null then raise exception 'invite_not_found'; end if;

  select count(*) into active_count from public.group_members m
   where m.group_id = gid and m.left_at is null and m.user_id <> uid;
  if active_count >= 20 then raise exception 'group_full'; end if;

  -- Si ya había estado y se fue, vuelve (conserva sus gastos viejos)
  insert into public.group_members (group_id, user_id, display_name)
  values (gid, uid, coalesce(public.current_member_name(), 'Sin nombre'))
  on conflict (group_id, user_id)
  do update set left_at = null, display_name = excluded.display_name;

  return gid;
end;
$$;

-- Salir de un grupo. Si no queda nadie, el grupo se borra con todo lo suyo.
create or replace function public.leave_shared_group(p_group_id uuid)
returns void
language plpgsql security definer set search_path = ''
as $$
declare
  uid uuid := auth.uid();
begin
  if uid is null then raise exception 'not_authenticated'; end if;

  update public.group_members set left_at = now()
   where group_id = p_group_id and user_id = uid and left_at is null;

  if not exists (select 1 from public.group_members m
                  where m.group_id = p_group_id and m.left_at is null) then
    delete from public.shared_groups where id = p_group_id;
  end if;
end;
$$;

-- ---------- TRIGGERS ----------

-- Gastos: si no se indica entre quiénes se reparte, es entre los miembros activos de ese momento
-- (así las cuentas viejas no cambian cuando alguien entra o sale). Además valida que quien paga
-- y los que reparten sean miembros activos.
create or replace function public.shared_expenses_before_insert()
returns trigger
language plpgsql security definer set search_path = ''
as $$
begin
  if new.split_among is null or cardinality(new.split_among) = 0 then
    select array_agg(m.user_id order by m.joined_at) into new.split_among
      from public.group_members m
     where m.group_id = new.group_id and m.left_at is null;
  end if;

  if exists (
    select 1 from unnest(new.split_among || new.paid_by) as u(id)
     where not exists (select 1 from public.group_members m
                        where m.group_id = new.group_id and m.user_id = u.id and m.left_at is null)
  ) then
    raise exception 'not_a_member';
  end if;

  return new;
end;
$$;

drop trigger if exists shared_expenses_before_insert on public.shared_expenses;
create trigger shared_expenses_before_insert
  before insert on public.shared_expenses
  for each row execute function public.shared_expenses_before_insert();

-- Si el usuario cambia su nombre o apodo, se actualiza en sus grupos
create or replace function public.sync_member_name()
returns trigger
language plpgsql security definer set search_path = ''
as $$
begin
  update public.group_members
     set display_name = coalesce(nullif(trim(new.nickname), ''), new.display_name)
   where user_id = new.id;
  return new;
end;
$$;

drop trigger if exists profiles_sync_member_name on public.profiles;
create trigger profiles_sync_member_name
  after update of display_name, nickname on public.profiles
  for each row execute function public.sync_member_name();

-- ---------- ROW LEVEL SECURITY ----------

alter table public.shared_groups             enable row level security;
alter table public.group_members             enable row level security;
alter table public.shared_expenses           enable row level security;
alter table public.shared_goals              enable row level security;
alter table public.shared_goal_contributions enable row level security;

-- Grupos: los ven y renombran sus miembros activos (crear y borrar, solo por RPC)
drop policy if exists "shared_groups_select" on public.shared_groups;
create policy "shared_groups_select" on public.shared_groups
  for select to authenticated using (public.is_group_member(id));
drop policy if exists "shared_groups_update" on public.shared_groups;
create policy "shared_groups_update" on public.shared_groups
  for update to authenticated
  using (public.is_group_member(id)) with check (public.is_group_member(id));

-- Miembros: se ven entre sí (altas y bajas, solo por RPC)
drop policy if exists "group_members_select" on public.group_members;
create policy "group_members_select" on public.group_members
  for select to authenticated using (public.is_group_member(group_id));

-- Gastos: todo el grupo los ve; cada uno carga y borra solo los que pagó
drop policy if exists "shared_expenses_select" on public.shared_expenses;
create policy "shared_expenses_select" on public.shared_expenses
  for select to authenticated using (public.is_group_member(group_id));
drop policy if exists "shared_expenses_insert" on public.shared_expenses;
create policy "shared_expenses_insert" on public.shared_expenses
  for insert to authenticated
  with check (public.is_group_member(group_id) and paid_by = (select auth.uid()));
drop policy if exists "shared_expenses_delete" on public.shared_expenses;
create policy "shared_expenses_delete" on public.shared_expenses
  for delete to authenticated
  using (public.is_group_member(group_id) and paid_by = (select auth.uid()));

-- Metas: todo el grupo las ve y crea; las borra quien la creó
drop policy if exists "shared_goals_select" on public.shared_goals;
create policy "shared_goals_select" on public.shared_goals
  for select to authenticated using (public.is_group_member(group_id));
drop policy if exists "shared_goals_insert" on public.shared_goals;
create policy "shared_goals_insert" on public.shared_goals
  for insert to authenticated
  with check (public.is_group_member(group_id) and created_by = (select auth.uid()));
drop policy if exists "shared_goals_delete" on public.shared_goals;
create policy "shared_goals_delete" on public.shared_goals
  for delete to authenticated
  using (public.is_group_member(group_id) and created_by = (select auth.uid()));

-- Aportes: todo el grupo los ve; cada uno carga y borra los suyos
drop policy if exists "shared_contributions_select" on public.shared_goal_contributions;
create policy "shared_contributions_select" on public.shared_goal_contributions
  for select to authenticated
  using (exists (select 1 from public.shared_goals g
                  where g.id = goal_id and public.is_group_member(g.group_id)));
drop policy if exists "shared_contributions_insert" on public.shared_goal_contributions;
create policy "shared_contributions_insert" on public.shared_goal_contributions
  for insert to authenticated
  with check (user_id = (select auth.uid())
              and exists (select 1 from public.shared_goals g
                           where g.id = goal_id and public.is_group_member(g.group_id)));
drop policy if exists "shared_contributions_delete" on public.shared_goal_contributions;
create policy "shared_contributions_delete" on public.shared_goal_contributions
  for delete to authenticated
  using (user_id = (select auth.uid())
         and exists (select 1 from public.shared_goals g
                      where g.id = goal_id and public.is_group_member(g.group_id)));

-- ---------- PERMISOS (Data API) ----------
-- Explícitos: los proyectos nuevos de Supabase ya no los dan solos a las tablas nuevas, y en los
-- viejos se dan de más (todo a todos). Se quita todo y se da solo lo que la app usa.

revoke all on public.shared_groups, public.group_members, public.shared_expenses,
              public.shared_goals, public.shared_goal_contributions from anon, authenticated;

grant select on public.shared_groups to authenticated;
grant update (name) on public.shared_groups to authenticated;   -- el código no se puede cambiar
grant select on public.group_members to authenticated;
grant select, insert, delete on public.shared_expenses to authenticated;
grant select, insert, delete on public.shared_goals to authenticated;
grant select, insert, delete on public.shared_goal_contributions to authenticated;

-- Las funciones security definer solo las llama un usuario con sesión
revoke execute on function public.is_group_member(uuid)           from public, anon;
revoke execute on function public.generate_invite_code()          from public, anon;
revoke execute on function public.current_member_name()           from public, anon;
revoke execute on function public.create_shared_group(text)       from public, anon;
revoke execute on function public.preview_invite(text)            from public, anon;
revoke execute on function public.join_shared_group(text)         from public, anon;
revoke execute on function public.leave_shared_group(uuid)        from public, anon;
revoke execute on function public.shared_expenses_before_insert() from public, anon;
revoke execute on function public.sync_member_name()              from public, anon;

grant execute on function public.is_group_member(uuid)     to authenticated;
grant execute on function public.create_shared_group(text) to authenticated;
grant execute on function public.preview_invite(text)      to authenticated;
grant execute on function public.join_shared_group(text)   to authenticated;
grant execute on function public.leave_shared_group(uuid)  to authenticated;
