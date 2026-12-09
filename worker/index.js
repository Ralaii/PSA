export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (url.pathname.startsWith('/api/')) {
      if (!env.BACKEND_URL) {
        console.error('BACKEND_URL is missing from env');
        return new Response('Proxy misconfigured: BACKEND_URL is not set', { status: 500 });
      }

      try {
        const target = new URL(url.pathname + url.search, env.BACKEND_URL);
        const headers = new Headers(request.headers);
        headers.delete('Origin');
        headers.delete('Referer');
        // the real client IP, for the backend's rate limiter. set() overwrites anything
        // the client sent under these names, so they can't be spoofed through the worker
        headers.set('X-Client-IP', request.headers.get('CF-Connecting-IP') ?? '');
        if (env.PROXY_SECRET) headers.set('X-Proxy-Secret', env.PROXY_SECRET);
        else headers.delete('X-Proxy-Secret');

        console.log(`proxy ${request.method} ${url.pathname} -> ${target.host}`);

        const res = await fetch(new Request(target, {
          method: request.method,
          headers,
          body: request.body,
          redirect: 'manual',
        }));

        console.log(`backend responded ${res.status} for ${url.pathname}`);
        return res;
      } catch (err) {
        console.error('proxy error:', err && err.message ? err.message : String(err));
        return new Response('Proxy error: could not reach the backend', { status: 502 });
      }
    }

    return env.ASSETS.fetch(request);
  },
};