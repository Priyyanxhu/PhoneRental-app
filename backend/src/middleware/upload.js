const multer = require('multer');
const path = require('path');
const fs = require('fs');

// Supports UPLOAD_DIR for persistent cloud volumes (e.g. /data/uploads on Railway).
const uploadDir = path.resolve(process.env.UPLOAD_DIR || path.join(__dirname, '..', '..', 'uploads'));
fs.mkdirSync(uploadDir, { recursive: true });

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
