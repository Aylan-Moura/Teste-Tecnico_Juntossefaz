import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
  viewChildren,
} from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { Account } from './account';
import { OrderReceipt, OrderStatus } from './order-status';
import { StoreIntro } from './store-intro';

interface Product {
  id: number;
  name: string;
  description: string;
  priceCents: number;
}

interface CheckoutRequest {
  productIds: number[];
  payerName: string;
  payerEmail: string;
  method: 'pix';
}

const currency = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const tabs = [
  { id: 'catalog', label: 'Catálogo' },
  { id: 'cart', label: 'Carrinho' },
  { id: 'checkout', label: 'Checkout Pix' },
  { id: 'account', label: 'Minha conta' },
] as const;
type Tab = (typeof tabs)[number]['id'];

@Component({
  imports: [ReactiveFormsModule, OrderStatus, Account, StoreIntro],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  private readonly injector = inject(Injector);
  private readonly http = inject(HttpClient);
  private readonly account = viewChild.required(Account);
  protected readonly accountEmail = signal<string | null>(null);
  private readonly attempts = new Map<string, string>();
  private readonly panelHeading =
    viewChild.required<ElementRef<HTMLHeadingElement>>('panelHeading');
  private readonly catalogHeading =
    viewChild.required<ElementRef<HTMLHeadingElement>>('catalogHeading');
  private readonly cartHeading = viewChild.required<ElementRef<HTMLHeadingElement>>('cartHeading');
  private readonly tabButtons = viewChildren<ElementRef<HTMLButtonElement>>('tabButton');

  protected readonly tabs = tabs;
  protected readonly activeTab = signal<Tab>('account');
  protected readonly products = signal<Product[]>([]);
  protected readonly loading = signal(false);
  protected readonly catalogError = signal(false);
  protected readonly cart = signal<Product[]>([]);
  protected readonly cartTotal = computed(() =>
    this.cart().reduce((total, product) => total + product.priceCents, 0),
  );
  protected readonly cartIds = computed(() => new Set(this.cart().map((product) => product.id)));
  protected readonly sending = signal(false);
  protected readonly accountBusy = signal(false);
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

  protected loadProducts(): void {
    const email = this.accountEmail();
    if (!email) return;
    this.catalogError.set(false);
    this.loading.set(true);
    this.http
      .get<Product[]>('/api/products')
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (products) => {
          if (this.accountEmail() === email) this.products.set(products);
        },
        error: (error: HttpErrorResponse) => {
          if (this.accountEmail() !== email) return;
          this.catalogError.set(true);
          if (error.status === 401) this.account().refreshSession();
        },
      });
  }

  addToCart(product: Product): void {
    if (
      !this.accountEmail() ||
      this.sending() ||
      this.cartIds().has(product.id) ||
      this.cart().length >= 20
    )
      return;
    this.cart.update((items) => [...items, product]);
    this.checkoutError.set('');
  }

  protected removeFromCart(productId: number): void {
    if (this.sending()) return;
    this.cart.update((items) => items.filter((product) => product.id !== productId));
    this.checkoutError.set('');
  }

  protected openCart(): void {
    if (this.accountEmail()) this.openPanel('cart', this.cartHeading());
  }

  protected openCheckout(): void {
    if (!this.accountEmail() || !this.cart().length || this.sending()) return;
    this.receipt.set(null);
    this.openPanel('checkout', this.panelHeading());
  }

  protected returnToCatalog(): void {
    this.checkoutError.set('');
    this.receipt.set(null);
    this.openCatalog();
  }

  protected openCatalog(): void {
    if (this.accountEmail()) this.openPanel('catalog', this.catalogHeading());
  }

  protected navigateTabs(event: KeyboardEvent, index: number): void {
    const last = tabs.length - 1;
    let next: number;
    switch (event.key) {
      case 'ArrowLeft':
        next = index === 0 ? last : index - 1;
        break;
      case 'ArrowRight':
        next = index === last ? 0 : index + 1;
        break;
      case 'Home':
        next = 0;
        break;
      case 'End':
        next = last;
        break;
      default:
        return;
    }
    event.preventDefault();
    this.activeTab.set(tabs[next].id);
    this.tabButtons()[next].nativeElement.focus();
  }

  private openPanel(tab: Tab, heading: ElementRef<HTMLHeadingElement>): void {
    this.activeTab.set(tab);
    afterNextRender(
      () => {
        if (this.activeTab() === tab) heading.nativeElement.focus();
      },
      { injector: this.injector },
    );
  }

  protected updateAccount(email: string | null): void {
    if (this.accountEmail() === email) return;
    this.accountEmail.set(email);
    this.attempts.clear();
    this.products.set([]);
    this.cart.set([]);
    this.receipt.set(null);
    this.checkoutError.set('');
    this.form.reset();
    this.activeTab.set(email ? 'catalog' : 'account');
    if (email) {
      this.loadProducts();
      afterNextRender(
        () => {
          if (this.activeTab() === 'catalog') this.catalogHeading().nativeElement.focus();
        },
        { injector: this.injector },
      );
    }
  }

  protected price(cents: number): string {
    return currency.format(cents / 100);
  }

  submit(): void {
    const cart = this.cart();
    if (
      !this.accountEmail() ||
      !cart.length ||
      this.sending() ||
      this.accountBusy() ||
      this.receipt()
    )
      return;

    this.checkoutError.set('');
    this.form.setValue({
      payerName: this.form.controls.payerName.value.trim(),
      payerEmail: this.form.controls.payerEmail.value.trim(),
    });
    this.form.markAllAsTouched();
    if (this.form.invalid) return;

    const request: CheckoutRequest = {
      productIds: cart.map((product) => product.id).sort((a, b) => a - b),
      ...this.form.getRawValue(),
      method: 'pix',
    };
    const fingerprint = JSON.stringify(request);
    let key = this.attempts.get(fingerprint);
    if (!key) {
      key = crypto.randomUUID();
      this.attempts.set(fingerprint, key);
    }

    const headers: Record<string, string> = { 'Idempotency-Key': key };

    this.sending.set(true);
    this.http
      .post<OrderReceipt>('/api/orders', request, {
        headers,
      })
      .pipe(finalize(() => this.sending.set(false)))
      .subscribe({
        next: (order) => {
          this.receipt.set({ order, key });
          this.cart.set([]);
          this.form.reset();
          if (this.activeTab() === 'checkout') this.panelHeading().nativeElement.focus();
        },
        error: (error: HttpErrorResponse) => {
          if (error.status === 401) this.account().refreshSession();
          this.checkoutError.set(this.orderError(error.status));
        },
      });
  }

  private orderError(status: number): string {
    switch (status) {
      case 0:
        return 'Sem conexão com a loja. Verifique a rede e tente novamente com os mesmos dados.';
      case 401:
        return 'Sua sessão expirou. Entre novamente em Minha conta para registrar o pedido.';
      case 400:
        return 'Confira os dados do checkout e tente novamente.';
      case 404:
        return 'Este produto está indisponível. Volte ao catálogo para escolher outro.';
      case 429:
        return 'Muitas tentativas. Aguarde um pouco e tente novamente com os mesmos dados.';
      case 409:
        return 'O pedido ainda pode estar em processamento. Aguarde e tente com os mesmos dados.';
      default:
        return 'Não foi possível gerar o Pix agora. Aguarde e tente novamente com os mesmos dados.';
    }
  }
}
