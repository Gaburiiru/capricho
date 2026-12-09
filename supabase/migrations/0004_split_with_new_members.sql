-- =====================================================================
-- Capricho · Gastos compartidos: quien se suma también entra en los gastos anteriores
--
-- Antes, cada gasto se repartía solo entre quienes estaban en el grupo al cargarlo:
-- si alguien creaba el grupo, cargaba gastos y recién después invitaba, esos gastos
-- quedaban a cargo de una sola persona y nadie debía nada.
--
-- Ahora, al sumarse alguien (o volver después de haber salido), se lo agrega al reparto de
-- todos los gastos del grupo en los que no estaba. Los pagos para saldar (is_settlement) no
-- se tocan: son de una persona a otra. Quien sale del grupo sigue en los gastos viejos, así
-- su deuda no desaparece.
--
-- Se ejecuta una sola vez en el SQL Editor de Supabase, después de 0003.
-- =====================================================================

-- Agrega a p_user al final del reparto de los gastos del grupo donde no estaba.
-- Al final, para no cambiar quién se queda con los centavos que sobran en los gastos viejos.
create or replace function public.include_member_in_group_expenses(p_group_id uuid, p_user_id uuid)
returns void
language sql security definer set search_path = ''
as $$
  update public.shared_expenses
     set split_among = split_among || p_user_id
   where group_id = p_group_id
     and not is_settlement
     and not (p_user_id = any(split_among));
$$;

-- Unirse con un código: igual que en 0003, y además entra en los gastos que ya estaban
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

  perform public.include_member_in_group_expenses(gid, uid);

  return gid;
end;
$$;

-- Arreglo único para los grupos que ya existen: cada miembro activo entra en los gastos
-- del grupo donde no estaba, en el orden en que se sumaron
update public.shared_expenses e
   set split_among = e.split_among || array(
         select m.user_id
           from public.group_members m
          where m.group_id = e.group_id
            and m.left_at is null
            and not (m.user_id = any(e.split_among))
          order by m.joined_at
       )
 where not e.is_settlement
   and exists (
         select 1 from public.group_members m
          where m.group_id = e.group_id
            and m.left_at is null
            and not (m.user_id = any(e.split_among))
       );

-- La función auxiliar solo la usa join_shared_group: nadie la llama desde la app
revoke execute on function public.include_member_in_group_expenses(uuid, uuid) from public, anon, authenticated;
revoke execute on function public.join_shared_group(text) from public, anon;
grant execute on function public.join_shared_group(text) to authenticated;
