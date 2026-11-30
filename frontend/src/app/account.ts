import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, input, model, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { OrderReceipt, statusLabels } from './order-status';

interface Session {
  email: string | null;
}

interface HistoryPage {
  orders: {
    id: string;
    productName: string;
    itemCount?: number;
    amountCents: number;
    currency: string;
    status: OrderReceipt['status'];
    createdAt: string;
  }[];
  hasNext: boolean;
}

@Component({
  selector: 'app-account',
  imports: [ReactiveFormsModule, CurrencyPipe, DatePipe],
  templateUrl: './account.html',
  styleUrl: './account.css',
})
export class Account {
  private readonly http = inject(HttpClient);
  private readonly destroyRef = inject(DestroyRef);

  readonly locked = input(false);
  readonly busy = model(false);
  readonly sessionChanged = output<string | null>();
  protected readonly email = signal<string | null>(null);
  protected readonly ready = signal(false);
  protected readonly registering = signal(false);
  protected readonly error = signal('');
  protected readonly notice = signal('');
  protected readonly history = signal<HistoryPage | null>(null);
  protected readonly page = signal(0);
  protected readonly loadingHistory = signal(false);
  protected readonly historyError = signal('');
  protected readonly labels = statusLabels;

  readonly form = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    password: ['', [Validators.required, Validators.minLength(12), Validators.maxLength(72)]],
  });

  ngOnInit(): void {
    this.refreshSession();
  }

  refreshSession(): void {
    this.error.set('');
    this.http
      .get<Session>('/api/auth/session')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ email }) => {
          if (this.email() !== email) {
            this.clearHistory();
            this.email.set(email);
            this.sessionChanged.emit(email);
          }
          this.ready.set(true);
        },
        error: () => this.error.set('Não foi possível consultar a sessão. Tente novamente.'),
      });
  }

  protected switchMode(): void {
    this.registering.update((value) => !value);
    this.form.controls.password.reset();
    this.error.set('');
    this.notice.set('');
  }

  submit(): void {
    if (!this.ready() || this.busy() || this.locked() || this.email()) return;
    this.error.set('');
    this.notice.set('');
    this.form.controls.email.setValue(this.form.controls.email.value.trim());
    this.form.markAllAsTouched();
    const credentials = this.form.getRawValue();
    if (this.form.invalid || new TextEncoder().encode(credentials.password).length > 72) {
      this.error.set(
        'Informe um e-mail válido e uma senha de 12 a 72 caracteres, com até 72 bytes.',
      );
      return;
    }

    const registering = this.registering();
    this.busy.set(true);
    this.http
      .post<Session>(registering ? '/api/auth/register' : '/api/auth/login', credentials)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.busy.set(false)),
      )
      .subscribe({
        next: ({ email }) => {
          this.form.controls.password.reset();
          if (registering) {
            this.registering.set(false);
            this.notice.set('Conta criada. Entre para ver o catálogo e fazer compras.');
            return;
          }
          this.email.set(email);
          this.form.reset();
          this.sessionChanged.emit(email);
        },
        error: (error: HttpErrorResponse) => {
          this.error.set(
            error.status === 401
              ? 'E-mail ou senha inválidos.'
              : error.status === 429
                ? 'Muitas tentativas. Aguarde um pouco e tente novamente.'
                : error.status === 409
                  ? 'Já existe uma conta para este e-mail.'
                  : 'Não foi possível concluir a solicitação. Tente novamente.',
          );
        },
      });
  }

  loadHistory(page: number): void {
    if (!this.email() || this.loadingHistory() || this.busy()) return;
    this.loadingHistory.set(true);
    this.historyError.set('');
    this.http
      .get<HistoryPage>('/api/orders', { params: { page } })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loadingHistory.set(false)),
      )
      .subscribe({
        next: (history) => {
          this.history.set(history);
          this.page.set(page);
        },
        error: (error: HttpErrorResponse) => {
          if (error.status === 401) {
            this.clearSession();
            this.refreshSession();
            this.notice.set('Sua sessão expirou. Entre novamente.');
            return;
          }
          this.historyError.set('Não foi possível carregar o histórico. Tente novamente.');
        },
      });
  }

  logout(): void {
    if (!this.email() || this.busy() || this.locked() || this.loadingHistory()) return;
    this.error.set('');
    this.busy.set(true);
    this.http
      .post<void>('/api/auth/logout', null)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.busy.set(false)),
      )
      .subscribe({
        next: () => {
          this.clearSession();
          this.refreshSession();
        },
        error: () => this.error.set('Não foi possível sair da conta. Tente novamente.'),
      });
  }

  private clearSession(): void {
    this.ready.set(false);
    this.email.set(null);
    this.clearHistory();
    this.sessionChanged.emit(null);
  }

  private clearHistory(): void {
    this.history.set(null);
    this.historyError.set('');
    this.page.set(0);
  }
}
