import { ApplicationConfig, importProvidersFrom, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';
import { provideHttpClient } from '@angular/common/http';
import { provideEnvironmentNgxMask } from 'ngx-mask';
import { FlatpickrModule, provideFlatpickrDefaults } from 'angularx-flatpickr';
import { Portuguese } from 'flatpickr/dist/l10n/pt.js';


export const appConfig: ApplicationConfig = {
  providers: [provideZoneChangeDetection({ eventCoalescing: true }),
  provideHttpClient(),
  provideEnvironmentNgxMask({
    dropSpecialCharacters: false
  }),
  importProvidersFrom(FlatpickrModule.forRoot({
    enableTime: true,
    time24hr: true,
    dateFormat: 'd/m/Y H:i',
    locale: Portuguese
  })),
  provideFlatpickrDefaults({
    enableTime: true,
    time24hr: true,
    altInput: true,    
    dateFormat: 'd/m/Y H:i',
    locale: Portuguese
  }),
  provideRouter(routes)]
};
