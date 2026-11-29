alter table payments
  add column checkout_fingerprint varchar(64),
  add column gateway_failure varchar(32),
  add constraint payments_gateway_outcome_check
    check (gateway_failure is null or gateway_payment_id is null);
