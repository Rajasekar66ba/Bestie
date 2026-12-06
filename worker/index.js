
export default {
  async fetch(req, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, Authorization",
      "Content-Type": "application/json",
    };

    if (req.method === "OPTIONS") {
      return new Response(null, { headers: cors });
    }

    if (req.method === "GET") {
      return Response.json({
        status: "online",
        service: "Rajasekar AI",
        engine: "Cloudflare Workers AI"
      });
    }

    if (req.method !== "POST") {
      return Response.json({ error: "Method not allowed" }, {
        status: 405, headers: cors
      });
    }

    if (!env.APP_TOKEN ||
        req.headers.get("Authorization") !== `Bearer ${env.APP_TOKEN}`) {
      return Response.json({ error: "Unauthorized" }, {
        status: 401, headers: cors
      });
    }

    try {
      const b = await req.json();

      const messages = [
        {
          role: "system",
          content: String(b.instructions ||
            "You are Bestie, Rajasekar's friendly personal AI assistant. Reply naturally in the language the user uses.")
        }
      ];

      const history = Array.isArray(b.input)
        ? b.input.slice(-12)
        : [{ role: "user", content: String(b.input || b.message || "") }];

      for (const item of history) {
        if (!item || !["user", "assistant"].includes(item.role)) continue;

        const content = typeof item.content === "string"
          ? item.content
          : Array.isArray(item.content)
            ? item.content.map(x => x.text || "").join(" ")
            : "";

        if (content.trim()) {
          messages.push({ role: item.role, content });
        }
      }

      if (messages.length === 1) {
        return Response.json({ reply: "Sollu Raja 😊" }, {
          headers: cors
        });
      }

      const result = await env.AI.run(
        "@cf/meta/llama-3.1-8b-instruct",
        {
          messages,
          max_tokens: 300,
          temperature: 0.7
        }
      );

      const reply =
        result.response ||
        result.choices?.[0]?.message?.content ||
        "Hmm, reply generate aagala. Try again.";

      return Response.json({ reply }, { headers: cors });

    } catch (error) {
      return Response.json({
        error: true,
        reply: "Cloudflare AI error: " + String(error.message || error)
      }, {
        status: 502,
        headers: cors
      });
    }
  }
};
