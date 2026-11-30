create table order_items (
  order_id uuid not null references orders (id) on delete cascade,
  product_id bigint not null references products (id),
  product_name varchar(120) not null,
  price_cents bigint not null check (price_cents > 0),
  primary key (order_id, product_id)
);

insert into order_items (order_id, product_id, product_name, price_cents)
select o.id, o.product_id, p.name, o.amount_cents
from orders o join products p on p.id = o.product_id;
