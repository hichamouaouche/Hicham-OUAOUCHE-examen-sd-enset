import { Routes } from '@angular/router';
import { Dashboard } from './pages/dashboard';
import { Beneficiaries } from './pages/beneficiaries';
import { Transfers } from './pages/transfers';
import { Assistant } from './pages/assistant';

export const routes: Routes = [
  { path: '', component: Dashboard },
  { path: 'beneficiaires', component: Beneficiaries },
  { path: 'virements', component: Transfers },
  { path: 'assistant', component: Assistant },
  { path: '**', redirectTo: '' },
];
