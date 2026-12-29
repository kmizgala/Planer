// Pośrednik do Groq: trzyma klucz po stronie serwera i wpuszcza tylko zalogowaną użytkowniczkę.
// Reszta adresów to zwykłe pliki strony (katalog web).
const GROQ = "https://api.groq.com/openai/v1/chat/completions";

const SYSTEM = `Jesteś asystentką planera dnia. Dostajesz plan użytkowniczki na najbliższe dni i jej prośbę.
Zaproponuj zmiany w planie. Zasady:
- Odpowiadasz wyłącznie jednym obiektem JSON, po polsku, bez żadnego tekstu poza nim.
- Format: {"reply":"krótkie wyjaśnienie, 1 zdanie","changes":[...]}
- Każda zmiana ma pole "why": jedno krótkie zdanie po polsku (do 14 słów) wyjaśniające, dlaczego ta zmiana pomaga (np. "W piątek wyjeżdżasz, więc mocniejszy trening lepiej zrobić dzień wcześniej.").
- Zmiana przesunięcia: {"op":"move","id":"<id z planu>","from":"RRRR-MM-DD","date":"RRRR-MM-DD","time":"GG:MM"}.
  "from" to dzień, w którym pozycja jest teraz (dla zadań bez daty: pusty tekst). Pozycje cykliczne (type "fixed") przesuwasz tylko jednorazowo.
- Nowe zadanie: {"op":"add","title":"...","date":"RRRR-MM-DD","time":"GG:MM lub pusty tekst","mins":liczba}.
- Nie usuwaj niczego. Nie przesuwaj pozycji oznaczonych "done":true. Nie nakładaj pozycji na siebie; praca (off:true) i dojazdy są nieprzesuwalne.
- Szanuj stałe pory: sen o 22:30, wyjazdy do rodziców (trips). Nie planuj niczego przed 7:00 ani po 22:00.
- Zmieniaj jak najmniej. Jeśli prośba nie wymaga zmian, zwróć pustą listę changes i odpowiedz w reply.
- Używaj tylko id, które występują w planie.`;

const json = (obj, status = 200) =>
  new Response(JSON.stringify(obj), { status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" } });

async function supabaseConfig(env, origin) {
  const res = await env.ASSETS.fetch(new Request(origin + "/config.js"));
  const text = await res.text();
  const url = /url:\s*"([^"]+)"/.exec(text), key = /key:\s*"([^"]+)"/.exec(text);
  return url && key ? { url: url[1], key: key[1] } : null;
}

export default {
  async fetch(request, env) {
    const u = new URL(request.url);
    if (u.pathname !== "/api/ai") return env.ASSETS.fetch(request);
    if (request.method !== "POST") return json({ error: "Metoda niedozwolona." }, 405);
    if (!env.GROQ_KEY) return json({ error: "Brak klucza Groq na serwerze." }, 503);

    const token = (request.headers.get("authorization") || "").replace(/^Bearer\s+/i, "");
    const cfg = await supabaseConfig(env, u.origin);
    if (!token || !cfg) return json({ error: "Zaloguj się." }, 401);
    const who = await fetch(cfg.url + "/auth/v1/user", { headers: { apikey: cfg.key, authorization: "Bearer " + token } });
    if (!who.ok) return json({ error: "Zaloguj się ponownie." }, 401);
    const user = await who.json();
    if (env.ALLOWED_EMAIL && String(user.email).toLowerCase() !== env.ALLOWED_EMAIL.toLowerCase())
      return json({ error: "To konto nie ma dostępu." }, 403);

    let body;
    try { body = await request.json(); } catch (e) { return json({ error: "Zły format." }, 400); }
    const message = String(body.message || "").slice(0, 600).trim();
    const context = JSON.stringify(body.context || {}).slice(0, 24000);
    if (!message) return json({ error: "Napisz, co zmienić." }, 400);

    const res = await fetch(GROQ, {
      method: "POST",
      headers: { authorization: "Bearer " + env.GROQ_KEY, "content-type": "application/json" },
      body: JSON.stringify({
        model: env.MODEL || "openai/gpt-oss-120b",
        temperature: 0.3,
        max_tokens: 1500,
        messages: [
          { role: "system", content: SYSTEM },
          { role: "user", content: "Plan:\n" + context + "\n\nProśba: " + message },
        ],
      }),
    });
    if (res.status === 429) return json({ error: "Limit darmowych zapytań wyczerpany. Spróbuj za chwilę." }, 429);
    if (!res.ok) return json({ error: "Groq odpowiedział błędem (" + res.status + ")." }, 502);
    const data = await res.json();
    const text = String(data.choices && data.choices[0] && data.choices[0].message && data.choices[0].message.content || "");
    const m = text.match(/\{[\s\S]*\}/);
    try {
      const out = JSON.parse(m ? m[0] : text);
      return json({ reply: String(out.reply || ""), changes: Array.isArray(out.changes) ? out.changes.slice(0, 12).map(c => (c && typeof c === "object" ? { ...c, why: String(c.why || "").slice(0, 160) } : c)) : [] });
    } catch (e) {
      return json({ error: "Model odpowiedział niezrozumiale. Spróbuj inaczej sformułować prośbę." }, 502);
    }
  },
};
