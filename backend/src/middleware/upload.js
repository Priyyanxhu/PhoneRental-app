const multer = require('multer');
const path = require('path');
const fs = require('fs');
const os = require('os');

// Supports UPLOAD_DIR for persistent volumes, and falls back to os.tmpdir() on read-only serverless FS.
let uploadDir = path.resolve(
  process.env.UPLOAD_DIR ||
    (process.env.VERCEL
      ? path.join(os.tmpdir(), 'phonerent-uploads')
      : path.join(__dirname, '..', '..', 'uploads'))
);
try {
  fs.mkdirSync(uploadDir, { recursive: true });
} catch (_) {
  uploadDir = path.join(os.tmpdir(), 'phonerent-uploads');
  try {
    fs.mkdirSync(uploadDir, { recursive: true });
  } catch (_) {}
}

const storage = multer.diskStorage({
  destination: (req, file, cb) => cb(null, uploadDir),
  filename: (req, file, cb) => {
    const ext = path.extname(file.originalname).toLowerCase();
    cb(null, `${Date.now()}-${file.fieldname}${ext}`);
  },
});

const fileFilter = (req, file, cb) => {
  const okExt = /\.(jpeg|jpg|png|pdf)$/i.test(file.originalname);
  const okMime = /^image\//i.test(file.mimetype) || file.mimetype === 'application/pdf';
  const ok = okExt && okMime;
  cb(ok ? null : new Error('Only JPEG/PNG images or PDF are allowed'), ok);
};

const upload = multer({ storage, fileFilter, limits: { fileSize: 8 * 1024 * 1024 } });
upload.uploadDir = uploadDir;

module.exports = upload;
