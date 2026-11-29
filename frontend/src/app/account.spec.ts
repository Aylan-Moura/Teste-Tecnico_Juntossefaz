import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { expect, it } from 'vitest';
import { Account } from './account';

it('entra, consulta o histórico e remove os dados ao sair', () => {
  TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting()],
  });
  const http = TestBed.inject(HttpTestingController);
  const fixture = TestBed.createComponent(Account);
  fixture.detectChanges();
  http.expectOne('/api/auth/session').flush({ email: null });
  const account = fixture.componentInstance;
  account.form.setValue({ email: 'cliente@example.test', password: 'senha-de-teste' });
  account.submit();
  http.expectOne({ method: 'POST', url: '/api/auth/login' }).flush({
    email: 'cliente@example.test',
  });
  account.loadHistory(0);
  http.expectOne('/api/orders?page=0').flush({
    orders: [
      {
        id: 'pedido-1',
        productName: 'Guia digital',
        amountCents: 3990,
        currency: 'BRL',
        status: 'PAID',
        createdAt: '2026-11-29T15:00:00Z',
      },
    ],
    hasNext: false,
  });
  fixture.detectChanges();
  const page: HTMLElement = fixture.nativeElement;
  expect(page.textContent).toContain('Guia digital');
  expect(page.textContent).toContain('Pagamento aprovado');
  account.logout();
  http.expectOne({ method: 'POST', url: '/api/auth/logout' }).flush(null);
  http.expectOne('/api/auth/session').flush({ email: null });
  fixture.detectChanges();
  expect(page.textContent).not.toContain('Guia digital');
  expect(page.textContent).not.toContain('cliente@example.test');
  http.verify();
});
