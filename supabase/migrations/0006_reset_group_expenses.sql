-- =====================================================================
-- Capricho · Gastos compartidos: limpiar los gastos de un grupo
--
-- Para grupos que se usan una y otra vez (la salida de pesca, el súper del mes con la pareja):
-- una vez hechas las cuentas, quien creó el grupo lo "limpia" y el grupo queda vacío, con los
-- mismos integrantes y las mismas metas.
--
-- Los gastos no se borran: se marcan como archivados (archived_at). Así dejan de contar en el
-- grupo (saldos, lista, gráfico), pero la parte de cada uno sigue apareciendo en sus gastos
-- personales, que son plata que de verdad gastó.
--
-- Se ejecuta una sola vez en el SQL Editor de Supabase, después de 0005.
-- =====================================================================

alter table public.shared_expenses add column if not exists archived_at timestamptz;

-- Limpia los gastos del grupo (incluidos los pagos para saldar). Solo quien creó el grupo.
create or replace function public.reset_group_expenses(p_group_id uuid)
returns void
language plpgsql security definer set search_path = ''
as $$
declare
  uid uuid := auth.uid();
begin
  if uid is null then raise exception 'not_authenticated'; end if;
  if not exists (select 1 from public.shared_groups g where g.id = p_group_id and g.created_by = uid) then
    raise exception 'not_group_creator';
  end if;

  update public.shared_expenses
     set archived_at = now()
   where group_id = p_group_id and archived_at is null;
end;
$$;

-- Quien se suma entra en el reparto de los gastos del grupo, pero no en los ya archivados
-- (esas cuentas ya se cerraron)
create or replace function public.include_member_in_group_expenses(p_group_id uuid, p_user_id uuid)
returns void
language sql security definer set search_path = ''
as $$
  update public.shared_expenses
     set split_among = split_among || p_user_id
   where group_id = p_group_id
     and archived_at is null
     and not is_settlement
     and not (p_user_id = any(split_among));
$$;

revoke execute on function public.reset_group_expenses(uuid) from public, anon;
grant execute on function public.reset_group_expenses(uuid) to authenticated;
revoke execute on function public.include_member_in_group_expenses(uuid, uuid) from public, anon, authenticated;
