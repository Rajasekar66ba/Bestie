const MODEL = "@cf/google/gemma-4-26b-a4b-it";

export default {
  async fetch(request, env) {
    if (request.method === "GET") return new Response("Rajasekar AI gateway is online");
    if (request.method !== "POST") return new Response("Method not allowed", { status: 405 });
    if (!env.APP_TOKEN || request.headers.get("Authorization") !== `Bearer ${env.APP_TOKEN}`) {
      return Response.json({ error: "unauthorized" }, { status: 401 });
    }
    if (!env.AI) return Response.json({ error: "Workers AI binding AI is missing" }, { status: 500 });

    try {
      const body = await request.json();
      if (!Array.isArray(body.messages) || body.messages.length === 0) {
        return Response.json({ error: "messages array is required" }, { status: 400 });
      }
      const messages = body.messages.slice(-13).map((m) => ({
        role: ["system", "user", "assistant"].includes(m.role) ? m.role : "user",
        content: String(m.content || "").slice(0, 6000),
      }));
      const result = await env.AI.run(MODEL, {
        messages,
        max_tokens: 450,
        temperature: 0.7,
        chat_template_kwargs: { enable_thinking: false },
      });
      const reply = result?.response
        || result?.choices?.[0]?.message?.content
        || result?.output_text
        || "";
      if (!String(reply).trim()) {
        return Response.json({ error: "AI returned an empty response", diagnostic: { model: MODEL, resultKeys: Object.keys(result || {}) } }, { status: 502 });
      }
      return Response.json({ reply: String(reply).trim() });
    } catch (error) {
      return Response.json({ error: "AI request failed", detail: String(error?.message || error).slice(0, 300) }, { status: 502 });
    }
  },
};
