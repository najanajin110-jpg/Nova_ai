import type { Language } from '@/lib/nova-demo';

const apiUrl = (import.meta.env.VITE_NOVA_API_URL as string | undefined)?.replace(/\\/+$/, '');

export async function requestNova(
  task: 'chat' | 'translate',
  text: string,
  language: Language,
): Promise<string | null> {
  if (!apiUrl) return null;
  const response = await fetch(apiUrl, {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ task, text, language }),
  });
  const data = await response.json() as { answer?: unknown; error?: unknown };
  if (!response.ok) throw new Error(typeof data.error === 'string' ? data.error : 'NOVA API request failed');
  if (typeof data.answer !== 'string' || !data.answer.trim()) throw new Error('NOVA API returned an invalid response');
  return data.answer.trim();
}
