export type PersonType = 'PHYSICAL' | 'MORAL';
export type TransferType = 'NORMAL' | 'INSTANT';
export type TransferStatus = 'PENDING' | 'EXECUTED' | 'REJECTED' | 'CANCELED';

export interface Beneficiary {
  id: string;
  name: string;
  firstName: string | null;
  rib: string;
  personType: PersonType;
  createdAt: string;
}

export interface Transfer {
  id: string;
  beneficiaryId: string;
  sourceRib: string;
  amount: number;
  description: string;
  date: string;
  type: TransferType;
  status: TransferStatus;
  rejectionReason: string | null;
}

export interface Statistics {
  totalTransfers: number;
  countByStatus: Record<TransferStatus, number>;
  totalExecutedAmount: number;
  totalPendingAmount: number;
}

export interface DomainEvent {
  sequence: number;
  type: string;
  timestamp: string;
  payload: Record<string, unknown>;
}

export interface ChatReply {
  conversationId: string;
  reply: string;
  toolCalls: { tool: string; arguments: string }[];
}

export const STATUS_LABELS: Record<TransferStatus, string> = {
  PENDING: 'En attente',
  EXECUTED: 'Exécuté',
  REJECTED: 'Rejeté',
  CANCELED: 'Annulé',
};
