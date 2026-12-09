-- =====================================================================
-- Capricho · Gastos compartidos: porcentaje de cada integrante
--
-- Por defecto los gastos se reparten en partes iguales (2 personas = 50/50, 3 = 33/33/33).
-- Quien creó el grupo puede asignar un porcentaje a cada integrante (por ejemplo 70/30, si
-- una persona gana más que la otra). El porcentaje se aplica a todos los gastos del grupo;
-- los pagos para saldar no cambian (son de una persona a otra).
--
-- share_percent null en los integrantes = partes iguales. Para que haya porcentajes,
-- todos los integrantes activos tienen que tener uno y tienen que sumar 100.
-- Si alguien se suma o sale del grupo, se vuelve a partes iguales (los porcentajes ya no
-- cierran) y quien lo creó los puede volver a asignar.
--
-- Se ejecuta una sola vez en el SQL Editor de Supabase, después de 0004.
-- =====================================================================

alter table public.group_members
  add column if not exists share_percent smallint check (share_percent is null or share_percent between 0 and 100);

-- Guarda los porcentajes del grupo. Solo lo puede hacer quien lo creó.
-- p_shares: {"<user_id>": 70, "<user_id>": 30}. null o {} = volver a partes iguales.
create or replace function public.set_group_shares(p_group_id uuid, p_shares jsonb)
returns void
language plpgsql security definer set search_path = ''
as $$
declare
  uid uuid := auth.uid();
  total int;
  missing int;
  extra int;
begin
  if uid is null then raise exception 'not_authenticated'; end if;
  if not exists (select 1 from public.shared_groups g where g.id = p_group_id and g.created_by = uid) then
    raise exception 'not_group_creator';
  end if;

  if p_shares is null or p_shares = '{}'::jsonb then
    update public.group_members set share_percent = null where group_id = p_group_id;
    return;
  end if;

  -- Tiene que haber un porcentaje para cada integrante activo, y nada más
  select count(*) into missing from public.group_members m
   where m.group_id = p_group_id and m.left_at is null and not (p_shares ? m.user_id::text);
  select count(*) into extra from jsonb_object_keys(p_shares) k
   where not exists (select 1 from public.group_members m
                      where m.group_id = p_group_id and m.left_at is null and m.user_id::text = k);
  if missing > 0 or extra > 0 then raise exception 'shares_members_mismatch'; end if;

  select coalesce(sum((value)::int), 0) into total from jsonb_each_text(p_shares);
  if total <> 100 then raise exception 'shares_must_sum_100'; end if;
  if exists (select 1 from jsonb_each_text(p_shares) where (value)::int not between 0 and 100) then
    raise exception 'shares_out_of_range';
  end if;

  update public.group_members m
     set share_percent = (p_shares ->> m.user_id::text)::smallint
   where m.group_id = p_group_id and m.left_at is null;
  update public.group_members m
     set share_percent = null
   where m.group_id = p_group_id and m.left_at is not null;
end;
$$;

-- Unirse: como en 0004 y, si la persona es nueva en el grupo, vuelve a partes iguales
create or replace function public.join_shared_group(p_code text)
returns uuid
language plpgsql security definer set search_path = ''
as $$
declare
  uid uuid := auth.uid();
  gid uuid;
  active_count int;
  was_active boolean;
begin
  if uid is null then raise exception 'not_authenticated'; end if;

  select g.id into gid from public.shared_groups g where g.invite_code = upper(trim(p_code));
  if gid is null then raise exception 'invite_not_found'; end if;

  select count(*) into active_count from public.group_members m
   where m.group_id = gid and m.left_at is null and m.user_id <> uid;
  if active_count >= 20 then raise exception 'group_full'; end if;

  select exists (select 1 from public.group_members m
                  where m.group_id = gid and m.user_id = uid and m.left_at is null) into was_active;

  -- Si ya había estado y se fue, vuelve (conserva sus gastos viejos)
  insert into public.group_members (group_id, user_id, display_name)
  values (gid, uid, coalesce(public.current_member_name(), 'Sin nombre'))
  on conflict (group_id, user_id)
  do update set left_at = null, display_name = excluded.display_name;

  perform public.include_member_in_group_expenses(gid, uid);

  -- Con una persona más los porcentajes ya no suman 100: partes iguales hasta que se reasignen
  if not was_active then
    update public.group_members set share_percent = null where group_id = gid;
  end if;

  return gid;
end;
$$;

-- Salir: como en 0003 y vuelve a partes iguales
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

  update public.group_members set share_percent = null where group_id = p_group_id;

  if not exists (select 1 from public.group_members m
                  where m.group_id = p_group_id and m.left_at is null) then
    delete from public.shared_groups where id = p_group_id;
  end if;
end;
$$;

revoke execute on function public.set_group_shares(uuid, jsonb) from public, anon;
grant execute on function public.set_group_shares(uuid, jsonb) to authenticated;
revoke execute on function public.join_shared_group(text) from public, anon;
grant execute on function public.join_shared_group(text) to authenticated;
revoke execute on function public.leave_shared_group(uuid) from public, anon;
grant execute on function public.leave_shared_group(uuid) to authenticated;
