
const MODEL = "@cf/meta/llama-3.1-8b-instruct-fast";

function toMessages(input, instructions) {
  const messages = [];

  if (instructions) {
    messages.push({
      role: "system",
      content: String(instructions).slice(0, 2000)
    });
  }

  const items = Array.isArray(input)
    ? input.slice(-12)
    : input
      ? [{ role: "user", content: input }]
      : [];

  for (const item of items) {
    if (typeof item === "string") {
      messages.push({ role: "user", content: item });
      continue;
    }

    if (!item || typeof item !== "object") continue;

    const role = ["system", "user", "assistant"].includes(item.role)
      ? item.role
      : "user";

    let content = item.content ?? item.text ?? "";

    if (Array.isArray(content)) {
      content = content.map(part => {
        if (typeof part === "string") return part;
        return part.text ?? part.input_text ?? "";
      }).join("\n");
    }

    if (typeof content !== "string") {
      content = JSON.stringify(content);
    }

    if (content.trim()) {
      messages.push({ role, content: content.slice(0, 6000) });
    }
  }

  return messages;
}

export default {
  async fetch(req, env) {
    const headers = {
      "Content-Type": "application/json",
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, Authorization"
    };

    if (req.method === "OPTIONS") {
      return new Response(null, { headers });
    }

    if (req.method !== "POST") {
      return Response.json({ status: "Bestie AI online 💗" }, { headers });
    }

    if (!env.APP_TOKEN || req.headers.get("Authorization") !== `Bearer ${env.APP_TOKEN}`) {
      return Response.json(
        { error: "Unauthorized. Check your app token." },
        { status: 401, headers }
      );
    }

    if (!env.AI) {
      return Response.json(
        { error: "Cloudflare Workers AI binding is missing." },
        { status: 503, headers }
      );
    }

    try {
      const body = await req.json();

      const messages = toMessages(
        body.input ?? body.messages ?? body.message,
        body.instructions
      );

      if (!messages.length) {
        return Response.json(
          { error: "Please enter a message." },
          { status: 400, headers }
        );
      }

      const result = await env.AI.run(MODEL, {
        messages,
        max_tokens: 400
      });

      const reply = result?.response;

      if (!reply || typeof reply !== "string") {
        throw new Error("AI returned an empty response.");
      }

      return Response.json({ reply }, { headers });

    } catch (error) {
      return Response.json(
        {
          error: "AI request failed. Please try again.",
          details: String(error.message || error).slice(0, 300)
        },
        { status: 500, headers }
      );
    }
  }
};
