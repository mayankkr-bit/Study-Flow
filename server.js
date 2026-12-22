import express from 'express';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const app = express();
const PORT = 3000;

app.get(['/', '/index.html'], (_req, res) => {
  res.sendFile(path.join(__dirname, 'index.html'));
});

app.get('/privacy.html', (_req, res) => {
  res.sendFile(path.join(__dirname, 'privacy.html'));
});

app.get('/app-ads.txt', (_req, res) => {
  res.type('text/plain').sendFile(path.join(__dirname, 'app-ads.txt'));
});

app.get('*', (_req, res) => {
  res.sendFile(path.join(__dirname, 'index.html'));
});

app.listen(PORT, '0.0.0.0', () => {
  console.log(`StudyFlow server listening on http://0.0.0.0:${PORT}`);
});
