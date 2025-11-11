import { ApplicationConfig, importProvidersFrom, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';
import { provideHttpClient } from '@angular/common/http';
import { provideEnvironmentNgxMask } from 'ngx-mask';
import { FlatpickrModule, provideFlatpickrDefaults } from 'angularx-flatpickr';
import { Portuguese } from 'flatpickr/dist/l10n/pt.js';
import confirmDate from "flatpickr/dist/plugins/confirmDate/confirmDate.js";



export const appConfig: ApplicationConfig = {
  providers: [provideZoneChangeDetection({ eventCoalescing: true }),
  provideHttpClient(),
  provideEnvironmentNgxMask({
    dropSpecialCharacters: false
  }),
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
  provideRouter(routes)]
};
