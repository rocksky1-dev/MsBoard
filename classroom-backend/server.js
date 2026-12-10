const express = require('express');
const cors = require('cors');
const fs = require('fs');
const path = require('path');

const app = express();
const PORT = process.env.PORT || 3000;
const DATA_DIR = path.join(__dirname, 'data');
const UPLOAD_DIR = path.join(DATA_DIR, 'materials');
const DB_FILE = path.join(DATA_DIR, 'classroom_db.json');

fs.mkdirSync(UPLOAD_DIR, { recursive: true });

app.use(cors());
app.use(express.json({ limit: '10mb' }));
app.use('/files', express.static(UPLOAD_DIR));

function loadDb() {
  if (!fs.existsSync(DB_FILE)) {
    const initial = {
      students: [
        { id: 'S_9_1', name: 'Aarav Sharma', rollNumber: 1, classId: 'C9', online: true, performancePct: 92, remarks: 'Active' },
        { id: 'S_9_2', name: 'Ananya Verma', rollNumber: 2, classId: 'C9', online: true, performancePct: 88, remarks: 'Good' },
        { id: 'S_10_1', name: 'Aditya Raj', rollNumber: 1, classId: 'C10', online: true, performancePct: 90, remarks: 'Active' },
        { id: 'S_10_2', name: 'Sneha Kumari', rollNumber: 2, classId: 'C10', online: true, performancePct: 94, remarks: 'Excellent' },
        { id: 'S_11_1', name: 'Ishaan Mishra', rollNumber: 1, classId: 'C11', online: true, performancePct: 89, remarks: 'Physics' },
        { id: 'S_12_1', name: 'Siddharth Roy', rollNumber: 1, classId: 'C12', online: true, performancePct: 96, remarks: 'Board prep' }
      ],
      messages: [],
      materials: []
    };
    fs.writeFileSync(DB_FILE, JSON.stringify(initial, null, 2));
    return initial;
  }
  return JSON.parse(fs.readFileSync(DB_FILE, 'utf8'));
}

function saveDb(db) {
  fs.writeFileSync(DB_FILE, JSON.stringify(db, null, 2));
}

app.get('/health', (_req, res) => res.json({ ok: true }));

app.get('/students', (req, res) => {
  const { classId } = req.query;
  const db = loadDb();
  const list = classId ? db.students.filter(s => s.classId === classId) : db.students;
  res.json(list);
});

app.post('/students', (req, res) => {
  const s = req.body;
  if (!s || !s.id || !s.name || !s.classId) {
    return res.status(400).json({ error: 'id, name, and classId required' });
  }
  const db = loadDb();
  const idx = db.students.findIndex(x => x.id === s.id);
  if (idx >= 0) db.students[idx] = { ...db.students[idx], ...s };
  else db.students.push(s);
  saveDb(db);
  res.json({ ok: true, student: s });
});

app.get('/messages', (req, res) => {
  const { classId } = req.query;
  const db = loadDb();
  const list = classId ? db.messages.filter(m => m.classId === classId) : db.messages;
  res.json(list);
});

app.post('/messages', (req, res) => {
  const msg = req.body;
  if (!msg || !msg.classId || !msg.text) {
    return res.status(400).json({ error: 'classId and text required' });
  }
  const db = loadDb();
  db.messages.push({ ...msg, receivedAt: Date.now() });
  saveDb(db);
  res.json({ ok: true });
});

app.post('/materials/upload', express.raw({ type: 'application/octet-stream', limit: '100mb' }), (req, res) => {
  const classId = String(req.query.classId || 'C9');
  const rawName = String(req.query.fileName || 'presentation.pptx').replace(/[\\/:*?"<>|]/g, '_');
  const savedName = `${Date.now()}_${rawName}`;
  fs.writeFileSync(path.join(UPLOAD_DIR, savedName), req.body);

  const db = loadDb();
  db.materials.push({
    id: `MAT_${Date.now()}`,
    classId,
    title: rawName,
    url: `/files/${savedName}`,
    uploadedAt: Date.now()
  });
  saveDb(db);
  res.json({ ok: true, fileName: rawName, url: `/files/${savedName}` });
});

app.get('/materials', (req, res) => {
  const { classId } = req.query;
  const db = loadDb();
  const list = classId ? db.materials.filter(m => m.classId === classId) : db.materials;
  res.json(list);
});

app.listen(PORT, () => console.log(`MsBoard Classroom Backend running on port ${PORT}`));
