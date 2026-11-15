import { createServer } from 'vite';

const port = Number(process.env.PORT) || 5173;

async function start() {
  const server = await createServer({
    server: {
      host: '0.0.0.0',
      port: port,
      strictPort: false,
    },
  });
  await server.listen();
  console.log(`Vite Live Server is running on port ${port}`);
  server.printUrls();
}

start().catch((err) => {
  console.error('Failed to start Vite server:', err);
  process.exit(1);
});
