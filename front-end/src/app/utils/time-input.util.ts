export interface TimeInputParseResult {
  displayValue: string;
  parsedDate: Date | null;
}

export function formatTimeOnTyping(value: string): TimeInputParseResult {
  const displayValue = sanitizeTimeTextOnTyping(value);
  return {
    displayValue,
    parsedDate: parseTimeText(displayValue)
  };
}

export function formatTimeOnBlur(value: string): TimeInputParseResult {
  const sanitized = sanitizeTimeTextOnTyping(value);

  if (!sanitized) {
    return { displayValue: '', parsedDate: null };
  }

  const normalized = normalizeTimeText(sanitized);
  return {
    displayValue: normalized,
    parsedDate: parseTimeText(normalized)
  };
}

export function formatDateToTimeText(value: Date | null): string {
  if (!value || isNaN(value.getTime())) {
    return '';
  }

  const hora = String(value.getHours()).padStart(2, '0');
  const minuto = String(value.getMinutes()).padStart(2, '0');
  return `${hora}:${minuto}`;
}

function sanitizeTimeTextOnTyping(value: string): string {
  const raw = (value ?? '').replace(/[^\d:]/g, '');
  if (!raw) {
    return '';
  }

  const hasColon = raw.includes(':');
  const parts = raw.split(':');
  const hour = (parts[0] ?? '').replace(/\D/g, '').slice(0, 2);
  const minute = parts.slice(1).join('').replace(/\D/g, '').slice(0, 2);

  if (hasColon) {
    const normalizedHour = hour.length === 1 ? `0${hour}` : hour;
    return `${normalizedHour}${raw.endsWith(':') && minute.length === 0 ? ':' : minute.length > 0 ? `:${minute}` : ''}`;
  }

  const digits = raw.replace(/\D/g, '').slice(0, 4);
  if (digits.length <= 1) {
    return digits;
  }

  if (digits.length === 2) {
    return `${digits}:`;
  }

  return `${digits.slice(0, 2)}:${digits.slice(2)}`;
}

function normalizeTimeText(value: string): string {
  const text = (value ?? '').trim().replace(/\s/g, '');
  if (!text) {
    return '';
  }

  if (!text.includes(':')) {
    if (text.length === 1 || text.length === 2) {
      return `${text.padStart(2, '0')}:00`;
    }
    return formatDateToTimeText(parseTimeText(text));
  }

  const [hourPart = '', minutePart = ''] = text.split(':');
  if (!hourPart) {
    return '';
  }

  const normalizedHour = hourPart.padStart(2, '0');
  const normalizedMinute = minutePart ? minutePart.padStart(2, '0') : '00';
  return formatDateToTimeText(parseTimeText(`${normalizedHour}:${normalizedMinute}`));
}

function parseTimeText(value: string): Date | null {
  const text = (value ?? '').trim().replace(/\s/g, '');
  if (!text) {
    return null;
  }

  let hourText = '';
  let minuteText = '';

  if (text.includes(':')) {
    const [hourPart = '', minutePart = ''] = text.split(':');
    hourText = hourPart;
    minuteText = minutePart;
  } else if (text.length <= 2) {
    hourText = text;
    minuteText = '00';
  } else {
    return null;
  }

  if (!hourText || !minuteText) {
    return null;
  }

  const hour = Number(hourText);
  const minute = Number(minuteText);

  if (!Number.isInteger(hour) || !Number.isInteger(minute) || hour < 0 || hour > 23 || minute < 0 || minute > 59) {
    return null;
  }

  const date = new Date();
  date.setHours(hour, minute, 0, 0);
  return date;
}
