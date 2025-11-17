import { APP_INITIALIZER, ApplicationConfig, ENVIRONMENT_INITIALIZER, LOCALE_ID, provideEnvironmentInitializer, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';

import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import ptBR from '@angular/common/locales/pt';
import { provideFlatpickrDefaults } from 'angularx-flatpickr';
import { Portuguese } from 'flatpickr/dist/l10n/pt.js';
import confirmDate from "flatpickr/dist/plugins/confirmDate/confirmDate.js";
import { provideEnvironmentNgxMask } from 'ngx-mask';
import { routes } from './app.routes';
import { disableAutocompleteGlobal } from '@utils/autocomplete';

registerLocaleData(ptBR);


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
  { provide: LOCALE_ID, useValue: 'pt-BR' },
  provideEnvironmentInitializer(disableAutocompleteGlobal()),
  provideRouter(routes)]
};
