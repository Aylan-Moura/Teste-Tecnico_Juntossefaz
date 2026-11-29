import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, computed, inject, signal, viewChild } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { OrderReceipt, OrderStatus } from './order-status';

interface Product {
  id: number;
  name: string;
  description: string;
  priceCents: number;
}

interface CheckoutRequest {
  productId: number;
  payerName: string;
  payerEmail: string;
  method: 'pix';
}

const currency = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

@Component({
  imports: [ReactiveFormsModule, OrderStatus],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  private readonly http = inject(HttpClient);
  private readonly attempts = new Map<string, string>();
  private readonly panelHeading =
    viewChild.required<ElementRef<HTMLHeadingElement>>('panelHeading');
  private readonly catalogHeading =
    viewChild.required<ElementRef<HTMLHeadingElement>>('catalogHeading');

  protected readonly products = signal<Product[]>([]);
  protected readonly loading = signal(false);
  protected readonly catalogError = signal(false);
  protected readonly selected = signal<Product | null>(null);
  protected readonly sending = signal(false);
  protected readonly checkoutError = signal('');
  protected readonly receipt = signal<{ order: OrderReceipt; key: string } | null>(null);
  protected readonly panelTitle = computed(() =>
    this.receipt() ? 'Pedido recebido' : 'Checkout Pix',
  );

  readonly form = inject(FormBuilder).nonNullable.group({
    payerName: [
      '',
      [Validators.required, Validators.maxLength(120), Validators.pattern(/^[^\p{Cc}]+$/u)],
    ],
    payerEmail: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
  });

  ngOnInit(): void {
    this.loadProducts();
  }

  protected loadProducts(): void {
    this.catalogError.set(false);
    this.loading.set(true);
    this.http
      .get<Product[]>('/api/products')
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (products) => this.products.set(products),
        error: () => this.catalogError.set(true),
      });
  }

  selectProduct(product: Product): void {
    if (this.sending()) return;
    this.selected.set(product);
    this.checkoutError.set('');
    this.receipt.set(null);
    this.panelHeading().nativeElement.focus();
  }

  protected returnToCatalog(): void {
    this.selected.set(null);
    this.checkoutError.set('');
    this.receipt.set(null);
    this.catalogHeading().nativeElement.focus();
  }

  protected price(cents: number): string {
    return currency.format(cents / 100);
  }

  submit(): void {
    const product = this.selected();
    if (!product || this.sending() || this.receipt()) return;

    this.checkoutError.set('');
    this.form.setValue({
      payerName: this.form.controls.payerName.value.trim(),
      payerEmail: this.form.controls.payerEmail.value.trim(),
    });
    this.form.markAllAsTouched();
    if (this.form.invalid) return;

    const request: CheckoutRequest = {
      productId: product.id,
      ...this.form.getRawValue(),
      method: 'pix',
    };
    const fingerprint = JSON.stringify(request);
    let key = this.attempts.get(fingerprint);
    if (!key) {
      key = crypto.randomUUID();
      this.attempts.set(fingerprint, key);
    }

    this.sending.set(true);
    this.http
      .post<OrderReceipt>('/api/orders', request, {
        headers: { 'Idempotency-Key': key },
      })
      .pipe(finalize(() => this.sending.set(false)))
      .subscribe({
        next: (order) => {
          this.receipt.set({ order, key });
          this.form.reset();
          this.panelHeading().nativeElement.focus();
        },
        error: (error: HttpErrorResponse) => this.checkoutError.set(this.orderError(error.status)),
      });
  }

  private orderError(status: number): string {
    switch (status) {
      case 0:
        return 'Sem conexão com a loja. Verifique a rede e tente novamente com os mesmos dados.';
      case 400:
        return 'Confira os dados do checkout e tente novamente.';
      case 404:
        return 'Este produto está indisponível. Volte ao catálogo para escolher outro.';
      case 409:
        return 'O pedido ainda pode estar em processamento. Aguarde e tente com os mesmos dados.';
      default:
        return 'Não foi possível gerar o Pix agora. Aguarde e tente novamente com os mesmos dados.';
    }
  }
}
