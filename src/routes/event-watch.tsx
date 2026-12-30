import { createFileRoute } from '@tanstack/react-router';

export const Route = createFileRoute('/event-watch')({
  head: () => ({
    meta: [
      { title: 'دیدبان رویدادها | NOVA AI' },
      { name: 'description', content: 'داشبورد مرور خبرهای عمومی و منابع RSS در NOVA AI.' },
    ],
  }),
  component: EventWatchPage,
});

function EventWatchPage() {
  return (
    <main className="min-h-[calc(100vh-5rem)] w-full p-2 md:p-4">
      <iframe
        title="دیدبان رویدادهای ایران"
        src="/event-watch/index.html"
        className="h-[calc(100vh-7rem)] min-h-[680px] w-full rounded-xl border border-border bg-background"
        loading="lazy"
        referrerPolicy="strict-origin-when-cross-origin"
      />
    </main>
  );
}
