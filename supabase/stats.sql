-- Statistika serveryje (2.5).
--
-- Paleisk Supabase → SQL Editor → Run, kad statistika būtų skaičiuojama
-- duomenų bazėje, o ne telefone. Kol šis failas nepaleistas, programa
-- skaičiuoja pati telefone ir viskas veikia kaip anksčiau.

-- Vidurkiai pagal klases per pasirinktą laikotarpį.
create or replace view public.class_averages as
select
    c.id as class_id,
    c.name as class_name,
    count(r.id) as rating_count,
    round(avg(r.score)::numeric, 2) as average
from public.classes c
join public.ratings r on r.class_id = c.id
group by c.id, c.name;

-- Savaičių vidurkiai diagramai. RLS galioja ir rodiniui, nes jis
-- ne `security definer`.
create or replace function public.class_trends(p_weeks int default 4)
returns table (
    class_id uuid,
    class_name text,
    week_start date,
    average numeric,
    rating_count bigint
)
language sql
stable
as $$
    with bounds as (
        select date_trunc('week', current_date)::date as this_week,
               greatest(1, least(coalesce(p_weeks, 4), 12)) as weeks
    )
    select
        c.id,
        c.name,
        (date_trunc('week', r.rated_on)::date) as week_start,
        round(avg(r.score)::numeric, 2) as average,
        count(*) as rating_count
    from public.ratings r
    join public.classes c on c.id = r.class_id
    cross join bounds b
    where r.rated_on >= b.this_week - ((b.weeks - 1) * 7)
      and r.rated_on <= current_date
    group by c.id, c.name, 3
    order by c.name, 3;
$$;

grant execute on function public.class_trends(int) to authenticated;
grant select on public.class_averages to authenticated;
