import { DatePipe, JsonPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, errorMessage } from '../core/api';
import { Beneficiary, DomainEvent, PersonType } from '../core/models';

@Component({
  imports: [FormsModule, DatePipe, JsonPipe],
  template: `
    <h1>Bénéficiaires</h1>
    @if (error()) { <div class="alert error">{{ error() }}</div> }
    @if (success()) { <div class="alert success">{{ success() }}</div> }

    <div class="grid">
      <section class="card">
        <h2>{{ editingId ? 'Modifier le bénéficiaire' : 'Nouveau bénéficiaire' }}</h2>
        <form (ngSubmit)="save()">
          <label>Type de personne
            <select name="personType" [(ngModel)]="form.personType">
              <option value="PHYSICAL">Personne physique</option>
              <option value="MORAL">Personne morale</option>
            </select>
          </label>
          <label>{{ form.personType === 'MORAL' ? 'Raison sociale' : 'Nom' }}
            <input name="name" [(ngModel)]="form.name">
          </label>
          @if (form.personType === 'PHYSICAL') {
            <label>Prénom <input name="firstName" [(ngModel)]="form.firstName"></label>
          }
          <label>RIB (24 chiffres) <input name="rib" maxlength="24" [(ngModel)]="form.rib" placeholder="007780000000000001234582"></label>
          <div class="row">
            <button type="submit" class="primary">{{ editingId ? 'Enregistrer' : 'Ajouter' }}</button>
            @if (editingId) { <button type="button" (click)="reset()">Annuler</button> }
          </div>
        </form>
      </section>

      <section class="card">
        <div class="row between">
          <h2>Liste ({{ items().length }})</h2>
          <input class="search" placeholder="Rechercher (nom, prénom, RIB)…" [(ngModel)]="query" (ngModelChange)="load()">
        </div>
        <table>
          <thead><tr><th>Nom</th><th>Type</th><th>RIB</th><th></th></tr></thead>
          <tbody>
            @for (b of items(); track b.id) {
              <tr>
                <td>{{ b.firstName }} <strong>{{ b.name }}</strong></td>
                <td><span class="badge type">{{ b.personType === 'MORAL' ? 'Morale' : 'Physique' }}</span></td>
                <td class="mono">{{ b.rib }}</td>
                <td class="actions">
                  <button (click)="edit(b)">Modifier</button>
                  <button (click)="history(b)">Événements</button>
                  <button class="danger" (click)="remove(b)">{{ confirmId === b.id ? 'Confirmer ?' : 'Supprimer' }}</button>
                </td>
              </tr>
            } @empty { <tr><td colspan="4" class="muted">Aucun bénéficiaire.</td></tr> }
          </tbody>
        </table>
      </section>
    </div>

    @if (events().length) {
      <section class="card">
        <h2>Event Store — {{ historyTitle() }}</h2>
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
export class Beneficiaries implements OnInit {
  private api = inject(Api);
  items = signal<Beneficiary[]>([]);
  events = signal<DomainEvent[]>([]);
  historyTitle = signal('');
  error = signal('');
  success = signal('');
  query = '';
  editingId: string | null = null;
  confirmId: string | null = null;
  form = this.empty();

  ngOnInit() {
    this.load();
  }

  private empty() {
    return { name: '', firstName: '', rib: '', personType: 'PHYSICAL' as PersonType };
  }

  load() {
    this.api.beneficiaries(this.query).subscribe({
      next: (d) => this.items.set(d),
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  /** La projection est mise à jour de façon asynchrone : on recharge après un court délai. */
  private done(message: string) {
    this.success.set(message);
    this.error.set('');
    this.reset();
    setTimeout(() => this.load(), 600);
  }

  private fail = (e: any) => {
    this.success.set('');
    this.error.set(errorMessage(e));
  };

  save() {
    const body = { ...this.form };
    if (this.editingId) {
      this.api.updateBeneficiary(this.editingId, body).subscribe({ next: () => this.done('Bénéficiaire modifié.'), error: this.fail });
    } else {
      this.api.createBeneficiary(body).subscribe({ next: () => this.done('Bénéficiaire ajouté.'), error: this.fail });
    }
  }

  edit(b: Beneficiary) {
    this.editingId = b.id;
    this.form = { name: b.name, firstName: b.firstName ?? '', rib: b.rib, personType: b.personType };
  }

  reset() {
    this.editingId = null;
    this.confirmId = null;
    this.form = this.empty();
  }

  remove(b: Beneficiary) {
    if (this.confirmId !== b.id) {
      this.confirmId = b.id;
      return;
    }
    this.api.deleteBeneficiary(b.id).subscribe({ next: () => this.done('Bénéficiaire supprimé.'), error: this.fail });
  }

  history(b: Beneficiary) {
    this.historyTitle.set(`${b.firstName ?? ''} ${b.name}`.trim());
    this.api.beneficiaryEvents(b.id).subscribe({ next: (e) => this.events.set(e), error: this.fail });
  }
}
