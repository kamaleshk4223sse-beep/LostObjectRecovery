const express = require('express');
const cors = require('cors');
const crypto = require('crypto');
const app = express();
app.use(cors());
app.use(express.json({limit: '1mb'}));

// Demo-only memory storage. Data is cleared when this process restarts.
const reports = [];
app.get('/', (req, res) => {
  res.send('Lost Object Recovery API is running!');
});

app.get('/health', (_req, res) =>
  res.json({status: 'ok', service: 'LostObjectRecovery API'}));

app.post('/api/reports', (req, res) => {
  const {type, title, description, location} = req.body || {};
  if (!['lost', 'found'].includes(type) || !title || !description || !location)
    return res.status(400).json({error: 'type, title, description and location are required'});
  const report = {
    id: crypto.randomUUID(), type, title: String(title).trim(),
    description: String(description).trim(), location: String(location).trim(),
    createdAt: new Date().toISOString()
  };
  reports.push(report);
  res.status(201).json(report);
});

app.get('/api/reports', (_req, res) => res.json({reports}));

app.get('/api/reports/:id/matches', (req, res) => {
  const source = reports.find(r => r.id === req.params.id);
  if (!source) return res.status(404).json({error: 'Report not found'});
  const matches = reports
    .filter(r => r.id !== source.id && r.type !== source.type)
    .map(r => ({title: r.title, location: r.location, score: similarity(source, r)}))
    .filter(r => r.score >= 10).sort((a,b) => b.score-a.score).slice(0,10);
  res.json({matches, note: 'Basic text similarity demo, not a trained AI model.'});
});

function similarity(a, b) {
  const words = s => new Set(s.toLowerCase().replace(/[^a-z0-9 ]/g,' ')
    .split(/\s+/).filter(w => w.length > 2));
  const x = words(a.title + ' ' + a.description);
  const y = words(b.title + ' ' + b.description);
  if (!x.size || !y.size) return 0;
  let common = 0; for (const w of x) if (y.has(w)) common++;
  const text = Math.round((2 * common / (x.size + y.size)) * 85);
  return Math.min(100, text + (a.location.toLowerCase() === b.location.toLowerCase() ? 15 : 0));
}
const port = process.env.PORT || 3000;
app.listen(port, '0.0.0.0', () => console.log(`API listening on port ${port}`));
