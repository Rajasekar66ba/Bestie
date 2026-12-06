// Cloudflare Worker: keeps your OpenAI key off the phone. No logging, no storage.
export default {
  async fetch(req, env) {
    if (req.method !== "POST") return new Response("ok");
    if (req.headers.get("Authorization") !== `Bearer ${env.APP_TOKEN}`)
      return new Response("unauthorized", { status: 401 });
    const b = await req.json();
    const r = await fetch("https://api.openai.com/v1/responses", {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${env.OPENAI_API_KEY}` },
      body: JSON.stringify({
        model: env.MODEL || "gpt-4o-mini",
        instructions: String(b.instructions || "").slice(0, 2000),
        input: (b.input || []).slice(-12),
        max_output_tokens: 300,
        store: false,
      }),
    });
    const j = await r.json();
    const reply = (j.output || [])
      .flatMap((o) => o.content || [])
      .map((c) => c.text || "")
      .join("");
    return Response.json({ reply: reply || "Hmm, konjam later try pannu 😅" });
  },
};
