import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Beneficiary, ChatReply, DomainEvent, Statistics, Transfer, TransferStatus } from './models';

/** Tous les appels passent par l'API Gateway (port 8080). */
const GATEWAY = `${location.protocol}//${location.hostname}:8080/api`;

@Injectable({ providedIn: 'root' })
export class Api {
  private http = inject(HttpClient);

  beneficiaries(q = '') {
    return q
      ? this.http.get<Beneficiary[]>(`${GATEWAY}/beneficiaries/search`, { params: { q } })
      : this.http.get<Beneficiary[]>(`${GATEWAY}/beneficiaries`);
  }
  createBeneficiary(body: object) {
    return this.http.post<{ id: string }>(`${GATEWAY}/beneficiaries`, body);
  }
  updateBeneficiary(id: string, body: object) {
    return this.http.put(`${GATEWAY}/beneficiaries/${id}`, body);
  }
  deleteBeneficiary(id: string) {
    return this.http.delete(`${GATEWAY}/beneficiaries/${id}`);
  }
  beneficiaryEvents(id: string) {
    return this.http.get<DomainEvent[]>(`${GATEWAY}/beneficiaries/${id}/events`);
  }

  transfers(status: TransferStatus | '' = '') {
    return this.http.get<Transfer[]>(`${GATEWAY}/transfers`, status ? { params: { status } } : {});
  }
  statistics() {
    return this.http.get<Statistics>(`${GATEWAY}/transfers/statistics`);
  }
  createTransfer(body: object) {
    return this.http.post<{ id: string }>(`${GATEWAY}/transfers`, body);
  }
  transition(id: string, action: 'execute' | 'reject' | 'cancel', body: object = {}) {
    return this.http.post(`${GATEWAY}/transfers/${id}/${action}`, body);
  }
  transferEvents(id: string) {
    return this.http.get<DomainEvent[]>(`${GATEWAY}/transfers/${id}/events`);
  }

  chat(message: string, conversationId: string | null) {
    return this.http.post<ChatReply>(`${GATEWAY}/chat`, { message, conversationId });
  }
}

export function errorMessage(e: HttpErrorResponse): string {
  return e.error?.message ?? `Erreur ${e.status || 'réseau'} : service indisponible`;
}
