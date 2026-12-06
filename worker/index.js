
export default {
  async fetch(req, env) {
    if (req.method === "OPTIONS") {
      return new Response(null, { status: 204 });
    }

    if (req.method !== "POST") {
      return Response.json({ error: "POST required" }, { status: 405 });
    }

    if (req.headers.get("Authorization") !== `Bearer ${env.APP_TOKEN}`) {
      return Response.json({ error: "Unauthorized" }, { status: 401 });
    }

    try {
      const body = await req.json();

      const messages = [
        {
          role: "system",
          content: String(body.instructions || "").slice(0, 2000)
        },
        ...(Array.isArray(body.input) ? body.input : [])
          .slice(-12)
          .map(m => ({
            role: m.role === "assistant" ? "assistant" : "user",
            content: String(m.content || "").slice(0, 4000)
          }))
      ];

      const result = await env.AI.run(
        "@cf/meta/llama-3.1-8b-instruct",
        {
          messages,
          max_tokens: 300
        }
      );

      return Response.json({
        reply: result.response || "Konjam later try pannalam 😅"
      });

    } catch (error) {
      return Response.json({
        error: "AI request failed",
        details: String(error)
      }, { status: 500 });
    }
  }
};
