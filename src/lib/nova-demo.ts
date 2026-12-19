export type Language = 'fa' | 'en' | 'de';
export function demoReply(language: Language): string {
  return { fa: 'این یک پاسخ نمایشی و از پیش نوشته‌شده است، نه نتیجه هوش مصنوعی. پس از اتصال سرویس واقعی می‌توانید گفتگو کنید.', en: 'This is a prewritten demo response, not an AI result. Connect a real service to have an AI conversation.', de: 'Dies ist eine vorgefertigte Demo-Antwort, kein KI-Ergebnis. Verbinde einen echten Dienst für KI-Gespräche.' }[language];
}
const phrases: Record<string, Record<Language, string>> = {
  hello: { fa: 'سلام', en: 'Hello', de: 'Hallo' },
  thanks: { fa: 'متشکرم', en: 'Thank you', de: 'Danke' },
  morning: { fa: 'صبح بخیر', en: 'Good morning', de: 'Guten Morgen' },
};
export function demoTranslation(text: string, target: Language): string | null {
  const phrase = Object.values(phrases).find(p => Object.values(p).some(value => value.toLowerCase() === text.trim().toLowerCase()));
  return phrase?.[target] ?? null;
}
export function stopStream(stream: MediaStream | null) { stream?.getTracks().forEach(track => track.stop()); }
export function mediaError(error: unknown, language: Language): string {
  const denied = error instanceof DOMException && (error.name === 'NotAllowedError' || error.name === 'SecurityError');
  return denied ? { fa: 'دسترسی مجاز نیست. در تنظیمات مرورگر اجازه دهید و دوباره امتحان کنید.', en: 'Permission was not granted. Allow access in browser settings, then try again.', de: 'Zugriff nicht erlaubt. Erlaube ihn in den Browsereinstellungen und versuche es erneut.' }[language] : { fa: 'این قابلیت یا دستگاه در دسترس نیست. مرورگر به‌روز و اتصال امن را امتحان کنید.', en: 'This feature or device is unavailable. Try an updated browser on a secure connection.', de: 'Funktion oder Gerät nicht verfügbar. Versuche einen aktuellen Browser über eine sichere Verbindung.' }[language];
}