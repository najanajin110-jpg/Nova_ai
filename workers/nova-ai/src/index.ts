export interface Env {
  OPENAI_API_KEY: string;
  ALLOWED_ORIGIN?: string;
  OPENAI_MODEL?: string;
}

const advisers = {
  sina: { name: "سینا", role: "مشاور مالی", focus: "بودجه خانوار، پس‌انداز، بدهی، جریان نقدی و تصمیم مالی شخصی" },
  babak: { name: "بابک", role: "تحلیلگر ارز و بازار", focus: "رمزارز، بازار ارز، داده‌های بازار، نوسان، نقدشوندگی و مدیریت ریسک" },
  ali: { name: "علی", role: "مشاور اقتصادی", focus: "اقتصاد کلان، تورم، سیاست پولی، قدرت خرید و اقتصاد واقعی" },
  arman: { name: "آرمان", role: "متخصص انیمیشن", focus: "سناریو، فیلم‌سازی، انیمیشن، طراحی شخصیت و تولید محتوای ویدیویی" },
  reza: { name: "رضا", role: "مشاور آزاد", focus: "حل مسئله، فناوری، ایده‌پردازی و ارزیابی چندجانبه" },
} as const;

const cors = (origin: string, allowed: string) => ({
  "access-control-allow-origin": allowed === "*" ? "*" : (origin === allowed ? origin : allowed),
  "access-control-allow-methods": "POST, OPTIONS",
  "access-control-allow-headers": "content-type",
  "access-control-max-age": "86400",
  "vary": "Origin",
});

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const origin = request.headers.get("Origin") ?? "";
    const allowed = env.ALLOWED_ORIGIN || "*";
    const headers = cors(origin, allowed);
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers });
    if (request.method !== "POST") return Response.json({ error: "Method not allowed" }, { status: 405, headers });
    if (!env.OPENAI_API_KEY) return Response.json({ error: "AI provider key is not configured on the server." }, { status: 503, headers });
    if (allowed !== "*" && origin !== allowed) return Response.json({ error: "Origin not allowed." }, { status: 403, headers });

    let body: { mode?: string; personaId?: string; message?: string };
    try { body = await request.json(); } catch { return Response.json({ error: "Invalid JSON." }, { status: 400, headers }); }
    const message = typeof body.message === "string" ? body.message.trim().slice(0, 6000) : "";
    if (!message) return Response.json({ error: "پیام خالی است." }, { status: 400, headers });
    const group = body.mode === "group";
    const personaId = body.personaId as keyof typeof advisers;
    if (!group && !(personaId in advisers)) return Response.json({ error: "مشاور ناشناخته است." }, { status: 400, headers });

    const roles = group ? Object.entries(advisers).map(([id, p]) => ({ id, ...p })) : [{ id: personaId, ...advisers[personaId] }];
    const system = `تو موتور پاسخ‌گویی NOVA AI هستی. به فارسی روان پاسخ بده. پنج مشاور زیر شخصیت‌ها و تخصص‌های مستقل دارند: ${roles.map(p => `${p.name} (${p.role}): ${p.focus}`).join("؛ ")}.
اصول: صادق باش؛ حرف کاربر را کورکورانه تأیید نکن؛ اگر فرض یا نتیجه‌گیری‌اش غلط است محترمانه و مستدل مخالفت کن؛ عدم قطعیت و داده ناکافی را صریح بگو؛ هرگز عدد، خبر، قیمت یا منبع نساز. برای اطلاعات روز و موضوعات متغیر از ابزار جست‌وجوی وب استفاده کن و تاریخ/منبع را در پاسخ مشخص کن. برای تصمیم‌های مالی، ریسک و نبود تضمین سود را روشن کن. پاسخ‌ها کاربردی و متناسب با تخصص باشند.
${group ? "حالت گروهی: برای هر پنج نفر یک دیدگاه واقعاً متمایز تولید کن؛ هر نفر باید دست‌کم یک نکته قابل دفاع و یک ریسک یا مخالفت احتمالی را بگوید. در پایان جمع‌بندی دبیرانه و اختلاف‌نظرهای حل‌نشده را بیان کن. خروجی را دقیقاً JSON با کلیدهای answers (آرایه‌ای از {personaId,name,role,text}) و summary (رشته) برگردان." : "فقط از دید مشاور انتخاب‌شده پاسخ بده؛ خودت را با نام و تخصصت معرفی کن."}`;

    const upstream = await fetch("https://api.openai.com/v1/responses", {
      method: "POST",
      headers: { authorization: `Bearer ${env.OPENAI_API_KEY}`, "content-type": "application/json" },
      body: JSON.stringify({
        model: env.OPENAI_MODEL || "gpt-4.1-mini",
        instructions: system,
        input: message,
        tools: [{ type: "web_search" }],
        tool_choice: "auto",
      }),
    });
    const data = await upstream.json() as { output_text?: string; error?: { message?: string } };
    if (!upstream.ok) return Response.json({ error: data.error?.message || "AI provider request failed." }, { status: 502, headers });
    const text = data.output_text?.trim() || "";
    if (!text) return Response.json({ error: "پاسخ خالی از سرویس هوش مصنوعی دریافت شد." }, { status: 502, headers });
    if (group) {
      try {
        const parsed = JSON.parse(text);
        if (!Array.isArray(parsed.answers) || typeof parsed.summary !== "string") throw new Error("bad schema");
        return Response.json(parsed, { headers });
      } catch {
        return Response.json({ error: "پاسخ جلسه گروهی در قالب معتبر دریافت نشد.", raw: text }, { status: 502, headers });
      }
    }
    return Response.json({ answer: text, personaId }, { headers });
  },
};
