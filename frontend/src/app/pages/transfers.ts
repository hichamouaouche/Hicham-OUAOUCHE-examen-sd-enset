import { DatePipe, DecimalPipe, JsonPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, errorMessage } from '../core/api';
import { Beneficiary, DomainEvent, STATUS_LABELS, Transfer, TransferStatus, TransferType } from '../core/models';

@Component({
  imports: [FormsModule, DatePipe, DecimalPipe, JsonPipe],
  template: `
    <h1>Virements</h1>
    @if (error()) { <div class="alert error">{{ error() }}</div> }
    @if (success()) { <div class="alert success">{{ success() }}</div> }

    <div class="grid">
      <section class="card">
        <h2>Nouveau virement</h2>
        <form (ngSubmit)="create()">
          <label>Bénéficiaire
            <select name="beneficiaryId" [(ngModel)]="form.beneficiaryId">
              <option value="">— choisir —</option>
              @for (b of beneficiaries(); track b.id) { <option [value]="b.id">{{ b.firstName }} {{ b.name }}</option> }
            </select>
          </label>
          <label>RIB du compte débité <input name="sourceRib" maxlength="24" [(ngModel)]="form.sourceRib"></label>
          <label>Montant (DH) <input name="amount" type="number" step="0.01" [(ngModel)]="form.amount"></label>
          <label>Description <input name="description" [(ngModel)]="form.description"></label>
          <label>Type
            <select name="type" [(ngModel)]="form.type">
              <option value="NORMAL">Normal</option>
              <option value="INSTANT">Instantané</option>
            </select>
          </label>
          <button type="submit" class="primary">Émettre le virement</button>
          <p class="muted small">Règles : montant &gt; 100 DH et solde suffisant (solde simulé).</p>
        </form>
      </section>

      <section class="card">
        <div class="row between">
          <h2>Historique ({{ items().length }})</h2>
          <select class="search" [(ngModel)]="filter" (ngModelChange)="load()">
            <option value="">Tous les états</option>
            @for (s of statuses; track s) { <option [value]="s">{{ labels[s] }}</option> }
          </select>
        </div>
        <table>
          <thead><tr><th>Date</th><th>Bénéficiaire</th><th>Description</th><th class="num">Montant</th><th>État</th><th>Actions</th></tr></thead>
          <tbody>
            @for (t of items(); track t.id) {
              <tr>
                <td>{{ t.date | date: 'dd/MM HH:mm' }}</td>
                <td>{{ nameOf(t.beneficiaryId) }}</td>
                <td>{{ t.description }} @if (t.type === 'INSTANT') { <span class="badge type">Instantané</span> }</td>
                <td class="num">{{ t.amount | number: '1.2-2' }}</td>
                <td><span class="badge {{ t.status }}" [title]="t.rejectionReason ?? ''">{{ labels[t.status] }}</span></td>
                <td class="actions">
                  @if (t.status === 'PENDING') {
                    <button class="ok" (click)="act(t, 'execute')">Exécuter</button>
                    <button (click)="act(t, 'reject')">Rejeter</button>
                    <button class="danger" (click)="act(t, 'cancel')">Annuler</button>
                  }
                  <button (click)="history(t)">Événements</button>
                </td>
              </tr>
            } @empty { <tr><td colspan="6" class="muted">Aucun virement.</td></tr> }
          </tbody>
        </table>
      </section>
    </div>

    @if (events().length) {
      <section class="card">
        <h2>Event Store — flux d'événements du virement</h2>
        <table>
          <thead><tr><th>#</th><th>Événement</th><th>Horodatage</th><th>Données</th></tr></thead>
          <tbody>
            @for (e of events(); track e.sequence) {
              <tr><td>{{ e.sequence }}</td><td><strong>{{ e.type }}</strong></td><td>{{ e.timestamp | date: 'dd/MM/yyyy HH:mm:ss' }}</td><td class="mono small">{{ e.payload | json }}</td></tr>
            }
          </tbody>
        </table>
      </section>
    }
  `,
})
export class Transfers implements OnInit {
  private api = inject(Api);
  labels = STATUS_LABELS;
  statuses: TransferStatus[] = ['PENDING', 'EXECUTED', 'REJECTED', 'CANCELED'];
  items = signal<Transfer[]>([]);
  beneficiaries = signal<Beneficiary[]>([]);
  events = signal<DomainEvent[]>([]);
  error = signal('');
  success = signal('');
  filter: TransferStatus | '' = '';
  form = {
    beneficiaryId: '',
    sourceRib: '007780000000000005000025',
    amount: null as number | null,
    description: '',
    type: 'NORMAL' as TransferType,
  };

  ngOnInit() {
    this.load();
    this.api.beneficiaries().subscribe((b) => this.beneficiaries.set(b));
  }

  load() {
    this.api.transfers(this.filter).subscribe({ next: (d) => this.items.set(d), error: this.fail });
  }

  private fail = (e: any) => {
    this.success.set('');
    this.error.set(errorMessage(e));
  };

  private done(message: string) {
    this.success.set(message);
    this.error.set('');
    setTimeout(() => this.load(), 800);
  }

  create() {
    this.api.createTransfer({ ...this.form }).subscribe({
      next: () => {
        this.done('Virement enregistré.');
        this.form.amount = null;
        this.form.description = '';
      },
      error: this.fail,
    });
  }

  act(t: Transfer, action: 'execute' | 'reject' | 'cancel') {
    const body = action === 'reject' ? { reason: 'Rejeté depuis l’interface' } : {};
    const message = { execute: 'Virement exécuté.', reject: 'Virement rejeté.', cancel: 'Virement annulé.' }[action];
    this.api.transition(t.id, action, body).subscribe({ next: () => this.done(message), error: this.fail });
  }

  history(t: Transfer) {
    this.api.transferEvents(t.id).subscribe({ next: (e) => this.events.set(e), error: this.fail });
  }

  nameOf(id: string) {
    const b = this.beneficiaries().find((x) => x.id === id);
    return b ? `${b.firstName ?? ''} ${b.name}`.trim() : id.slice(0, 8);
  }
}
