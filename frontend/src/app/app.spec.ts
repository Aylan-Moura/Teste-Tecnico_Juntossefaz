import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { App } from './app';

const product = { id: 7, name: 'Guia digital', description: 'Um guia prático.', priceCents: 3990 };

describe('Checkout Pix', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  function open() {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    http.expectOne('/api/auth/session').flush({ email: null });
    return fixture;
  }

  it('mostra carregamento, recupera um erro de catálogo e lista produtos', () => {
    const fixture = open();
    const page: HTMLElement = fixture.nativeElement;
    expect(page.textContent).toContain('Carregando produtos');
    http.expectOne({ method: 'GET', url: '/api/products' }).flush(null, {
      status: 503,
      statusText: 'Service Unavailable',
    });
    fixture.detectChanges();
    expect(page.querySelector('[role="alert"]')?.textContent).toContain('carregar o catálogo');
    page.querySelector<HTMLButtonElement>('#catalog-panel button')?.click();
    http.expectOne('/api/products').flush([product]);
    fixture.detectChanges();
    expect(page.textContent).toContain(product.name);
    expect(page.textContent).toContain('39,90');
  });

  it('mostra o estado vazio do catálogo', () => {
    const fixture = open();
    http.expectOne('/api/products').flush([]);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Nenhum produto disponível');
  });

  it('alterna os painéis com o teclado e preserva os dados do checkout', () => {
    const fixture = open();
    const page: HTMLElement = fixture.nativeElement;
    http.expectOne('/api/products').flush([product]);
    fixture.detectChanges();
    const tabs = Array.from(page.querySelectorAll<HTMLButtonElement>('[role="tab"]'));
    expect(tabs.map((tab) => tab.textContent?.trim())).toEqual([
      'Catálogo',
      'Checkout Pix',
      'Minha conta',
    ]);
    expect(page.querySelectorAll('[role="tabpanel"]:not([hidden])')).toHaveLength(1);
    fixture.componentInstance.selectProduct(product);
    fixture.componentInstance.form.controls.payerName.setValue('Pessoa Teste');
    fixture.detectChanges();
    expect(tabs[1].getAttribute('aria-selected')).toBe('true');
    tabs[1].focus();
    tabs[1].dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowRight', bubbles: true }));
    fixture.detectChanges();
    expect(tabs[2].getAttribute('aria-selected')).toBe('true');
    expect(document.activeElement).toBe(tabs[2]);
    tabs[1].click();
    fixture.detectChanges();
    expect(page.querySelector<HTMLInputElement>('#payer-name')?.value).toBe('Pessoa Teste');
  });

  it('identifica a escolha no catálogo e mostra o total no checkout', () => {
    const fixture = open();
    const page: HTMLElement = fixture.nativeElement;
    http.expectOne('/api/products').flush([product]);
    fixture.detectChanges();
    expect(page.querySelector('.checkout')?.textContent).toContain('Escolha um produto');

    const choice = page.querySelector<HTMLButtonElement>('[aria-pressed="false"]')!;
    choice.click();
    fixture.detectChanges();

    expect(choice.getAttribute('aria-pressed')).toBe('true');
    expect(choice.textContent).toContain('Selecionado');
    expect(page.querySelector('.summary')?.textContent).toContain('Total do pedido');
    expect(page.querySelector('.summary')?.textContent).toContain('39,90');
    expect(document.activeElement?.id).toBe('checkout-title');
  });

  it('valida nome e e-mail antes de enviar', () => {
    const fixture = open();
    const app = fixture.componentInstance;
    http.expectOne('/api/products').flush([product]);
    app.selectProduct(product);
    app.form.setValue({ payerName: '  ', payerEmail: 'inválido' });
    app.submit();
    fixture.detectChanges();
    http.expectNone('/api/orders');
    expect(fixture.nativeElement.textContent).toContain('Informe o nome');
    expect(fixture.nativeElement.textContent).toContain('Informe um e-mail válido');
  });

  it('envia somente os dados do contrato, bloqueia envio simultâneo e mostra o Pix recebido', () => {
    const fixture = open();
    const app = fixture.componentInstance;
    http.expectOne('/api/products').flush([product]);
    app.selectProduct(product);
    app.form.setValue({ payerName: ' Pessoa Teste ', payerEmail: ' teste@example.com ' });
    app.submit();
    app.submit();
    fixture.detectChanges();
    const request = http.expectOne({ method: 'POST', url: '/api/orders' });
    expect(request.request.body).toEqual({
      productId: 7,
      payerName: 'Pessoa Teste',
      payerEmail: 'teste@example.com',
      method: 'pix',
    });
    expect(request.request.headers.get('Idempotency-Key')).toMatch(
      /^[a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}$/,
    );
    expect(fixture.nativeElement.textContent).toContain('Gerando Pix');
    request.flush(
      { id: 'pedido-7', pixCode: 'PIX-TESTE', status: 'PENDING', simulationEnabled: true },
      { status: 201, statusText: 'Created' },
    );
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('#pix-code')?.value).toBe('PIX-TESTE');
    expect(fixture.nativeElement.textContent).toContain('Pedido recebido');
  });

  it('reutiliza a chave após falha para os mesmos dados e gera outra quando os dados mudam', () => {
    const fixture = open();
    const app = fixture.componentInstance;
    http.expectOne('/api/products').flush([product]);
    app.selectProduct(product);
    app.form.setValue({ payerName: 'Pessoa Teste', payerEmail: 'teste@example.com' });

    app.submit();
    const first = http.expectOne('/api/orders');
    first.error(new ProgressEvent('error'));
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent).toContain('conexão');

    app.submit();
    const retry = http.expectOne('/api/orders');
    expect(retry.request.headers.get('Idempotency-Key')).toBe(
      first.request.headers.get('Idempotency-Key'),
    );
    retry.flush({ status: 429 }, { status: 429, statusText: 'Too Many Requests' });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent).toContain(
      'Muitas tentativas',
    );

    app.form.controls.payerName.setValue('Outra Pessoa');
    app.submit();
    const changed = http.expectOne('/api/orders');
    expect(changed.request.headers.get('Idempotency-Key')).not.toBe(
      first.request.headers.get('Idempotency-Key'),
    );
    changed.flush({
      id: 'pedido-8',
      pixCode: 'PIX-TESTE',
      status: 'PENDING',
      simulationEnabled: true,
    });
  });
});
