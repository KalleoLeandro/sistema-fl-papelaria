import { TemaSistemaService } from '@services/tema-sistema.service';
import { MAT_FORM_FIELD_DEFAULT_OPTIONS } from '@angular/material/form-field';
import { ApplicationConfig, LOCALE_ID, inject, provideAppInitializer, provideEnvironmentInitializer, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';

import { registerLocaleData } from '@angular/common';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideAnimationsAsync } from '@angular/platform-browser/animations/async';
import { DateAdapter, MAT_DATE_FORMATS, MAT_DATE_LOCALE, MatDateFormats } from '@angular/material/core';
import ptBR from '@angular/common/locales/pt';
import { provideFlatpickrDefaults } from 'angularx-flatpickr';
import { Portuguese } from 'flatpickr/dist/l10n/pt.js';
import confirmDate from "flatpickr/dist/plugins/confirmDate/confirmDate.js";
import { provideEnvironmentNgxMask } from 'ngx-mask';
import { routes } from './app.routes';
import { authInterceptor } from './interceptors/auth.interceptor';
import { disableAutocompleteGlobal } from '@utils/autocomplete';
import { PtBrDateAdapter } from './config/pt-br-date-adapter';

registerLocaleData(ptBR);

const APP_DATE_FORMATS: MatDateFormats = {
  parse: {
    dateInput: null,
    timeInput: null
  },
  display: {
    dateInput: { day: '2-digit', month: '2-digit', year: 'numeric' },
    monthYearLabel: { month: 'short', year: 'numeric' },
    dateA11yLabel: { day: '2-digit', month: '2-digit', year: 'numeric' },
    monthYearA11yLabel: { month: 'long', year: 'numeric' },
    timeInput: { hour: '2-digit', minute: '2-digit', hour12: false },
    timeOptionLabel: { hour: '2-digit', minute: '2-digit', hour12: false }
  }
};

export const appConfig: ApplicationConfig = {  
  providers: [
    provideAppInitializer(() => inject(TemaSistemaService).carregar(inject(HttpClient))),
    { provide: MAT_FORM_FIELD_DEFAULT_OPTIONS, useValue: { floatLabel: 'always', subscriptSizing: 'dynamic' } },
    provideZoneChangeDetection({ eventCoalescing: true }),
  provideAnimationsAsync(),
  provideHttpClient(withInterceptors([authInterceptor])),
  provideEnvironmentNgxMask({
    dropSpecialCharacters: false
  }),
  { provide: DateAdapter, useClass: PtBrDateAdapter },
  { provide: MAT_DATE_FORMATS, useValue: APP_DATE_FORMATS },
  provideFlatpickrDefaults({
    enableTime: true,
    time24hr: true,
    altInput: true,
    altFormat: 'd/m/Y H:i',
    dateFormat: 'Y-m-d\\TH:i:00',
    locale: Portuguese,
    utc: false,
    plugins: [
      confirmDate({
        showAlways: true,
        theme: 'light',
        confirmText: 'Selecionar'
      })
    ]
  }),
  { provide: LOCALE_ID, useValue: 'pt-BR' },
  { provide: MAT_DATE_LOCALE, useValue: 'pt-BR' },
  provideEnvironmentInitializer(disableAutocompleteGlobal()),
  provideRouter(routes)]
};
