create table accounts (
  id uuid primary key,
  email varchar(254) not null unique,
  password_hash varchar(60) not null
);

alter table orders add column owner_id uuid references accounts (id);

create index orders_owner_history_idx on orders (owner_id, created_at desc, id desc)
  where owner_id is not null;
