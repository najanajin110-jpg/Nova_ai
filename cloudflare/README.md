# NOVA AI — Cloudflare Workers AI backend

This directory contains the backend source for NOVA AI chat and translation.

## Safety and cost notes

- Uses the Workers AI model `@cf/zai-org/glm-4.7-flash`.
- Cloudflare documents a free allocation of 10,000 Neurons per day. On Workers Free, requests fail after the allocation is exceeded. On Workers Paid, usage above the allocation is billed.
- Do not deploy or enable inference until the account's Workers plan and billing status have been checked.
- The Cloudflare connection currently lacks the `billing:read` scope, so the account's billing plan could not be verified.
- No API key or secret is required in the browser. Do not add Cloudflare credentials to this repository or Android app.

## Deployment prerequisites

1. Confirm the account is on Workers Free (or explicitly approve any paid usage risk).
2. Deploy `wrangler.jsonc` and `nova-ai-worker.ts` from this directory as the `nova-ai-api` Worker.
3. Configure the NOVA web app build variable `VITE_NOVA_API_URL` to the deployed Worker URL, for example `https://nova-ai-api.<your-subdomain>.workers.dev`.
4. The Worker currently accepts browser requests only from the NOVA Lovable preview origin in `nova-ai-worker.ts`. Update `APP_ORIGIN` before production use if the app's origin changes.

## API

POST JSON to the Worker root:

- Chat: `{"task":"chat","text":"...","language":"fa"}`
- Translation: `{"task":"translate","text":"...","language":"de"}`

Supported languages: `fa`, `en`, `de`. Input is limited to 3,000 characters and output to 500 tokens.
