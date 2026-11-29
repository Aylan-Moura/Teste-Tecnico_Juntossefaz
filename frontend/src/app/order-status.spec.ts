import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { OrderStatus } from './order-status';

const pending = {
  id: 'pedido-teste',
  status: 'PENDING',
  pixCode: 'PIX-TESTE',
  simulationEnabled: true,
};
const path = '/api/orders/pedido-teste';

describe('Status do pedido', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    vi.useRealTimers();
  });

  function open(simulationEnabled = true) {
    const fixture = TestBed.createComponent(OrderStatus);
    fixture.componentRef.setInput('initialOrder', { ...pending, simulationEnabled });
    fixture.componentRef.setInput('checkoutKey', 'chave-original');
    fixture.detectChanges();
    return fixture;
  }

  it('consulta com a chave original, sem sobreposição, e para após o status final', () => {
    const fixture = open(false);
    expect(fixture.nativeElement.textContent).toContain('Aguardando pagamento');
    expect(fixture.nativeElement.textContent).not.toContain('Simular aprovação');

    vi.advanceTimersByTime(3000);
    const request = http.expectOne({ method: 'GET', url: path });
    expect(request.request.headers.get('Idempotency-Key')).toBe('chave-original');
    vi.advanceTimersByTime(6000);
    http.expectNone(path);

    request.flush({ ...pending, status: 'EXPIRED', simulationEnabled: false });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Pagamento expirado');
    vi.advanceTimersByTime(9000);
    http.expectNone(path);
  });

  it('mantém o último status diante de erro temporário e cancela a consulta ao sair', () => {
    const fixture = open();
    vi.advanceTimersByTime(3000);
    http.expectOne(path).error(new ProgressEvent('error'));
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Aguardando pagamento');
    expect(fixture.nativeElement.textContent).toContain('Não foi possível atualizar o status');
    vi.advanceTimersByTime(3000);
    const retry = http.expectOne(path);
    fixture.destroy();
    expect(retry.cancelled).toBe(true);
    vi.advanceTimersByTime(9000);
    http.expectNone(path);
  });

  it('envia a simulação com a chave original e atualiza o status', () => {
    const fixture = open();
    const page: HTMLElement = fixture.nativeElement;
    const approve = [...page.querySelectorAll('button')].find(
      (button) => button.textContent?.trim() === 'Simular aprovação',
    );
    expect(approve).toBeDefined();
    approve?.click();
    fixture.detectChanges();
    expect(approve?.matches(':disabled')).toBe(true);
    const request = http.expectOne({ method: 'POST', url: path + '/simulate' });
    expect(request.request.body).toEqual({ action: 'approve' });
    expect(request.request.headers.get('Idempotency-Key')).toBe('chave-original');
    vi.advanceTimersByTime(9000);
    http.expectNone(path);
    request.flush({ ...pending, status: 'PAID' });
    fixture.detectChanges();
    expect(page.textContent).toContain('Pagamento aprovado');
    expect(page.textContent).not.toContain('Simular aprovação');
  });
});
