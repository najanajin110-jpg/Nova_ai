export type AdviserId = 'sina' | 'babak' | 'ali' | 'arman' | 'reza';

export type AdviserAnswer = { personaId: AdviserId; name: string; role: string; text: string };
export type AdviserResponse =
  | { answer: string; personaId: AdviserId }
  | { answers: AdviserAnswer[]; summary: string };

export async function askAdvisers(input: {
  mode: 'single' | 'group';
  personaId: AdviserId;
  message: string;
}): Promise<AdviserResponse> {
  const endpoint = ((import.meta.env.VITE_NOVA_AI_ENDPOINT as string | undefined)?.trim() || 'https://nova-ai-advisers.shieldguard-app.workers.dev');
  if (!endpoint) throw new Error('اتصال موتور هوش مصنوعی هنوز پیکربندی نشده است. نشانی Worker را در VITE_NOVA_AI_ENDPOINT تنظیم کن.');
  const response = await fetch(endpoint, {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ mode: input.mode, personaId: input.personaId, message: input.message }),
  });
  const data = await response.json() as AdviserResponse & { error?: string };
  if (!response.ok) throw new Error(data.error || `خطای سرویس هوش مصنوعی (${response.status})`);
  return data;
}
