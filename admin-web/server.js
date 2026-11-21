import http from 'http';
import https from 'https';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const distDir = path.join(__dirname, 'dist');
const port = Number(process.env.PORT) || 5173;
const targetApiUrl = (process.env.VITE_API_URL || process.env.API_URL || process.env.BACKEND_URL || 'https://phonerent-api.onrender.com').replace(/\/+$/, '');

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.gif': 'image/gif',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.ttf': 'font/ttf',
  '.webp': 'image/webp',
};

function proxyRequest(req, res, targetBase) {
  try {
    const targetUrl = new URL(req.url || '/', targetBase);
    const client = targetUrl.protocol === 'https:' ? https : http;

    const headers = { ...req.headers };
    delete headers.host;
    headers['x-forwarded-host'] = req.headers.host || '';
    headers['x-forwarded-proto'] = 'https';

    const proxyReq = client.request(
      targetUrl,
      {
        method: req.method,
        headers,
        timeout: 45000,
      },
      (proxyRes) => {
        res.writeHead(proxyRes.statusCode || 500, proxyRes.headers);
        proxyRes.pipe(res);
      }
    );

    proxyReq.on('error', (err) => {
      console.error(`Proxy error for ${req.url}:`, err.message);
      if (!res.headersSent) {
        res.writeHead(502, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: `Backend API waking up or unavailable: ${err.message}` }));
      }
    });

    proxyReq.on('timeout', () => {
      proxyReq.destroy();
      if (!res.headersSent) {
        res.writeHead(504, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: 'Backend API connection timed out. Service may be cold starting.' }));
      }
    });

    req.pipe(proxyReq);
  } catch (err) {
    if (!res.headersSent) {
      res.writeHead(500, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ error: `Proxy configuration error: ${err.message}` }));
    }
  }
}

const server = http.createServer((req, res) => {
  const parsedUrl = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
  let cleanPath = decodeURIComponent(parsedUrl.pathname);

  // Reverse proxy API and uploads directly to backend service
  if (cleanPath.startsWith('/api') || cleanPath.startsWith('/uploads') || cleanPath === '/health') {
    return proxyRequest(req, res, targetApiUrl);
  }

  // Normalize path
  let filePath = path.join(distDir, cleanPath);

  // If path is a file in dist, serve it
  if (fs.existsSync(filePath) && fs.statSync(filePath).isFile()) {
    const ext = path.extname(filePath).toLowerCase();
    const contentType = MIME_TYPES[ext] || 'application/octet-stream';
    res.writeHead(200, {
      'Content-Type': contentType,
      'Cache-Control': ext === '.html' ? 'no-cache' : 'public, max-age=31536000, immutable',
    });
    return fs.createReadStream(filePath).pipe(res);
  }

  // SPA fallback: serve index.html for all client routes (/dashboard, /catalog, /finance, /login, etc.)
  const indexPath = path.join(distDir, 'index.html');
  if (fs.existsSync(indexPath)) {
    res.writeHead(200, {
      'Content-Type': 'text/html; charset=utf-8',
      'Cache-Control': 'no-cache, no-store, must-revalidate',
    });
    return fs.createReadStream(indexPath).pipe(res);
  }

  res.writeHead(404, { 'Content-Type': 'text/plain' });
  res.end('Admin Web Dist Not Found. Run npm run build first.');
});

server.listen(port, '0.0.0.0', () => {
  console.log(`PhoneRent Admin Web Server running on http://0.0.0.0:${port} (proxying API to ${targetApiUrl})`);
});
