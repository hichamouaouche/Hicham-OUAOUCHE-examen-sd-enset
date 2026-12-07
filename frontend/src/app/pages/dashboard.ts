import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api, errorMessage } from '../core/api';
import { Beneficiary, STATUS_LABELS, Statistics, Transfer } from '../core/models';

@Component({
  imports: [DecimalPipe, DatePipe, RouterLink],
  template: `
    <h1>Tableau de bord</h1>
    @if (error()) { <div class="alert error">{{ error() }}</div> }
    <section class="stats">
      <div class="stat"><span>Bénéficiaires</span><strong>{{ beneficiaries().length }}</strong></div>
      <div class="stat"><span>Virements</span><strong>{{ stats()?.totalTransfers ?? 0 }}</strong></div>
      <div class="stat"><span>Montant exécuté</span><strong>{{ stats()?.totalExecutedAmount ?? 0 | number: '1.2-2' }} DH</strong></div>
      <div class="stat"><span>Montant en attente</span><strong>{{ stats()?.totalPendingAmount ?? 0 | number: '1.2-2' }} DH</strong></div>
    </section>

    <section class="card">
      <h2>Répartition par état</h2>
      <div class="chips">
        @for (s of statuses; track s) {
          <span class="badge {{ s }}">{{ labels[s] }} : {{ stats()?.countByStatus?.[s] ?? 0 }}</span>
        }
      </div>
    </section>

    <section class="card">
      <div class="row between"><h2>Derniers virements</h2><a routerLink="/virements">Tout voir →</a></div>
      <table>
        <thead><tr><th>Date</th><th>Bénéficiaire</th><th>Description</th><th>Type</th><th class="num">Montant</th><th>État</th></tr></thead>
        <tbody>
          @for (t of recent(); track t.id) {
            <tr>
              <td>{{ t.date | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ nameOf(t.beneficiaryId) }}</td>
              <td>{{ t.description }}</td>
              <td>{{ t.type === 'INSTANT' ? 'Instantané' : 'Normal' }}</td>
              <td class="num">{{ t.amount | number: '1.2-2' }} DH</td>
              <td><span class="badge {{ t.status }}">{{ labels[t.status] }}</span></td>
            </tr>
          } @empty { <tr><td colspan="6" class="muted">Aucun virement.</td></tr> }
        </tbody>
      </table>
    </section>
  `,
})
export class Dashboard implements OnInit {
  private api = inject(Api);
  labels = STATUS_LABELS;
  statuses = ['PENDING', 'EXECUTED', 'REJECTED', 'CANCELED'] as const;
  stats = signal<Statistics | null>(null);
  recent = signal<Transfer[]>([]);
  beneficiaries = signal<Beneficiary[]>([]);
  error = signal('');

  ngOnInit() {
    const fail = (e: any) => this.error.set(errorMessage(e));
    this.api.statistics().subscribe({ next: (s) => this.stats.set(s), error: fail });
    this.api.transfers().subscribe({ next: (t) => this.recent.set(t.slice(0, 6)), error: fail });
    this.api.beneficiaries().subscribe({ next: (b) => this.beneficiaries.set(b), error: fail });
  }

  nameOf(id: string) {
    const b = this.beneficiaries().find((x) => x.id === id);
    return b ? `${b.firstName ?? ''} ${b.name}`.trim() : id.slice(0, 8);
  }
}
