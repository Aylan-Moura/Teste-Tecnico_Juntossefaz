import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, Subscription, catchError, exhaustMap, finalize, takeWhile, timer } from 'rxjs';

export const statusLabels = {
  PENDING: 'Aguardando pagamento',
  PAID: 'Pagamento aprovado',
  FAILED: 'Pagamento recusado ou com erro',
  CANCELED: 'Pagamento cancelado',
  EXPIRED: 'Pagamento expirado',
  REFUNDED: 'Pagamento estornado',
} as const;

export interface OrderReceipt {
  id: string;
  status: keyof typeof statusLabels;
  pixCode: string | null;
  simulationEnabled: boolean;
  amountCents?: number;
}

const actions = [
  { value: 'approve', label: 'Simular aprovação' },
  { value: 'decline', label: 'Simular recusa' },
  { value: 'cancel', label: 'Simular cancelamento' },
  { value: 'expire', label: 'Simular expiração' },
] as const;

type SimulationAction = (typeof actions)[number]['value'];

@Component({
  selector: 'app-order-status',
  templateUrl: './order-status.html',
  styleUrl: './order-status.css',
})
export class OrderStatus {
  readonly initialOrder = input.required<OrderReceipt>();
  readonly checkoutKey = input.required<string>();

  private readonly http = inject(HttpClient);
  private readonly destroyRef = inject(DestroyRef);
  private readonly latest = signal<OrderReceipt | null>(null);
  private polling?: Subscription;

  protected readonly order = computed(() => this.latest() ?? this.initialOrder());
  protected readonly statusLabel = computed(() => statusLabels[this.order().status]);
  protected readonly actions = actions;
  protected readonly simulating = signal(false);
  protected readonly pollingError = signal(false);
  protected readonly simulationError = signal('');

  ngOnInit(): void {
    this.startPolling();
  }

  protected simulate(action: SimulationAction): void {
    const order = this.order();
    if (this.simulating() || order.status !== 'PENDING' || !order.simulationEnabled) return;

    this.polling?.unsubscribe();
    this.simulating.set(true);
    this.simulationError.set('');
    this.http
      .post<OrderReceipt>(`${this.orderUrl}/simulate`, { action }, this.requestOptions)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.simulating.set(false);
          if (!this.destroyRef.destroyed) this.startPolling();
        }),
      )
      .subscribe({
        next: (updated) => {
          this.latest.set(updated);
          this.pollingError.set(false);
        },
        error: (error: HttpErrorResponse) => {
          this.simulationError.set(
            error.status === 409
              ? 'O pedido mudou de status. Aguarde a próxima atualização.'
              : error.status === 429
                ? 'Muitas tentativas. Aguarde um pouco antes de simular novamente.'
                : 'Não foi possível simular o pagamento. Tente novamente.',
          );
        },
      });
  }

  private startPolling(): void {
    if (this.order().status !== 'PENDING') return;

    this.polling = timer(3000, 3000)
      .pipe(
        exhaustMap(() =>
          this.http.get<OrderReceipt>(this.orderUrl, this.requestOptions).pipe(
            catchError(() => {
              this.pollingError.set(true);
              return EMPTY;
            }),
          ),
        ),
        takeWhile((order) => order.status === 'PENDING', true),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((order) => {
        this.latest.set(order);
        this.pollingError.set(false);
        if (order.status !== 'PENDING') this.simulationError.set('');
      });
  }

  private get orderUrl(): string {
    return `/api/orders/${encodeURIComponent(this.initialOrder().id)}`;
  }

  private get requestOptions() {
    return { headers: { 'Idempotency-Key': this.checkoutKey() }, timeout: 10000 };
  }
}
