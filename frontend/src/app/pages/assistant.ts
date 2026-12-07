import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, errorMessage } from '../core/api';

interface Message {
  role: 'user' | 'bot' | 'error';
  text: string;
  tools?: string[];
}

@Component({
  imports: [FormsModule],
  template: `
    <h1>Assistant conversationnel</h1>
    <section class="card chat">
      <div class="messages">
        @for (m of messages(); track $index) {
          <div class="msg {{ m.role }}">
            <div class="bubble">{{ m.text }}</div>
            @if (m.tools?.length) {
              <div class="tools">Outils MCP appelés : @for (t of m.tools; track $index) { <code>{{ t }}</code> }</div>
            }
          </div>
        }
        @if (loading()) { <div class="msg bot"><div class="bubble muted">L’assistant réfléchit…</div></div> }
      </div>
      <div class="chips">
        @for (s of suggestions; track s) { <button type="button" (click)="send(s)">{{ s }}</button> }
      </div>
      <form class="row" (ngSubmit)="send(draft)">
        <input name="draft" [(ngModel)]="draft" placeholder="Posez votre question…" autocomplete="off">
        <button type="submit" class="primary" [disabled]="loading()">Envoyer</button>
      </form>
    </section>
  `,
})
export class Assistant {
  private api = inject(Api);
  private conversationId: string | null = null;
  draft = '';
  loading = signal(false);
  messages = signal<Message[]>([
    { role: 'bot', text: 'Bonjour ! Je peux consulter vos bénéficiaires et vos virements (lecture seule).' },
  ]);
  suggestions = [
    'Liste mes bénéficiaires',
    'Quels virements sont en attente ?',
    'Quel est le montant total des virements exécutés ?',
  ];

  send(text: string) {
    const message = text.trim();
    if (!message || this.loading()) return;
    this.draft = '';
    this.messages.update((m) => [...m, { role: 'user', text: message }]);
    this.loading.set(true);
    this.api.chat(message, this.conversationId).subscribe({
      next: (r) => {
        this.conversationId = r.conversationId;
        this.messages.update((m) => [...m, { role: 'bot', text: r.reply.replaceAll('**', ''), tools: r.toolCalls.map((t) => t.tool) }]);
        this.loading.set(false);
      },
      error: (e) => {
        this.messages.update((m) => [...m, { role: 'error', text: errorMessage(e) }]);
        this.loading.set(false);
      },
    });
  }
}
